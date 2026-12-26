# DropRush! (Android) — Privacy Policy / Gizlilik Politikası

**App:** DropRush! (`com.talhaates.droprush`)  
**Platform:** Android (Google Play)  
**Version:** 1.4.1 (Build 49) · **Effective Date:** 26 December 2026 · **Developer:** Talha Ateş

> *Note: This policy applies to the Android version of DropRush!. The iOS privacy policy remains maintained separately.*

---

## English

### 1. Overview — Offline by Design
DropRush! for Android works completely offline and does not require creating an account with the developer. The app contains **no advertisements, no ad SDKs, no user tracking, no third-party analytics or crash-reporting SDKs, and no developer-operated servers**.

### 2. Data Stored Locally on Your Device
- **Game Preferences & Progress:** Your language choice, audio/haptic/tilt settings, high scores, stars, spendable balance, unlocked cosmetics, daily mission progress, login streaks, career XP/achievements, weekly event progress, and resumable Endless Flow checkpoint are stored locally in app-private storage on your Android device.
- **On-Device Play Summary (`DropRush/DeviceStats`):** A separate local summary records tutorial completion, average round duration, completed rounds by mode, Endless Flow levels lost, replay counts, and whether you returned on days 1, 7, and 30. This summary is explicitly excluded from Android Auto Backup and Device-to-Device Transfer (`backup_rules.xml` and `data_extraction_rules.xml`) and is never sent to the developer or any third party.
- **Motion Sensors & Timing:** Gravity, linear acceleration, or accelerometer readings and frame timing are processed solely in volatile device memory for real-time tilt steering, physics, and haptic feedback. Sensor data is never recorded, stored, or transmitted.

### 3. Local Notifications (Optional)
DropRush! can optionally schedule gameplay reminders (such as streak protection, daily challenge availability, or a saved Endless Flow run). All reminders are scheduled **100% locally on your device** using AndroidX WorkManager. The app does **not** use Firebase Cloud Messaging (FCM), remote push servers, or device push tokens. On Android 13 and higher, notifications are only sent after you explicitly opt in and grant the `POST_NOTIFICATIONS` permission. You can disable notifications at any time in Android Settings.

### 4. Google Play Games Services & Optional Cloud Sync
- **Current Build Status (v1.4.1 / Build 49):** Google Play Games Services integration is **disabled (`play_games_configured = false`)** in this release. The app does not initialize Google Play Games sign-in, does not transmit scores, achievements, or cloud saves, and does not request the Android `INTERNET` permission. All gameplay and progress remain strictly on your device.
- **When Enabled in a Future Update (Optional):** If Google Play Games Services is enabled in a future release and you choose to sign in or turn on Cloud Sync:
  - **Leaderboards & Achievements:** Completed scores, achievement progress, player IDs, display names, and rankings may be processed by Google Play Games Services. Depending on your Google Play Games privacy settings, other players may see your leaderboard rankings. Pending submissions are queued locally until sent.
  - **Cloud Sync (Saved Games):** If you enable Cloud Sync, your stars, purchase ledger, cosmetics, mission progress, career totals, achievements, streaks, and personal records are merged in your private Google Play Games Saved Games storage. A randomly generated local writer identifier is used only to merge progress counters safely without mixing accounts. When linked, small offline purchases (up to 35 stars total until the next sync) may be queued locally. Pausing sync preserves both local and cloud copies.
  - Google processes Play Games data under [Google's Privacy Policy](https://policies.google.com/privacy). You can sign out or manage Play Games data anytime in your Google Account settings.

### 5. User-Initiated Sharing & External Links
- **Sharing Results & Daily Invites:** Only when you explicitly tap Share does the app invoke the Android system share sheet with a locally rendered 1080×1350 result image (via `FileProvider`) or a Daily Challenge invite link (`droprush://daily/v1/YYYYMMDD`) containing only the rules version and UTC date.
- **External Links:** Tapping links in the About screen (GitHub, X, Privacy Policy, Google Privacy) opens those external websites in Chrome Custom Tabs or your default browser.

### 6. Data Deletion & Children's Privacy
- **Deleting Local Data:** Uninstalling DropRush! or clearing app storage in Android Settings permanently deletes all local game data on your device. Android system backups (excluding `DeviceStats`) can be managed in your Android / Google Account backup settings.
- **Audience:** DropRush! is designed for a general audience (13+) and does not knowingly collect personal information from children.

### 7. Contact
For privacy or support questions, contact **Talha Ateş** via [GitHub (@2xytalha)](https://github.com/2xytalha) or [X (@_talhates_)](https://x.com/_talhates_).

---

## Türkçe

### 1. Genel Bakış — Varsayılan Olarak Çevrimdışı
DropRush! (Android) tamamen çevrimdışı çalışır ve geliştiricide hesap açmanı gerektirmez. Uygulamada **reklam, reklam SDK’sı, kullanıcı takibi, üçüncü taraf analiz/çökme raporlama SDK’sı ve geliştirici sunucusu yoktur**.

### 2. Cihazında Yerel Olarak Saklanan Veriler
- **Oyun Ayarları ve İlerleme:** Dil tercihin, ses/titreşim/eğim ayarların, rekor skorların, yıldızların, harcanabilir bakiyen, kozmetiklerin, günlük görev ilerlemen, giriş serilerin, kariyer seviyen/başarımların, haftalık etkinlik ilerlemen ve devam edebileceğin Sınırsız Akış kaydın yalnızca Android cihazındaki uygulamaya özel alanda saklanır.
- **Cihaz İçi Oyun Özeti (`DropRush/DeviceStats`):** Ayrı bir yerel özet; öğreticiyi tamamlama, ortalama tur süresi, modlara göre bitirilen turlar, Sınırsız Akış’ta kaybedilen seviyeler, tekrar sayıları ve 1., 7. ile 30. gün geri dönüş durumunu tutar. Bu özet Android Otomatik Yedekleme ve Cihazdan Cihaza Aktarım kapsamı dışında bırakılmıştır (`backup_rules.xml`, `data_extraction_rules.xml`) ve asla geliştiriciye veya üçüncü taraflara gönderilmez.
- **Hareket Sensörleri ve Zamanlama:** Yerçekimi, doğrusal ivme veya ivmeölçer verileri ile kare zamanlaması yalnızca gerçek zamanlı eğim kontrolü, fizik ve titreşim geri bildirimi için geçici bellekte (RAM) işlenir; kaydedilmez veya dışarıya aktarılmaz.

### 3. Yerel Bildirimler (İsteğe Bağlı)
DropRush! isteğe bağlı olarak oyun hatırlatıcıları (seri koruma, günlük mücadele veya yarım kalan Sınırsız Akış kaydı gibi) planlayabilir. Tüm hatırlatıcılar AndroidX WorkManager ile **%100 cihaz üzerinde yerel olarak** planlanır. Uygulama Firebase Cloud Messaging (FCM), uzak bildirim sunucusu veya bildirim token’ı **kullanmaz**. Android 13 ve üzeri cihazlarda bildirimler yalnızca açık onayın ve sistem `POST_NOTIFICATIONS` izni verildikten sonra gösterilir; Android Ayarları’ndan istediğin zaman kapatabilirsin.

### 4. Google Play Games Services ve İsteğe Bağlı Bulut Eşzamanlama
- **Mevcut Sürüm Durumu (v1.4.1 / Build 49):** Bu sürümde Google Play Games Services entegrasyonu **pasiftir (`play_games_configured = false`)**. Uygulama Google Play Games oturumu başlatmaz, skor/başarım/bulut kaydı göndermez ve Android `INTERNET` izni dahi talep etmez. Tüm oyun deneyimi ve veriler cihazında kalır.
- **Gelecek Sürümlerde Etkinleştirildiğinde (İsteğe Bağlı):** İlerleyen bir güncellemede Google Play Games etkinleştirilir ve oturum açmayı veya Bulut Eşzamanlamayı seçersen:
  - **Liderlik Tabloları ve Başarımlar:** Tamamlanan skorlar, başarım ilerlemesi, oyuncu kimlikleri, görünen adlar ve sıralamalar Google Play Games Services tarafından işlenebilir. Google Play Games gizlilik ayarlarına göre diğer oyuncular sıralamanı görebilir. Bekleyen gönderimler gönderilene kadar cihazda saklanır.
  - **Bulut Eşzamanlama (Saved Games):** Bulut eşzamanlamayı açtığında yıldızların, harcama geçmişin, kozmetiklerin, görev ilerlemen, kariyer toplamların, başarımların, serilerin ve rekorların özel Google Play Games Kayıtlı Oyunlar alanında birleştirilir. Sayaçları güvenli biçimde birleştirmek için rastgele bir yerel yazıcı kimliği kullanılır. Hesap bağlıyken bağlantı kesilirse küçük çevrimdışı harcamalar (sonraki eşzamanlamaya kadar en fazla 35 yıldız) cihazda bekletilebilir. Eşzamanlamayı duraklatmak iki kopyayı da korur.
  - Google Play Games verileri [Google Gizlilik Politikası](https://policies.google.com/privacy) kapsamında işlenir; Google Hesabı ayarlarından istediğin zaman yönetebilir veya oturumu kapatabilirsin.

### 5. Kullanıcı Tarafından Başlatılan Paylaşım ve Harici Bağlantılar
- **Sonuç ve Davet Paylaşımı:** Yalnızca sen Paylaş butonuna dokunduğunda Android sistem paylaşım ekranı açılır; cihazda oluşturulan 1080×1350 sonuç görseli (`FileProvider` ile) veya yalnızca kural sürümü ile UTC tarihini içeren Günlük Mücadele bağlantısı (`droprush://daily/v1/YYYYMMDD`) paylaşılır.
- **Harici Bağlantılar:** Hakkında ekranındaki GitHub, X, Gizlilik Politikası veya Google Gizlilik bağlantılarına dokunmak ilgili web sitelerini Chrome Custom Tabs veya varsayılan tarayıcında açar.

### 6. Veri Silme ve Hedef Kitle
- **Yerel Verileri Silme:** DropRush! uygulamasını kaldırmak veya Android Ayarları’ndan uygulama depolama alanını temizlemek cihazdaki tüm yerel verileri kalıcı olarak siler. Android sistem yedeklemelerini (`DeviceStats` hariç) Google Hesabı yedekleme ayarlarından yönetebilirsin.
- **Hedef Kitle:** DropRush! genel kitle (13+) için tasarlanmıştır ve çocuklardan bilerek kişisel veri toplamaz.

### 7. İletişim
Gizlilik veya destek soruları için **Talha Ateş** ile [GitHub (@2xytalha)](https://github.com/2xytalha) veya [X (@_talhates_)](https://x.com/_talhates_) üzerinden iletişime geçebilirsin.
