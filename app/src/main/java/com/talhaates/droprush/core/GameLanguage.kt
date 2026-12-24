package com.talhaates.droprush.core

import java.text.NumberFormat
import java.util.Locale

enum class GameLanguage(val code: String, val nativeName: String) {
    EN("en", "English"),
    TR("tr", "Türkçe"),
    ES("es", "Español"),
    DE("de", "Deutsch"),
    FR("fr", "Français"),
    JA("ja", "日本語"),
    PT("pt", "Português");

    val locale: Locale get() = Locale.forLanguageTag(code)

    fun number(value: Long): String {
        return NumberFormat.getIntegerInstance(locale).format(value)
    }

    fun decimal(value: Double): String {
        val fmt = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 1
        }
        return fmt.format(value)
    }

    fun bonus(value: Double): String = "+" + invoke(GameText.SECONDS, decimal(value))

    fun caps(key: GameText): String = invoke(key).uppercase(locale)

    fun streakLength(days: Int): String {
        val count = number(days.toLong())
        return when (this) {
            EN -> count + if (days == 1) " day" else " days"
            TR -> "$count gün"
            ES -> count + if (days == 1) " día" else " días"
            DE -> count + if (days == 1) " Tag" else " Tage"
            FR -> count + if (days <= 1) " jour" else " jours"
            JA -> "${count}日"
            PT -> count + if (days <= 1) " dia" else " dias"
        }
    }

    operator fun invoke(key: GameText, vararg arguments: String): String {
        var text = when (this) {
            EN -> key.en
            TR -> key.tr
            ES -> key.es
            DE -> key.de
            FR -> key.fr
            JA -> key.ja
            PT -> key.pt
        }
        for (index in arguments.indices) {
            text = text.replace("{$index}", arguments[index])
        }
        return text
    }

    companion object {
        const val STORAGE_KEY: String = "tiltfuse.language"

        fun fromCode(code: String?): GameLanguage? {
            if (code == null) return null
            val base = code.takeWhile { it != '-' && it != '_' }.lowercase()
            return entries.firstOrNull { it.code == base }
        }

        fun preferred(identifiers: List<String>): GameLanguage {
            for (identifier in identifiers) {
                fromCode(identifier)?.let { return it }
            }
            return EN
        }
    }
}

enum class GameText(
    val en: String,
    val tr: String,
    val es: String,
    val de: String,
    val fr: String,
    val ja: String,
    val pt: String
) {
    SETTINGS(
        en = "Settings",
        tr = "Ayarlar",
        es = "Ajustes",
        de = "Einstellungen",
        fr = "Réglages",
        ja = "設定",
        pt = "Configurações"
    ),
    LANGUAGE(
        en = "Language",
        tr = "Dil",
        es = "Idioma",
        de = "Sprache",
        fr = "Langue",
        ja = "言語",
        pt = "Idioma"
    ),
    ENDLESS(
        en = "Endless Flow",
        tr = "Sınırsız Akış",
        es = "Flujo infinito",
        de = "Endlosmodus",
        fr = "Flux infini",
        ja = "エンドレス",
        pt = "Fluxo infinito"
    ),
    BLITZ(
        en = "2-Minute Blitz",
        tr = "2 Dakikalık Blitz",
        es = "Blitz de 2 minutos",
        de = "2-Minuten-Blitz",
        fr = "Blitz de 2 minutes",
        ja = "2分間ブリッツ",
        pt = "Blitz de 2 minutos"
    ),
    DAILY(
        en = "Daily Seed",
        tr = "Günlük Meydan Okuma",
        es = "Secuencia diaria",
        de = "Tagesfolge",
        fr = "Séquence du jour",
        ja = "デイリーチャレンジ",
        pt = "Sequência diária"
    ),
    ENDLESS_INFO(
        en = "5 lives · No time limit",
        tr = "5 can · Sınırsız süre",
        es = "5 vidas · Sin límite de tiempo",
        de = "5 Leben · Kein Zeitlimit",
        fr = "5 vies · Temps illimité",
        ja = "ライフ5個・時間制限なし",
        pt = "5 vidas · Tempo ilimitado"
    ),
    WEEKLY(
        en = "Weekly event",
        tr = "Haftalık etkinlik",
        es = "Evento semanal",
        de = "Wochenevent",
        fr = "Événement hebdo",
        ja = "週間イベント",
        pt = "Evento semanal"
    ),
    WEEKLY_BEST(
        en = "Weekly best",
        tr = "Haftanın rekoru",
        es = "Récord semanal",
        de = "Wochenrekord",
        fr = "Record de la semaine",
        ja = "今週のベスト",
        pt = "Recorde semanal"
    ),
    BLITZ_INFO(
        en = "Earn extra time with combos",
        tr = "Kombolarla ek süre kazan",
        es = "Gana tiempo con combos",
        de = "Mehr Zeit durch Kombos",
        fr = "Gagne du temps avec les combos",
        ja = "コンボで時間を延ばそう",
        pt = "Ganhe tempo com combos"
    ),
    DAILY_INFO(
        en = "100 blocks · Same for everyone",
        tr = "100 blok · Herkese aynı sıra",
        es = "100 bloques · Mismo orden para todos",
        de = "100 Blöcke · Gleiche Folge für alle",
        fr = "100 blocs · Même ordre pour tous",
        ja = "100ブロック・全員同じ順番",
        pt = "100 blocos · Mesma ordem para todos"
    ),
    HIGH_SCORE(
        en = "High score",
        tr = "En yüksek skor",
        es = "Mejor puntuación",
        de = "Bestpunktzahl",
        fr = "Meilleur score",
        ja = "ハイスコア",
        pt = "Melhor pontuação"
    ),
    BLITZ_BEST(
        en = "Best Blitz score",
        tr = "Blitz rekoru",
        es = "Récord de Blitz",
        de = "Blitz-Rekord",
        fr = "Record Blitz",
        ja = "ブリッツ最高スコア",
        pt = "Recorde no Blitz"
    ),
    DAILY_BEST(
        en = "Today’s best",
        tr = "Günün rekoru",
        es = "Récord de hoy",
        de = "Tagesrekord",
        fr = "Record du jour",
        ja = "今日のベスト",
        pt = "Recorde de hoje"
    ),
    START_HINT(
        en = "Starts the game",
        tr = "Oyunu başlatır",
        es = "Inicia la partida",
        de = "Startet das Spiel",
        fr = "Lance la partie",
        ja = "ゲームを開始します",
        pt = "Inicia a partida"
    ),
    AUDIO(
        en = "Sound",
        tr = "Ses",
        es = "Sonido",
        de = "Ton",
        fr = "Son",
        ja = "サウンド",
        pt = "Som"
    ),
    MUSIC(
        en = "Music",
        tr = "Müzik",
        es = "Música",
        de = "Musik",
        fr = "Musique",
        ja = "音楽",
        pt = "Música"
    ),
    EFFECTS(
        en = "Sound effects",
        tr = "Ses efektleri",
        es = "Efectos de sonido",
        de = "Soundeffekte",
        fr = "Effets sonores",
        ja = "効果音",
        pt = "Efeitos sonoros"
    ),
    TILT(
        en = "Tilt settings",
        tr = "Eğim ayarları",
        es = "Inclinación",
        de = "Neigung",
        fr = "Inclinaison",
        ja = "傾き設定",
        pt = "Inclinação"
    ),
    TILT_CONTROL(
        en = "Tilt control",
        tr = "Eğim kontrolü",
        es = "Control por inclinación",
        de = "Neigungssteuerung",
        fr = "Contrôle par inclinaison",
        ja = "傾き操作",
        pt = "Controle por inclinação"
    ),
    SENSITIVITY(
        en = "Sensitivity",
        tr = "Hassasiyet",
        es = "Sensibilidad",
        de = "Empfindlichkeit",
        fr = "Sensibilité",
        ja = "感度",
        pt = "Sensibilidade"
    ),
    LOW(
        en = "Low",
        tr = "Düşük",
        es = "Baja",
        de = "Niedrig",
        fr = "Faible",
        ja = "低",
        pt = "Baixa"
    ),
    NORMAL(
        en = "Normal",
        tr = "Normal",
        es = "Normal",
        de = "Normal",
        fr = "Normale",
        ja = "標準",
        pt = "Normal"
    ),
    HIGH(
        en = "High",
        tr = "Yüksek",
        es = "Alta",
        de = "Hoch",
        fr = "Élevée",
        ja = "高",
        pt = "Alta"
    ),
    ENABLED(
        en = "On",
        tr = "Açık",
        es = "Sí",
        de = "An",
        fr = "Oui",
        ja = "オン",
        pt = "Sim"
    ),
    DISABLED(
        en = "Off",
        tr = "Kapalı",
        es = "No",
        de = "Aus",
        fr = "Non",
        ja = "オフ",
        pt = "Não"
    ),
    HIDE_OPTIONS(
        en = "Hides options",
        tr = "Seçenekleri gizler",
        es = "Oculta las opciones",
        de = "Blendet Optionen aus",
        fr = "Masque les options",
        ja = "オプションを隠します",
        pt = "Oculta as opções"
    ),
    SHOW_OPTIONS(
        en = "Shows options",
        tr = "Seçenekleri gösterir",
        es = "Muestra las opciones",
        de = "Zeigt Optionen an",
        fr = "Affiche les options",
        ja = "オプションを表示します",
        pt = "Mostra as opções"
    ),
    RECENTER(
        en = "Recenter tilt",
        tr = "Eğimi merkezle",
        es = "Centrar inclinación",
        de = "Neigung zentrieren",
        fr = "Recentrer l’inclinaison",
        ja = "傾きをリセット",
        pt = "Centralizar inclinação"
    ),
    PENDING(
        en = "Recenter pending",
        tr = "Merkezleme bekliyor",
        es = "Centrado pendiente",
        de = "Zentrierung ausstehend",
        fr = "Recentrage en attente",
        ja = "リセット待機中",
        pt = "Centralização pendente"
    ),
    HOME(
        en = "Main menu",
        tr = "Ana menü",
        es = "Menú principal",
        de = "Hauptmenü",
        fr = "Menu principal",
        ja = "メインメニュー",
        pt = "Menu principal"
    ),
    PAUSE(
        en = "Pause",
        tr = "Duraklat",
        es = "Pausar",
        de = "Pause",
        fr = "Pause",
        ja = "一時停止",
        pt = "Pausar"
    ),
    PAUSED(
        en = "Paused",
        tr = "Duraklatıldı",
        es = "En pausa",
        de = "Pausiert",
        fr = "En pause",
        ja = "一時停止中",
        pt = "Em pausa"
    ),
    RESUME(
        en = "Resume",
        tr = "Devam et",
        es = "Continuar",
        de = "Fortsetzen",
        fr = "Reprendre",
        ja = "再開",
        pt = "Continuar"
    ),
    RESTART(
        en = "Restart",
        tr = "Yeniden başlat",
        es = "Reiniciar",
        de = "Neu starten",
        fr = "Recommencer",
        ja = "最初から",
        pt = "Reiniciar"
    ),
    REPLAY(
        en = "Play again",
        tr = "Yeniden oyna",
        es = "Volver a jugar",
        de = "Noch mal spielen",
        fr = "Rejouer",
        ja = "もう一度遊ぶ",
        pt = "Jogar de novo"
    ),
    OVERFLOW(
        en = "Overflow in {0} s",
        tr = "Taşmaya {0} sn",
        es = "Desborde en {0} s",
        de = "Überlauf in {0} s",
        fr = "Débordement dans {0} s",
        ja = "あと{0}秒であふれます",
        pt = "Transborda em {0} s"
    ),
    BOARD_FULL(
        en = "Board overflow",
        tr = "Tahta taştı",
        es = "Tablero lleno",
        de = "Spielfeld voll",
        fr = "Plateau plein",
        ja = "ブロックがあふれました",
        pt = "Tabuleiro cheio"
    ),
    TIME_UP(
        en = "Time’s up!",
        tr = "Süre doldu!",
        es = "¡Se acabó el tiempo!",
        de = "Zeit abgelaufen!",
        fr = "Temps écoulé !",
        ja = "タイムアップ！",
        pt = "Tempo esgotado!"
    ),
    NEW_GAME(
        en = "New game",
        tr = "Yeni Oyun",
        es = "Nueva partida",
        de = "Neues Spiel",
        fr = "Nouvelle partie",
        ja = "新しいゲーム",
        pt = "Novo jogo"
    ),
    NEW_RECORD(
        en = "New record!",
        tr = "Yeni Rekor!",
        es = "¡Nuevo récord!",
        de = "Neuer Rekord!",
        fr = "Nouveau record !",
        ja = "新記録！",
        pt = "Novo recorde!"
    ),
    HAPTICS_SETTING(
        en = "Vibration",
        tr = "Titreşim",
        es = "Vibración",
        de = "Vibration",
        fr = "Vibrations",
        ja = "振動",
        pt = "Vibração"
    ),
    GAME_OVER(
        en = "Game over",
        tr = "Oyun bitti",
        es = "Fin de la partida",
        de = "Spiel vorbei",
        fr = "Partie terminée",
        ja = "ゲームオーバー",
        pt = "Fim de jogo"
    ),
    SCORE(
        en = "Score",
        tr = "Skor",
        es = "Puntos",
        de = "Punkte",
        fr = "Score",
        ja = "スコア",
        pt = "Pontos"
    ),
    FINAL_SCORE(
        en = "Final score",
        tr = "Final skor",
        es = "Puntuación final",
        de = "Endpunktzahl",
        fr = "Score final",
        ja = "最終スコア",
        pt = "Pontuação final"
    ),
    TIME(
        en = "Time",
        tr = "Süre",
        es = "Tiempo",
        de = "Zeit",
        fr = "Temps",
        ja = "時間",
        pt = "Tempo"
    ),
    LEFT(
        en = "Left",
        tr = "Kalan",
        es = "Resta",
        de = "Rest",
        fr = "Reste",
        ja = "残り",
        pt = "Falta"
    ),
    TIME_LEFT(
        en = "Time left",
        tr = "Kalan süre",
        es = "Tiempo restante",
        de = "Restzeit",
        fr = "Temps restant",
        ja = "残り時間",
        pt = "Tempo restante"
    ),
    BEST_COMBO(
        en = "Best combo",
        tr = "En iyi kombo",
        es = "Mejor combo",
        de = "Beste Kombo",
        fr = "Meilleur combo",
        ja = "最大コンボ",
        pt = "Melhor combo"
    ),
    TIME_EARNED(
        en = "Time earned",
        tr = "Kazanılan süre",
        es = "Tiempo extra",
        de = "Bonuszeit",
        fr = "Temps gagné",
        ja = "追加時間",
        pt = "Tempo extra"
    ),
    SECONDS(
        en = "{0} s",
        tr = "{0} sn",
        es = "{0} s",
        de = "{0} s",
        fr = "{0} s",
        ja = "{0}秒",
        pt = "{0} s"
    ),
    DAILY_SHORT(
        en = "Daily",
        tr = "Günlük",
        es = "Diario",
        de = "Täglich",
        fr = "Du jour",
        ja = "デイリー",
        pt = "Diário"
    ),
    BLITZ_SHORT(
        en = "Blitz",
        tr = "Blitz",
        es = "Blitz",
        de = "Blitz",
        fr = "Blitz",
        ja = "ブリッツ",
        pt = "Blitz"
    ),
    LEVEL(
        en = "Level {0}",
        tr = "Seviye {0}",
        es = "Nivel {0}",
        de = "Level {0}",
        fr = "Niveau {0}",
        ja = "レベル{0}",
        pt = "Nível {0}"
    ),
    LEVEL_SHORT(
        en = "Lv. {0}",
        tr = "Sv. {0}",
        es = "Nv. {0}",
        de = "Lv. {0}",
        fr = "Niv. {0}",
        ja = "Lv.{0}",
        pt = "Nv. {0}"
    ),
    COLORS(
        en = "{0} colors",
        tr = "{0} renk",
        es = "{0} colores",
        de = "{0} Farben",
        fr = "{0} couleurs",
        ja = "{0}色",
        pt = "{0} cores"
    ),
    BLITZ_RULES(
        en = "Each combo of ×2 or higher adds 0.5 s and 1 Fever point. Get 5 points for another 5 s. You have 3 s to move blocks below the line.",
        tr = "×2 ve üstü her kombo 0,5 sn ve 1 Fever puanı kazandırır. 5 puanda 5 sn daha kazanırsın. Çizgiyi aşan blokları 3 sn içinde indir.",
        es = "Cada combo de ×2 o más suma 0,5 s y 1 punto Fever. Con 5 puntos ganas 5 s más. Tienes 3 s para bajar los bloques que pasen la línea.",
        de = "Jede Kombo ab ×2 bringt 0,5 s und 1 Fever-Punkt. Bei 5 Punkten gibt es 5 s extra. Hol die Blöcke in 3 s unter die Linie zurück.",
        fr = "Chaque combo de ×2 ou plus rapporte 0,5 s et 1 point Fever. À 5 points, tu gagnes 5 s de plus. Tu as 3 s pour ramener les blocs sous la ligne.",
        ja = "×2以上のコンボごとに0.5秒とフィーバー1ポイントを獲得。5ポイントでさらに5秒追加。線を越えたブロックは3秒以内に戻そう。",
        pt = "Cada combo de ×2 ou mais dá 0,5 s e 1 ponto Fever. Com 5 pontos, ganhe mais 5 s. Traga os blocos de volta para baixo da linha em 3 s."
    ),
    DAILY_RULES(
        en = "Everyone gets the same four colors in the same order. Move blocks below the line within 3 s. You get 3 more seconds after the last drop.",
        tr = "Herkese aynı dört renk ve aynı blok sırası. Çizgiyi aşan blokları 3 sn içinde indir. Son bloktan sonra 3 saniyen daha var.",
        es = "Los cuatro colores y el orden son iguales para todos. Baja los bloques que pasen la línea en 3 s. Tras el último bloque tienes 3 s más.",
        de = "Alle erhalten dieselben vier Farben in derselben Reihenfolge. Hol die Blöcke in 3 s unter die Linie zurück. Nach dem letzten Block bleiben dir noch 3 s.",
        fr = "Les quatre couleurs et leur ordre sont les mêmes pour tous. Ramène les blocs sous la ligne en 3 s. Après le dernier bloc, il te reste 3 s.",
        ja = "4色のブロックが全員同じ順番で落ちてきます。線を越えたブロックは3秒以内に戻そう。最後のブロックが出たら残り3秒です。",
        pt = "Todos recebem as mesmas quatro cores na mesma ordem. Traga os blocos de volta para baixo da linha em 3 s. Após o último bloco, você tem mais 3 s."
    ),
    BLOCKS(
        en = "Blocks",
        tr = "Blok",
        es = "Bloques",
        de = "Blöcke",
        fr = "Blocs",
        ja = "ブロック",
        pt = "Blocos"
    ),
    DROPS(
        en = "Blocks dropped: {0}/{1}",
        tr = "Gelen blok: {0}/{1}",
        es = "Bloques caídos: {0}/{1}",
        de = "Gefallene Blöcke: {0}/{1}",
        fr = "Blocs tombés : {0}/{1}",
        ja = "落下ブロック数：{0}/{1}",
        pt = "Blocos que caíram: {0}/{1}"
    ),
    ALL_BLOCKS(
        en = "100 blocks complete!",
        tr = "100 blok tamam!",
        es = "¡100 bloques completados!",
        de = "100 Blöcke geschafft!",
        fr = "100 blocs terminés !",
        ja = "100ブロック達成！",
        pt = "100 blocos concluídos!"
    ),
    NEW_DAILY(
        en = "New daily best!",
        tr = "Yeni günlük rekor!",
        es = "¡Nuevo récord diario!",
        de = "Neuer Tagesrekord!",
        fr = "Nouveau record du jour !",
        ja = "本日の新記録！",
        pt = "Novo recorde diário!"
    ),
    RETRY(
        en = "Try again",
        tr = "Tekrar dene",
        es = "Reintentar",
        de = "Erneut versuchen",
        fr = "Réessayer",
        ja = "もう一度挑戦",
        pt = "Tentar de novo"
    ),
    PLAY_TODAY(
        en = "Play today’s challenge",
        tr = "Bugünün oyununa başla",
        es = "Jugar el reto de hoy",
        de = "Heutige Runde spielen",
        fr = "Jouer au défi du jour",
        ja = "今日のチャレンジに挑戦",
        pt = "Jogar o desafio de hoje"
    ),
    RULES(
        en = "Rules v{0}",
        tr = "Kural v{0}",
        es = "Reglas v{0}",
        de = "Regeln v{0}",
        fr = "Règles v{0}",
        ja = "ルール v{0}",
        pt = "Regras v{0}"
    ),
    COMPLETE(
        en = "Complete",
        tr = "Tamamlandı",
        es = "Completado",
        de = "Geschafft",
        fr = "Terminé",
        ja = "クリア",
        pt = "Concluído"
    ),
    SHARE(
        en = "Share score",
        tr = "Skoru paylaş",
        es = "Compartir puntuación",
        de = "Punkte teilen",
        fr = "Partager le score",
        ja = "スコアを共有",
        pt = "Compartilhar pontuação"
    ),
    FEVER(
        en = "Fever",
        tr = "Fever",
        es = "Fever",
        de = "Fever",
        fr = "Fever",
        ja = "フィーバー",
        pt = "Fever"
    ),
    UNTIL_LEVEL(
        en = "Until level {0}",
        tr = "Sv. {0} için kalan",
        es = "Para el nivel {0}",
        de = "Bis Level {0}",
        fr = "Avant le niv. {0}",
        ja = "レベル{0}まで",
        pt = "Até o nível {0}"
    ),
    MAX_LEVEL(
        en = "Max level",
        tr = "En yüksek seviye",
        es = "Nivel máximo",
        de = "Max. Level",
        fr = "Niveau max.",
        ja = "最高レベル",
        pt = "Nível máximo"
    ),
    NEXT_FACTOR(
        en = "Next multiplier",
        tr = "Sonraki çarpan",
        es = "Próx. multiplicador",
        de = "Nächster Faktor",
        fr = "Prochain bonus",
        ja = "次の倍率",
        pt = "Próx. multiplicador"
    ),
    MAX_BASE(
        en = "Max base",
        tr = "Maksimum taban",
        es = "Base máxima",
        de = "Max. Basis",
        fr = "Base max.",
        ja = "基本倍率上限",
        pt = "Base máxima"
    ),
    LIVES(
        en = "Lives",
        tr = "Can",
        es = "Vidas",
        de = "Leben",
        fr = "Vies",
        ja = "ライフ",
        pt = "Vidas"
    ),
    NEXT(
        en = "Next",
        tr = "Sırada",
        es = "Siguiente",
        de = "Danach",
        fr = "Suivant",
        ja = "次",
        pt = "Próximo"
    ),
    NEXT_BLOCK(
        en = "Next block, {0}",
        tr = "Sıradaki blok, {0}",
        es = "Siguiente bloque, {0}",
        de = "Nächster Block, {0}",
        fr = "Bloc suivant, {0}",
        ja = "次のブロック、{0}",
        pt = "Próximo bloco, {0}"
    ),
    LAST_MATCHES(
        en = "Last matches, {0} s left",
        tr = "Son eşleşmeler için {0} sn",
        es = "Últimas combinaciones, quedan {0} s",
        de = "Letzte Treffer, noch {0} s",
        fr = "Dernières combinaisons, encore {0} s",
        ja = "最後のマッチまで残り{0}秒",
        pt = "Últimas combinações, restam {0} s"
    ),
    COMBO(
        en = "Combo",
        tr = "Kombo",
        es = "Combo",
        de = "Kombo",
        fr = "Combo",
        ja = "コンボ",
        pt = "Combo"
    ),
    COMBO_FACTOR(
        en = "Combo multiplier {0}",
        tr = "Kombo çarpanı {0}",
        es = "Multiplicador de combo {0}",
        de = "Kombo-Faktor {0}",
        fr = "Multiplicateur de combo {0}",
        ja = "コンボ倍率{0}",
        pt = "Multiplicador de combo {0}"
    ),
    DANGER(
        en = "Danger",
        tr = "Tehlike",
        es = "Peligro",
        de = "Gefahr",
        fr = "Danger",
        ja = "危険",
        pt = "Perigo"
    ),
    OPENING(
        en = "Start",
        tr = "Başlangıç",
        es = "Inicio",
        de = "Start",
        fr = "Départ",
        ja = "スタート",
        pt = "Início"
    ),
    FIRST_STAGE(
        en = "Stage 1",
        tr = "Aşama 1",
        es = "Fase 1",
        de = "Stufe 1",
        fr = "Étape 1",
        ja = "ステージ1",
        pt = "Fase 1"
    ),
    MEDIUM(
        en = "Medium",
        tr = "Orta seviye",
        es = "Nivel medio",
        de = "Mittel",
        fr = "Intermédiaire",
        ja = "中級",
        pt = "Nível médio"
    ),
    SPEED_UP(
        en = "Speed up!",
        tr = "Hızlan!",
        es = "¡Más rápido!",
        de = "Tempo hoch!",
        fr = "Accélération !",
        ja = "スピードアップ！",
        pt = "Mais rápido!"
    ),
    HARD(
        en = "Hard",
        tr = "Zor seviye",
        es = "Nivel difícil",
        de = "Schwer",
        fr = "Difficile",
        ja = "上級",
        pt = "Nível difícil"
    ),
    DANGER_ZONE(
        en = "Danger zone!",
        tr = "Tehlike bölgesi!",
        es = "¡Zona de peligro!",
        de = "Gefahrenzone!",
        fr = "Zone de danger !",
        ja = "危険ゾーン！",
        pt = "Zona de perigo!"
    ),
    NEW_FACTOR(
        en = "New multiplier",
        tr = "Yeni çarpan",
        es = "Nuevo multiplicador",
        de = "Neuer Faktor",
        fr = "Nouveau multiplicateur",
        ja = "新しい倍率",
        pt = "Novo multiplicador"
    ),
    CLEAR(
        en = "Board clear!",
        tr = "Tahta temiz!",
        es = "¡Tablero limpio!",
        de = "Feld geräumt!",
        fr = "Plateau vidé !",
        ja = "全消し！",
        pt = "Tabuleiro limpo!"
    ),
    MINT(
        en = "Turquoise",
        tr = "Turkuaz",
        es = "Turquesa",
        de = "Türkis",
        fr = "Turquoise",
        ja = "ターコイズ",
        pt = "Turquesa"
    ),
    CORAL(
        en = "Red",
        tr = "Kırmızı",
        es = "Rojo",
        de = "Rot",
        fr = "Rouge",
        ja = "赤",
        pt = "Vermelho"
    ),
    VIOLET(
        en = "Purple",
        tr = "Mor",
        es = "Morado",
        de = "Violett",
        fr = "Violet",
        ja = "紫",
        pt = "Roxo"
    ),
    HONEY(
        en = "Yellow",
        tr = "Sarı",
        es = "Amarillo",
        de = "Gelb",
        fr = "Jaune",
        ja = "黄",
        pt = "Amarelo"
    ),
    BLUE(
        en = "Blue",
        tr = "Mavi",
        es = "Azul",
        de = "Blau",
        fr = "Bleu",
        ja = "青",
        pt = "Azul"
    ),
    ROSE(
        en = "Pink",
        tr = "Pembe",
        es = "Rosa",
        de = "Rosa",
        fr = "Rose",
        ja = "ピンク",
        pt = "Rosa"
    ),
    GREEN(
        en = "Green",
        tr = "Yeşil",
        es = "Verde",
        de = "Grün",
        fr = "Vert",
        ja = "緑",
        pt = "Verde"
    ),
    ORANGE(
        en = "Orange",
        tr = "Turuncu",
        es = "Naranja",
        de = "Orange",
        fr = "Orange",
        ja = "オレンジ",
        pt = "Laranja"
    ),
    LIME(
        en = "Lime green",
        tr = "Limon yeşili",
        es = "Verde lima",
        de = "Limettengrün",
        fr = "Vert citron",
        ja = "黄緑",
        pt = "Verde-limão"
    ),
    INDIGO(
        en = "Indigo",
        tr = "İndigo",
        es = "Índigo",
        de = "Indigo",
        fr = "Indigo",
        ja = "藍色",
        pt = "Índigo"
    ),
    ICE(
        en = "Ice blue",
        tr = "Buz mavisi",
        es = "Azul hielo",
        de = "Eisblau",
        fr = "Bleu glacier",
        ja = "アイスブルー",
        pt = "Azul-gelo"
    ),
    ABOUT(
        en = "About",
        tr = "Hakkında",
        es = "Acerca de",
        de = "Über",
        fr = "À propos",
        ja = "このゲームについて",
        pt = "Sobre"
    ),
    DEVELOPER(
        en = "Developer",
        tr = "Geliştirici",
        es = "Desarrollador",
        de = "Entwickler",
        fr = "Développeur",
        ja = "開発者",
        pt = "Desenvolvedor"
    ),
    VERSION_BUILD(
        en = "v{0} (Build {1})",
        tr = "v{0} (Derleme {1})",
        es = "v{0} (Compilación {1})",
        de = "v{0} (Build {1})",
        fr = "v{0} (Build {1})",
        ja = "v{0}（ビルド {1}）",
        pt = "v{0} (Compilação {1})"
    ),
    PRIVACY_POLICY(
        en = "Privacy policy",
        tr = "Gizlilik politikası",
        es = "Política de privacidad",
        de = "Datenschutzrichtlinie",
        fr = "Politique de confidentialité",
        ja = "プライバシーポリシー",
        pt = "Política de privacidade"
    ),
    PRIVACY_DETAILS(
        en = "DropRush! has no ads, tracking, analytics SDK or developer server. Settings, motion, timing, saved runs and play statistics stay on this device. Statistics include tutorial completion, round length, modes, losses, replays and return visits.\n\nIf you enable cloud sync, your stars, collection, career, achievements, streaks and scores merge in your private Google Play Games account. Pausing sync keeps both copies.\n\nGoogle Play Games is optional. Google processes scores, achievements, player IDs, display names and rankings. Other players may see results. Pending submissions are saved locally. You choose what to share. Uninstall the app to remove local data. Manage backups and Google Play Games with Google. For support, contact Talha Ateş above.",
        tr = "DropRush! reklam, takip, analiz SDK’sı veya geliştirici sunucusu kullanmaz. Ayarlar, hareket ve zamanlama verileri, kayıtlı tur ve oyun istatistikleri cihazında kalır. Öğreticiyi tamamlama, tur süresi, modlar, kayıplar, tekrarlar ve geri dönüşler burada tutulur.\n\nBulut eşzamanlamayı açarsan yıldızların, koleksiyonun, kariyerin, başarımların, serilerin ve skorların özel Google Play Games alanında birleştirilir. Eşzamanlamayı duraklatırsan iki kopya da korunur.\n\nGoogle Play Games isteğe bağlıdır. Google skorları, başarımları, oyuncu kimliklerini, görünen adları ve sıralamaları işler. Sonuçları başka oyuncular görebilir. Bekleyen gönderimler cihazında saklanır. Neyi paylaşacağını sen seçersin. Uygulamayı kaldırmak yerel verileri siler. Yedekleri ve Google Play Games verilerini Google ayarlarından yönetebilirsin. Destek için yukarıdaki bağlantılardan Talha Ateş’e ulaşabilirsin.",
        es = "DropRush! no usa anuncios, rastreo, SDK de análisis ni servidores propios. Los ajustes, el movimiento, los tiempos, las partidas guardadas y las estadísticas de tutorial, duración, modos, derrotas, repeticiones y visitas quedan en el dispositivo.\n\nSi activas la sincronización en la nube, tus estrellas, colección, carrera, logros, rachas y puntuaciones se combinan en tu cuenta privada de Google Play Games. Pausar conserva ambas copias.\n\nGoogle Play Games es opcional. Google procesa puntuaciones, logros, identificadores, nombres y clasificaciones. Otros jugadores pueden ver resultados. Los envíos pendientes se guardan aquí. Tú decides qué compartir. Desinstala la app para eliminar los datos locales. Gestiona copias y Google Play Games con Google. Contacta con Talha Ateş mediante los enlaces de arriba.",
        de = "DropRush! nutzt keine Werbung, Tracking, Analyse-SDKs oder eigenen Server. Einstellungen, Bewegung, Zeitmessung, Spielstände und Statistiken zu Tutorial, Rundenzeit, Modi, Niederlagen, Wiederholungen und Besuchen bleiben auf diesem Gerät.\n\nMit Cloud-Sync werden Sterne, Sammlung, Karriere, Erfolge, Serien und Rekorde in deinem privaten Google Play Games-Konto zusammengeführt. Beim Pausieren bleiben beide Kopien erhalten.\n\nGoogle Play Games ist optional. Google verarbeitet Punkte, Erfolge, Spieler-IDs, Namen und Ranglisten. Ergebnisse können für andere sichtbar sein. Ausstehende Meldungen bleiben lokal. Du entscheidest, was du teilst. Deinstalliere die App, um lokale Daten zu entfernen. Backups und Google Play Games verwaltest du bei Google. Kontakt zu Talha Ateş über die Links oben.",
        fr = "DropRush! est sans publicité, suivi, SDK d’analyse ni serveur du développeur. Réglages, mouvements, mesures du temps, sauvegardes et statistiques sur le tutoriel, la durée, les modes, les défaites, les replays et les visites restent sur cet appareil.\n\nSi tu actives la synchronisation cloud, étoiles, collection, carrière, succès, séries et scores sont regroupés dans ton compte privé Google Play Games. Une pause conserve les deux copies.\n\nGoogle Play Games est facultatif. Google traite scores, succès, identifiants, noms et classements. Les autres joueurs peuvent voir les résultats. Les envois en attente sont conservés ici. Tu choisis quoi partager. Désinstaller l’app efface les données locales. Gère les sauvegardes et Google Play Games chez Google. Contacte Talha Ateş via les liens ci-dessus.",
        ja = "DropRush! は広告、トラッキング、分析SDK、開発者サーバーを使用しません。設定、動き、時間計測、中断データ、チュートリアル完了、プレイ時間、モード、敗北、再プレイ、再訪の統計は端末内に保存されます。\n\nクラウド同期を有効にすると、星、コレクション、キャリア、実績、連続記録、スコアが個人用Google Play Gamesアカウントで統合されます。同期を一時停止しても両方のデータは残ります。\n\nGoogle Play Gamesの利用は任意です。Googleはスコア、実績、プレイヤーID、表示名、順位を処理します。他のプレイヤーに結果が表示される場合があります。未送信の記録は端末に残ります。共有内容は自分で選べます。アプリを削除すると端末のデータが消えます。バックアップやGoogle Play GamesはGoogleで管理してください。お問い合わせは上記のリンクからTalha Ateşまで。",
        pt = "DropRush! não usa anúncios, rastreamento, SDK de análise nem servidor próprio. Ajustes, movimento, tempo, partidas salvas e estatísticas de tutorial, duração, modos, derrotas, repetições e retornos ficam neste dispositivo.\n\nSe você ativar a sincronização na nuvem, estrelas, coleção, carreira, conquistas, sequências e pontuações serão combinadas na sua conta privada do Google Play Games. Pausar mantém as duas cópias.\n\nO Google Play Games é opcional. O Google processa pontuações, conquistas, IDs, nomes e classificações. Outros jogadores podem ver resultados. Envios pendentes ficam aqui. Você escolhe o que compartilhar. Desinstalar o app remove os dados locais. Gerencie backups e Google Play Games com o Google. Fale com Talha Ateş pelos links acima."
    ),
    PRIVACY_ONLINE(
        en = "Read online",
        tr = "Çevrimiçi oku",
        es = "Leer en línea",
        de = "Online lesen",
        fr = "Lire en ligne",
        ja = "オンラインで読む",
        pt = "Ler online"
    ),
    GAME_CENTER_PRIVACY(
        en = "Google Play Games privacy",
        tr = "Google Play Games gizlilik bildirimi",
        es = "Privacidad de Google Play Games",
        de = "Google Play Games Datenschutz",
        fr = "Confidentialité Google Play Games",
        ja = "Google Play Games のプライバシー",
        pt = "Privacidade do Google Play Games"
    ),
    COLOR_BOMB(
        en = "Color Bomb!",
        tr = "Renk Bombası!",
        es = "¡Bomba de color!",
        de = "Farbbombe!",
        fr = "Bombe de couleur !",
        ja = "カラーボム！",
        pt = "Bomba de cor!"
    ),
    COLOR_BOMB_HINT(
        en = "Move a block to start a match.",
        tr = "Eşleşme için bir bloğu hareket ettir.",
        es = "Mueve un bloque para combinar.",
        de = "Bewege einen Block zum Kombinieren.",
        fr = "Déplace un bloc pour les combiner.",
        ja = "ブロックを動かしてそろえよう。",
        pt = "Mova um bloco para combinar."
    ),
    FREEZE_POWER(
        en = "Freeze!",
        tr = "Zaman Dondu!",
        es = "¡Congelación!",
        de = "Freeze!",
        fr = "Gel !",
        ja = "フリーズ！",
        pt = "Congelamento!"
    ),
    EXTRA_TIME_POWER(
        en = "+5 seconds!",
        tr = "+5 saniye!",
        es = "¡+5 segundos!",
        de = "+5 Sekunden!",
        fr = "+5 secondes !",
        ja = "＋5秒！",
        pt = "+5 segundos!"
    ),
    FRENZY_POWER(
        en = "3× Frenzy!",
        tr = "3× Çılgınlık!",
        es = "¡Frenesí ×3!",
        de = "3× Punkterausch!",
        fr = "Frénésie ×3 !",
        ja = "スコア3倍！",
        pt = "Frenesi ×3!"
    ),
    ENDLESS_BONUS_RULES(
        en = "From level 5, Color Bomb turns all blocks one color. Move one to match. From level 26, Freeze stops drops for 5 seconds.",
        tr = "5. seviyede Renk Bombası açılır. Tek renge dönen bloklardan birini hareket ettirip eşleştir. 26. seviyeden itibaren Dondurma, düşüşü 5 saniyeliğine durdurur.",
        es = "Desde el nivel 5, la bomba pinta todos los bloques del mismo color. Mueve uno para combinar. Desde el nivel 26, congela la caída 5 s.",
        de = "Ab Level 5 färbt die Farbbombe alle Blöcke gleich. Bewege einen zum Kombinieren. Ab Level 26 stoppt Frost den Fall für 5 s.",
        fr = "Dès le niveau 5, la bombe unifie la couleur des blocs. Déplace un bloc pour les associer. Dès le niveau 26, le gel arrête la chute pendant 5 s.",
        ja = "レベル5からカラーボムで全ブロックが同色に。1つ動かしてそろえよう。レベル26からフリーズで5秒間落下を停止。",
        pt = "A partir do nível 5, a bomba deixa os blocos da mesma cor. Mova um para combinar. A partir do nível 26, o gelo trava as quedas por 5 s."
    ),
    BLITZ_BONUS_RULES(
        en = "Tap flying bonuses to add 5 seconds or triple your points for 7 seconds.",
        tr = "Uçan bonuslara dokunarak 5 saniye ekle veya 7 saniye boyunca puanlarını üçe katla.",
        es = "Toca los bonus voladores para sumar 5 segundos o triplicar tus puntos durante 7 segundos.",
        de = "Tippe auf fliegende Boni für 5 Extrasekunden oder 7 Sekunden lang dreifache Punkte.",
        fr = "Touche les bonus volants pour ajouter 5 secondes ou tripler tes points pendant 7 secondes.",
        ja = "飛んでくるボーナスをタップして5秒追加、または7秒間スコア3倍！",
        pt = "Toque nos bônus voadores para ganhar 5 segundos ou triplicar seus pontos por 7 segundos."
    ),
    TUTORIAL(
        en = "How to play",
        tr = "Nasıl oynanır?",
        es = "Cómo jugar",
        de = "Spielanleitung",
        fr = "Comment jouer",
        ja = "遊び方",
        pt = "Como jogar"
    ),
    SKIP(
        en = "Skip",
        tr = "Atla",
        es = "Saltar",
        de = "Überspringen",
        fr = "Passer",
        ja = "スキップ",
        pt = "Pular"
    ),
    DONE(
        en = "Done",
        tr = "Tamam",
        es = "Listo",
        de = "Fertig",
        fr = "Terminé",
        ja = "完了",
        pt = "Concluir"
    ),
    CONTINUE_STEP(
        en = "Continue",
        tr = "Devam et",
        es = "Continuar",
        de = "Weiter",
        fr = "Continuer",
        ja = "次へ",
        pt = "Continuar"
    ),
    PLAY(
        en = "Play",
        tr = "Oyna",
        es = "Jugar",
        de = "Spielen",
        fr = "Jouer",
        ja = "プレイ",
        pt = "Jogar"
    ),
    MENU_PROGRESS(
        en = "Progress",
        tr = "İlerleme",
        es = "Progreso",
        de = "Fortschritt",
        fr = "Progression",
        ja = "進捗",
        pt = "Progresso"
    ),
    CLOSE(
        en = "Close",
        tr = "Kapat",
        es = "Cerrar",
        de = "Schließen",
        fr = "Fermer",
        ja = "閉じる",
        pt = "Fechar"
    ),
    BACK(
        en = "Back",
        tr = "Geri",
        es = "Atrás",
        de = "Zurück",
        fr = "Retour",
        ja = "戻る",
        pt = "Voltar"
    ),
    NEW_BADGE(
        en = "New!",
        tr = "Yeni!",
        es = "¡Nuevo!",
        de = "Neu!",
        fr = "Nouveau !",
        ja = "新着！",
        pt = "Novo!"
    ),
    UNLOCK_COLLECTION_INTRO(
        en = "You earned your first star! Spend stars in Collection to unlock block themes, trails, bursts and fields.",
        tr = "İlk yıldızını kazandın! Koleksiyon’da yıldızlarınla yeni blok temaları, kuyruklar, patlamalar ve alanlar açabilirsin.",
        es = "¡Ganaste tu primera estrella! Usa tus estrellas en Colección para desbloquear temas, estelas, explosiones y tableros.",
        de = "Du hast deinen ersten Stern verdient! Schalte in der Sammlung mit Sternen Designs, Spuren, Explosionen und Felder frei.",
        fr = "Tu as gagné ta première étoile ! Débloque thèmes, traînées, explosions et plateaux dans Collection.",
        ja = "最初のスターを獲得！コレクションで星を使ってテーマやエフェクトを解放しよう。",
        pt = "Você ganhou sua primeira estrela! Use estrelas na Coleção para liberar temas, rastros, explosões e tabuleiros."
    ),
    UNLOCK_CAREER_WEEKLY_INTRO(
        en = "Career and Weekly Event are now open! Level up, earn achievements and compete in weekly rules.",
        tr = "Kariyer ve Haftalık Etkinlik açıldı! Seviye atla, başarımlar kazan ve her hafta özel kurallarla yarış.",
        es = "¡Carrera y Evento semanal ya están disponibles! Sube de nivel, consigue logros y compite cada semana.",
        de = "Karriere und Wochenevent sind jetzt frei! Steige im Level auf, sammle Erfolge und spiele wöchentliche Events.",
        fr = "Carrière et Événement hebdo sont débloqués ! Monte de niveau, gagne des succès et relève les défis de la semaine.",
        ja = "キャリアと週間イベントが解放されました！レベルを上げて実績を獲得し、毎週のイベントに挑戦しよう。",
        pt = "Carreira e Evento semanal foram liberados! Suba de nível, ganhe conquistas e dispute os eventos da semana."
    ),
    STEER(
        en = "Tilt right or drag the falling block to the target.",
        tr = "Telefonu sağa eğ veya düşen bloğu hedefe sürükle.",
        es = "Inclina a la derecha o arrastra el bloque al objetivo.",
        de = "Neige nach rechts oder ziehe den Block ins Ziel.",
        fr = "Incline à droite ou fais glisser le bloc vers la cible.",
        ja = "右に傾けるか、落ちるブロックを的にドラッグしよう。",
        pt = "Incline para a direita ou arraste o bloco até o alvo."
    ),
    DRAG_ONLY(
        en = "Drag the falling block to the target.",
        tr = "Düşen bloğu hedefe sürükle.",
        es = "Arrastra el bloque al objetivo.",
        de = "Ziehe den fallenden Block ins Ziel.",
        fr = "Fais glisser le bloc vers la cible.",
        ja = "落ちるブロックを的にドラッグしよう。",
        pt = "Arraste o bloco até o alvo."
    ),
    MATCH_THREE(
        en = "Drop the block between the two of the same color.",
        tr = "Bloğu aynı renkteki iki bloğun arasına bırak.",
        es = "Suelta el bloque entre los dos del mismo color.",
        de = "Setze den Block zwischen die beiden gleichfarbigen Blöcke.",
        fr = "Place le bloc entre les deux de même couleur.",
        ja = "同じ色の2個の間にブロックを置こう。",
        pt = "Solte o bloco entre os dois da mesma cor."
    ),
    MATCH_FOUR(
        en = "Fill the gap to match four and blast a cross.",
        tr = "Boşluğu doldur. Dörtlüyle satırı ve sütunu temizle.",
        es = "Completa cuatro para borrar la fila y la columna.",
        de = "Fülle die Lücke. Vier räumen Reihe und Spalte ab.",
        fr = "Aligne quatre blocs pour effacer la ligne et la colonne.",
        ja = "隙間を埋めて4個つなげ、縦横を消そう。",
        pt = "Complete quatro para limpar a linha e a coluna."
    ),
    MATCH_FIVE(
        en = "Join five to clear the whole board!",
        tr = "Beşliyi tamamla, tüm tahtayı temizle!",
        es = "¡Une cinco para limpiar el tablero!",
        de = "Verbinde fünf und räume das ganze Feld ab!",
        fr = "Aligne cinq blocs pour vider le plateau !",
        ja = "5個つなげて全消ししよう！",
        pt = "Junte cinco para limpar o tabuleiro!"
    ),
    TOUCH_LINE(
        en = "Drag the block up to the red line. Try it here safely.",
        tr = "Bloğu kırmızı çizgiye sürükle. Burada denemek serbest!",
        es = "Arrastra el bloque a la línea roja. ¡Aquí puedes probar!",
        de = "Ziehe den Block zur roten Linie. Hier kannst du üben!",
        fr = "Fais glisser le bloc jusqu’à la ligne rouge pour essayer.",
        ja = "練習だよ。ブロックを赤い線まで上げよう。",
        pt = "Arraste o bloco até a linha vermelha. Aqui é só treino!"
    ),
    NICE(
        en = "Right on target!",
        tr = "Tam isabet!",
        es = "¡En el blanco!",
        de = "Volltreffer!",
        fr = "En plein dans le mille !",
        ja = "大成功！",
        pt = "Na mosca!"
    ),
    CHAIN_TIP(
        en = "Three pop! Match again quickly for a combo.",
        tr = "Üçlü patladı! Hızla tekrar eşleştir, kombo yap.",
        es = "¡Trío! Combina de nuevo rápido para lograr un combo.",
        de = "Drei platzen! Verbinde schnell erneut für eine Kombo.",
        fr = "Bravo ! Enchaîne vite pour faire un combo.",
        ja = "3個消えた！すぐ次を消すとコンボ！",
        pt = "Três estouraram! Combine de novo rápido para fazer um combo."
    ),
    CROSS_TIP(
        en = "Cross Blast! One row and one column cleared.",
        tr = "Artı patlaması! Bir satır ve bir sütun temizlendi.",
        es = "¡Explosión en cruz! Fila y columna eliminadas.",
        de = "Kreuzexplosion! Reihe und Spalte sind frei.",
        fr = "Explosion en croix ! Ligne et colonne effacées.",
        ja = "十字爆発！縦と横が消えた！",
        pt = "Explosão em cruz! Linha e coluna eliminadas."
    ),
    LINE_TIP(
        en = "In Endless, you lose a life. In Blitz and Daily, rescue blocks in 3 s.",
        tr = "Sınırsız modda bir can gider. Blitz ve günlük oyunda bloğu 3 sn içinde kurtar.",
        es = "En infinito pierdes una vida. En Blitz y el reto diario tienes 3 s para salvar el bloque.",
        de = "Im Endlosmodus verlierst du ein Leben. In Blitz und Tagesfolge hast du 3 s zur Rettung.",
        fr = "En mode infini, tu perds une vie. En Blitz et défi du jour, tu as 3 s pour sauver le bloc.",
        ja = "エンドレスではライフが1減るよ。ブリッツとデイリーでは3秒以内に戻そう。",
        pt = "No infinito você perde uma vida. No Blitz e no diário, resgate o bloco em 3 s."
    ),
    STARS_GUIDE(
        en = "Earn stars from daily check-ins, missions and flying stars.",
        tr = "Günlük girişler, görevler ve uçan yıldızlarla yıldız kazan.",
        es = "Gana estrellas con accesos diarios, misiones y estrellas voladoras.",
        de = "Verdiene Sterne durch tägliche Logins, Missionen und fliegende Sterne.",
        fr = "Gagne des étoiles grâce aux connexions, missions et étoiles volantes.",
        ja = "毎日ログイン、ミッション、飛んでくる星でスターを集めよう。",
        pt = "Ganhe estrelas com acessos diários, missões e estrelas voadoras."
    ),
    STARS_GUIDE_TIP(
        en = "Spend stars on cosmetics anytime. Your lifetime star total never decreases.",
        tr = "Yıldızlarını istediğin zaman kozmetiklerde harca. Toplam kazandığın yıldız sayısı hiç düşmez.",
        es = "Gasta estrellas en cosméticos cuando quieras. Tu total histórico nunca baja.",
        de = "Gib Sterne jederzeit für Designs aus. Deine Gesamtzahl sinkt nie.",
        fr = "Dépense tes étoiles pour personnaliser le jeu. Ton total cumulé ne baisse jamais.",
        ja = "スターはいつでもアイテム解放に使えるよ。獲得合計は減りません。",
        pt = "Use estrelas em cosméticos quando quiser. Seu total acumulado nunca diminui."
    ),
    MISSIONS_GUIDE(
        en = "Complete three new daily missions every day for star rewards.",
        tr = "Her gün üç yeni günlük görevi tamamla ve yıldız ödülleri kazan.",
        es = "Completa tres misiones diarias cada día para ganar estrellas.",
        de = "Schließe jeden Tag drei Tagesmissionen ab und sichere dir Sterne.",
        fr = "Termine trois nouvelles missions chaque jour pour remporter des étoiles.",
        ja = "毎日更新される3つのミッションを達成してスターをもらおう。",
        pt = "Conclua três novas missões diárias todos os dias para ganhar estrelas."
    ),
    MISSIONS_GUIDE_TIP(
        en = "Rewards credit automatically as you play. Finish all three for an extra bonus star!",
        tr = "Ödüller oynadıkça otomatik eklenir. Üç görevi de bitirerek ekstra bonus yıldız kazan!",
        es = "Las recompensas se acreditan al jugar. ¡Completa las tres para una estrella extra!",
        de = "Belohnungen werden beim Spielen gutgeschrieben. Alle drei bringen einen Bonusstern!",
        fr = "Les récompenses s’ajoutent automatiquement. Termine les trois pour une étoile bonus !",
        ja = "報酬はプレイ中に自動で加算。3つ全部クリアでボーナススターも獲得！",
        pt = "As recompensas entram automaticamente ao jogar. Conclua as três para ganhar uma estrela bônus!"
    ),
    COLLECTION_GUIDE(
        en = "Customize blocks, trails, bursts and fields in Collection.",
        tr = "Koleksiyon’da blokları, kuyrukları, patlamaları ve oyun alanlarını özelleştir.",
        es = "Personaliza bloques, estelas, explosiones y tableros en Colección.",
        de = "Gestalte Blöcke, Spuren, Explosionen und Felder in der Sammlung.",
        fr = "Personnalise blocs, traînées, explosions et plateaux dans Collection.",
        ja = "コレクションでブロック、軌跡、バースト、フィールドをカスタマイズしよう。",
        pt = "Personalize blocos, rastros, explosões e tabuleiros na Coleção."
    ),
    COLLECTION_GUIDE_TIP(
        en = "Unlock cosmetics with stars, login streaks and weekly events. Revisit this guide anytime in Settings.",
        tr = "Kozmetikleri yıldızlar, giriş serileri ve haftalık etkinliklerle aç. Bu rehbere istediğin zaman Ayarlar’dan ulaşabilirsin.",
        es = "Desbloquea diseños con estrellas, rachas y eventos semanales. Vuelve a esta guía cuando quieras en Ajustes.",
        de = "Schalte Designs mit Sternen, Serien und Wochenevents frei. Diese Anleitung findest du jederzeit in den Einstellungen.",
        fr = "Débloque des styles avec tes étoiles, séries et événements. Retrouve ce guide à tout moment dans Réglages.",
        ja = "スター、連続ログイン、週間イベントでアイテムを解放。設定からいつでも見返せます。",
        pt = "Libere itens com estrelas, sequências e eventos semanais. Acesse este guia quando quiser em Configurações."
    ),
    LEADERBOARDS(
        en = "Leaderboards",
        tr = "Sıralamalar",
        es = "Clasificaciones",
        de = "Bestenlisten",
        fr = "Classements",
        ja = "ランキング",
        pt = "Rankings"
    ),
    WORLDWIDE(
        en = "Global",
        tr = "Global",
        es = "Global",
        de = "Global",
        fr = "Mondial",
        ja = "世界",
        pt = "Global"
    ),
    FRIENDS(
        en = "Friends",
        tr = "Arkadaşlar",
        es = "Amigos",
        de = "Freunde",
        fr = "Amis",
        ja = "フレンド",
        pt = "Amigos"
    ),
    YOUR_RANK(
        en = "Your rank",
        tr = "Sıralaman",
        es = "Tu posición",
        de = "Dein Rang",
        fr = "Ton rang",
        ja = "あなたの順位",
        pt = "Sua posição"
    ),
    LOCAL_BEST(
        en = "Local best",
        tr = "Cihaz rekoru",
        es = "Récord local",
        de = "Lokaler Rekord",
        fr = "Record local",
        ja = "端末の記録",
        pt = "Recorde local"
    ),
    CONNECT_GAME_CENTER(
        en = "Connect Google Play Games",
        tr = "Google Play Games’e bağlan",
        es = "Conectar Google Play Games",
        de = "Google Play Games verbinden",
        fr = "Connecter Google Play Games",
        ja = "Google Play Games に接続",
        pt = "Conectar Google Play Games"
    ),
    GC_CHECKING(
        en = "Connecting to Google Play Games…",
        tr = "Google Play Games’e bağlanılıyor…",
        es = "Conectando con Google Play Games…",
        de = "Google Play Games wird verbunden…",
        fr = "Connexion à Google Play Games…",
        ja = "Google Play Games に接続中…",
        pt = "Conectando ao Google Play Games…"
    ),
    GC_OFFLINE(
        en = "Sign in to Google Play Games to view rankings.",
        tr = "Sıralamaları görmek için Google Play Games’e giriş yap.",
        es = "Inicia sesión en Google Play Games para ver las clasificaciones.",
        de = "Melde dich bei Google Play Games an, um Ranglisten zu sehen.",
        fr = "Connecte-toi à Google Play Games pour voir les classements.",
        ja = "ランキングを見るには Google Play Games にサインインしてください。",
        pt = "Entre no Google Play Games para ver os rankings."
    ),
    GC_UNAVAILABLE(
        en = "Rankings unavailable. Try again later.",
        tr = "Sıralamalara ulaşılamıyor. Daha sonra tekrar dene.",
        es = "Clasificación no disponible. Inténtalo más tarde.",
        de = "Bestenliste nicht verfügbar. Versuche es später erneut.",
        fr = "Classement indisponible. Réessaie plus tard.",
        ja = "ランキングを取得できません。後でお試しください。",
        pt = "Ranking indisponível. Tente novamente mais tarde."
    ),
    GC_NO_ENTRIES(
        en = "No scores yet.",
        tr = "Henüz skor yok.",
        es = "Aún no hay puntuaciones.",
        de = "Noch keine Punkte.",
        fr = "Aucun score pour le moment.",
        ja = "まだスコアがありません。",
        pt = "Ainda não há pontuações."
    ),
    GC_REFRESH(
        en = "Refresh",
        tr = "Yenile",
        es = "Actualizar",
        de = "Aktualisieren",
        fr = "Actualiser",
        ja = "更新",
        pt = "Atualizar"
    ),
    GC_LOADING(
        en = "Loading rankings…",
        tr = "Sıralamalar yükleniyor…",
        es = "Cargando clasificaciones…",
        de = "Bestenlisten werden geladen…",
        fr = "Chargement des classements…",
        ja = "ランキングを読み込み中…",
        pt = "Carregando rankings…"
    ),
    GC_NOT_RANKED(
        en = "No ranked score yet",
        tr = "Henüz sıralamaya girmedin",
        es = "Aún no tienes posición",
        de = "Noch kein Rang",
        fr = "Pas encore de classement",
        ja = "まだランクインしていません",
        pt = "Ainda sem classificação"
    ),
    GC_PENDING(
        en = "Scores waiting to sync.",
        tr = "Gönderilmeyi bekleyen skorlar var.",
        es = "Puntuaciones pendientes de sincronizar.",
        de = "Punkte warten auf Synchronisierung.",
        fr = "Scores en attente de synchronisation.",
        ja = "同期を待っているスコアがあります。",
        pt = "Pontuações aguardando sincronização."
    ),
    GC_DAILY_UTC(
        en = "Resets at 00:00 UTC",
        tr = "00:00 UTC’de yenilenir",
        es = "Se renueva a las 00:00 UTC",
        de = "Neustart um 00:00 UTC",
        fr = "Renouvelé à 00:00 UTC",
        ja = "00:00 UTC に更新",
        pt = "Reinicia às 00:00 UTC"
    ),
    DAILY_MISSIONS(
        en = "Daily missions",
        tr = "Günlük görevler",
        es = "Misiones diarias",
        de = "Tagesmissionen",
        fr = "Missions du jour",
        ja = "デイリーミッション",
        pt = "Missões diárias"
    ),
    BLOCK_THEMES(
        en = "Collection",
        tr = "Koleksiyon",
        es = "Colección",
        de = "Sammlung",
        fr = "Collection",
        ja = "コレクション",
        pt = "Coleção"
    ),
    MISSION_STARS(
        en = "Reward stars",
        tr = "Ödül yıldızları",
        es = "Estrellas de premio",
        de = "Belohnungssterne",
        fr = "Étoiles bonus",
        ja = "報酬スター",
        pt = "Estrelas de recompensa"
    ),
    STARS_HINT(
        en = "Spend stars on cosmetics. Your lifetime total always stays intact.",
        tr = "Yıldızlarını kozmetikler için harca. Kazandığın toplam yıldız sayısı değişmez.",
        es = "Gasta estrellas en cosméticos sin reducir tu total histórico.",
        de = "Gib Sterne für Designs aus. Deine Gesamtzahl bleibt erhalten.",
        fr = "Dépense des étoiles pour personnaliser le jeu. Ton total cumulé est conservé.",
        ja = "星を使って見た目を変えよう。獲得した星の合計は減りません。",
        pt = "Use estrelas em itens visuais. Seu total acumulado permanece igual."
    ),
    MISSION_MATCHES(
        en = "Create matches",
        tr = "Eşleşme yap",
        es = "Crea combinaciones",
        de = "Bilde Gruppen",
        fr = "Crée des combinaisons",
        ja = "マッチを作ろう",
        pt = "Faça combinações"
    ),
    MISSION_BLOCKS(
        en = "Clear blocks",
        tr = "Blok patlat",
        es = "Elimina bloques",
        de = "Entferne Blöcke",
        fr = "Élimine des blocs",
        ja = "ブロックを消そう",
        pt = "Elimine blocos"
    ),
    MISSION_SPECIALS(
        en = "Trigger special blasts (4+)",
        tr = "Özel patlama yap (4+)",
        es = "Activa explosiones especiales (4+)",
        de = "Löse Spezialexplosionen aus (4+)",
        fr = "Déclenche des explosions spéciales (4+)",
        ja = "特殊爆発を起こそう（4以上）",
        pt = "Ative explosões especiais (4+)"
    ),
    MISSION_COMBOS(
        en = "Make combo matches",
        tr = "Kombolu eşleşme yap",
        es = "Haz combinaciones en cadena",
        de = "Erziele Kombos",
        fr = "Enchaîne des combos",
        ja = "コンボを決めよう",
        pt = "Faça combos"
    ),
    MISSION_ROUNDS(
        en = "Finish scored rounds",
        tr = "Skorlu tur tamamla",
        es = "Termina partidas con puntos",
        de = "Beende Runden mit Punkten",
        fr = "Termine des parties avec un score",
        ja = "スコアを獲得してラウンドを終えよう",
        pt = "Termine partidas com pontos"
    ),
    MISSION_DONE(
        en = "Done",
        tr = "Tamamlandı",
        es = "Hecho",
        de = "Erledigt",
        fr = "Terminé",
        ja = "達成",
        pt = "Concluída"
    ),
    ALL_MISSIONS_DONE(
        en = "All daily missions complete!",
        tr = "Tüm günlük görevler tamamlandı!",
        es = "¡Todas las misiones diarias completadas!",
        de = "Alle Tagesmissionen erledigt!",
        fr = "Toutes les missions du jour sont terminées !",
        ja = "デイリーミッション全達成！",
        pt = "Todas as missões diárias concluídas!"
    ),
    THEME_CLASSIC(
        en = "Classic",
        tr = "Klasik",
        es = "Clásico",
        de = "Klassisch",
        fr = "Classique",
        ja = "クラシック",
        pt = "Clássico"
    ),
    THEME_SATIN(
        en = "Satin",
        tr = "Saten",
        es = "Satén",
        de = "Satin",
        fr = "Satin",
        ja = "サテン",
        pt = "Cetim"
    ),
    THEME_CRYSTAL(
        en = "Crystal",
        tr = "Kristal",
        es = "Cristal",
        de = "Kristall",
        fr = "Cristal",
        ja = "クリスタル",
        pt = "Cristal"
    ),
    THEME_NEON(
        en = "Neon",
        tr = "Neon",
        es = "Neón",
        de = "Neon",
        fr = "Néon",
        ja = "ネオン",
        pt = "Neon"
    ),
    THEME_JELLY(
        en = "Jelly",
        tr = "Jöle",
        es = "Gelatina",
        de = "Jelly",
        fr = "Gelée",
        ja = "ジェリー",
        pt = "Gelatina"
    ),
    THEME_SELECTED(
        en = "Selected",
        tr = "Seçili",
        es = "Seleccionado",
        de = "Ausgewählt",
        fr = "Sélectionné",
        ja = "選択中",
        pt = "Selecionado"
    ),
    THEME_EQUIP(
        en = "Use theme",
        tr = "Temayı kullan",
        es = "Usar tema",
        de = "Design verwenden",
        fr = "Utiliser le thème",
        ja = "テーマを使う",
        pt = "Usar tema"
    ),
    UNLOCK_AT_STARS(
        en = "{0} stars",
        tr = "{0} yıldız",
        es = "{0} estrellas",
        de = "{0} Sterne",
        fr = "{0} étoiles",
        ja = "スター {0} 個",
        pt = "{0} estrelas"
    ),
    LOGIN_STREAK(
        en = "Login streak",
        tr = "Giriş serisi",
        es = "Racha de días",
        de = "Anmeldeserie",
        fr = "Série de connexions",
        ja = "連続ログイン",
        pt = "Sequência de acessos"
    ),
    STREAK_DAYS(
        en = "Day {0}",
        tr = "{0}. gün",
        es = "Día {0}",
        de = "Tag {0}",
        fr = "Jour {0}",
        ja = "{0}日目",
        pt = "Dia {0}"
    ),
    LOGIN_BONUS(
        en = "Daily reward",
        tr = "Giriş ödülü",
        es = "Premio diario",
        de = "Tagesbonus",
        fr = "Bonus du jour",
        ja = "ログイン報酬",
        pt = "Bônus diário"
    ),
    STREAK_HINT(
        en = "One star a day. Seven days in a row unlock Aurora.",
        tr = "Her gün 1 yıldız. Üst üste 7 gün gir, Aurora’yı aç.",
        es = "Una estrella al día. Juega 7 días seguidos para desbloquear Aurora.",
        de = "Täglich ein Stern. 7 Tage in Folge schalten Aurora frei.",
        fr = "Une étoile par jour. 7 jours de suite débloquent Aurora.",
        ja = "毎日星を1個獲得。7日連続でオーロラを解放。",
        pt = "Uma estrela por dia. Entre 7 dias seguidos para liberar Aurora."
    ),
    STREAK_LOCK(
        en = "7 days in a row",
        tr = "Üst üste 7 gün",
        es = "7 días seguidos",
        de = "7 Tage in Folge",
        fr = "7 jours de suite",
        ja = "7日連続",
        pt = "7 dias seguidos"
    ),
    THEME_AURORA(
        en = "Aurora",
        tr = "Aurora",
        es = "Aurora",
        de = "Aurora",
        fr = "Aurora",
        ja = "オーロラ",
        pt = "Aurora"
    ),
    THEME_WON(
        en = "{0} unlocked",
        tr = "{0} açıldı",
        es = "{0} desbloqueado",
        de = "{0} freigeschaltet",
        fr = "{0} débloqué",
        ja = "{0}を解放",
        pt = "{0} liberado"
    ),
    COLOR_UNLOCKED(
        en = "New color",
        tr = "Yeni renk",
        es = "Nuevo color",
        de = "Neue Farbe",
        fr = "Nouvelle couleur",
        ja = "新しい色",
        pt = "Nova cor"
    ),
    STAR_PICKUP(
        en = "+1 star",
        tr = "+1 yıldız",
        es = "+1 estrella",
        de = "+1 Stern",
        fr = "+1 étoile",
        ja = "スター +1",
        pt = "+1 estrela"
    ),
    NEAR_BEST(
        en = "{0} points to a new best",
        tr = "Rekora {0} puan kaldı",
        es = "A {0} puntos del récord",
        de = "Noch {0} Punkte zum Rekord",
        fr = "Encore {0} points pour le record",
        ja = "新記録まであと{0}点",
        pt = "Faltam {0} pontos para o recorde"
    ),
    TO_THEME(
        en = "{0} more ★ for {1}",
        tr = "{1} için {0} ★ kaldı",
        es = "Faltan {0} ★ para {1}",
        de = "Noch {0} ★ für {1}",
        fr = "Encore {0} ★ pour {1}",
        ja = "{1}まであと{0} ★",
        pt = "Faltam {0} ★ para {1}"
    ),
    ROUND_REWARD(
        en = "This round",
        tr = "Bu tur",
        es = "Esta partida",
        de = "Diese Runde",
        fr = "Cette partie",
        ja = "今回の報酬",
        pt = "Nesta partida"
    ),
    NOTIFY_TITLE(
        en = "Daily reminders",
        tr = "Günlük hatırlatmalar",
        es = "Recordatorios diarios",
        de = "Tägliche Erinnerungen",
        fr = "Rappels quotidiens",
        ja = "毎日のお知らせ",
        pt = "Lembretes diários"
    ),
    NOTIFY_BODY(
        en = "Get reminders to protect your streak, catch daily challenges, missions and saved games.",
        tr = "Serini korumak, günlük meydan okuma, görevler ve kayıtlı turlar için hatırlatma al.",
        es = "Recibe avisos para proteger tu racha, retos diarios, misiones y partidas guardadas.",
        de = "Erinnerungen zum Schutz deiner Serie sowie für Herausforderungen, Missionen und Spielstände.",
        fr = "Reçois des rappels pour protéger ta série, tes défis du jour, missions et parties sauvegardées.",
        ja = "連続記録の保護、デイリー、ミッション、セーブしたゲームのお知らせを受け取ろう。",
        pt = "Receba avisos para proteger sua sequência, desafios diários, missões e partidas salvas."
    ),
    NOTIFY_STREAK_BODY(
        en = "You built an impressive 7-day streak! Turn on reminders so an evening nudge keeps it safe.",
        tr = "Harika bir 7 günlük seri yakaladın! Akşam hatırlatmasıyla serini güvende tutmak için bildirimleri aç.",
        es = "¡Lograste una gran racha de 7 días! Activa los avisos para protegerla cada tarde.",
        de = "Starke 7-Tage-Serie! Aktiviere Erinnerungen, damit dich ein Abendhinweis schützt.",
        fr = "Superbe série de 7 jours ! Active les rappels pour recevoir un rappel le soir et la garder intacte.",
        ja = "7日連続記録を達成！夕方の通知をオンにして連続記録を守ろう。",
        pt = "Você alcançou uma ótima sequência de 7 dias! Ative os lembretes para protegê-la à noite."
    );
}

fun ScoreFactor.caption(language: GameLanguage): String = "×" + language.decimal(tenths.toDouble() / 10.0)

val GameMode.titleKey: GameText
    get() = when (this) {
        GameMode.ENDLESS -> GameText.ENDLESS
        GameMode.BLITZ -> GameText.BLITZ
        GameMode.DAILY -> GameText.DAILY
        GameMode.WEEKLY -> GameText.WEEKLY
    }

val GameMode.recordLabelKey: GameText
    get() = when (this) {
        GameMode.ENDLESS -> GameText.HIGH_SCORE
        GameMode.BLITZ -> GameText.BLITZ_BEST
        GameMode.DAILY -> GameText.DAILY_BEST
        GameMode.WEEKLY -> GameText.WEEKLY_BEST
    }

val FlyByBonus.titleKey: GameText
    get() = when (this) {
        FlyByBonus.STAR -> GameText.STAR_PICKUP
        FlyByBonus.WIPEOUT -> GameText.COLOR_BOMB
        FlyByBonus.FREEZE -> GameText.FREEZE_POWER
        FlyByBonus.EXTRA_TIME -> GameText.EXTRA_TIME_POWER
        FlyByBonus.FRENZY -> GameText.FRENZY_POWER
    }

val BlockColor.titleKey: GameText
    get() = when (this) {
        BlockColor.MINT -> GameText.MINT
        BlockColor.CORAL -> GameText.CORAL
        BlockColor.VIOLET -> GameText.VIOLET
        BlockColor.HONEY -> GameText.HONEY
        BlockColor.BLUE -> GameText.BLUE
        BlockColor.ROSE -> GameText.ROSE
        BlockColor.GREEN -> GameText.GREEN
        BlockColor.ORANGE -> GameText.ORANGE
        BlockColor.LIME -> GameText.LIME
        BlockColor.INDIGO -> GameText.INDIGO
        BlockColor.ICE -> GameText.ICE
    }

fun DailyChallenge.dateLabel(language: GameLanguage): String {
    val year = dayUTC / 10_000UL
    val month = String.format(Locale.US, "%02d", ((dayUTC / 100UL) % 100UL).toInt())
    val day = String.format(Locale.US, "%02d", (dayUTC % 100UL).toInt())
    return when (language) {
        GameLanguage.EN -> "$month/$day/$year"
        GameLanguage.JA -> "$year/$month/$day"
        GameLanguage.TR, GameLanguage.DE -> "$day.$month.$year"
        GameLanguage.ES, GameLanguage.FR, GameLanguage.PT -> "$day/$month/$year"
    }
}

fun DailyResult.summary(language: GameLanguage): String {
    val status = language(if (outcome == DailyRound.Outcome.COMPLETE) GameText.COMPLETE else GameText.BOARD_FULL)
    return "Drop Rush · ${language(GameText.DAILY)} · ${challenge.dateLabel(language)} UTC\n" +
        "${language(GameText.SCORE)} ${language.number(score)} · ${language(GameText.BEST_COMBO)} ×$bestCombo\n" +
        "${language(GameText.DROPS, drops.toString(), DailyRound.LIMIT.toString())} · $status · ${language(GameText.RULES, DailyChallenge.RULES_VERSION.toString())}"
}
