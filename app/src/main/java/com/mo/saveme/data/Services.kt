package com.mo.saveme.data

/**
 * A kind of help the user can ask for. Each type knows how to find the matching
 * places in OpenStreetMap (Overpass) and which emergency number to dial.
 */
data class ServiceType(
    val id: String,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val overpassSelectors: List<String>,
    val emergencyNumber: String? = null,
    val brandMatch: List<String> = emptyList()
)

object Services {

    val fire = ServiceType(
        id = "fire",
        title = "مطافئ",
        subtitle = "أقرب مركز إطفاء",
        emoji = "🚒",
        overpassSelectors = listOf(
            "node[\"amenity\"=\"fire_station\"]",
            "way[\"amenity\"=\"fire_station\"]"
        ),
        emergencyNumber = "180"
    )

    val hospital = ServiceType(
        id = "hospital",
        title = "مستشفى",
        subtitle = "أقرب مستشفى أو عيادة",
        emoji = "🏥",
        overpassSelectors = listOf(
            "node[\"amenity\"=\"hospital\"]",
            "way[\"amenity\"=\"hospital\"]",
            "node[\"amenity\"=\"clinic\"]",
            "node[\"amenity\"=\"doctors\"]"
        ),
        emergencyNumber = "123"
    )

    val police = ServiceType(
        id = "police",
        title = "شرطة",
        subtitle = "أقرب قسم شرطة",
        emoji = "🚓",
        overpassSelectors = listOf(
            "node[\"amenity\"=\"police\"]",
            "way[\"amenity\"=\"police\"]"
        ),
        emergencyNumber = "122"
    )

    val government = ServiceType(
        id = "government",
        title = "حكومة",
        subtitle = "مصلحة أو مكتب حكومي",
        emoji = "🏛️",
        overpassSelectors = listOf(
            "node[\"office\"=\"government\"]",
            "way[\"office\"=\"government\"]",
            "node[\"amenity\"=\"townhall\"]",
            "way[\"amenity\"=\"townhall\"]",
            "node[\"amenity\"=\"public_building\"]"
        )
    )

    val networkAny = ServiceType(
        id = "network",
        title = "خدمة الإنترنت",
        subtitle = "أقرب مركز لأي شبكة",
        emoji = "📶",
        overpassSelectors = listOf(
            "node[\"shop\"=\"mobile_phone\"]",
            "way[\"shop\"=\"mobile_phone\"]",
            "node[\"shop\"=\"telecommunication\"]",
            "way[\"shop\"=\"telecommunication\"]",
            "node[\"office\"=\"telecommunication\"]"
        )
    )

    val vodafone = ServiceType(
        id = "network_vodafone",
        title = "فودافون",
        subtitle = "مركز خدمة فودافون",
        emoji = "🔴",
        overpassSelectors = networkAny.overpassSelectors,
        brandMatch = listOf("vodafone", "فودافون", "vodafone egypt")
    )

    val orange = ServiceType(
        id = "network_orange",
        title = "أورنج",
        subtitle = "مركز خدمة أورنج",
        emoji = "🟠",
        overpassSelectors = networkAny.overpassSelectors,
        brandMatch = listOf("orange", "اورنج", "أورنج", "orange egypt")
    )

    val etisalat = ServiceType(
        id = "network_etisalat",
        title = "اتصالات",
        subtitle = "مركز خدمة اتصالات",
        emoji = "🟢",
        overpassSelectors = networkAny.overpassSelectors,
        brandMatch = listOf("etisalat", "اتصالات", "e&", "etisalat egypt")
    )

    val we = ServiceType(
        id = "network_we",
        title = "WE",
        subtitle = "مركز خدمة WE",
        emoji = "🟣",
        overpassSelectors = networkAny.overpassSelectors,
        brandMatch = listOf("we ", "te data", "telecom egypt", "المصرية للاتصالات", "we egypt")
    )

    /** Order used on the home grid. */
    val main: List<ServiceType> = listOf(fire, hospital, police, government, networkAny)

    val networks: List<ServiceType> = listOf(vodafone, orange, etisalat, we)

    val all: List<ServiceType> = main + networks

    fun byId(id: String?): ServiceType? = all.firstOrNull { it.id == id }

    /** Emergency numbers shown at the top of every screen. */
    val emergencyNumbers: List<Triple<String, String, String>> = listOf(
        Triple("الإسعاف", "123", "🚑"),
        Triple("المطافئ", "180", "🚒"),
        Triple("الشرطة", "122", "🚓")
    )
}
