package com.sajedoon.app.data

data class CityInfo(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val lat: Double,
    val lon: Double,
    val tzId: String
)

object CitiesData {
    val cities = listOf(
        CityInfo("khartoum", "الخرطوم، السودان", "Khartoum, Sudan", 15.5007, 32.5599, "Africa/Khartoum"),
        CityInfo("omdurman", "أم درمان، السودان", "Omdurman, Sudan", 15.6445, 32.4777, "Africa/Khartoum"),
        CityInfo("port_sudan", "بورتسودان، السودان", "Port Sudan, Sudan", 19.6158, 37.2164, "Africa/Khartoum"),
        CityInfo("wad_madani", "ود مدني، السودان", "Wad Madani, Sudan", 14.4012, 33.5199, "Africa/Khartoum"),
        CityInfo("makkah", "مكة المكرمة، السعودية", "Makkah, Saudi Arabia", 21.4225, 39.8262, "Asia/Riyadh"),
        CityInfo("madinah", "المدينة المنورة، السعودية", "Madinah, Saudi Arabia", 24.4672, 39.6111, "Asia/Riyadh"),
        CityInfo("riyadh", "الرياض، السعودية", "Riyadh, Saudi Arabia", 24.7136, 46.6753, "Asia/Riyadh"),
        CityInfo("jeddah", "جدة، السعودية", "Jeddah, Saudi Arabia", 21.4858, 39.1925, "Asia/Riyadh"),
        CityInfo("dammam", "الدمام، السعودية", "Dammam, Saudi Arabia", 26.4207, 50.0888, "Asia/Riyadh"),
        CityInfo("cairo", "القاهرة، مصر", "Cairo, Egypt", 30.0444, 31.2357, "Africa/Cairo"),
        CityInfo("alexandria", "الإسكندرية، مصر", "Alexandria, Egypt", 31.2001, 29.9187, "Africa/Cairo"),
        CityInfo("dubai", "دبي، الإمارات", "Dubai, UAE", 25.2048, 55.2708, "Asia/Dubai"),
        CityInfo("abudhabi", "أبوظبي، الإمارات", "Abu Dhabi, UAE", 24.4539, 54.3773, "Asia/Dubai"),
        CityInfo("doha", "الدوحة، قطر", "Doha, Qatar", 25.2854, 51.5310, "Asia/Qatar"),
        CityInfo("kuwait", "الكويت", "Kuwait City, Kuwait", 29.3759, 47.9774, "Asia/Kuwait"),
        CityInfo("manama", "المنامة، البحرين", "Manama, Bahrain", 26.2285, 50.5860, "Asia/Bahrain"),
        CityInfo("muscat", "مسقط، عُمان", "Muscat, Oman", 23.5880, 58.3829, "Asia/Muscat"),
        CityInfo("amman", "عمّان، الأردن", "Amman, Jordan", 31.9454, 35.9284, "Asia/Amman"),
        CityInfo("jerusalem", "القدس، فلسطين", "Jerusalem, Palestine", 31.7683, 35.2137, "Asia/Jerusalem"),
        CityInfo("baghdad", "بغداد، العراق", "Baghdad, Iraq", 33.3152, 44.3661, "Asia/Baghdad"),
        CityInfo("damascus", "دمشق، سوريا", "Damascus, Syria", 33.5138, 36.2765, "Asia/Damascus"),
        CityInfo("beirut", "بيروت، لبنان", "Beirut, Lebanon", 33.8938, 35.5018, "Asia/Beirut"),
        CityInfo("sanaa", "صنعاء، اليمن", "Sanaa, Yemen", 15.3694, 44.1910, "Asia/Aden"),
        CityInfo("tripoli", "طرابلس، ليبيا", "Tripoli, Libya", 32.8872, 13.1913, "Africa/Tripoli"),
        CityInfo("tunis", "تونس", "Tunis, Tunisia", 36.8065, 10.1815, "Africa/Tunis"),
        CityInfo("algiers", "الجزائر", "Algiers, Algeria", 36.7538, 3.0588, "Africa/Algiers"),
        CityInfo("rabat", "الرباط، المغرب", "Rabat, Morocco", 34.0209, -6.8416, "Africa/Casablanca"),
        CityInfo("casablanca", "الدار البيضاء، المغرب", "Casablanca, Morocco", 33.5731, -7.5898, "Africa/Casablanca"),
        CityInfo("nouakchott", "نواكشوط، موريتانيا", "Nouakchott, Mauritania", 18.0735, -15.9582, "Africa/Nouakchott"),
        CityInfo("istanbul", "إسطنبول، تركيا", "Istanbul, Turkey", 41.0082, 28.9784, "Europe/Istanbul"),
        CityInfo("kuala_lumpur", "كوالالمبور، ماليزيا", "Kuala Lumpur, Malaysia", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        CityInfo("jakarta", "جاكرتا، إندونيسيا", "Jakarta, Indonesia", -6.2088, 106.8456, "Asia/Jakarta"),
        CityInfo("karachi", "كراتشي، باكستان", "Karachi, Pakistan", 24.8607, 67.0011, "Asia/Karachi"),
        CityInfo("london", "لندن، بريطانيا", "London, UK", 51.5074, -0.1278, "Europe/London"),
        CityInfo("paris", "باريس، فرنسا", "Paris, France", 48.8566, 2.3522, "Europe/Paris"),
        CityInfo("new_york", "نيويورك، أمريكا", "New York, USA", 40.7128, -74.0060, "America/New_York"),
        CityInfo("toronto", "تورونتو، كندا", "Toronto, Canada", 43.6532, -79.3832, "America/Toronto")
    )
}
