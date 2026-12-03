package com.example.data.repository

data class KhairPartner(
    val id: String,
    val name: String,
    val category: String, // "Mosques", "Charity", "Orphans", "Food", "Water", "Education", "Quran", "Medical", "Emergency"
    val categoryLabel: String,
    val logoResName: String,
    val shortDescription: String,
    val fullMission: String,
    val websiteUrl: String,
    val donationUrl: String,
    val location: String,
    val activeProjects: List<String>,
    val transparencyScore: String = "100% Verifikuar",
    val contactEmail: String,
    val contactPhone: String,
    val socialLinks: Map<String, String> = emptyMap()
)

class KhairPartnersRepository {

    fun getPartners(): List<KhairPartner> {
        return listOf(
            KhairPartner(
                id = "partner_1",
                name = "Shoqata Bamirëse 'Bereqeti'",
                category = "Charity",
                categoryLabel = "Bamirësi & Ndihma Ushqimore",
                logoResName = "ic_bereqeti",
                shortDescription = "Ndihma direkte për familjet në nevojë, jetimët dhe pako ushqimore gjatë tërë vitit.",
                fullMission = "Shoqata Bereqeti vepron me përkushtim në Kosovë dhe rajon për të shpërndarë pako ushqimore, veshmbathje, ndihma për shtëpi dhe përkujdesje për jetimët sipas udhëzimeve islame.",
                websiteUrl = "https://bereqeti.org",
                donationUrl = "https://bereqeti.org/dhuroni",
                location = "Prishtinë, Kosovë",
                activeProjects = listOf("Pako Ushqimore për Ramazan", "Sponsorizimi i Jetimëve", "Ndërtimi i Shtëpive për Skamnorë", "Puset e Ujit në Afrikë"),
                transparencyScore = "100% E Verifikuar",
                contactEmail = "info@bereqeti.org",
                contactPhone = "+383 38 224 555",
                socialLinks = mapOf("Facebook" to "https://facebook.com/bereqeti", "Instagram" to "https://instagram.com/bereqeti")
            ),
            KhairPartner(
                id = "partner_2",
                name = "Fondacioni 'Puset e Jetës'",
                category = "Water",
                categoryLabel = "Ujë i Pijshëm & Puset",
                logoResName = "ic_water_wells",
                shortDescription = "Hapja e puseve të ujit të pijshëm në fshatrat pa ujë në Afrikë dhe Azi.",
                fullMission = "Sigurimi i ujit të pastër të pijshëm si Sadaka Xharije për marrësit e donacioneve në zonat më të thara gjeografike.",
                websiteUrl = "https://pusetejetes.org",
                donationUrl = "https://pusetejetes.org/dhuro",
                location = "Tiranë, Shqipëri",
                activeProjects = listOf("Pusi i Ujit me Emër Familjar", "Sistemet me Energji Diellore për Ujë", "Puset në Çad dhe Niger"),
                transparencyScore = "Video & Foto me Emrin e Donatorit",
                contactEmail = "kontakti@pusetejetes.org",
                contactPhone = "+355 69 123 4567",
                socialLinks = mapOf("Instagram" to "https://instagram.com/pusetejetes")
            ),
            KhairPartner(
                id = "partner_3",
                name = "Projekti 'Ruajtësit e Kur'anit'",
                category = "Quran",
                categoryLabel = "Mësimi & Shpërndarja e Kur'anit",
                logoResName = "ic_quran_project",
                shortDescription = "Sponsorizimi i nxënësve të Hifzit dhe botimi i Kur'aneve me përkthim në shqip.",
                fullMission = "Mbeshtetja e qendrave të hifzit në Shqipëri, Kosovë e Luginë, si dhe shpërndarja falas e Kur'anit me përkthim shqip tek të rinjtë.",
                websiteUrl = "https://quran-shqip.org",
                donationUrl = "https://quran-shqip.org/dhuro",
                location = "Shkup, Maqedoni e Veriut",
                activeProjects = listOf("Bursa për Hafizët e Rinj", "Shtypja e Kur'anit me Transliterim & Përkthim", "Platforma Online e Hifzit"),
                transparencyScore = "Verifikim i Plotë Financiar",
                contactEmail = "hifz@quran-shqip.org",
                contactPhone = "+389 70 999 888",
                socialLinks = mapOf("Facebook" to "https://facebook.com/hifzishqip")
            ),
            KhairPartner(
                id = "partner_4",
                name = "Këshilli i Xhamisë së Madhe",
                category = "Mosques",
                categoryLabel = "Mirëmbajtja & Ndërtimi i Xhamive",
                logoResName = "ic_mosque_build",
                shortDescription = "Fondet për renovimin, ngrohjen dhe mirëmbajtjen e xhamive lokale.",
                fullMission = "Përkujdesja për shtëpitë e Allahut, renovimi i tepihëve, sistemeve të zërimit dhe ngrohjes për besimtarët.",
                websiteUrl = "https://xhamite-shqiptare.org",
                donationUrl = "https://xhamite-shqiptare.org/dhuro",
                location = "Prishtinë / Tiranë",
                activeProjects = listOf("Instalimi i Paneleve Solare në Xhami", "Sistemet e Zërimit Profesional", "Ngrohja Nën dysheme"),
                transparencyScore = "100% Verifikuar",
                contactEmail = "xhamia@shqip.org",
                contactPhone = "+383 44 111 222"
            )
        )
    }
}
