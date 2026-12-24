package com.talhaates.droprush.core

enum class LocalStatsCopy {
    TITLE, SOURCE, TUTORIAL, FINISHED, UNRECORDED, ROUNDS, AVERAGE, REPLAY,
    BY_MODE, LOSSES, VISITS, DAY, VISITED, MISSED, PENDING, NO_LOSSES;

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
            TITLE -> row("My stats", "İstatistiklerim", "Mis estadísticas", "Meine Statistik",
                "Mes statistiques", "プレイ記録", "Minhas estatísticas")
            SOURCE -> row(
                "Only on this device. These figures are never shared or combined with other players’ data.",
                "Yalnızca bu cihazdaki oyunlarını gösterir. Verilerin paylaşılmaz ve diğer oyuncuların verileriyle birleştirilmez.",
                "Solo en este dispositivo. Estos datos no se comparten ni se combinan con los de otros jugadores.",
                "Nur auf diesem Gerät. Deine Daten werden weder geteilt noch mit denen anderer Spieler zusammengeführt.",
                "Uniquement sur cet appareil. Ces données ne sont ni partagées ni regroupées avec celles des autres joueurs.",
                "この端末だけの記録です。外部に送信したり、他のプレイヤーのデータと集計したりすることはありません。",
                "Somente neste dispositivo. Seus dados não são compartilhados nem combinados com os de outros jogadores."
            )
            TUTORIAL -> row("Tutorial", "Öğretici", "Tutorial", "Anleitung", "Tutoriel", "チュートリアル", "Tutorial")
            FINISHED -> row("Completed", "Tamamlandı", "Completado", "Abgeschlossen", "Terminé", "完了", "Concluído")
            UNRECORDED -> row("No record yet", "Henüz kayıt yok", "Sin registro", "Noch kein Eintrag",
                "Pas encore enregistré", "記録なし", "Sem registro")
            ROUNDS -> row("Rounds finished", "Biten turlar", "Partidas terminadas", "Beendete Runden",
                "Parties terminées", "終了したプレイ", "Partidas concluídas")
            AVERAGE -> row("Average round", "Ortalama tur süresi", "Duración media", "Mittlere Dauer",
                "Durée moyenne", "平均プレイ時間", "Duração média")
            REPLAY -> row("Rounds replayed", "Tekrar oynanan turlar", "Reintentos directos", "Direkte Neustarts",
                "Parties relancées", "すぐに再挑戦", "Reinícios imediatos")
            BY_MODE -> row("Rounds by mode", "Modlara göre turlar", "Partidas por modo", "Runden je Modus",
                "Parties par mode", "モード別の回数", "Partidas por modo")
            LOSSES -> row("Endless losses by level", "Sınırsız Akış’ta kaybettiğin seviyeler",
                "Derrotas por nivel en modo sin fin", "Niederlagen pro Level im Endlosmodus",
                "Défaites par niveau en mode sans fin", "エンドレスで負けたレベル", "Derrotas por nível no modo infinito")
            VISITS -> row("Return days since stats began (UTC)", "İlk kayıttan sonra geri döndüğün günler (UTC)",
                "Regresos desde el primer registro (UTC)", "Rückkehr seit Statistikbeginn (UTC)",
                "Retours depuis le premier relevé (UTC)", "記録開始後の再訪日（UTC）", "Retornos desde o primeiro registro (UTC)")
            DAY -> row("Day %d", "%d. gün", "Día %d", "Tag %d", "Jour %d", "%d日目", "Dia %d")
            VISITED -> row("Visited", "Giriş yaptın", "Volviste", "Besucht", "De retour", "再訪あり", "Voltou")
            MISSED -> row("No visit", "Giriş yok", "Sin visita", "Kein Besuch", "Aucune visite", "再訪なし", "Sem acesso")
            PENDING -> row("Upcoming", "Henüz gelmedi", "Pendiente", "Ausstehend", "À venir", "これから", "Pendente")
            NO_LOSSES -> row("No losses yet", "Henüz kaybetmedin", "Aún no hay derrotas", "Noch keine Niederlagen",
                "Aucune défaite", "まだ負けていません", "Nenhuma derrota")
        }
    }

    fun formatDay(day: Int, language: GameLanguage): String = String.format(language.locale, DAY.text(language), day)
}
