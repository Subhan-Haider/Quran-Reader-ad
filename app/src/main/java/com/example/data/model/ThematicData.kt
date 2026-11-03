package tech.subhan.data.model

data class ThemeTopic(
    val name: String,
    val description: String,
    val keyTerms: List<String>,
    val verses: List<ThematicVerse>
)

data class ThematicVerse(
    val id: String,
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val arabicText: String,
    val englishText: String
)

object ThematicData {
    val topics = listOf(
        ThemeTopic(
            name = "Patience (Sabr)",
            description = "Verses emphasizing perseverance, constancy, and steadfastness in times of trial.",
            keyTerms = listOf("patience", "patient", "sabr", "endure", "persevere", "steadfast"),
            verses = listOf(
                ThematicVerse(
                    id = "2_153",
                    surahNumber = 2,
                    surahName = "Al-Baqarah",
                    ayahNumber = 153,
                    arabicText = "يَا أَيُّهَا الَّذِينَ آمَنُوا اسْتَعِينُوا بِالصَّبْرِ وَالصَّلَاةِ ۚ إِنَّ اللَّهَ مَعَ الصَّابِرِينَ",
                    englishText = "O you who have believed, seek help through patience and prayer. Indeed, Allah is with the patient."
                ),
                ThematicVerse(
                    id = "3_200",
                    surahNumber = 3,
                    surahName = "Ali 'Imran",
                    ayahNumber = 200,
                    arabicText = "يَا أَيُّهَا الَّذِينَ آمَنُوا اصْبِرُوا وَصَابِرُوا وَرَابِطُوا وَاتَّقُوا اللَّهَ لَعَلَّكُمْ تُفْلِحُونَ",
                    englishText = "O you who have believed, persevere and endure and remain stationed and fear Allah that you may be successful."
                ),
                ThematicVerse(
                    id = "103_3",
                    surahNumber = 103,
                    surahName = "Al-'Asr",
                    ayahNumber = 3,
                    arabicText = "إِلَّا الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ وَتَوَاصَوْا بِالْحَقِّ وَتَوَاصَوْا بِالصَّبْرِ",
                    englishText = "Except for those who have believed and done righteous deeds and advised each other to truth and advised each other to patience."
                )
            )
        ),
        ThemeTopic(
            name = "Gratitude (Shukr)",
            description = "Verses encouraging thankfulness for blessings and promising divine abundance.",
            keyTerms = listOf("gratitude", "grateful", "thankful", "shukr", "thanks", "increase"),
            verses = listOf(
                ThematicVerse(
                    id = "14_7",
                    surahNumber = 14,
                    surahName = "Ibrahim",
                    ayahNumber = 7,
                    arabicText = "وَإِذْ تَأَذَّنَ رَبُّكُمْ لَئِنْ شَكَرْتُمْ لَأَزِيدَنَّكُمْ ۖ وَلَئِنْ كَفَرْتُمْ إِنَّ عَذَابِي لَشَدِيدٌ",
                    englishText = "And [remember] when your Lord proclaimed, 'If you are grateful, I will surely increase you [in favor]; but if you deny, indeed, My punishment is severe.'"
                ),
                ThematicVerse(
                    id = "2_152",
                    surahNumber = 2,
                    surahName = "Al-Baqarah",
                    ayahNumber = 152,
                    arabicText = "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ",
                    englishText = "So remember Me; I will remember you. And be grateful to Me and do not deny Me."
                ),
                ThematicVerse(
                    id = "31_12",
                    surahNumber = 31,
                    surahName = "Luqman",
                    ayahNumber = 12,
                    arabicText = "وَلَقَدْ آتَيْنَا لُقْمَانَ الْحِكْمَةَ أَنِ اشْكُرْ لِلَّهِ ۚ وَمَن يَشْكُرْ فَإِنَّمَا يَشْكُرُ لِنَفْسِهِ ۖ",
                    englishText = "And We had certainly given Luqman wisdom [and said], 'Be grateful to Allah.' And whoever is grateful is grateful for [the benefit of] himself."
                )
            )
        ),
        ThemeTopic(
            name = "Forgiveness (Maghfirah)",
            description = "Verses about divine mercy, seeking repentance, and forgiving others.",
            keyTerms = listOf("forgiveness", "forgive", "merciful", "pardon", "repent", "maghfirah"),
            verses = listOf(
                ThematicVerse(
                    id = "3_133",
                    surahNumber = 3,
                    surahName = "Ali 'Imran",
                    ayahNumber = 133,
                    arabicText = "وَسَارِعُوا إِلَىٰ مَغْفِرَةٍ مِّن رَّبِّكُمْ وَجَنَّةٍ عَرْضُهَا السَّمَاوَاتُ وَالْأَرْضُ أُعِدَّتْ لِلْمُتَّقِينَ",
                    englishText = "And hasten to forgiveness from your Lord and a garden as wide as the heavens and the earth, prepared for the righteous."
                ),
                ThematicVerse(
                    id = "39_53",
                    surahNumber = 39,
                    surahName = "Az-Zumar",
                    ayahNumber = 53,
                    arabicText = "قُلْ يَا عِبَادِيَ الَّذِينَ أَسْرَفُوا عَلَىٰ أَنفُسِهِمْ لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ ۚ إِنَّ اللَّهَ يَغْفِرُ الذُّنُوبَ جَمِيعًا ۚ إِنَّهُ هُوَ الْغَفُورُ الرَّحِيمُ",
                    englishText = "Say, 'O My servants who have transgressed against themselves [by sinning], do not despair of the mercy of Allah. Indeed, Allah forgives all sins. Indeed, it is He who is the Forgiving, the Merciful.'"
                ),
                ThematicVerse(
                    id = "42_37",
                    surahNumber = 42,
                    surahName = "Ash-Shuraa",
                    ayahNumber = 37,
                    arabicText = "وَالَّذِينَ يَجْتَنِبُونَ كَبَائِرَ الْإِثْمِ وَالْفَوَاحِشَ وَإِذَا مَا غَضِبُوا هُمْ يَغْفِرُونَ",
                    englishText = "And those who avoid the major sins and immoralities, and when they are angry, they forgive."
                )
            )
        ),
        ThemeTopic(
            name = "Trust in Allah (Tawakkul)",
            description = "Verses speaking about reliance, trust, and looking to Allah as the ultimate sufficiency.",
            keyTerms = listOf("trust", "rely", "tawakkul", "sufficient", "allah loves"),
            verses = listOf(
                ThematicVerse(
                    id = "65_3",
                    surahNumber = 65,
                    surahName = "At-Talaq",
                    ayahNumber = 3,
                    arabicText = "وَيَرْزُقْهُ مِنْ حَيْثُ لَا يَحْتَسِبُ ۚ وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ ۚ",
                    englishText = "And He will provide for him from where he does not expect. And whoever relies upon Allah - then He is sufficient for him."
                ),
                ThematicVerse(
                    id = "3_159",
                    surahNumber = 3,
                    surahName = "Ali 'Imran",
                    ayahNumber = 159,
                    arabicText = "فَإِذَا عَزَمْتَ فَتَوَكَّلْ عَلَى اللَّهِ ۚ إِنَّ اللَّهَ يُحِبُّ الْمُتَوَكِّلِينَ",
                    englishText = "So when you have decided, then rely upon Allah. Indeed, Allah loves those who rely [upon Him]."
                ),
                ThematicVerse(
                    id = "9_129",
                    surahNumber = 9,
                    surahName = "At-Tawbah",
                    ayahNumber = 129,
                    arabicText = "فَقُلْ حَسْبِيَ اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ ۖ عَلَيْهِ تَوَكَّلْتُ ۖ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
                    englishText = "But if they turn away, say, 'Sufficient for me is Allah; there is no deity except Him. On Him I have relied, and He is the Lord of the Great Throne.'"
                )
            )
        )
    )
}
