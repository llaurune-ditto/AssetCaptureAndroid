package live.ditto.assetcapture

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class Asset(
    val id: String,
    val nsn: String,
    val condition: String,
    val notes: String,
    val createdAt: String,
    val deviceId: String,
    val photoJpegBase64s: List<String>?
) {
    val photos: List<Bitmap>
        get() = (photoJpegBase64s ?: emptyList()).mapNotNull { b64 ->
            try {
                val bytes = Base64.decode(b64, Base64.NO_WRAP)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (e: Exception) { null }
        }

    val photo: Bitmap? get() = photos.firstOrNull()

    val conditionEnum: Condition
        get() = Condition.entries.find { it.label == condition } ?: Condition.USABLE

    val formattedDate: String
        get() = try {
            val formatter = DateTimeFormatter.ofPattern("M/d/yy, h:mm a")
                .withZone(ZoneId.systemDefault())
            formatter.format(Instant.parse(createdAt))
        } catch (e: Exception) { createdAt }
}

fun Bitmap.resizedTo(maxDimension: Int): Bitmap {
    val scale = maxDimension.toFloat() / maxOf(width, height)
    if (scale >= 1f) return this
    return Bitmap.createScaledBitmap(this, (width * scale).toInt(), (height * scale).toInt(), true)
}

fun Bitmap.toBase64(): String {
    val baos = ByteArrayOutputStream()
    compress(Bitmap.CompressFormat.JPEG, 65, baos)
    return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
}
