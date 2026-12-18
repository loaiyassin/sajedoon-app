package com.sajedoon.app.data

data class DhikrItem(
    val arabic: String,
    val english: String,
    val targetCount: Int,
    var currentCount: Int = 0
)

data class TasbihPhrase(
    val arabic: String,
    val english: String,
    val target: Int
)

object AdhkarData {
    fun morningAdhkar(): List<DhikrItem> = listOf(
        DhikrItem(
            "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
            "We have reached the morning and at this very time unto Allah belongs all sovereignty, and all praise is for Allah. None has the right to be worshipped except Allah alone, without partner.",
            1
        ),
        DhikrItem(
            "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.",
            "O Allah, You are my Lord, none has the right to be worshipped except You. You created me and I am Your servant... forgive me, for none forgives sins except You.",
            1
        ),
        DhikrItem(
            "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
            "In the Name of Allah, with Whose Name nothing on earth or in heaven can cause harm, and He is the All-Hearing, the All-Knowing.",
            3
        ),
        DhikrItem(
            "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا.",
            "I am pleased with Allah as my Lord, with Islam as my religion, and with Muhammad (peace be upon him) as my Prophet.",
            3
        ),
        DhikrItem(
            "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.",
            "Glory is to Allah and praise is to Him.",
            100
        ),
        DhikrItem(
            "اللَّهُمَّ ارْحَمْ وَالِدَيْنَا كَمَا رَبَّوْنَا صِغَارًا.",
            "O Allah, have mercy on our parents as they raised us when we were small.",
            3
        ),
        DhikrItem(
            "اللَّهُمَّ ارْحَمْ مَوْتَانَا وَمَوْتَى الْمُسْلِمِينَ.",
            "O Allah, have mercy on our deceased and all deceased Muslims.",
            3
        )
    )

    fun eveningAdhkar(): List<DhikrItem> = listOf(
        DhikrItem(
            "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
            "We have reached the evening and at this very time unto Allah belongs all sovereignty, and all praise is for Allah. None has the right to be worshipped except Allah alone.",
            1
        ),
        DhikrItem(
            "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.",
            "I seek refuge in the Perfect Words of Allah from the evil of what He has created.",
            3
        ),
        DhikrItem(
            "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
            "In the Name of Allah, with Whose Name nothing on earth or in heaven can cause harm, and He is the All-Hearing, the All-Knowing.",
            3
        ),
        DhikrItem(
            "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ.",
            "O Allah, by Your leave we have reached the evening and by Your leave we have reached the morning, by Your leave we live and die, and unto You is our return.",
            1
        ),
        DhikrItem(
            "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ.",
            "O Allah, send prayers and peace upon our Prophet Muhammad.",
            10
        ),
        DhikrItem(
            "اللَّهُمَّ ارْحَمْ وَالِدَيْنَا كَمَا رَبَّوْنَا صِغَارًا.",
            "O Allah, have mercy on our parents as they raised us when we were small.",
            3
        ),
        DhikrItem(
            "اللَّهُمَّ ارْحَمْ مَوْتَانَا وَمَوْتَى الْمُسْلِمِينَ.",
            "O Allah, have mercy on our deceased and all deceased Muslims.",
            3
        )
    )

    fun afterPrayerAdhkar(): List<DhikrItem> = listOf(
        DhikrItem(
            "أَسْتَغْفِرُ اللَّهَ (ثَلَاثًا) اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ.",
            "I seek the forgiveness of Allah (3 times). O Allah, You are Peace and from You comes peace. Blessed are You, O Possessor of majesty and honor.",
            1
        ),
        DhikrItem(
            "سُبْحَانَ اللَّهِ.",
            "Glory be to Allah.",
            33
        ),
        DhikrItem(
            "الْحَمْدُ لِلَّهِ.",
            "All praise is due to Allah.",
            33
        ),
        DhikrItem(
            "اللَّهُ أَكْبَرُ.",
            "Allah is the Greatest.",
            33
        ),
        DhikrItem(
            "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
            "None has the right to be worshipped except Allah alone, without partner. To Him belongs all sovereignty and praise, and He is over all things omnipotent.",
            1
        )
    )

    val tasbihPhrases = listOf(
        TasbihPhrase("سُبْحَانَ اللَّهِ", "Glory be to Allah", 33),
        TasbihPhrase("الْحَمْدُ لِلَّهِ", "All praise is due to Allah", 33),
        TasbihPhrase("اللَّهُ أَكْبَرُ", "Allah is the Greatest", 33),
        TasbihPhrase("لَا إِلَهَ إِلَّا اللَّهُ", "There is no god worthy of worship except Allah", 100),
        TasbihPhrase("أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ", "I seek forgiveness from Allah the Almighty", 100),
        TasbihPhrase("اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ", "O Allah, send blessings upon Muhammad", 100)
    )
}
