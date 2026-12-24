package com.talhaates.droprush.core

private fun GameLanguage.collectionRow(
    en: String, tr: String, es: String, de: String,
    fr: String, ja: String, pt: String
): String = when (this) {
    GameLanguage.EN -> en
    GameLanguage.TR -> tr
    GameLanguage.ES -> es
    GameLanguage.DE -> de
    GameLanguage.FR -> fr
    GameLanguage.JA -> ja
    GameLanguage.PT -> pt
}

fun CosmeticCategory.name(l: GameLanguage): String = when (this) {
    CosmeticCategory.BLOCKS -> l.collectionRow("Blocks", "Bloklar", "Bloques", "Blöcke", "Blocs", "ブロック", "Blocos")
    CosmeticCategory.TRAILS -> l.collectionRow("Trails", "Kuyruklar", "Estelas", "Spuren", "Traînées", "軌跡", "Rastros")
    CosmeticCategory.BURSTS -> l.collectionRow("Bursts", "Patlamalar", "Explosiones", "Explosionen", "Explosions", "バースト", "Explosões")
    CosmeticCategory.FIELDS -> l.collectionRow("Fields", "Alanlar", "Tableros", "Felder", "Plateaux", "フィールド", "Tabuleiros")
}

fun Cosmetic.name(l: GameLanguage): String = when (this) {
    is Cosmetic.Block -> when (theme) {
        BlockTheme.CLASSIC -> l(GameText.THEME_CLASSIC)
        BlockTheme.SATIN -> l(GameText.THEME_SATIN)
        BlockTheme.CRYSTAL -> l(GameText.THEME_CRYSTAL)
        BlockTheme.NEON -> l(GameText.THEME_NEON)
        BlockTheme.JELLY -> l(GameText.THEME_JELLY)
        BlockTheme.AURORA -> l(GameText.THEME_AURORA)
        BlockTheme.OBSIDIAN -> l.collectionRow("Obsidian", "Obsidyen", "Obsidiana", "Obsidian", "Obsidienne", "黒曜石", "Obsidiana")
        BlockTheme.PEARL -> l.collectionRow("Pearl", "İnci", "Perla", "Perle", "Perle", "パール", "Pérola")
        BlockTheme.HOLOGRAM -> l.collectionRow("Hologram", "Hologram", "Holograma", "Hologramm", "Hologramme", "ホログラム", "Holograma")
        BlockTheme.OPAL -> l.collectionRow("Opal", "Opal", "Ópalo", "Opal", "Opale", "オパール", "Opala")
        BlockTheme.PRISM -> l.collectionRow("Prism", "Prizma", "Prisma", "Prisma", "Prisme", "プリズム", "Prisma")
        BlockTheme.CROWN -> l.collectionRow("Crown", "Taç", "Corona", "Krone", "Couronne", "王冠", "Coroa")
    }
    is Cosmetic.Trail -> when (style) {
        TrailStyle.CLASSIC -> l(GameText.THEME_CLASSIC)
        TrailStyle.RAINBOW -> l.collectionRow("Rainbow", "Gökkuşağı", "Arcoíris", "Regenbogen", "Arc-en-ciel", "虹", "Arco-íris")
        TrailStyle.COMET -> l.collectionRow("Comet", "Kuyruklu Yıldız", "Cometa", "Komet", "Comète", "彗星", "Cometa")
        TrailStyle.ELECTRIC -> l.collectionRow("Electric", "Şimşek", "Relámpago", "Blitz", "Éclair", "稲妻", "Relâmpago")
        TrailStyle.BOREALIS -> l.collectionRow("Northern Lights", "Kuzey Işıkları", "Aurora boreal", "Nordlicht", "Aurore boréale", "極光", "Aurora boreal")
        TrailStyle.PULSE -> l.collectionRow("Pulse", "Nabız", "Pulso", "Puls", "Pulsation", "パルス", "Pulso")
        TrailStyle.SLIPSTREAM -> l.collectionRow("Slipstream", "Hava Akımı", "Rebufo", "Windschatten", "Sillage", "スリップストリーム", "Vácuo")
        TrailStyle.SOLAR -> l.collectionRow("Solar Flare", "Güneş Alevi", "Fulguración solar", "Sonnensturm", "Éruption solaire", "太陽フレア", "Erupção solar")
    }
    is Cosmetic.Burst -> when (style) {
        BurstStyle.CLASSIC -> l(GameText.THEME_CLASSIC)
        BurstStyle.CRYSTAL -> l(GameText.THEME_CRYSTAL)
        BurstStyle.CONFETTI -> l.collectionRow("Confetti", "Konfeti", "Confeti", "Konfetti", "Confettis", "紙吹雪", "Confete")
        BurstStyle.SUPERNOVA -> l.collectionRow("Supernova", "Süpernova", "Supernova", "Supernova", "Supernova", "超新星", "Supernova")
        BurstStyle.LOTUS -> l.collectionRow("Lotus", "Nilüfer", "Loto", "Lotus", "Lotus", "蓮", "Lótus")
        BurstStyle.FIREWORKS -> l.collectionRow("Fireworks", "Havai Fişek", "Fuegos artificiales", "Feuerwerk", "Feu d’artifice", "花火", "Fogos de artifício")
        BurstStyle.CORONA -> l.collectionRow("Golden Halo", "Altın Hale", "Halo dorado", "Goldener Schein", "Halo doré", "金の光輪", "Halo dourado")
    }
    is Cosmetic.Field -> when (style) {
        FieldStyle.CLASSIC -> l(GameText.THEME_CLASSIC)
        FieldStyle.OCEAN -> l.collectionRow("Ocean", "Okyanus", "Océano", "Ozean", "Océan", "海", "Oceano")
        FieldStyle.SUNSET -> l.collectionRow("Sunset", "Gün Batımı", "Atardecer", "Abendrot", "Coucher de soleil", "夕暮れ", "Pôr do sol")
        FieldStyle.SAKURA -> l.collectionRow("Sakura", "Sakura", "Cerezo en flor", "Kirschblüte", "Fleurs de cerisier", "桜", "Cerejeira")
        FieldStyle.ORBIT -> l.collectionRow("Orbit", "Yörünge", "Órbita", "Umlaufbahn", "Orbite", "軌道", "Órbita")
        FieldStyle.TWILIGHT -> l.collectionRow("Twilight", "Alacakaranlık", "Crepúsculo", "Dämmerung", "Crépuscule", "黄昏", "Crepúsculo")
        FieldStyle.PALACE -> l.collectionRow("Sun Palace", "Güneş Sarayı", "Palacio del Sol", "Sonnenpalast", "Palais du soleil", "太陽の宮殿", "Palácio do Sol")
    }
}

fun DailyMission.title(l: GameLanguage): String {
    val goal = l.number(target.toLong())
    return when (metric) {
        MissionMetric.MATCHES -> l(GameText.MISSION_MATCHES)
        MissionMetric.BLOCKS -> l(GameText.MISSION_BLOCKS)
        MissionMetric.SPECIALS -> l(GameText.MISSION_SPECIALS)
        MissionMetric.COMBOS -> l(GameText.MISSION_COMBOS)
        MissionMetric.ROUNDS -> l(GameText.MISSION_ROUNDS)
        MissionMetric.CROSSES -> l.collectionRow(
            "Trigger Cross Blasts", "Artı patlaması yap", "Haz explosiones en cruz",
            "Kreuzexplosionen auslösen", "Déclenche des explosions en croix", "十字爆発を起こそう", "Crie explosões em cruz"
        )
        MissionMetric.CLEARS -> l.collectionRow(
            "Clear the board (5+)", "Tahtayı temizle (5+)", "Vacía el tablero (5+)",
            "Feld leeren (5+)", "Vide le plateau (5+)", "全消ししよう（5個以上）", "Limpe o tabuleiro (5+)"
        )
        MissionMetric.PEAK -> l.collectionRow(
            "Reach a ×$goal combo", "×$goal kombo yap", "Logra un combo ×$goal",
            "×$goal-Kombo erreichen", "Atteins un combo ×$goal", "×${goal}コンボを達成しよう", "Faça um combo ×$goal"
        )
        MissionMetric.ENDLESS_BLOCKS -> if (l == GameLanguage.TR) "Sınırsız Akış’ta blok patlat" else l(GameText.ENDLESS) + " · " + l(GameText.MISSION_BLOCKS)
        MissionMetric.BLITZ_COMBOS -> if (l == GameLanguage.TR) "Blitz’de kombo yap" else l(GameText.BLITZ_SHORT) + " · " + l(GameText.MISSION_COMBOS)
        MissionMetric.DAILY_MATCHES -> if (l == GameLanguage.TR) "Günlük Meydan Okuma’da eşleşme yap" else l(GameText.DAILY_SHORT) + " · " + l(GameText.MISSION_MATCHES)
    }
}

enum class CollectionCopy {
    BALANCE, LIFETIME, SPEND, ERROR, SHIELD, SPENT_SHIELD, LEGEND, SET_BONUS, AVAILABLE,
    EASY, MEDIUM, HARD, STREAK, EVENT, CONFIRMATION, MISSIONS_TAB;

    fun text(l: GameLanguage): String = when (this) {
        MISSIONS_TAB -> l.collectionRow("Missions", "Görevler", "Misiones", "Missionen", "Missions", "ミッション", "Missões")
        BALANCE -> l.collectionRow("Balance", "Bakiye", "Saldo", "Guthaben", "Solde", "残高", "Saldo")
        LIFETIME -> l.collectionRow("Total earned", "Toplam kazanılan", "Total ganado", "Insgesamt verdient", "Total gagné", "獲得合計", "Total ganho")
        SPEND -> l.collectionRow("Unlock", "Kilidi aç", "Desbloquear", "Freischalten", "Débloquer", "解放", "Desbloquear")
        ERROR -> l.collectionRow(
            "Purchase couldn’t be confirmed. Check Google Play Games, your connection and your balance, then try again.",
            "Alım doğrulanamadı. Google Play Games’i, bağlantını ve bakiyeni kontrol edip tekrar dene.",
            "No se pudo confirmar la compra. Comprueba Google Play Games, tu conexión y el saldo e inténtalo de nuevo.",
            "Kauf nicht bestätigt. Prüfe Google Play Games, Verbindung und Guthaben und versuche es erneut.",
            "Achat non confirmé. Vérifie Google Play Games, ta connexion et ton solde, puis réessaie.",
            "購入を確認できませんでした。Google Play Gamesと通信状況、残高を確認して、もう一度お試しください。",
            "Não foi possível confirmar a compra. Confira o Google Play Games, sua conexão e seu saldo e tente novamente."
        )
        SHIELD -> l.collectionRow(
            "One missed day is protected this month.", "Bu ay bir gün kaçırırsan serin korunur.",
            "Puedes faltar un día este mes.", "Ein Fehltag pro Monat ist geschützt.",
            "Tu peux manquer un jour ce mois-ci.", "今月は1日休んでも連続記録が続きます。", "Você pode faltar um dia neste mês."
        )
        SPENT_SHIELD -> l.collectionRow(
            "Streak protection used this month.", "Bu ayın seri koruması kullanıldı.",
            "Ya usaste la protección del mes.", "Serienschutz für diesen Monat verbraucht.",
            "Protection du mois utilisée.", "今月の連続記録保護は使用済みです。", "Proteção da sequência usada neste mês."
        )
        LEGEND -> l.collectionRow("Legendary set", "Efsanevi set", "Set legendario", "Legendäres Set",
            "Collection légendaire", "レジェンドセット", "Conjunto lendário")
        SET_BONUS -> l.collectionRow("Complete all three", "Üç görevi de tamamla", "Completa las tres", "Alle drei abschließen",
            "Termine les trois missions", "3つとも達成", "Conclua as três")
        AVAILABLE -> l.collectionRow("Ready to unlock", "Açılabilir", "Disponible", "Freischaltbar", "À débloquer", "解放可能", "Disponível")
        EASY -> l.collectionRow("Easy", "Kolay", "Fácil", "Leicht", "Facile", "初級", "Fácil")
        MEDIUM -> l.collectionRow("Medium", "Orta", "Media", "Mittel", "Intermédiaire", "中級", "Média")
        HARD -> l.collectionRow("Hard", "Zor", "Difícil", "Schwer", "Difficile", "上級", "Difícil")
        STREAK -> l(GameText.LOGIN_STREAK)
        EVENT -> l.collectionRow("Weekly event", "Haftalık etkinlik", "Evento semanal", "Wochenevent", "Événement hebdomadaire", "週間イベント", "Evento semanal")
        CONFIRMATION -> l.collectionRow(
            "Spend stars and equip?", "Yıldız harcayıp kullanmak ister misin?", "¿Gastar estrellas y equipar?",
            "Sterne ausgeben und ausrüsten?", "Dépenser des étoiles et équiper ?", "スターを使って装備しますか？", "Gastar estrelas e equipar?"
        )
    }
}
