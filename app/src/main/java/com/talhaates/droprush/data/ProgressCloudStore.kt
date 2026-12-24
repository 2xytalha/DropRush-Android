package com.talhaates.droprush.data

import com.talhaates.droprush.core.CareerProgress
import com.talhaates.droprush.core.CloudCopy
import com.talhaates.droprush.core.CloudFailure
import com.talhaates.droprush.core.CollectionProgress
import com.talhaates.droprush.core.Cosmetic
import com.talhaates.droprush.core.DeferredWallet
import com.talhaates.droprush.core.ProgressSnapshot
import com.talhaates.droprush.core.WalletRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * Modular cloud transport implemented by Play Games Saved Games (Snapshots v2)
 * when configured, or an unavailable stub when offline / Play Console is unconfigured.
 */
interface CloudTransport {
    suspend fun exchange(
        local: ProgressSnapshot,
        owner: String?,
        buying: Cosmetic?
    ): Pair<String, ProgressSnapshot>
}

object OfflineCloudTransport : CloudTransport {
    override suspend fun exchange(
        local: ProgressSnapshot,
        owner: String?,
        buying: Cosmetic?
    ): Pair<String, ProgressSnapshot> {
        throw CloudFailure.Unavailable
    }
}

/**
 * Cloud progression sync coordinator mirroring iOS ProgressCloud.
 * - Never performs network I/O on the game loop.
 * - Enforces single-account binding (account changes never silently merge).
 * - Routes cosmetic purchases through confirmed cloud snapshots when linked,
 *   with a bounded 35-star DeferredWallet budget during transient outages.
 */
class ProgressCloudStore(
    private val preferences: PreferencesStore,
    private val scope: CoroutineScope,
    var transport: CloudTransport = OfflineCloudTransport,
    private val clock: () -> Instant = { Instant.now() }
) {
    private val prefs = preferences.prefs

    private var collection: CollectionStore? = null
    private var career: CareerStore? = null
    private var owner: String? = prefs.getString(KEY_OWNER, null)
    private var playing: Boolean = false
    private var pending: ProgressSnapshot? = null
    private var retryWhenIdle: Boolean = false

    private val _enabled = MutableStateFlow(prefs.getBoolean(KEY_ENABLED, false))
    val enabled: StateFlow<Boolean> get() = _enabled.asStateFlow()

    private val _status = MutableStateFlow(CloudCopy.LOCAL)
    val status: StateFlow<CloudCopy> get() = _status.asStateFlow()

    private val _lastSync = MutableStateFlow<Instant?>(null)
    val lastSync: StateFlow<Instant?> get() = _lastSync.asStateFlow()

    val busy: Boolean get() = _status.value == CloudCopy.WORKING
    val linked: Boolean get() = owner != null

    var onSynced: (() -> Unit)? = null

    fun attach(collection: CollectionStore, career: CareerStore) {
        this.collection = collection
        this.career = career
        installWallet()
    }

    private fun installWallet() {
        val route = WalletRoute.route(enabled = _enabled.value, linked = linked)
        if (route == WalletRoute.LOCAL) {
            collection?.purchaseHandler = null
        } else {
            collection?.purchaseHandler = { item ->
                if (!_enabled.value) {
                    false
                } else {
                    while (busy) {
                        delay(150)
                        if (!_enabled.value || playing) break
                    }
                    if (!_enabled.value || playing) false else exchange(buying = item)
                }
            }
        }
        if (!_enabled.value) {
            _status.value = if (linked) CloudCopy.PAUSED else CloudCopy.LOCAL
        }
    }

    fun setEnabled(value: Boolean) {
        if (busy || _enabled.value == value) return
        _enabled.value = value
        prefs.edit().putBoolean(KEY_ENABLED, value).apply()
        installWallet()
        if (value) refresh()
    }

    fun setPlaying(value: Boolean) {
        if (playing == value) return
        playing = value
        if (!value) {
            pending?.let {
                apply(it)
                pending = null
            }
            refresh()
        }
    }

    fun refresh() {
        if (!_enabled.value || playing) return
        if (busy) {
            retryWhenIdle = true
            return
        }
        scope.launch { exchange(buying = null) }
    }

    private fun apply(snapshot: ProgressSnapshot) {
        collection?.merge(snapshot.collection)
        career?.merge(snapshot.career)
        preferences.applyRecordValues(snapshot.records)
        onSynced?.invoke()
    }

    suspend fun exchange(buying: Cosmetic?): Boolean {
        val col = collection ?: return false
        val car = career ?: return false
        if (!_enabled.value || busy || playing) return false
        _status.value = CloudCopy.WORKING
        try {
            val local = ProgressSnapshot.create(
                collection = col.current,
                career = car.currentProgress,
                records = preferences.allRecordValues()
            )
            val (user, snapshot) = transport.exchange(local = local, owner = owner, buying = buying)
            owner = user
            prefs.edit()
                .putString(KEY_OWNER, user)
                .remove(KEY_DEFERRED_SPENT)
                .apply()
            installWallet()
            if (playing) {
                pending = snapshot
            } else {
                apply(snapshot)
            }
            _status.value = CloudCopy.SYNCED
            _lastSync.value = clock()
            return if (buying != null) snapshot.collection.owns(buying) && !playing else true
        } catch (_: CloudFailure.Connection) {
            _status.value = CloudCopy.OFFLINE
            if (buying != null) return deferPurchase(buying, col)
        } catch (_: CloudFailure.ChangedAccount) {
            _status.value = CloudCopy.ACCOUNT
        } catch (_: CloudFailure.Unreadable) {
            _status.value = CloudCopy.INVALID
        } catch (_: Exception) {
            _status.value = CloudCopy.OFFLINE
        } finally {
            if (retryWhenIdle) {
                retryWhenIdle = false
                refresh()
            }
        }
        return false
    }

    private fun deferPurchase(item: Cosmetic, col: CollectionStore): Boolean {
        val gate = item.gate as? Cosmetic.Gate.Price ?: return false
        if (!_enabled.value || !linked || playing) return false
        if (col.current.owns(item)) return true
        val spent = prefs.getInt(KEY_DEFERRED_SPENT, 0)
        if (!DeferredWallet.permits(
                cost = gate.cost,
                spent = spent,
                balance = col.current.balance,
                linked = linked
            )
        ) {
            return false
        }
        // Reserve the local budget before recording the purchase so a crash between
        // writes can only leave a smaller allowance, never a free item.
        prefs.edit().putInt(KEY_DEFERRED_SPENT, spent + gate.cost).apply()
        if (col.deferredPurchase(item)) return true
        prefs.edit().putInt(KEY_DEFERRED_SPENT, spent).apply()
        return false
    }

    companion object {
        private const val KEY_OWNER = "droprush.cloud.owner.v1"
        private const val KEY_ENABLED = "droprush.cloud.sync.v1"
        private const val KEY_DEFERRED_SPENT = "droprush.cloud.deferredSpent.v1"
    }
}
