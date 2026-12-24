package com.talhaates.droprush.core

enum class CloudCopy {
    TITLE, DETAIL, SPEND, LOCAL, PAUSED, WORKING, SYNCED, ACCOUNT, INVALID, OFFLINE, SYNC;

    fun text(language: GameLanguage): String {
        fun row(
            en: String, tr: String, es: String, de: String,
            fr: String, ja: String, pt: String
        ): String = when (language) {
            GameLanguage.EN -> en
            GameLanguage.TR -> tr
            GameLanguage.ES -> es
            GameLanguage.DE -> de
            GameLanguage.FR -> fr
            GameLanguage.JA -> ja
            GameLanguage.PT -> pt
        }

        return when (this) {
            TITLE -> row(
                "Cloud sync",
                "Bulut eşzamanlama",
                "Sincronización en la nube",
                "Cloud-Sync",
                "Synchronisation cloud",
                "クラウド同期",
                "Sincronização na nuvem"
            )
            DETAIL -> row(
                "Merge stars, unlocks, career, achievements, streaks and records in your private Google Play Games cloud save. Saved runs and statistics stay here.",
                "Yıldızlarını, koleksiyonunu, kariyerini, başarımlarını, serilerini ve rekorlarını özel Google Play Games bulut kaydında birleştir. Kayıtlı tur ve istatistikler bu cihazda kalır.",
                "Combina estrellas, colección, carrera, logros, rachas y récords en tu guardado en la nube privado de Google Play Games. Las partidas guardadas y estadísticas se quedan aquí.",
                "Deine Sterne, Sammlung, Karriere, Erfolge, Serien und Rekorde werden in deinem privaten Google Play Games-Cloud-Speicher zusammengeführt. Spielstände und Statistiken bleiben hier.",
                "Regroupe étoiles, collection, carrière, succès, séries et records dans ta sauvegarde cloud privée Google Play Games. Les parties sauvegardées et les statistiques restent ici.",
                "星、コレクション、キャリア、実績、連続記録、ベストスコアをGoogle Play Gamesのクラウドセーブで統合します。中断データと統計はこの端末に残ります。",
                "Una estrelas, coleção, carreira, conquistas, sequências e recordes no seu salvamento privado do Google Play Games. Partidas salvas e estatísticas ficam aqui."
            )
            SPEND -> row(
                "Stars and purchases sync with your linked account. Some small purchases can be confirmed later.",
                "Yıldızlar ve satın alımlar bağlı hesabınla eşzamanlanır. Bazı küçük satın alımlar daha sonra doğrulanabilir.",
                "Las estrellas y compras se sincronizan con la cuenta vinculada. Algunas compras pequeñas se pueden confirmar más tarde.",
                "Sterne und Käufe werden mit deinem verknüpften Account synchronisiert. Kleine Käufe können später bestätigt werden.",
                "Les étoiles et les achats se synchronisent avec ton compte associé. Certains petits achats peuvent être confirmés plus tard.",
                "星と購入内容は連携アカウントと同期します。一部の少額の購入は後から確認できます。",
                "Estrelas e compras são sincronizadas com a conta vinculada. Algumas compras pequenas podem ser confirmadas depois."
            )
            LOCAL -> row(
                "Saved on this device",
                "Bu cihazda kayıtlı",
                "Guardado en este dispositivo",
                "Auf diesem Gerät gespeichert",
                "Sauvegardé sur cet appareil",
                "この端末に保存済み",
                "Salvo neste dispositivo"
            )
            PAUSED -> row(
                "Sync paused",
                "Eşzamanlama duraklatıldı",
                "Sincronización en pausa",
                "Sync pausiert",
                "Synchronisation en pause",
                "同期を一時停止中",
                "Sincronização pausada"
            )
            WORKING -> row(
                "Syncing…",
                "Eşzamanlanıyor…",
                "Sincronizando…",
                "Synchronisierung läuft…",
                "Synchronisation…",
                "同期中…",
                "Sincronizando…"
            )
            SYNCED -> row(
                "Last sync",
                "Son eşzamanlama",
                "Última sincronización",
                "Letzter Abgleich",
                "Dernière synchronisation",
                "前回の同期",
                "Última sincronização"
            )
            ACCOUNT -> row(
                "Use the Google Play Games account you linked first.",
                "İlk bağladığın Google Play Games hesabıyla giriş yap.",
                "Usa la cuenta de Google Play Games que vinculaste primero.",
                "Melde dich mit dem zuerst verknüpften Google Play Games-Konto an.",
                "Utilise le compte Google Play Games associé au départ.",
                "最初に連携したGoogle Play Gamesアカウントを使ってください。",
                "Use a conta do Google Play Games vinculada primeiro."
            )
            INVALID -> row(
                "Incompatible save. Both copies are safe.",
                "Kayıt uyumsuz. İki kopya da korundu.",
                "Datos incompatibles. Se conservan ambas copias.",
                "Inkompatibler Spielstand. Beide Kopien bleiben erhalten.",
                "Sauvegarde incompatible. Les deux copies sont intactes.",
                "互換性がありません。両方のデータを保持しました。",
                "Dados incompatíveis. As duas cópias foram mantidas."
            )
            OFFLINE -> row(
                "Saved here. Check Google Play Games and your connection.",
                "Cihazına kaydedildi. Google Play Games ve internet bağlantını kontrol et.",
                "Guardado aquí. Revisa Google Play Games y tu conexión.",
                "Lokal gespeichert. Prüfe Google Play Games und deine Verbindung.",
                "Sauvegardé ici. Vérifie Google Play Games et ta connexion.",
                "端末に保存しました。Google Play Gamesと接続を確認してください。",
                "Salvo aqui. Confira o Google Play Games e a conexão."
            )
            SYNC -> row(
                "Sync now",
                "Şimdi eşzamanla",
                "Sincronizar ahora",
                "Jetzt abgleichen",
                "Synchroniser",
                "今すぐ同期",
                "Sincronizar agora"
            )
        }
    }
}
