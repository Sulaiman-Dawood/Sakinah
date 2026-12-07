package com.sakinah.app.domain.model

import java.time.LocalDate

enum class DuaSectionGroup(val titleEn: String, val titleAr: String) {
    FEATURED("Featured", "أدعية مختارة"),
    FROM_QURAN("From the Quran", "من القرآن الكريم"),
    FAITH_HEART("Faith and the Heart", "الإيمان والقلب"),
    LIFE_FAMILY("Life and Family", "الحياة والأسرة"),
    HEREAFTER_UMMAH("The Hereafter and the Ummah", "الآخرة والأمة");

    fun localizedTitle(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) titleAr else titleEn
}

data class SupplicationEntry(
    val id: String,
    val arabicText: String,
    val sourceEn: String,
    val sourceAr: String,
    val repeatCount: Int = 1,
    val titleEn: String = "",
    val titleAr: String = ""
) {
    fun localizedSource(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) sourceAr else sourceEn

    fun localizedTitle(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) titleAr else titleEn
}

data class DuaCategory(
    val id: String,
    val group: DuaSectionGroup,
    val titleEn: String,
    val titleAr: String,
    val iconKey: String,
    val items: List<SupplicationEntry>
) {
    fun localizedTitle(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) titleAr else titleEn
}

data class RuqyahCollection(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val iconKey: String,
    val items: List<SupplicationEntry>
) {
    fun localizedTitle(language: AppLanguage): String =
        if (language == AppLanguage.ARABIC) titleAr else titleEn
}

object DuaRuqyahCatalog {

    val duaCategories: List<DuaCategory> = listOf(
        DuaCategory(
            id = "comprehensive",
            group = DuaSectionGroup.FEATURED,
            titleEn = "Comprehensive Supplications",
            titleAr = "جوامع الدعاء",
            iconKey = "heart",
            items = listOf(
                SupplicationEntry(
                    id = "comp_1",
                    arabicText = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
                    sourceEn = "The Quran 2:201",
                    sourceAr = "سورة البقرة ٢:٢٠١"
                ),
                SupplicationEntry(
                    id = "comp_2",
                    arabicText = "اللَّهُمَّ بِعِلْمِكَ الغَيْبَ وَقُدْرَتِكَ عَلَى الْخَلقِ أَحْيِنِي مَا عَلِمْتَ الْحَيَاةَ خَيْراً لِي، وَتَوَفَّنِي إِذَا عَلِمْتَ الْوَفَاةَ خَيْراً لِي، اللَّهُمَّ إِنِّي أَسْأَلُكَ خَشْيَتَكَ فِي الْغَيْبِ وَالشَّهَادَةِ، وَأَسْأَلُكَ كَلِمَةَ الْحَقِّ فِي الرِّضَا وَالْغَضَبِ، وَأَسْأَلُكَ الْقَصْدَ فِي الْغِنَى وَالْفَقْرِ، وَأَسْأَلُكَ نَعِيماً لاَ يَنْفَدُ، وَأَسْأَلُكَ قُرَّةَ عَيْنٍ لاَ تَنْقَطِعُ، وَأَسْأَلُكَ الرِّضَا بَعْدَ الْقَضَاءِ، وَأَسْأَلُكَ بَرْدَ الْعَيْشِ بَعْدَ الْمَوْتِ، وَأَسْأَلُكَ لَذَّةَ النَّظَرِ إِلَى وَجْهِكَ، وَالشَّوْقَ إِلَى لِقائِكَ فِي غَيرِ ضَرَّاءَ مُضِرَّةٍ، وَلاَ فِتْنَةٍ مُضِلَّةٍ، اللَّهُمَّ زَيِّنَّا بِزِينَةِ الْإِيمَانِ، وَاجْعَلْنَا هُدَاةً مُهْتَدِينَ.",
                    sourceEn = "Sunan an-Nasa'i 1305 (Sahih)",
                    sourceAr = "سنن النسائي ١٣٠٥ (صحيح)"
                ),
                SupplicationEntry(
                    id = "comp_3",
                    arabicText = "اللَّهُمَّ اهْدِنِي فِيمَنْ هَدَيْتَ، وَعَافِنِي فِيمَنْ عَافَيْتَ، وَتَوَلَّنِي فِيمَنْ تَوَلَّيْتَ، وَبَارِكْ لِي فِيمَا أَعْطَيْتَ، وَقِنِي شَرَّ مَا قَضَيْتَ؛ فَإِنَّكَ تَقْضِي وَلاَ يُقْضَى عَلَيْكَ، إِنَّهُ لاَ يَذِلُّ مَنْ وَالَيْتَ، وَلَا يَعِزُّ مَنْ عَادَيْتَ، تَبارَكْتَ رَبَّنا وَتَعَالَيْتَ.",
                    sourceEn = "Sunan Abi Dawud 1425 (Sahih)",
                    sourceAr = "سنن أبي داود ١٤٢٥ (صحيح)"
                ),
                SupplicationEntry(
                    id = "comp_4",
                    arabicText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ بِأَنَّ لَكَ الْحَمْدَ لَا إِلَهَ إِلاَّ أَنْتَ وَحْدَكَ لاَ شَرِيكَ لَكَ، الْمَنَّانُ، يَا بَدِيعَ السَّمَوَاتِ وَالْأَرْضِ يَا ذَا الْجَلاَلِ وَالْإِكْرَامِ، يَا حَيُّ يَا قَيُّومُ إِنِّي أَسْأَلُكَ الْجَنَّةَ وَأَعُوذُ بِكَ مِنَ النَّارِ.",
                    sourceEn = "Sunan Abi Dawud 1495 (Sahih)",
                    sourceAr = "سنن أبي داود ١٤٩٥ (صحيح)"
                ),
                SupplicationEntry(
                    id = "comp_5",
                    arabicText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ بِأَنِّي أَشْهَدُ أَنَّكَ أَنْتَ اللَّهُ لاَ إِلَهَ إِلاَّ أَنْتَ الْأَحَدُ الصَّمَدُ الَّذِي لَمْ يَلِدْ وَلَمْ يُولَدْ وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ.",
                    sourceEn = "Sunan Abi Dawud 1493 (Sahih)",
                    sourceAr = "سنن أبي داود ١٤٩٣ (صحيح)"
                ),
                SupplicationEntry(
                    id = "comp_6",
                    arabicText = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ زَوَالِ نِعْمَتِكَ وَتَحَوُّلِ عَافِيَتِكَ وَفُجَاءَةِ نِقْمَتِكَ وَجَمِيعِ سَخَطِكَ",
                    sourceEn = "Sahih Muslim 2739",
                    sourceAr = "صحيح مسلم ٢٧٣٩"
                ),
                SupplicationEntry(
                    id = "comp_7",
                    arabicText = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ جَهْدِ الْبَلَاءِ، وَدَرَكِ الشَّقَاءِ، وَسُوءِ الْقَضَاءِ، وَشَمَاتَةِ الْأَعْدَاءِ.",
                    sourceEn = "Sahih al-Bukhari 6616 · Muslim 2707",
                    sourceAr = "صحيح البخاري ٦٦١٦ · مسلم ٢٧٠٧"
                )
            )
        ),
        DuaCategory(
            id = "quranic_duas",
            group = DuaSectionGroup.FROM_QURAN,
            titleEn = "Quranic Supplications",
            titleAr = "أدعية قرآنية",
            iconKey = "book",
            items = listOf(
                SupplicationEntry(
                    id = "q_1",
                    arabicText = "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً ۚ إِنَّكَ أَنتَ الْوَهَّابُ",
                    sourceEn = "The Quran 3:8",
                    sourceAr = "سورة آل عمران ٣:٨"
                ),
                SupplicationEntry(
                    id = "q_2",
                    arabicText = "رَبَّنَا لَا تُؤَاخِذْنَا إِن نَّسِينَا أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَا إِصْرًا كَمَا حَمَلْتَهُ عَلَى الَّذِينَ مِن قَبْلِنَا ۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِ ۖ وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا ۚ أَنتَ مَوْلَانَا فَانصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ",
                    sourceEn = "The Quran 2:286",
                    sourceAr = "سورة البقرة ٢:٢٨٦"
                ),
                SupplicationEntry(
                    id = "q_3",
                    arabicText = "رَبَّنَا إِنَّنَا آمَنَّا فَاغْفِرْ لَنَا ذُنُوبَنَا وَقِنَا عَذَابَ النَّارِ",
                    sourceEn = "The Quran 3:16",
                    sourceAr = "سورة آل عمران ٣:١٦"
                ),
                SupplicationEntry(
                    id = "q_4",
                    arabicText = "رَبَّنَا اغْفِرْ لَنَا ذُنُوبَنَا وَإِسْرَافَنَا فِي أَمْرِنَا وَثَبِّتْ أَقْدَامَنَا وَانصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ",
                    sourceEn = "The Quran 3:147",
                    sourceAr = "سورة آل عمران ٣:١٤٧"
                ),
                SupplicationEntry(
                    id = "q_5",
                    arabicText = "رَبَّنَا إِنَّنَا سَمِعْنَا مُنَادِيًا يُنَادِي لِلْإِيمَانِ أَنْ آمِنُوا بِرَبِّكُمْ فَآمَنَّا ۚ رَبَّنَا فَاغْفِرْ لَنَا ذُنُوبَنَا وَكَفِّرْ عَنَّا سَيِّئَاتِنَا وَتَوَفَّنَا مَعَ الْأَبْرَارِ",
                    sourceEn = "The Quran 3:193",
                    sourceAr = "سورة آل عمران ٣:١٩٣"
                ),
                SupplicationEntry(
                    id = "q_6",
                    arabicText = "رَبَّنَا وَآتِنَا مَا وَعَدتَّنَا عَلَىٰ رُسُلِكَ وَلَا تُخْزِنَا يَوْمَ الْقِيَامَةِ ۗ إِنَّكَ لَا تُخْلِفُ الْمِيعَادَ",
                    sourceEn = "The Quran 3:194",
                    sourceAr = "سورة آل عمران ٣:١٩٤"
                ),
                SupplicationEntry(
                    id = "q_7",
                    arabicText = "رَبَّنَا آتِنَا مِن لَّدُنكَ رَحْمَةً وَهَيِّئْ لَنَا مِنْ أَمْرِنَا رَشَدًا",
                    sourceEn = "The Quran 18:10",
                    sourceAr = "سورة الكهف ١٨:١٠"
                ),
                SupplicationEntry(
                    id = "q_8",
                    arabicText = "رَبِّ ابْنِ لِي عِندَكَ بَيْتًا فِي الْجَنَّةِ وَنَجِّنِي مِن فِرْعَوْنَ وَعَمَلِهِ وَنَجِّنِي مِنَ الْقَوْمِ الظَّالِمِينَ",
                    sourceEn = "The Quran 66:11",
                    sourceAr = "سورة التحريم ٦٦:١١"
                )
            )
        ),
        DuaCategory(
            id = "prophets_duas",
            group = DuaSectionGroup.FROM_QURAN,
            titleEn = "Supplications of the Prophets",
            titleAr = "أدعية الأنبياء",
            iconKey = "users",
            items = listOf(
                SupplicationEntry(
                    id = "p_1",
                    arabicText = "رَبَّنَا ظَلَمْنَا أَنفُسَنَا وَإِن لَّمْ تَغْفِرْ لَنَا وَتَرْحَمْنَا لَنَكُونَنَّ مِنَ الْخَاسِرِينَ",
                    sourceEn = "The Quran 7:23 (Prophet Adam)",
                    sourceAr = "سورة الأعراف ٧:٢٣ (آدم عليه السلام)"
                ),
                SupplicationEntry(
                    id = "p_2",
                    arabicText = "رَبِّ إِنِّي أَعُوذُ بِكَ أَنْ أَسْأَلَكَ مَا لَيْسَ لِي بِهِ عِلْمٌ ۖ وَإِلَّا تَغْفِرْ لِي وَتَرْحَمْنِي أَكُن مِّنَ الْخَاسِرِينَ",
                    sourceEn = "The Quran 11:47 (Prophet Nuh)",
                    sourceAr = "سورة هود ١١:٤٧ (نوح عليه السلام)"
                ),
                SupplicationEntry(
                    id = "p_3",
                    arabicText = "رَبِّ اجْعَلْنِي مُقِيمَ الصَّلَاةِ وَمِن ذُرِّيَّتِي ۚ رَبَّنَا وَتَقَبَّلْ دُعَاءِ",
                    sourceEn = "The Quran 14:40 (Prophet Ibrahim)",
                    sourceAr = "سورة إبراهيم ١٤:٤٠ (إبراهيم عليه السلام)"
                ),
                SupplicationEntry(
                    id = "p_4",
                    arabicText = "لَا إِلَٰهَ إِلَّا أَنتَ سُبْحَانَكَ إِنِّي كُنتُ مِنَ الظَّالِمِينَ",
                    sourceEn = "The Quran 21:87 (Prophet Yunus)",
                    sourceAr = "سورة الأنبياء ٢١:٨٧ (يونس عليه السلام)"
                ),
                SupplicationEntry(
                    id = "p_5",
                    arabicText = "أَنِّي مَسَّنِيَ الضُّرُّ وَأَنتَ أَرْحَمُ الرَّاحِمِينَ",
                    sourceEn = "The Quran 21:83 (Prophet Ayyub)",
                    sourceAr = "سورة الأنبياء ٢١:٨٣ (أيوب عليه السلام)"
                ),
                SupplicationEntry(
                    id = "p_6",
                    arabicText = "رَبِّ اشْرَحْ لِي صَدْرِي وَيَسِّرْ لِي أَمْرِي وَاحْلُلْ عُقْدَةً مِّن لِّسَانِي يَفْقَهُوا قَوْلِي",
                    sourceEn = "The Quran 20:25-28 (Prophet Musa)",
                    sourceAr = "سورة طه ٢٠:٢٥-٢٨ (موسى عليه السلام)"
                ),
                SupplicationEntry(
                    id = "p_7",
                    arabicText = "رَبِّ لَا تَذَرْنِي فَرْدًا وَأَنتَ خَيْرُ الْوَارِثِينَ",
                    sourceEn = "The Quran 21:89 (Prophet Zakariyya)",
                    sourceAr = "سورة الأنبياء ٢١:٨٩ (زكريا عليه السلام)"
                ),
                SupplicationEntry(
                    id = "p_8",
                    arabicText = "رَبِّ أَوْزِعْنِي أَنْ أَشْكُرَ نِعْمَتَكَ الَّتِي أَنْعَمْتَ عَلَيَّ وَعَلَىٰ وَالِدَيَّ وَأَنْ أَعْمَلَ صَالِحًا تَرْضَاهُ وَأَدْخِلْنِي بِرَحْمَتِكَ فِي عِبَادِكَ الصَّالِحِينَ",
                    sourceEn = "The Quran 27:19 (Prophet Sulayman)",
                    sourceAr = "سورة النمل ٢٧:١٩ (سليمان عليه السلام)"
                ),
                SupplicationEntry(
                    id = "p_9",
                    arabicText = "فَاطِرَ السَّمَاوَاتِ وَالْأَرْضِ أَنتَ وَلِيِّي فِي الدُّنْيَا وَالْآخِرَةِ ۖ تَوَفَّنِي مُسْلِمًا وَأَلْحِقْنِي بِالصَّالِحِينَ",
                    sourceEn = "The Quran 12:101 (Prophet Yusuf)",
                    sourceAr = "سورة يوسف ١٢:١٠١ (يوسف عليه السلام)"
                )
            )
        ),
        DuaCategory(
            id = "guidance",
            group = DuaSectionGroup.FAITH_HEART,
            titleEn = "Guidance and Steadfastness",
            titleAr = "الهداية والثبات",
            iconKey = "compass",
            items = listOf(
                SupplicationEntry(
                    id = "g_1",
                    arabicText = "يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ",
                    sourceEn = "Sunan at-Tirmidhi 3522 (Sahih)",
                    sourceAr = "سنن الترمذي ٣٥٢٢ (صحيح)"
                ),
                SupplicationEntry(
                    id = "g_2",
                    arabicText = "اللَّهُمَّ مُصَرِّفَ الْقُلُوبِ صَرِّفْ قُلُوبَنَا عَلَى طَاعَتِكَ",
                    sourceEn = "Sahih Muslim 2654",
                    sourceAr = "صحيح مسلم ٢٦٥٤"
                ),
                SupplicationEntry(
                    id = "g_3",
                    arabicText = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ أَنْ أُشْرِكَ بِكَ وَأَنَا أَعْلَمُ، وَأَسْتَغْفِرُكَ لِمَا لاَ أَعْلَمُ.",
                    sourceEn = "Al-Adab al-Mufrad 716 (Sahih)",
                    sourceAr = "الأدب المفرد ٧١٦ (صحيح)"
                ),
                SupplicationEntry(
                    id = "g_4",
                    arabicText = "رَبِّ أَدْخِلْنِي مُدْخَلَ صِدْقٍ وَأَخْرِجْنِي مُخْرَجَ صِدْقٍ وَاجْعَل لِّي مِن لَّدُنكَ سُلْطَانًا نَّصِيرًا",
                    sourceEn = "The Quran 17:80",
                    sourceAr = "سورة الإسراء ١٧:٨٠"
                ),
                SupplicationEntry(
                    id = "g_5",
                    arabicText = "رَبَّنَا عَلَيْكَ تَوَكَّلْنَا وَإِلَيْكَ أَنَبْنَا وَإِلَيْكَ الْمَصِيرُ",
                    sourceEn = "The Quran 60:4",
                    sourceAr = "سورة الممتحنة ٦٠:٤"
                )
            )
        ),
        DuaCategory(
            id = "repentance",
            group = DuaSectionGroup.FAITH_HEART,
            titleEn = "Repentance and Forgiveness",
            titleAr = "التوبة والاستغفار",
            iconKey = "refresh",
            items = listOf(
                SupplicationEntry(
                    id = "r_1",
                    arabicText = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي، فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.",
                    sourceEn = "Sahih al-Bukhari 6306 (Sayyid al-Istighfar)",
                    sourceAr = "صحيح البخاري ٦٣٠٦ (سيد الاستغفار)"
                ),
                SupplicationEntry(
                    id = "r_2",
                    arabicText = "اللَّهُمَّ إِنِّي ظَلَمْتُ نَفْسِي ظُلْماً كَثِيراً، وَلاَ يَغْفِرُ الذُّنوبَ إِلاَّ أَنْتَ، فَاغْفِرْ لِي مَغْفِرَةً مِنْ عِنْدِكَ وَارْحَمْنِي، إِنَّكَ أَنْتَ الغَفورُ الرَّحيمُ.",
                    sourceEn = "Sahih al-Bukhari 834 · Muslim 2705",
                    sourceAr = "صحيح البخاري ٨٣٤ · مسلم ٢٧٠٥"
                ),
                SupplicationEntry(
                    id = "r_3",
                    arabicText = "اللَّهُمَّ اغْفِرْ لِي مَا قَدَّمْتُ، وَمَا أَخَّرْتُ، وَمَا أَسْرَرْتُ، وَمَا أَعْلَنْتُ، وَمَا أَسْرَفْتُ، وَمَا أَنْتَ أَعْلَمُ بِهِ مِنِّي. أَنْتَ الْمُقَدِّمُ، وَأَنْتَ الْمُؤَخِّرُ لاَ إِلَهَ إِلاَّ أَنْتَ.",
                    sourceEn = "Sahih Muslim 771",
                    sourceAr = "صحيح مسلم ٧٧١"
                ),
                SupplicationEntry(
                    id = "r_4",
                    arabicText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ يَا اللَّهُ بِأَنَّكَ الْوَاحِدُ الْأَحَدُ الصَّمَدُ الَّذِي لَمْ يَلِدْ وَلَمْ يولَدْ، وَلَمْ يَكنْ لَهُ كُفُواً أَحَدٌ، أَنْ تَغْفِرَ لِي ذُنُوبِي إِنَّكَ أَنْتَ الْغَفُورُ الرَّحِيمُ.",
                    sourceEn = "Sunan an-Nasa'i 1301 (Sahih)",
                    sourceAr = "سنن النسائي ١٣٠١ (صحيح)"
                ),
                SupplicationEntry(
                    id = "r_5",
                    arabicText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ بِرَحْمَتِكَ الَّتِي وَسِعَتْ كُلَّ شَيْءٍ أَنْ تَغْفِرَ لِي.",
                    sourceEn = "Sunan Ibn Majah 1753",
                    sourceAr = "سنن ابن ماجه ١٧٥٣"
                ),
                SupplicationEntry(
                    id = "r_6",
                    arabicText = "رَبِّ اغْفِرْ وَارْحَمْ وَأَنتَ خَيْرُ الرَّاحِمِينَ",
                    sourceEn = "The Quran 23:118",
                    sourceAr = "سورة المؤمنون ٢٣:١١٨"
                )
            )
        ),
        DuaCategory(
            id = "good_character",
            group = DuaSectionGroup.FAITH_HEART,
            titleEn = "Good Character and a Sound Heart",
            titleAr = "حسن الخلق وسلامة القلب",
            iconKey = "heart",
            items = listOf(
                SupplicationEntry(
                    id = "gc_1",
                    arabicText = "اللَّهُمَّ كَمَا حَسَّنْتَ خَلْقِي فَحَسِّنْ خُلُقِي",
                    sourceEn = "Musnad Ahmad 3823 (Sahih)",
                    sourceAr = "مسند أحمد ٣٨٢٣ (صحيح)"
                ),
                SupplicationEntry(
                    id = "gc_2",
                    arabicText = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْبُخْلِ، وَأَعوذُ بِكَ مِنَ الْجُبْنِ، وَأَعُوذُ بِكَ مِنْ أَنْ أُرَدَّ إِلَى أَرْذَلِ الْعُمُرِ، وَأَعُوذُ بِكَ مِنْ فِتْنَةِ الدُّنْيَا وَعَذَابِ الْقَبْرِ.",
                    sourceEn = "Sahih al-Bukhari 2822",
                    sourceAr = "صحيح البخاري ٢٨٢٢"
                ),
                SupplicationEntry(
                    id = "gc_3",
                    arabicText = "اللَّهُمَّ إِنِّي أَعُوذُ بِرِضَاكَ مِنْ سَخَطِكَ، وَبِمُعَافَاتِكَ مِنْ عُقُوبَتِكَ، وَأَعُوذُ بِكَ مِنْكَ، لاَ أُحْصِي ثَنَاءً عَلَيْكَ، أَنْتَ كَمَا أَثْنَيْتَ عَلَى نَفْسِكَ.",
                    sourceEn = "Sahih Muslim 486",
                    sourceAr = "صحيح مسلم ٤٨٦"
                ),
                SupplicationEntry(
                    id = "gc_4",
                    arabicText = "اللَّهُمَّ إِيَّاكَ نعْبُدُ، وَلَكَ نُصَلِّي وَنَسْجُدُ، وَإِلَيْكَ نَسْعَى وَنَحْفِدُ، نَرْجُو رَحْمَتَكَ، وَنَخْشَى عَذَابَكَ، إِنَّ عَذَابَكَ بِالكَافِرِينَ مُلْحَقٌ. اللَّهُمَّ إِنَّا نَسْتَعينُكَ، وَنَسْتَغْفِرُكَ، وَنُثْنِي عَلَيْكَ الْخَيْرَ، وَلاَ نَكْفُرُكَ، وَنُؤْمِنُ بِكَ، وَنَخْضَعُ لَكَ، وَنَخْلَعُ مَنْ يَكْفرُكَ.",
                    sourceEn = "Sunan al-Kubra al-Bayhaqi (Sahih)",
                    sourceAr = "السنن الكبرى للبيهقي (صحيح)"
                )
            )
        ),
        DuaCategory(
            id = "knowledge",
            group = DuaSectionGroup.FAITH_HEART,
            titleEn = "Beneficial Knowledge and Righteous Deeds",
            titleAr = "العلم النافع والعمل الصالح",
            iconKey = "book",
            items = listOf(
                SupplicationEntry(
                    id = "kn_1",
                    arabicText = "رَبِّ زِدْنِي عِلْمًا",
                    sourceEn = "The Quran 20:114",
                    sourceAr = "سورة طه ٢٠:١١٤"
                ),
                SupplicationEntry(
                    id = "kn_2",
                    arabicText = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبادَتِكَ.",
                    sourceEn = "Sunan Abi Dawud 1522 (Sahih)",
                    sourceAr = "سنن أبي داود ١٥٢٢ (صحيح)"
                ),
                SupplicationEntry(
                    id = "kn_3",
                    arabicText = "اللَّهُمَّ لاَ سَهْلَ إِلاَّ مَا جَعَلْتَهُ سَهْلاً، وَأَنْتَ تَجْعَلُ الْحَزْنَ إِذَا شِئْتَ سَهْلاً.",
                    sourceEn = "Sahih Ibn Hibban 974 (Sahih)",
                    sourceAr = "صحيح ابن حبان ٩٧٤ (صحيح)"
                ),
                SupplicationEntry(
                    id = "kn_4",
                    arabicText = "رَبِّ هَبْ لِي حُكْمًا وَأَلْحِقْنِي بِالصَّالِحِينَ وَاجْعَل لِّي لِسَانَ صِدْقٍ فِي الْآخِرِينَ وَاجْعَلْنِي مِن وَرَثَةِ جَنَّةِ النَّعِيمِ",
                    sourceEn = "The Quran 26:83-85",
                    sourceAr = "سورة الشعراء ٢٦:٨٣-٨٥"
                )
            )
        ),
        DuaCategory(
            id = "pardon_wellbeing",
            group = DuaSectionGroup.LIFE_FAMILY,
            titleEn = "Pardon and Wellbeing",
            titleAr = "العفو والعافية",
            iconKey = "shield",
            items = listOf(
                SupplicationEntry(
                    id = "pw_1",
                    arabicText = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنْ عَذَابِ الْقَبْرِ، وَمِنْ عَذَابِ جَهَنَّمَ، وَمِنْ فِتْنَةِ الْمَحْيَا وَالْمَمَاتِ، وَمِنْ شَرِّ فِتْنَةِ الْمَسِيحِ الدَّجَّالِ.",
                    sourceEn = "Sahih Muslim 588",
                    sourceAr = "صحيح مسلم ٥٨٨"
                ),
                SupplicationEntry(
                    id = "pw_2",
                    arabicText = "اللَّهُمَّ إِنِّي أَعوذُ بِكَ مِنْ عَذَابِ الْقَبْرِ، وَأَعوذُ بِكَ مِنْ فِتْنَةِ الْمَسِيحِ الدَّجَّالِ، وَأَعوذُ بِكَ مِنْ فِتْنَةِ الْمَحْيَا وَالْمَمَاتِ. اللَّهُمَّ إِنِّي أَعوذُ بِكَ مِنَ الْمَأْثَمِ وَالْمَغْرَمِ.",
                    sourceEn = "Sahih al-Bukhari 832",
                    sourceAr = "صحيح البخاري ٨٣٢"
                ),
                SupplicationEntry(
                    id = "pw_3",
                    arabicText = "إِنَّا لِلَّهِ وَإِنَّا إِلَيْهِ رَاجِعُونَ، اللَّهُمَّ أْجُرْنِي فِي مُصِيبَتِي، وَأَخْلِفْ لِي خَيْرًا مِنْهَا.",
                    sourceEn = "Sahih Muslim 918",
                    sourceAr = "صحيح مسلم ٩١٨"
                ),
                SupplicationEntry(
                    id = "pw_4",
                    arabicText = "الْحَمْدُ لِلَّهِ الَّذِي بِنِعْمَتِهِ تَتِمُّ الصَّالِحَاتُ",
                    sourceEn = "Sunan Ibn Majah 3803 (Sahih)",
                    sourceAr = "سنن ابن ماجه ٣٨٠٣ (صحيح)"
                )
            )
        ),
        DuaCategory(
            id = "worry_distress",
            group = DuaSectionGroup.LIFE_FAMILY,
            titleEn = "Worry and Distress",
            titleAr = "الهم والكرب",
            iconKey = "heartbeat",
            items = listOf(
                SupplicationEntry(
                    id = "wd_1",
                    arabicText = "اللَّهُمَّ إِنِّي عَبْدُكَ، ابْنُ عَبْدِكَ، ابْنُ أَمَتِكَ، نَاصِيَتِي بِيَدِكَ، مَاضٍ فِيَّ حُكْمُكَ، عَدْلٌ فِيَّ قَضَاؤُكَ، أَسْأَلُكَ بِكُلِّ اسْمٍ هُوَ لَكَ، سَمَّيْتَ بِهِ نَفْسَكَ، أَوْ أَنْزَلْتَهُ فِي كِتَابِكَ، أَوْ عَلَّمْتَهُ أَحَداً مِنْ خَلْقِكَ، أَوِ اسْتَأْثَرْتَ بِهِ فِي عِلْمِ الغَيْبِ عِنْدَكَ، أَنْ تَجْعَلَ القُرْآنَ رَبِيعَ قَلْبِي، وَنُورَ صَدْرِي، وَجَلاَءَ حُزْنِي، وَذَهَابَ هَمِّي.",
                    sourceEn = "Musnad Ahmad 3712 (Sahih)",
                    sourceAr = "مسند أحمد ٣٧١٢ (صحيح)"
                ),
                SupplicationEntry(
                    id = "wd_2",
                    arabicText = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَالْعَجْزِ وَالْكَسَلِ، وَالْبُخْلِ وَالْجُبْنِ، وَضَلَعِ الدَّيْنِ وَغَلَبَةِ الرِّجَالِ.",
                    sourceEn = "Sahih al-Bukhari 6369",
                    sourceAr = "صحيح البخاري ٦٣٦٩"
                ),
                SupplicationEntry(
                    id = "wd_3",
                    arabicText = "لاَ إِلَهَ إِلاَّ اللَّهُ الْعَظِيمُ الْحَلِيمُ، لاَ إِلَهَ إِلاَّ اللَّهُ رَبُّ الْعَرْشِ الْعَظِيمِ، لاَ إِلَهَ إِلاَّ اللَّهُ رَبُّ السَّمَوَاتِ وَرَبُّ الْأَرْضِ وَرَبُّ الْعَرْشِ الْكَرِيمِ.",
                    sourceEn = "Sahih al-Bukhari 6346 · Muslim 2730",
                    sourceAr = "صحيح البخاري ٦٣٤٦ · مسلم ٢٧٣٠"
                ),
                SupplicationEntry(
                    id = "wd_4",
                    arabicText = "اللَّهُمَّ رَحْمَتَكَ أَرْجُو، فَلاَ تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ، وَأَصْلِحْ لِي شَأْنِي كُلَّهُ، لاَ إِلَهَ إِلاَّ أَنْتَ.",
                    sourceEn = "Sunan Abi Dawud 5090 (Hasan)",
                    sourceAr = "سنن أبي داود ٥٠٩٠ (حسن)"
                ),
                SupplicationEntry(
                    id = "wd_5",
                    arabicText = "لاَ إِلَهَ إِلاَّ أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظّالِمِينَ.",
                    sourceEn = "Sunan at-Tirmidhi 3505 (Sahih)",
                    sourceAr = "سنن الترمذي ٣٥٠٥ (صحيح)"
                ),
                SupplicationEntry(
                    id = "wd_6",
                    arabicText = "اللَّهُ اللَّهُ رَبِّي لاَ أُشْرِكُ بِهِ شَيْئاً.",
                    sourceEn = "Sunan Abi Dawud 1525 (Sahih)",
                    sourceAr = "سنن أبي داود ١٥٢٥ (صحيح)"
                )
            )
        ),
        DuaCategory(
            id = "provision_debt",
            group = DuaSectionGroup.LIFE_FAMILY,
            titleEn = "Provision and Debt Relief",
            titleAr = "الرزق وقضاء الدين",
            iconKey = "prayer",
            items = listOf(
                SupplicationEntry(
                    id = "pd_1",
                    arabicText = "اللَّهُمَّ اكْفِنِي بِحَلاَلِكَ عَنْ حَرَامِكَ، وَأَغْنِنِي بِفَضْلِكَ عَمَّنْ سِوَاكَ.",
                    sourceEn = "Sunan at-Tirmidhi 3563 (Hasan)",
                    sourceAr = "سنن الترمذي ٣٥٦٣ (حسن)"
                ),
                SupplicationEntry(
                    id = "pd_2",
                    arabicText = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَالْعَجْزِ وَالْكَسَلِ، وَالْبُخْلِ وَالْجُبْنِ، وَضَلَعِ الدَّيْنِ وَغَلَبَةِ الرِّجَالِ.",
                    sourceEn = "Sahih al-Bukhari 2893",
                    sourceAr = "صحيح البخاري ٢٨٩٣"
                ),
                SupplicationEntry(
                    id = "pd_3",
                    arabicText = "رَبِّ إِنِّي لِمَا أَنزَلْتَ إِلَيَّ مِنْ خَيْرٍ فَقِيرٌ",
                    sourceEn = "The Quran 28:24",
                    sourceAr = "سورة القصص ٢٨:٢٤"
                ),
                SupplicationEntry(
                    id = "pd_4",
                    arabicText = "اللَّهُمَّ صَيِّبًا نَافِعًا",
                    sourceEn = "Sahih al-Bukhari 1032",
                    sourceAr = "صحيح البخاري ١٠٣٢"
                )
            )
        ),
        DuaCategory(
            id = "parents_family",
            group = DuaSectionGroup.LIFE_FAMILY,
            titleEn = "Parents, Family, and Children",
            titleAr = "الوالدان والأهل والذرية",
            iconKey = "users",
            items = listOf(
                SupplicationEntry(
                    id = "pf_1",
                    arabicText = "رَبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا",
                    sourceEn = "The Quran 17:24",
                    sourceAr = "سورة الإسراء ١٧:٢٤"
                ),
                SupplicationEntry(
                    id = "pf_2",
                    arabicText = "رَبَّنَا اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ",
                    sourceEn = "The Quran 14:41",
                    sourceAr = "سورة إبراهيم ١٤:٤١"
                ),
                SupplicationEntry(
                    id = "pf_3",
                    arabicText = "رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ وَاجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا",
                    sourceEn = "The Quran 25:74",
                    sourceAr = "سورة الفرقان ٢٥:٧٤"
                ),
                SupplicationEntry(
                    id = "pf_4",
                    arabicText = "رَبِّ أَوْزِعْنِي أَنْ أَشْكُرَ نِعْمَتَكَ الَّتِي أَنْعَمْتَ عَلَيَّ وَعَلَىٰ وَالِدَيَّ وَأَنْ أَعْمَلَ صَالِحًا تَرْضَاهُ وَأَصْلِحْ لِي فِي ذُرِّيَّتِي ۖ إِنِّي تُبْتُ إِلَيْكَ وَإِنِّي مِنَ الْمُسْلِمِينَ",
                    sourceEn = "The Quran 46:15",
                    sourceAr = "سورة الأحقاف ٤٦:١٥"
                ),
                SupplicationEntry(
                    id = "pf_5",
                    arabicText = "رَبِّ هَبْ لِي مِن لَّدُنكَ ذُرِّيَّةً طَيِّبَةً ۖ إِنَّكَ سَمِيعُ الدُّعَاءِ",
                    sourceEn = "The Quran 3:38",
                    sourceAr = "سورة آل عمران ٣:٣٨"
                )
            )
        ),
        DuaCategory(
            id = "istikhara",
            group = DuaSectionGroup.LIFE_FAMILY,
            titleEn = "Istikhara",
            titleAr = "دعاء الاستخارة",
            iconKey = "compass",
            items = listOf(
                SupplicationEntry(
                    id = "is_1",
                    arabicText = "اللَّهُمَّ إِنِّي أَسْتَخِيرُكَ بِعِلْمِكَ، وَأَسْتَقْدِرُكَ بِقُدْرَتِكَ، وَأَسْأَلُكَ مِنْ فَضْلِكَ الْعَظِيمِ؛ فَإِنَّكَ تَقْدِرُ وَلَا أَقْدِرُ، وَتَعْلَمُ وَلَا أَعْلَمُ، وَأَنْتَ عَلَّامُ الْغُيُوبِ. اللَّهُمَّ إِنْ كُنْتَ تَعْلَمُ أَنَّ هَذَا الْأَمْرَ خَيْرٌ لِي فِي دِينِي وَمَعَاشِي وَعَاقِبَةِ أَمْرِي فَاقْدُرْهُ لِي وَيَسِّرْهُ لِي ثُمَّ بَارِكْ لِي فِيهِ، وَإِنْ كُنْتَ تَعْلَمُ أَنَّ هَذَا الْأَمْرَ شَرٌّ لِي فِي دِينِي وَمَعَاشِي وَعَاقِبَةِ أَمْرِي فَاصْرِفْهُ عَنِّي وَاصْرِفْنِي عَنْهُ، وَاقْدُرْ لِيَ الْخَيْرَ حَيْثُ كَانَ، ثُمَّ أَرْضِنِي بِهِ.",
                    sourceEn = "Sahih al-Bukhari 1162",
                    sourceAr = "صحيح البخاري ١١٦٢"
                )
            )
        ),
        DuaCategory(
            id = "paradise_fire",
            group = DuaSectionGroup.HEREAFTER_UMMAH,
            titleEn = "Paradise and Protection from the Fire",
            titleAr = "الجنة والوقاية من النار",
            iconKey = "shield",
            items = listOf(
                SupplicationEntry(
                    id = "pa_1",
                    arabicText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْجَنَّةَ وَأَعُوذُ بِكَ مِنَ النَّارِ.",
                    sourceEn = "Sunan Abi Dawud 792 (Sahih)",
                    sourceAr = "سنن أبي داود ٧٩٢ (صحيح)"
                ),
                SupplicationEntry(
                    id = "pa_2",
                    arabicText = "رَبَّنَا اصْرِفْ عَنَّا عَذَابَ جَهَنَّمَ ۖ إِنَّ عَذَابَهَا كَانَ غَرَامًا",
                    sourceEn = "The Quran 25:65",
                    sourceAr = "سورة الفرقان ٢٥:٦٥"
                ),
                SupplicationEntry(
                    id = "pa_3",
                    arabicText = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
                    sourceEn = "The Quran 2:201",
                    sourceAr = "سورة البقرة ٢:٢٠١"
                ),
                SupplicationEntry(
                    id = "pa_4",
                    arabicText = "رَبَّنَا أَتْمِمْ لَنَا نُورَنَا وَاغْفِرْ لَنَا ۖ إِنَّكَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
                    sourceEn = "The Quran 66:8",
                    sourceAr = "سورة التحريم ٦٦:٨"
                )
            )
        ),
        DuaCategory(
            id = "muslims_ummah",
            group = DuaSectionGroup.HEREAFTER_UMMAH,
            titleEn = "Supplications for Muslims",
            titleAr = "أدعية للمسلمين",
            iconKey = "users",
            items = listOf(
                SupplicationEntry(
                    id = "um_1",
                    arabicText = "رَبَّنَا اغْفِرْ لَنَا وَلِإِخْوَانِنَا الَّذِينَ سَبَقُونَا بِالْإِيمَانِ وَلَا تَجْعَلْ فِي قُلُوبِنَا غِلًّا لِّلَّذِينَ آمَنُوا رَبَّنَا إِنَّكَ رَءُوفٌ رَّحِيمٌ",
                    sourceEn = "The Quran 59:10",
                    sourceAr = "سورة الحشر ٥٩:١٠"
                ),
                SupplicationEntry(
                    id = "um_2",
                    arabicText = "اللَّهُمَّ اغْفِرْ لَهُ وَارْحَمْهُ، وَعَافِهِ، وَاعْفُ عَنْهُ، وَأَكْرِمْ نُزُلَهُ، وَوَسِّعْ مُدْخَلَهُ، وَاغْسِلْهُ بِالْمَاءِ وَالثَّلْجِ وَالْبَرَدِ، وَنَقِّهِ مِنَ الْخَطَايَا كَمَا نَقَّيْتَ الثَّوْبَ الأَبْيَضَ مِنَ الدَّنَسِ، وَأَبْدِلْهُ دَاراً خَيْراً مِنْ دَارِهِ، وَأَهْلاً خَيْراً مِنْ أَهْلِهِ، وَزَوْجًا خَيْرًا مِنْ زَوْجِهِ، وَأَدْخِلْهُ الْجَنَّةَ، وَأَعِذْهُ مِنْ عَذَابِ الْقَبْرِ وَعَذَابِ النَّارِ.",
                    sourceEn = "Sahih Muslim 963",
                    sourceAr = "صحيح مسلم ٩٦٣"
                ),
                SupplicationEntry(
                    id = "um_3",
                    arabicText = "اللَّهُمَّ اغْفِرْ لِحَيِّنَا وَمَيِّتِنَا، وَشَاهِدِنَا وَغَائِبِنَا، وَصَغِيرِنَا وَكَبيرِنَا، وَذَكَرِنَا وَأُنْثَانَا. اللَّهُمَّ مَنْ أَحْيَيْتَهُ مِنَّا فَأَحْيِهِ عَلَى الْإِسْلاَمِ، وَمَنْ تَوَفَّيْتَهُ مِنَّا فَتَوَفَّهُ عَلَى الإِيمَانِ، اللَّهُمَّ لاَ تَحْرِمْنَا أَجْرَهُ، وَلاَ تُضِلَّنَا بَعْدَهُ.",
                    sourceEn = "Sunan Ibn Majah 1498 (Sahih)",
                    sourceAr = "سنن ابن ماجه ١٤٩٨ (صحيح)"
                ),
                SupplicationEntry(
                    id = "um_4",
                    arabicText = "رَبِّ اغْفِرْ لِي وَلِوَالِدَيَّ وَلِمَن دَخَلَ بَيْتِيَ مُؤْمِنًا وَلِلْمُؤْمِنِينَ وَالْمُؤْمِنَاتِ وَلَا تَزِدِ الظَّالِمِينَ إِلَّا تَبَارًا",
                    sourceEn = "The Quran 71:28",
                    sourceAr = "سورة نوح ٧١:٢٨"
                )
            )
        )
    )

    val ruqyahCollections: List<RuqyahCollection> = listOf(
        RuqyahCollection(
            id = "ruqyah_self",
            titleEn = "Ruqyah for yourself",
            titleAr = "الرقية للنفس",
            iconKey = "shield",
            items = listOf(
                SupplicationEntry(
                    id = "rq_self_1",
                    titleEn = "Surah Al-Fatihah",
                    titleAr = "سورة الفاتحة",
                    arabicText = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ الرَّحْمَٰنِ الرَّحِيمِ مَالِكِ يَوْمِ الدِّينِ إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ",
                    sourceEn = "Surah Al-Fatihah 1:1–7 (Sahih al-Bukhari 5736)",
                    sourceAr = "سورة الفاتحة ١:١-٧ (صحيح البخاري ٥٧٣٦)",
                    repeatCount = 1
                ),
                SupplicationEntry(
                    id = "rq_self_2",
                    titleEn = "Ayat al-Kursi",
                    titleAr = "آية الكرسي",
                    arabicText = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
                    sourceEn = "Surah Al-Baqarah 2:255 (Sahih al-Bukhari 5010)",
                    sourceAr = "سورة البقرة ٢:٢٥٥ (صحيح البخاري ٥٠١٠)",
                    repeatCount = 1
                ),
                SupplicationEntry(
                    id = "rq_self_3",
                    titleEn = "Surah Al-Ikhlas",
                    titleAr = "سورة الإخلاص",
                    arabicText = "قُلْ هُوَ اللَّهُ أَحَدٌ اللَّهُ الصَّمَدُ لَمْ يَلِدْ وَلَمْ يُولَدْ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ",
                    sourceEn = "Surah Al-Ikhlas 112:1–4 (Sahih al-Bukhari 5017)",
                    sourceAr = "سورة الإخلاص ١١٢:١-٤ (صحيح البخاري ٥٠١٧)",
                    repeatCount = 3
                ),
                SupplicationEntry(
                    id = "rq_self_4",
                    titleEn = "Surah Al-Falaq",
                    titleAr = "سورة الفلق",
                    arabicText = "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ مِن شَرِّ مَا خَلَقَ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ",
                    sourceEn = "Surah Al-Falaq 113:1–5 (Sahih al-Bukhari 5017)",
                    sourceAr = "سورة الفلق ١١٣:١-٥ (صحيح البخاري ٥٠١٧)",
                    repeatCount = 3
                ),
                SupplicationEntry(
                    id = "rq_self_5",
                    titleEn = "Surah An-Nas",
                    titleAr = "سورة الناس",
                    arabicText = "قُلْ أَعُوذُ بِرَبِّ النَّاسِ مَلِكِ النَّاسِ إِلَٰهِ النَّاسِ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ مِنَ الْجِنَّةِ وَالنَّاسِ",
                    sourceEn = "Surah An-Nas 114:1–6 (Sahih al-Bukhari 5017)",
                    sourceAr = "سورة الناس ١١٤:١-٦ (صحيح البخاري ٥٠١٧)",
                    repeatCount = 3
                ),
                SupplicationEntry(
                    id = "rq_self_6",
                    titleEn = "Refuge in the Perfect Words of Allah",
                    titleAr = "أعوذ بكلمات الله التامات",
                    arabicText = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
                    sourceEn = "Sahih Muslim 2708 (3 times)",
                    sourceAr = "صحيح مسلم ٢٧٠٨ (ثلاث مرات)",
                    repeatCount = 3
                ),
                SupplicationEntry(
                    id = "rq_self_7",
                    titleEn = "In the Name of Allah Nothing Can Harm",
                    titleAr = "بسم الله الذي لا يضر مع اسمه شيء",
                    arabicText = "بِسْمِ اللَّهِ الَّذِي لاَ يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلاَ فِي السّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
                    sourceEn = "Sunan Abi Dawud 5088 (Sahih · 3 times)",
                    sourceAr = "سنن أبي داود ٥٠٨٨ (صحيح · ثلاث مرات)",
                    repeatCount = 3
                ),
                SupplicationEntry(
                    id = "rq_self_8",
                    titleEn = "Refuge from Wrath and Whisperings",
                    titleAr = "التعوذ من الغضب وهمزات الشياطين",
                    arabicText = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ غَضَبِهِ وَعِقَابِهِ، وَشَرِّ عِبَادِهِ، وَمِنْ هَمَزَاتِ الشَّياطِينِ وَأَنْ يَحْضُرُونِ",
                    sourceEn = "Sunan Abi Dawud 3893 (Hasan)",
                    sourceAr = "سنن أبي داود ٣٨٩٣ (حسن)",
                    repeatCount = 1
                ),
                SupplicationEntry(
                    id = "rq_self_9",
                    titleEn = "Refuge in Allah and His Power",
                    titleAr = "أعوذ بالله وقدرته",
                    arabicText = "أَعُوذُ بِاللَّهِ وَقُدْرَتِهِ مِنْ شَرِّ مَا أَجِدُ وَأُحَاذِرُ",
                    sourceEn = "Sahih Muslim 2202 (7 times)",
                    sourceAr = "صحيح مسلم ٢٢٠٢ (سبع مرات)",
                    repeatCount = 7
                )
            )
        ),
        RuqyahCollection(
            id = "ruqyah_others",
            titleEn = "Ruqyah for others",
            titleAr = "رقية الآخرين",
            iconKey = "users",
            items = listOf(
                SupplicationEntry(
                    id = "rq_oth_1",
                    titleEn = "Remove the Harm, O Lord of Mankind",
                    titleAr = "أذهب الباس رب الناس",
                    arabicText = "أَذْهِبِ الْبَاسَ رَبَّ النَّاسِ، وَاشْفِ أَنْتَ الشَّافِي، لاَ شِفَاءَ إِلاَّ شِفَاؤُكَ، شِفَاءً لاَ يُغَادِرُ سَقَمًا",
                    sourceEn = "Sahih al-Bukhari 5750 · Sahih Muslim 2191",
                    sourceAr = "صحيح البخاري ٥٧٥٠ · صحيح مسلم ٢١٩١",
                    repeatCount = 1
                ),
                SupplicationEntry(
                    id = "rq_oth_2",
                    titleEn = "Jibril's Ruqyah for the Prophet ﷺ",
                    titleAr = "رقية جبريل عليه السلام",
                    arabicText = "بِاسْمِ اللَّهِ أَرْقِيكَ مِنْ كُلِّ شَىْءٍ يُؤْذِيكَ مِنْ شَرِّ كُلِّ نَفْسٍ أَوْ عَيْنِ حَاسِدٍ اللَّهُ يَشْفِيكَ بِاسْمِ اللَّهِ أَرْقِيكَ",
                    sourceEn = "Sahih Muslim 2186 (3 times)",
                    sourceAr = "صحيح مسلم ٢١٨٦ (ثلاث مرات)",
                    repeatCount = 3
                ),
                SupplicationEntry(
                    id = "rq_oth_3",
                    titleEn = "In the Name of Allah Who Cures You",
                    titleAr = "باسم الله يبريك",
                    arabicText = "بِاسْمِ اللَّهِ يُبْرِيكَ وَمِنْ كُلِّ دَاءٍ يَشْفِيكَ وَمِنْ شَرِّ حَاسِدٍ إِذَا حَسَدَ وَشَرِّ كُلِّ ذِي عَيْنٍ",
                    sourceEn = "Sahih Muslim 2185",
                    sourceAr = "صحيح مسلم ٢١٨٥",
                    repeatCount = 1
                ),
                SupplicationEntry(
                    id = "rq_oth_4",
                    titleEn = "Seven Times for Healing",
                    titleAr = "أسأل الله العظيم أن يشفيك",
                    arabicText = "أَسْأَلُ اللَّهَ الْعَظيمَ رَبَّ الْعَرْشِ الْعَظِيمِ أَنْ يَشْفيَكَ",
                    sourceEn = "Sunan Abi Dawud 3106 (Sahih · 7 times)",
                    sourceAr = "سنن أبي داود ٣١٠٦ (صحيح · سبع مرات)",
                    repeatCount = 7
                ),
                SupplicationEntry(
                    id = "rq_oth_5",
                    titleEn = "No Harm, Purification if Allah Wills",
                    titleAr = "لا بأس طهور إن شاء الله",
                    arabicText = "لاَ بأْسَ طَهُورٌ إِنْ شَاءَ اللَّهُ",
                    sourceEn = "Sahih al-Bukhari 3616",
                    sourceAr = "صحيح البخاري ٣٦١٦",
                    repeatCount = 1
                ),
                SupplicationEntry(
                    id = "rq_oth_6",
                    titleEn = "In Your Hand is All Healing",
                    titleAr = "بيدك الشفاء",
                    arabicText = "أَذْهِبِ الْبَاسَ رَبَّ النَّاسِ بِيَدِكَ الشِّفَاءُ لاَ كَاشِفَ لَهُ إِلاَّ أَنْتَ",
                    sourceEn = "Sahih Muslim 2191",
                    sourceAr = "صحيح مسلم ٢١٩١",
                    repeatCount = 1
                )
            )
        ),
        RuqyahCollection(
            id = "ruqyah_child",
            titleEn = "Ruqyah for a child",
            titleAr = "رقية الطفل",
            iconKey = "heart",
            items = listOf(
                SupplicationEntry(
                    id = "rq_ch_1",
                    titleEn = "Prophetic Protection for Children",
                    titleAr = "تحصين الأطفال",
                    arabicText = "أُعِيذُكُمَا بِكَلِمَاتِ اللَّهِ التَّامَّةِ مِنْ كُلِّ شَيْطَانٍ وَهَامَّةٍ، وَمِنْ كُلِّ عَيْنٍ لاَمَّةٍ",
                    sourceEn = "Sahih al-Bukhari 3371",
                    sourceAr = "صحيح البخاري ٣٣٧١",
                    repeatCount = 1
                ),
                SupplicationEntry(
                    id = "rq_ch_2",
                    titleEn = "Seeking Refuge in Allah's Name",
                    titleAr = "بسم الله الذي لا يضر مع اسمه شيء",
                    arabicText = "بِسْمِ اللَّهِ الَّذِي لاَ يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلاَ فِي السّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
                    sourceEn = "Sunan Abi Dawud 5088 (Sahih · 3 times)",
                    sourceAr = "سنن أبي داود ٥٠٨٨ (صحيح · ثلاث مرات)",
                    repeatCount = 3
                ),
                SupplicationEntry(
                    id = "rq_ch_3",
                    titleEn = "Surah Al-Ikhlas",
                    titleAr = "سورة الإخلاص",
                    arabicText = "قُلْ هُوَ اللَّهُ أَحَدٌ اللَّهُ الصَّمَدُ لَمْ يَلِدْ وَلَمْ يُولَدْ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ",
                    sourceEn = "Surah Al-Ikhlas 112:1–4 (3 times)",
                    sourceAr = "سورة الإخلاص ١١٢:١-٤ (ثلاث مرات)",
                    repeatCount = 3
                ),
                SupplicationEntry(
                    id = "rq_ch_4",
                    titleEn = "Surah Al-Falaq",
                    titleAr = "سورة الفلق",
                    arabicText = "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ مِن شَرِّ مَا خَلَقَ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ",
                    sourceEn = "Surah Al-Falaq 113:1–5 (3 times)",
                    sourceAr = "سورة الفلق ١١٣:١-٥ (ثلاث مرات)",
                    repeatCount = 3
                ),
                SupplicationEntry(
                    id = "rq_ch_5",
                    titleEn = "Surah An-Nas",
                    titleAr = "سورة الناس",
                    arabicText = "قُلْ أَعُوذُ بِرَبِّ النَّاسِ مَلِكِ النَّاسِ إِلَٰهِ النَّاسِ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ مِنَ الْجِنَّةِ وَالنَّاسِ",
                    sourceEn = "Surah An-Nas 114:1–6 (3 times)",
                    sourceAr = "سورة الناس ١١٤:١-٦ (ثلاث مرات)",
                    repeatCount = 3
                )
            )
        ),
        RuqyahCollection(
            id = "ruqyah_pain",
            titleEn = "Remembrance for pain",
            titleAr = "أذكار الألم والوجع",
            iconKey = "heartbeat",
            items = listOf(
                SupplicationEntry(
                    id = "rq_pain_1",
                    titleEn = "Place Hand on Area of Pain — Bismillah",
                    titleAr = "وضع اليد على موضع الألم (بسم الله)",
                    arabicText = "بِسْمِ اللَّهِ",
                    sourceEn = "Sahih Muslim 2202 (3 times)",
                    sourceAr = "صحيح مسلم ٢٢٠٢ (ثلاث مرات)",
                    repeatCount = 3
                ),
                SupplicationEntry(
                    id = "rq_pain_2",
                    titleEn = "Refuge in Allah and His Power",
                    titleAr = "أعوذ بالله وقدرته من شر ما أجد وأحاذر",
                    arabicText = "أَعُوذُ بِاللَّهِ وَقُدْرَتِهِ مِنْ شَرِّ مَا أَجِدُ وَأُحَاذِرُ",
                    sourceEn = "Sahih Muslim 2202 (7 times)",
                    sourceAr = "صحيح مسلم ٢٢٠٢ (سبع مرات)",
                    repeatCount = 7
                ),
                SupplicationEntry(
                    id = "rq_pain_3",
                    titleEn = "Remove the Harm, O Lord of Mankind",
                    titleAr = "أذهب الباس رب الناس",
                    arabicText = "أَذْهِبِ الْبَاسَ رَبَّ النَّاسِ، وَاشْفِ أَنْتَ الشَّافِي، لاَ شِفَاءَ إِلاَّ شِفَاؤُكَ، شِفَاءً لاَ يُغَادِرُ سَقَمًا",
                    sourceEn = "Sahih al-Bukhari 5750",
                    sourceAr = "صحيح البخاري ٥٧٥٠",
                    repeatCount = 1
                ),
                SupplicationEntry(
                    id = "rq_pain_4",
                    titleEn = "Healing by the Permission of Our Lord",
                    titleAr = "يشفى سقيمنا بإذن ربنا",
                    arabicText = "تُرْبَةُ أَرْضِنَا، وَرِيقَةُ بَعْضِنَا، يُشْفَى سَقِيمُنَا، بِإِذْنِ رَبِّنَا",
                    sourceEn = "Sahih al-Bukhari 5746",
                    sourceAr = "صحيح البخاري ٥٧٤٦",
                    repeatCount = 1
                ),
                SupplicationEntry(
                    id = "rq_pain_5",
                    titleEn = "Prophet Ayyub's Supplication",
                    titleAr = "دعاء أيوب عليه السلام",
                    arabicText = "وَأَيُّوبَ إِذْ نَادَىٰ رَبَّهُ أَنِّي مَسَّنِيَ الضُّرُّ وَأَنتَ أَرْحَمُ الرَّاحِمِينَ",
                    sourceEn = "Surah Al-Anbiya 21:83",
                    sourceAr = "سورة الأنبياء ٢١:٨٣",
                    repeatCount = 1
                )
            )
        ),
        RuqyahCollection(
            id = "ruqyah_verses_duas",
            titleEn = "Verses and duas",
            titleAr = "آيات وأدعية الرقية",
            iconKey = "book",
            items = listOf(
                SupplicationEntry(
                    id = "rq_vd_1",
                    titleEn = "Last Two Verses of Al-Baqarah",
                    titleAr = "خواتيم سورة البقرة",
                    arabicText = "آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ وَالْمُؤْمِنُونَ ۚ كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ لَا نُفَرِّقُ بَيْنَ أَحَدٍ مِّن رُّسُلِهِ ۚ وَقَالُوا سَمِعْنَا وَأَطَعْنَا ۖ غُفْرَانَكَ رَبَّنَا وَإِلَيْكَ الْمَصِيرُ لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا اكْتَسَبَتْ ۗ رَبَّنَا لَا تُؤَاخِذْنَا إِن نَّسِينَا أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَا إِصْرًا كَمَا حَمَلْتَهُ عَلَى الَّذِينَ مِن قَبْلِنَا ۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِ ۖ وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا ۚ أَنتَ مَوْلَانَا فَانصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ",
                    sourceEn = "Surah Al-Baqarah 2:285–286 (Sahih al-Bukhari 5009)",
                    sourceAr = "سورة البقرة ٢:٢٨٥-٢٨٦ (صحيح البخاري ٥٠٠٩)",
                    repeatCount = 1
                ),
                SupplicationEntry(
                    id = "rq_vd_2",
                    titleEn = "Healing and Mercy for the Believers",
                    titleAr = "شفاء ورحمة للمؤمنين",
                    arabicText = "وَنُنَزِّلُ مِنَ الْقُرْآنِ مَا هُوَ شِفَاءٌ وَرَحْمَةٌ لِّلْمُؤْمِنِينَ ۙ وَلَا يَزِيدُ الظَّالِمِينَ إِلَّا خَسَارًا",
                    sourceEn = "Surah Al-Isra 17:82",
                    sourceAr = "سورة الإسراء ١٧:٨٢",
                    repeatCount = 1
                ),
                SupplicationEntry(
                    id = "rq_vd_3",
                    titleEn = "Healing for What Is in the Breasts",
                    titleAr = "شفاء لما في الصدور",
                    arabicText = "يَا أَيُّهَا النَّاسُ قَدْ جَاءَتْكُم مَّوْعِظَةٌ مِّن رَّبِّكُمْ وَشِفَاءٌ لِّمَا فِي الصُّدُورِ وَهُدًى وَرَحْمَةٌ لِّلْمُؤْمِنِينَ",
                    sourceEn = "Surah Yunus 10:57",
                    sourceAr = "سورة يونس ١٠:٥٧",
                    repeatCount = 1
                ),
                SupplicationEntry(
                    id = "rq_vd_4",
                    titleEn = "Guidance and Healing",
                    titleAr = "هدى وشفاء",
                    arabicText = "وَلَوْ جَعَلْنَاهُ قُرْآنًا أَعْجَمِيًّا لَّقَالُوا لَوْلَا فُصِّلَتْ آيَاتُهُ ۖ أَأَعْجَمِيٌّ وَعَرَبِيٌّ ۗ قُلْ هُوَ لِلَّذِينَ آمَنُوا هُدًى وَشِفَاءٌ ۖ وَالَّذِينَ لَا يُؤْمِنُونَ فِي آذَانِهِمْ وَقْرٌ وَهُوَ عَلَيْهِمْ عَمًى ۚ أُولَٰئِكَ يُنَادَوْنَ مِن مَّكَانٍ بَعِيدٍ",
                    sourceEn = "Surah Fussilat 41:44",
                    sourceAr = "سورة فصلت ٤١:٤٤",
                    repeatCount = 1
                ),
                SupplicationEntry(
                    id = "rq_vd_5",
                    titleEn = "And When I Am Ill, It Is He Who Cures Me",
                    titleAr = "وإذا مرضت فهو يشفين",
                    arabicText = "وَإِذَا مَرِضْتُ فَهُوَ يَشْفِينِ",
                    sourceEn = "Surah Ash-Shu'ara 26:80",
                    sourceAr = "سورة الشعراء ٢٦:٨٠",
                    repeatCount = 1
                ),
                SupplicationEntry(
                    id = "rq_vd_6",
                    titleEn = "Heal the Breasts of a Believing People",
                    titleAr = "ويشف صدور قوم مؤمنين",
                    arabicText = "قَاتِلُوهُمْ يُعَذِّبْهُمُ اللَّهُ بِأَيْدِيكُمْ وَيُخْزِهِمْ وَيَنصُرْكُمْ عَلَيْهِمْ وَيَشْفِ صُدُورَ قَوْمٍ مُّؤْمِنِينَ",
                    sourceEn = "Surah At-Tawbah 9:14",
                    sourceAr = "سورة التوبة ٩:١٤",
                    repeatCount = 1
                ),
                SupplicationEntry(
                    id = "rq_vd_7",
                    titleEn = "Sufficient for Us Is Allah",
                    titleAr = "حسبنا الله ونعم الوكيل",
                    arabicText = "الَّذِينَ قَالَ لَهُمُ النَّاسُ إِنَّ النَّاسَ قَدْ جَمَعُوا لَكُمْ فَاخْشَوْهُمْ فَزَادَهُمْ إِيمَانًا وَقَالُوا حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ",
                    sourceEn = "Surah Ali 'Imran 3:173",
                    sourceAr = "سورة آل عمران ٣:١٧٣",
                    repeatCount = 1
                ),
                SupplicationEntry(
                    id = "rq_vd_8",
                    titleEn = "Protection from Rebellious Devils",
                    titleAr = "رد كيد مردة الشياطين",
                    arabicText = "أَعُوذُ بكَلِمَاتِ اللَّهِ التَّامَّاتِ الَّتِي لاَ يُجَاوِزُهُنَّ بَرٌّ وَلاَ فَاجِرٌ: مِنْ شَرِّ مَا خَلَقَ، وَبَرَأَ وَذَرَأَ، وَمِنْ شَرِّ مَا يَنْزِلُ مِنَ السَّمَاءِ، وَمِنْ شَرِّ مَا يَعْرُجُ فيهَا، وَمِنْ شَرِّ مَا ذَرَأَ فِي الْأَرْضِ، وَمِنْ شَرِّ مَا يَخْرُجُ مِنْهَا، وَمِنْ شَرِّ فِتَنِ اللَّيْلِ وَالنَّهَارِ، وَمِنْ شَرِّ كُلِّ طَارِقٍ إِلاَّ طَارِقاً يَطْرُقُ بِخَيْرٍ يَا رَحْمَنُ",
                    sourceEn = "Musnad Ahmad 15461 · Hisn al-Muslim",
                    sourceAr = "مسند أحمد ١٥٤٦١ · حصن المسلم",
                    repeatCount = 1
                )
            )
        )
    )

    val dailyFeaturedDuas: List<SupplicationEntry> = listOf(
        SupplicationEntry(
            id = "daily_1",
            arabicText = "رَبِّ ابْنِ لِي عِنْدَكَ بَيْتًا فِي الْجَنَّةِ، وَنَجِّنِي مِنْ فِرْعَوْنَ وَعَمَلِهِ، وَنَجِّنِي مِنَ الْقَوْمِ الظَّالِمِينَ.",
            sourceEn = "The Quran 66:11",
            sourceAr = "سورة التحريم ٦٦:١١"
        ),
        SupplicationEntry(
            id = "daily_2",
            arabicText = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ.",
            sourceEn = "The Quran 2:201",
            sourceAr = "سورة البقرة ٢:٢٠١"
        ),
        SupplicationEntry(
            id = "daily_3",
            arabicText = "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِنْ لَدُنْكَ رَحْمَةً إِنَّكَ أَنْتَ الْوَهَّابُ.",
            sourceEn = "The Quran 3:8",
            sourceAr = "سورة آل عمران ٣:٨"
        ),
        SupplicationEntry(
            id = "daily_4",
            arabicText = "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ.",
            sourceEn = "The Quran 21:87",
            sourceAr = "سورة الأنبياء ٢١:٨٧"
        ),
        SupplicationEntry(
            id = "daily_5",
            arabicText = "رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ وَاجْعَلْنَا لِلْمُتَّقِينَ إِمَامًا.",
            sourceEn = "The Quran 25:74",
            sourceAr = "سورة الفرقان ٢٥:٧٤"
        )
    )

    fun dailyDuaFor(date: LocalDate): SupplicationEntry {
        val idx = ((date.dayOfYear - 1) % dailyFeaturedDuas.size + dailyFeaturedDuas.size) % dailyFeaturedDuas.size
        return dailyFeaturedDuas[idx]
    }
}
