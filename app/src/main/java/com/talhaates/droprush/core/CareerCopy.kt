package com.talhaates.droprush.core

private fun GameLanguage.careerRow(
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

enum class CareerCopy {
    CAREER,
    ACHIEVEMENTS,
    UNLOCKED,
    DAILY_STREAK,
    CHALLENGE,
    INVITE,
    YESTERDAY,
    TODAY,
    NO_YESTERDAY,
    DIFFERENCES,
    LOCAL,
    CHANGED,
    SYNCED,
    SYNC_PENDING,
    XP_HINT,
    LEVEL_REWARDS,
    PROFILE_FRAMES,
    NEXT_REWARD,
    EARNED_STARS;

    fun text(language: GameLanguage): String {
        fun row(en: String, tr: String, es: String, de: String, fr: String, ja: String, pt: String) =
            language.careerRow(en, tr, es, de, fr, ja, pt)
        return when (this) {
            CAREER -> row(
                "Career",
                "Kariyer",
                "Carrera",
                "Karriere",
                "Carrière",
                "キャリア",
                "Carreira"
            )
            ACHIEVEMENTS -> row(
                "Achievements",
                "Başarımlar",
                "Logros",
                "Erfolge",
                "Succès",
                "実績",
                "Conquistas"
            )
            UNLOCKED -> row(
                "Achievement unlocked",
                "Başarım açıldı",
                "Logro desbloqueado",
                "Erfolg freigeschaltet",
                "Succès débloqué",
                "実績を解除",
                "Conquista desbloqueada"
            )
            DAILY_STREAK -> row(
                "Daily Seed streak",
                "Günlük meydan okuma serisi",
                "Racha de la secuencia diaria",
                "Tagesfolgen in Serie",
                "Défis du jour consécutifs",
                "デイリー連続クリア",
                "Sequência de desafios diários"
            )
            CHALLENGE -> row(
                "Challenge a friend",
                "Arkadaşına meydan oku",
                "Reta a un amigo",
                "Freunde herausfordern",
                "Défier un ami",
                "友だちに挑戦",
                "Desafie um amigo"
            )
            INVITE -> row(
                "Same drops, same rules. Can you beat my score today?",
                "Aynı bloklar, aynı kurallar. Bugünkü skorumu geçebilir misin?",
                "Mismos bloques, mismas reglas. ¿Puedes superar mi puntuación de hoy?",
                "Gleiche Blöcke, gleiche Regeln. Schlägst du heute meinen Rekord?",
                "Mêmes blocs, mêmes règles. Peux-tu battre mon score du jour ?",
                "同じブロック、同じルール。今日のスコアに挑戦しよう！",
                "Mesmos blocos, mesmas regras. Consegue superar minha pontuação de hoje?"
            )
            YESTERDAY -> row(
                "Yesterday · Worldwide",
                "Dün · Dünya sıralaması",
                "Ayer · Mundial",
                "Gestern · Weltweit",
                "Hier · Classement mondial",
                "昨日の世界ランキング",
                "Ontem · Mundial"
            )
            TODAY -> row(
                "Today",
                "Bugün",
                "Hoy",
                "Heute",
                "Aujourd’hui",
                "今日",
                "Hoje"
            )
            NO_YESTERDAY -> row(
                "No ranking available for yesterday.",
                "Dünün sıralaması mevcut değil.",
                "No hay clasificación de ayer.",
                "Keine Rangliste für gestern verfügbar.",
                "Le classement d’hier est indisponible.",
                "昨日のランキングはありません。",
                "Ranking de ontem indisponível."
            )
            DIFFERENCES -> row(
                "Friends · Your lead or gap",
                "Arkadaşlarınla puan farkın",
                "Diferencia con tus amigos",
                "Punkteabstand zu Freunden",
                "Écart avec tes amis",
                "友だちとの得点差",
                "Diferença para seus amigos"
            )
            LOCAL -> row(
                "Achievements saved locally",
                "Başarımlar bu cihazda kayıtlı",
                "Logros guardados localmente",
                "Erfolge lokal gespeichert",
                "Succès enregistrés sur cet appareil",
                "実績を端末に保存済み",
                "Conquistas salvas no dispositivo"
            )
            CHANGED -> row(
                "Switch back to your original Google Play Games account to sync achievements.",
                "Başarımları eşitlemek için ilk Google Play Games hesabına dön.",
                "Vuelve a tu primera cuenta de Google Play Games para sincronizar los logros.",
                "Wechsle zum ursprünglichen Google Play Games-Account, um Erfolge zu synchronisieren.",
                "Reviens au compte Google Play Games d’origine pour synchroniser les succès.",
                "実績を同期するには元のGoogle Play Gamesアカウントに切り替えてください。",
                "Volte à conta original do Google Play Games para sincronizar as conquistas."
            )
            SYNCED -> row(
                "Google Play Games synced",
                "Google Play Games ile eşitlendi",
                "Google Play Games sincronizado",
                "Mit Google Play Games synchronisiert",
                "Google Play Games synchronisé",
                "Google Play Gamesと同期済み",
                "Google Play Games sincronizado"
            )
            SYNC_PENDING -> row(
                "Google Play Games sync pending",
                "Google Play Games eşitlemesi bekliyor",
                "Sincronización con Google Play Games pendiente",
                "Google Play Games-Synchronisierung ausstehend",
                "Synchronisation Google Play Games en attente",
                "Google Play Gamesの同期待ち",
                "Sincronização do Google Play Games pendente"
            )
            XP_HINT -> row(
                "Finish rounds to earn XP for blocks, blasts and records. Each mission adds 30 XP and each achievement adds 50 XP.",
                "Tur bitirdiğinde patlattığın bloklar, özel patlamalar ve rekorların için XP kazanırsın. Her görev 30, her başarım 50 XP verir.",
                "Termina rondas para ganar XP por bloques, explosiones y récords. Cada misión suma 30 XP y cada logro, 50 XP.",
                "Schließe Runden ab, um XP für Blöcke, Explosionen und Rekorde zu erhalten. Jede Aufgabe bringt 30 XP und jeder Erfolg 50 XP.",
                "Termine des parties pour gagner de l’XP grâce aux blocs, explosions et records. Chaque mission rapporte 30 XP et chaque succès 50 XP.",
                "プレイを終えるとブロック、爆発、記録に応じてXPを獲得。ミッションは各30 XP、実績は各50 XP。",
                "Termine rodadas para ganhar XP por blocos, explosões e recordes. Cada missão dá 30 XP e cada conquista, 50 XP."
            )
            LEVEL_REWARDS -> row(
                "Level rewards",
                "Seviye ödülleri",
                "Recompensas de nivel",
                "Stufenbelohnungen",
                "Récompenses de niveau",
                "レベル報酬",
                "Recompensas de nível"
            )
            PROFILE_FRAMES -> row(
                "Profile frames",
                "Profil çerçeveleri",
                "Marcos de perfil",
                "Profilrahmen",
                "Cadres de profil",
                "プロフィールフレーム",
                "Molduras de perfil"
            )
            NEXT_REWARD -> row(
                "Next reward",
                "Sonraki ödül",
                "Próxima recompensa",
                "Nächste Belohnung",
                "Prochaine récompense",
                "次の報酬",
                "Próxima recompensa"
            )
            EARNED_STARS -> row(
                "Stars earned",
                "Kazanılan yıldız",
                "Estrellas ganadas",
                "Verdiente Sterne",
                "Étoiles gagnées",
                "獲得した星",
                "Estrelas ganhas"
            )
        }
    }
}

fun CareerTitle.text(language: GameLanguage): String {
    fun row(en: String, tr: String, es: String, de: String, fr: String, ja: String, pt: String) =
        language.careerRow(en, tr, es, de, fr, ja, pt)
    return when (this) {
        CareerTitle.ROOKIE -> row(
            "Rookie",
            "Çaylak",
            "Principiante",
            "Neuling",
            "Débutant",
            "ルーキー",
            "Iniciante"
        )
        CareerTitle.MATCHER -> row(
            "Matcher",
            "Eşleştirici",
            "Combinador",
            "Kombinierer",
            "As des associations",
            "マッチャー",
            "Combinador"
        )
        CareerTitle.CHALLENGER -> row(
            "Challenger",
            "Meydan Okuyan",
            "Aspirante",
            "Herausforderer",
            "Challenger",
            "チャレンジャー",
            "Desafiante"
        )
        CareerTitle.EXPERT -> row(
            "Expert",
            "Uzman",
            "Experto",
            "Experte",
            "Expert",
            "エキスパート",
            "Especialista"
        )
        CareerTitle.MASTER -> row(
            "Master",
            "Usta",
            "Maestro",
            "Meister",
            "Maître",
            "マスター",
            "Mestre"
        )
        CareerTitle.RUSH_LEGEND -> row(
            "Rush Legend",
            "Rush Efsanesi",
            "Leyenda Rush",
            "Rush-Legende",
            "Légende Rush",
            "ラッシュレジェンド",
            "Lenda Rush"
        )
    }
}

fun CareerBadge.title(language: GameLanguage): String {
    fun row(en: String, tr: String, es: String, de: String, fr: String, ja: String, pt: String) =
        language.careerRow(en, tr, es, de, fr, ja, pt)
    return when (this) {
        CareerBadge.FIRST_RUSH -> row(
            "First Rush",
            "İlk Tur",
            "Primer impulso",
            "Erster Anlauf",
            "Premier élan",
            "初チャレンジ",
            "Primeiro impulso"
        )
        CareerBadge.CHAIN_REACTION -> row(
            "Chain Reaction",
            "Zincirleme Tepki",
            "Reacción en cadena",
            "Kettenreaktion",
            "Réaction en chaîne",
            "連鎖反応",
            "Reação em cadeia"
        )
        CareerBadge.UNSTOPPABLE -> row(
            "Unstoppable",
            "Durdurulamaz",
            "Imparable",
            "Unaufhaltsam",
            "Inarrêtable",
            "止まらない勢い",
            "Imparável"
        )
        CareerBadge.BLAST_OFF -> row(
            "Blast Off",
            "İlk Artı",
            "Primer cruce",
            "Kreuzstart",
            "Premier croisement",
            "初の十字消し",
            "Primeira cruz"
        )
        CareerBadge.CROSSFIRE -> row(
            "Crossfire",
            "Çapraz Ateş",
            "Fuego cruzado",
            "Kreuzfeuer",
            "Feu croisé",
            "十字の達人",
            "Fogo cruzado"
        )
        CareerBadge.CLEAN_SWEEP -> row(
            "Clean Sweep",
            "Tertemiz",
            "Barrido total",
            "Freies Feld",
            "Table rase",
            "一掃",
            "Limpeza total"
        )
        CareerBadge.STARFALL -> row(
            "Starfall",
            "Yıldız Yağmuru",
            "Lluvia de estrellas",
            "Sternenregen",
            "Pluie d’étoiles",
            "星降る空",
            "Chuva de estrelas"
        )
        CareerBadge.BREAKER -> row(
            "Block Breaker",
            "Blok Kıran",
            "Rompebloques",
            "Blockbrecher",
            "Brise-blocs",
            "ブロック崩し",
            "Quebra-blocos"
        )
        CareerBadge.DEMOLITION -> row(
            "Demolition",
            "Yıkım Ustası",
            "Demolición",
            "Abrissprofi",
            "Démolition",
            "解体の達人",
            "Demolição"
        )
        CareerBadge.HIGH_ROLLER -> row(
            "Six Figures",
            "Altı Hane",
            "Seis cifras",
            "Sechsstellig",
            "Six chiffres",
            "6桁の壁",
            "Seis dígitos"
        )
        CareerBadge.MILLIONAIRE -> row(
            "Millionaire",
            "Milyoner",
            "Millonario",
            "Millionär",
            "Millionnaire",
            "ミリオネア",
            "Milionário"
        )
        CareerBadge.SURVIVOR -> row(
            "Survivor",
            "Dirençli",
            "Superviviente",
            "Überlebenskünstler",
            "Survie",
            "サバイバー",
            "Sobrevivente"
        )
        CareerBadge.OVERDRIVE -> row(
            "Overdrive",
            "Tam Gaz",
            "A toda máquina",
            "Vollgas",
            "À plein régime",
            "フルスピード",
            "A todo vapor"
        )
        CareerBadge.SPEED_DEMON -> row(
            "Speed Demon",
            "Hız Tutkunu",
            "Pura velocidad",
            "Tempo-Teufel",
            "As de la vitesse",
            "スピードスター",
            "Velocista"
        )
        CareerBadge.EXTRA_TIME -> row(
            "Overtime",
            "Uzatmalar",
            "Prórroga",
            "Verlängerung",
            "Prolongation",
            "延長戦",
            "Prorrogação"
        )
        CareerBadge.PERFECT_DAY -> row(
            "Perfect Day",
            "Kusursuz Gün",
            "Día perfecto",
            "Perfekter Tag",
            "Journée parfaite",
            "完璧な一日",
            "Dia perfeito"
        )
        CareerBadge.DEDICATED -> row(
            "Dedicated",
            "Kararlı",
            "Constancia",
            "Dranbleiben",
            "Assiduité",
            "継続の力",
            "Dedicação"
        )
        CareerBadge.ALL_ROUNDER -> row(
            "All-Rounder",
            "Her Telden",
            "Todoterreno",
            "Alleskönner",
            "Polyvalence",
            "オールラウンダー",
            "Versatilidade"
        )
        CareerBadge.COLLECTOR -> row(
            "Collector",
            "Koleksiyoncu",
            "Coleccionista",
            "Sammler",
            "Collectionneur",
            "コレクター",
            "Colecionador"
        )
        CareerBadge.TRENDSETTER -> row(
            "Trendsetter",
            "Tarz Sahibi",
            "Pura moda",
            "Trendsetter",
            "Tendance",
            "おしゃれ上級者",
            "Estilo próprio"
        )
        CareerBadge.REGULAR -> row(
            "Regular",
            "Müdavim",
            "Habitual",
            "Stammgast",
            "Fidélité",
            "常連",
            "Presença garantida"
        )
        CareerBadge.TASKMASTER -> row(
            "Taskmaster",
            "Görev Ustası",
            "Misión cumplida",
            "Aufgabenprofi",
            "Maître des missions",
            "ミッション名人",
            "Mestre das missões"
        )
        CareerBadge.SEVEN_STARS -> row(
            "Seven Stars",
            "Yedi Yıldız",
            "Siete estrellas",
            "Sieben Sterne",
            "Sept étoiles",
            "七つ星",
            "Sete estrelas"
        )
        CareerBadge.PERSONAL_BEST -> row(
            "Record Chaser",
            "Rekor Peşinde",
            "Cazarécords",
            "Rekordjagd",
            "Chasse aux records",
            "記録への挑戦",
            "Caça aos recordes"
        )
        CareerBadge.RUSH_LEGEND -> row(
            "Rush Legend",
            "Rush Efsanesi",
            "Leyenda Rush",
            "Rush-Legende",
            "Légende Rush",
            "ラッシュレジェンド",
            "Lenda Rush"
        )
    }
}

fun CareerBadge.detail(language: GameLanguage): String {
    fun row(en: String, tr: String, es: String, de: String, fr: String, ja: String, pt: String) =
        language.careerRow(en, tr, es, de, fr, ja, pt)
    return when (this) {
        CareerBadge.FIRST_RUSH -> row(
            "Finish a round with a score.",
            "Puan alarak bir turu bitir.",
            "Termina una ronda con puntos.",
            "Beende eine Runde mit Punkten.",
            "Termine une partie avec des points.",
            "スコアを獲得して1回プレイを終えよう。",
            "Conclua uma rodada com pontos."
        )
        CareerBadge.CHAIN_REACTION -> row(
            "Reach a ×4 combo.",
            "×4 kombo yap.",
            "Consigue un combo de ×4.",
            "Schaffe eine ×4-Kombo.",
            "Réalise un combo ×4.",
            "4コンボを達成しよう。",
            "Faça um combo de ×4."
        )
        CareerBadge.UNSTOPPABLE -> row(
            "Reach a ×8 combo.",
            "×8 kombo yap.",
            "Consigue un combo de ×8.",
            "Schaffe eine ×8-Kombo.",
            "Réalise un combo ×8.",
            "8コンボを達成しよう。",
            "Faça um combo de ×8."
        )
        CareerBadge.BLAST_OFF -> row(
            "Trigger a Cross Blast with four blocks.",
            "4 blokla bir artı patlaması yap.",
            "Activa una explosión en cruz con 4 bloques.",
            "Löse mit 4 Blöcken eine Kreuzexplosion aus.",
            "Déclenche une explosion en croix avec 4 blocs.",
            "ブロック4個で十字消しを発動しよう。",
            "Ative uma explosão em cruz com 4 blocos."
        )
        CareerBadge.CROSSFIRE -> row(
            "Trigger 100 Cross Blasts.",
            "100 artı patlaması yap.",
            "Activa 100 explosiones en cruz.",
            "Löse 100 Kreuzexplosionen aus.",
            "Déclenche 100 explosions en croix.",
            "十字消しを100回発動しよう。",
            "Ative 100 explosões em cruz."
        )
        CareerBadge.CLEAN_SWEEP -> row(
            "Clear the board with 5 or more blocks.",
            "5 veya daha fazla blokla tahtayı temizle.",
            "Despeja el tablero con 5 bloques o más.",
            "Räume mit mindestens 5 Blöcken das Feld ab.",
            "Vide le plateau avec au moins 5 blocs.",
            "ブロック5個以上で盤面を全消ししよう。",
            "Limpe o tabuleiro com 5 ou mais blocos."
        )
        CareerBadge.STARFALL -> row(
            "Trigger 25 Board Clears.",
            "Tahtayı 25 kez temizle.",
            "Despeja el tablero 25 veces.",
            "Räume das Feld 25-mal ab.",
            "Vide le plateau 25 fois.",
            "全消しを25回達成しよう。",
            "Limpe o tabuleiro 25 vezes."
        )
        CareerBadge.BREAKER -> row(
            "Pop 1,000 blocks.",
            "1.000 blok patlat.",
            "Elimina 1000 bloques.",
            "Lass 1.000 Blöcke platzen.",
            "Fais éclater 1 000 blocs.",
            "ブロックを1,000個消そう。",
            "Estoure 1.000 blocos."
        )
        CareerBadge.DEMOLITION -> row(
            "Pop 10,000 blocks.",
            "10.000 blok patlat.",
            "Elimina 10 000 bloques.",
            "Lass 10.000 Blöcke platzen.",
            "Fais éclater 10 000 blocs.",
            "ブロックを10,000個消そう。",
            "Estoure 10.000 blocos."
        )
        CareerBadge.HIGH_ROLLER -> row(
            "Score 100,000 in one round.",
            "Bir turda 100.000 puan al.",
            "Logra 100 000 puntos en una ronda.",
            "Hole 100.000 Punkte in einer Runde.",
            "Marque 100 000 points en une partie.",
            "1回のプレイで10万点を獲得しよう。",
            "Faça 100.000 pontos em uma rodada."
        )
        CareerBadge.MILLIONAIRE -> row(
            "Score 1,000,000 in one round.",
            "Bir turda 1.000.000 puan al.",
            "Logra 1 000 000 de puntos en una ronda.",
            "Hole 1.000.000 Punkte in einer Runde.",
            "Marque 1 000 000 de points en une partie.",
            "1回のプレイで100万点を獲得しよう。",
            "Faça 1.000.000 de pontos em uma rodada."
        )
        CareerBadge.SURVIVOR -> row(
            "Last 10 minutes in Endless Flow.",
            "Sınırsız Akış’ta 10 dakika dayan.",
            "Aguanta 10 minutos en Flujo infinito.",
            "Halte im Endlosmodus 10 Minuten durch.",
            "Tiens 10 minutes en Flux infini.",
            "エンドレスで10分間生き残ろう。",
            "Resista por 10 minutos no Fluxo infinito."
        )
        CareerBadge.OVERDRIVE -> row(
            "Reach level 51 in Endless Flow.",
            "Sınırsız Akış’ta 51. seviyeye ulaş.",
            "Llega al nivel 51 en Flujo infinito.",
            "Erreiche Level 51 im Endlosmodus.",
            "Atteins le niveau 51 en Flux infini.",
            "エンドレスでレベル51に到達しよう。",
            "Chegue ao nível 51 no Fluxo infinito."
        )
        CareerBadge.SPEED_DEMON -> row(
            "Score 40,000 in a Blitz round.",
            "Bir Blitz turunda 40.000 puan al.",
            "Logra 40 000 puntos en una ronda de Blitz.",
            "Hole 40.000 Punkte in einer Blitz-Runde.",
            "Marque 40 000 points en une partie de Blitz.",
            "ブリッツの1回のプレイで4万点を獲得しよう。",
            "Faça 40.000 pontos em uma rodada de Blitz."
        )
        CareerBadge.EXTRA_TIME -> row(
            "Play for 140 seconds in one Blitz round.",
            "Tek bir Blitz turunda 140 saniye oyna.",
            "Juega 140 segundos en una ronda de Blitz.",
            "Spiele eine Blitz-Runde lang 140 Sekunden.",
            "Joue 140 secondes en une seule partie de Blitz.",
            "ブリッツで1回のプレイを140秒続けよう。",
            "Jogue por 140 segundos em uma rodada de Blitz."
        )
        CareerBadge.PERFECT_DAY -> row(
            "Finish all 100 drops in Daily Seed.",
            "Günlük Meydan Okuma’da 100 bloğu da tamamla.",
            "Completa las 100 caídas de la Secuencia diaria.",
            "Schaffe alle 100 Blöcke der Tagesfolge.",
            "Termine les 100 chutes de la Séquence du jour.",
            "デイリーチャレンジで100個のブロックを最後まで乗り切ろう。",
            "Conclua as 100 quedas da Sequência diária."
        )
        CareerBadge.DEDICATED -> row(
            "Complete Daily Seed 7 days in a row.",
            "Günlük Meydan Okuma’yı 7 gün üst üste tamamla.",
            "Completa la Secuencia diaria 7 días seguidos.",
            "Schaffe die Tagesfolge an 7 Tagen in Folge.",
            "Termine la Séquence du jour 7 jours de suite.",
            "デイリーチャレンジを7日連続でクリアしよう。",
            "Conclua a Sequência diária por 7 dias seguidos."
        )
        CareerBadge.ALL_ROUNDER -> row(
            "Finish a scoring round in each main mode and the weekly event.",
            "Üç ana modda ve haftalık etkinlikte puan alarak birer tur bitir.",
            "Termina una ronda con puntos en cada modo y en el evento semanal.",
            "Beende in jedem Modus und im Wochenevent je eine Runde mit Punkten.",
            "Termine une partie avec des points dans chaque mode et lors de l’événement de la semaine.",
            "3つのモードと週間イベントですべて得点してプレイを終えよう。",
            "Termine uma rodada com pontos em cada modo e no evento semanal."
        )
        CareerBadge.COLLECTOR -> row(
            "Unlock 8 cosmetic items.",
            "8 kozmetik öğenin kilidini aç.",
            "Desbloquea 8 objetos cosméticos.",
            "Schalte 8 Designs frei.",
            "Débloque 8 éléments cosmétiques.",
            "カスタマイズアイテムを8個解放しよう。",
            "Desbloqueie 8 itens cosméticos."
        )
        CareerBadge.TRENDSETTER -> row(
            "Unlock 18 cosmetic items.",
            "18 kozmetik öğenin kilidini aç.",
            "Desbloquea 18 objetos cosméticos.",
            "Schalte 18 Designs frei.",
            "Débloque 18 éléments cosmétiques.",
            "カスタマイズアイテムを18個解放しよう。",
            "Desbloqueie 18 itens cosméticos."
        )
        CareerBadge.REGULAR -> row(
            "Build a 14-day login streak.",
            "14 günlük giriş serisi yap.",
            "Consigue una racha de acceso de 14 días.",
            "Erreiche eine Anmeldeserie von 14 Tagen.",
            "Atteins une série de 14 jours de connexion.",
            "ログイン記録を14日まで伸ばそう。",
            "Alcance uma sequência de 14 dias de acesso."
        )
        CareerBadge.TASKMASTER -> row(
            "Complete 30 daily missions.",
            "30 günlük görev tamamla.",
            "Completa 30 misiones diarias.",
            "Schließe 30 Tagesaufgaben ab.",
            "Termine 30 missions quotidiennes.",
            "デイリーミッションを30個達成しよう。",
            "Conclua 30 missões diárias."
        )
        CareerBadge.SEVEN_STARS -> row(
            "Finish all three missions on 7 different days.",
            "7 farklı günde üç görevi de tamamla.",
            "Completa las tres misiones en 7 días distintos.",
            "Löse an 7 verschiedenen Tagen alle drei Aufgaben.",
            "Termine les trois missions sur 7 jours différents.",
            "7日分のミッションを毎日3つずつ達成しよう。",
            "Conclua as três missões em 7 dias diferentes."
        )
        CareerBadge.PERSONAL_BEST -> row(
            "Set 10 personal bests in finished rounds.",
            "10 turu kişisel rekorla bitir.",
            "Termina 10 rondas con un récord personal.",
            "Beende 10 Runden mit persönlichem Rekord.",
            "Termine 10 parties avec un record personnel.",
            "自己ベストを出して10回プレイを終えよう。",
            "Termine 10 rodadas com um recorde pessoal."
        )
        CareerBadge.RUSH_LEGEND -> row(
            "Reach career level 100.",
            "Kariyerinde 100. seviyeye ulaş.",
            "Alcanza el nivel 100 de carrera.",
            "Erreiche Karrierestufe 100.",
            "Atteins le niveau de carrière 100.",
            "キャリアレベル100に到達しよう。",
            "Chegue ao nível 100 da carreira."
        )
    }
}
