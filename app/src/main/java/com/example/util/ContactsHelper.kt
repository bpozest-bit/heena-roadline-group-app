package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

data class DeviceContact(
    val id: String,
    val name: String,
    val phone: String,
    val address: String,
    val note: String
)

object ContactsHelper {

    suspend fun loadDeviceContacts(context: Context): List<DeviceContact> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val resultMap = LinkedHashMap<String, DeviceContact>()

        val phoneProjection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            phoneProjection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext()) {
                val cId = if (idIdx >= 0) cursor.getString(idIdx) ?: "" else ""
                val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim() ?: "" else ""
                val phone = if (numIdx >= 0) cursor.getString(numIdx)?.trim() ?: "" else ""
                if (cId.isNotBlank() && name.isNotBlank() && !resultMap.containsKey(cId)) {
                    resultMap[cId] = DeviceContact(
                        id = cId,
                        name = name,
                        phone = phone,
                        address = "",
                        note = ""
                    )
                }
            }
        }

        if (resultMap.isNotEmpty()) {
            val addrProjection = arrayOf(
                ContactsContract.CommonDataKinds.StructuredPostal.CONTACT_ID,
                ContactsContract.CommonDataKinds.StructuredPostal.FORMATTED_ADDRESS
            )
            resolver.query(
                ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_URI,
                addrProjection,
                null,
                null,
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.StructuredPostal.CONTACT_ID)
                val addrIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.StructuredPostal.FORMATTED_ADDRESS)
                while (cursor.moveToNext()) {
                    val cId = if (idIdx >= 0) cursor.getString(idIdx) ?: "" else ""
                    val addr = if (addrIdx >= 0) cursor.getString(addrIdx)?.trim() ?: "" else ""
                    val existing = resultMap[cId]
                    if (existing != null && addr.isNotBlank() && existing.address.isBlank()) {
                        resultMap[cId] = existing.copy(address = addr.replace("\n", ", "))
                    }
                }
            }

            val noteProjection = arrayOf(
                ContactsContract.Data.CONTACT_ID,
                ContactsContract.CommonDataKinds.Note.NOTE
            )
            resolver.query(
                ContactsContract.Data.CONTENT_URI,
                noteProjection,
                "${ContactsContract.Data.MIMETYPE} = ?",
                arrayOf(ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE),
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.Data.CONTACT_ID)
                val noteIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Note.NOTE)
                while (cursor.moveToNext()) {
                    val cId = if (idIdx >= 0) cursor.getString(idIdx) ?: "" else ""
                    val note = if (noteIdx >= 0) cursor.getString(noteIdx)?.trim() ?: "" else ""
                    val existing = resultMap[cId]
                    if (existing != null && note.isNotBlank() && existing.note.isBlank()) {
                        resultMap[cId] = existing.copy(note = note)
                    }
                }
            }
        }

        resultMap.values.toList()
    }

    fun findBestMatch(contacts: List<DeviceContact>, name: String, phone: String): DeviceContact? {
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        if (cleanPhone.length >= 8) {
            contacts.firstOrNull {
                it.phone.filter { ch -> ch.isDigit() }.takeLast(10) == cleanPhone
            }?.let { return it }
        }
        val cleanName = name.trim().lowercase()
        if (cleanName.isNotBlank()) {
            contacts.firstOrNull { it.name.trim().lowercase() == cleanName }?.let { return it }
        }
        return null
    }

    suspend fun encodeImageUriToCompactBase64(
        context: Context,
        uri: Uri,
        maxDimension: Int = 420,
        jpegQuality: Int = 82
    ): String? = withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val original = stream.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
            val scale = minOf(1f, maxDimension.toFloat() / maxOf(original.width, original.height))
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * scale).toInt().coerceAtLeast(1),
                    (original.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                original
            }
            var quality = jpegQuality
            var encoded: String
            do {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                quality -= 10
            } while (encoded.length > 420_000 && quality >= 35)
            if (scaled !== original) scaled.recycle()
            original.recycle()
            encoded
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBase64ToBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val clean = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun createCameraCaptureUri(context: Context): Uri {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
