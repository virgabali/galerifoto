package com.example.data

import android.content.IntentSender
import android.net.Uri

enum class ThemeMode(val labelEn: String, val labelId: String) {
    LIGHT("Slate Navy & Cream (Default)", "Navy & Krem (Utama)"),
    DARK("Midnight Navy & Gold (Dark)", "Navy & Emas (Gelap)"),
    SYSTEM("Classic Auto (System)", "Otomatis (Ikuti Sistem)"),
    ANDROID_17("Android 17 Expressive", "Tema Android 17"),
    IOS("iOS Rounded", "Tema iOS"),
    ANIME_2D("2D Anime Cartoon", "Tema 2D Anime"),
}

enum class LanguageMode(val label: String) {
    SYSTEM("System Default / Otomatis"),
    INDONESIAN("Bahasa Indonesia"),
    ENGLISH("English"),
}

enum class ExportFormat(val label: String, val mimeType: String, val extension: String) {
    JPEG("JPEG (High Quality)", "image/jpeg", "jpg"),
    PNG_LOSSLESS("PNG (Lossless / Rounded)", "image/png", "png"),
}

enum class JpegQuality(val percent: Int, val labelEn: String, val labelId: String, val detailEn: String, val detailId: String) {
    Q_85(85, "85%", "85%", "Compact file size", "Ukuran file hemat"),
    Q_90(90, "90%", "90%", "Balanced quality & size", "Kualitas & ukuran seimbang"),
    Q_95(95, "95%", "95%", "High quality (Recommended)", "Kualitas tinggi (Disarankan)"),
    Q_100(100, "100%", "100%", "Maximum detail preservation", "Detail maksimal tanpa kompromi");

    companion object {
        fun fromPercent(percent: Int): JpegQuality {
            return entries.minByOrNull { kotlin.math.abs(it.percent - percent) } ?: Q_95
        }
    }
}

enum class FolderSortField(val labelEn: String, val labelId: String) {
    DATE_TAKEN("Date taken", "Waktu pengambilan"),
    DATE_MODIFIED("Last edited", "Terakhir diedit"),
    NAME("File name", "Nama file"),
}

data class PhotoItem(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val dateTakenMs: Long,
    val dateModifiedSec: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val bucketId: Long,
    val bucketName: String,
    val relativePath: String?,
    val isRaw: Boolean,
    val rawExtension: String?,
    val dateGroupLabel: String,
    val isVideo: Boolean = false,
    val durationMs: Long = 0L,
)

enum class FrameCategory(val labelEn: String, val labelId: String) {
    ALL("All", "Semua"),
    CELEBRATION("Party & Holidays", "Perayaan & Hari Raya"),
    FORMAL("Formal", "Formal"),
    CUTE_SOCIAL("Cute & Social", "Lucu & Sosmed"),
}

enum class PhotoFrame(
    val labelEn: String,
    val labelId: String,
    val category: FrameCategory = FrameCategory.FORMAL,
) {
    NONE("None", "Tanpa Bingkai", FrameCategory.ALL),
    // Party, Birthday & Holiday Frames
    BIRTHDAY_PARTY("Birthday Party", "Ulang Tahun", FrameCategory.CELEBRATION),
    BIRTHDAY_GOLD("Royal Birthday", "Ultah Elegan", FrameCategory.CELEBRATION),
    CHRISTMAS_HOLIDAY("Christmas Joy", "Natal Meriah", FrameCategory.CELEBRATION),
    NEW_YEAR_FIREWORKS("New Year Gold", "Tahun Baru", FrameCategory.CELEBRATION),
    RAMADAN_EID("Eid Mubarak", "Lebaran Islami", FrameCategory.CELEBRATION),
    WEDDING_FLORAL("Wedding Floral", "Pernikahan", FrameCategory.CELEBRATION),
    GRADUATION("Graduation", "Wisuda", FrameCategory.CELEBRATION),
    HALLOWEEN_SPOOKY("Halloween Night", "Halloween", FrameCategory.CELEBRATION),
    // Formal Frames
    CLASSIC_WOOD("Classic Wood", "Kayu Klasik", FrameCategory.FORMAL),
    LUXURY_GOLD("Luxury Gold", "Emas Mewah", FrameCategory.FORMAL),
    PASSEPARTOUT("Gallery Mat", "Passepartout", FrameCategory.FORMAL),
    MINIMAL_STUDIO("Studio Minimal", "Studio Minimalis", FrameCategory.FORMAL),
    CERTIFICATE("Certificate", "Piagam Resmi", FrameCategory.FORMAL),
    // Cute & Social Media Frames
    POLAROID("Retro Polaroid", "Polaroid Retro", FrameCategory.CUTE_SOCIAL),
    FILM_35MM("35mm Filmstrip", "Roll Film 35mm", FrameCategory.CUTE_SOCIAL),
    KIDS_RAINBOW("Rainbow Fun", "Pelangi Ceria", FrameCategory.CUTE_SOCIAL),
    SUMMER_BEACH("Summer Tropics", "Musim Panas", FrameCategory.CUTE_SOCIAL),
    PASTEL_DOODLE("Pastel Doodles", "Pastel Lucu", FrameCategory.CUTE_SOCIAL),
    SAKURA_SPRING("Sakura Blossom", "Bunga Sakura", FrameCategory.CUTE_SOCIAL),
    COMIC_POP("Pop-Art Comic", "Komik Pop", FrameCategory.CUTE_SOCIAL),
    NEON_CYBER("Neon Cyber", "Neon Cyber", FrameCategory.CUTE_SOCIAL),
    SWEET_HEARTS("Sweet Hearts", "Hati Manis", FrameCategory.CUTE_SOCIAL),
    STAMP_POSTAL("Vintage Stamp", "Prangko Vintage", FrameCategory.CUTE_SOCIAL),
}


data class PhotoGroup(
    val label: String,
    val photos: List<PhotoItem>,
)

data class AlbumFolder(
    val bucketId: Long,
    val name: String,
    val photos: List<PhotoItem>,
    val isHidden: Boolean = false,
    val isUserCreated: Boolean = false,
) {
    val photoCount: Int get() = photos.size
    val rawCount: Int get() = photos.count { it.isRaw }
}

data class PhotoExifMetadata(
    val dimensions: String,
    val aspectRatio: String?,
    val formatBadge: String,
    val mimeType: String,
    val fileSizeFormatted: String,
    val exactBytes: String,
    val dateFormatted: String,
    val dateModifiedFormatted: String,
    val pathLabel: String,
    val cameraModel: String?,
    val lensModel: String?,
    val focalLength: String?,
    val aperture: String?,
    val shutterSpeed: String?,
    val iso: String?,
    val exposureBias: String?,
    val whiteBalance: String?,
    val flashStatus: String?,
    val meteringMode: String?,
    val colorSpace: String?,
    val gpsCoordinates: String?,
    val altitude: String?,
)

sealed interface DeleteResult {
    data object Deleted : DeleteResult
    data class RequiresConfirmation(val intentSender: IntentSender) : DeleteResult
    data class Error(val message: String) : DeleteResult
}
