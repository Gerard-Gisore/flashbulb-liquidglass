package com.flashbulb.liquidglass.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class PrintStore(private val context: Context) {
    private val printsDir: File = File(context.filesDir, "prints").apply { mkdirs() }
    private val indexFile: File = File(printsDir, "index.json")

    suspend fun loadPrints(): List<PrintItem> = withContext(Dispatchers.IO) {
        if (!indexFile.exists()) return@withContext emptyList()
        runCatching {
            val raw = indexFile.readText()
            val arr = JSONArray(raw)
            val list = mutableListOf<PrintItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val path = obj.optString("filePath")
                if (path.isNotBlank() && File(path).exists()) {
                    list.add(
                        PrintItem(
                            id = obj.getString("id"),
                            filePath = path,
                            createdAt = obj.getLong("createdAt"),
                            filterId = obj.optString("filterId", "clean"),
                            modeId = obj.optString("modeId", BoothMode.SINGLE.id),
                            frameId = obj.optString("frameId", FrameStyle.GLASS.id),
                            isFavorite = obj.optBoolean("isFavorite", false),
                            shotCount = obj.optInt("shotCount", 1),
                            width = obj.optInt("width", 0),
                            height = obj.optInt("height", 0)
                        )
                    )
                }
            }
            list.sortedByDescending { it.createdAt }
        }.getOrDefault(emptyList())
    }

    suspend fun saveBitmap(
        bitmap: Bitmap,
        filterId: String,
        mode: BoothMode,
        frame: FrameStyle
    ): PrintItem = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).format(Date())
        val file = File(printsDir, "flashbulb-$stamp.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        val item = PrintItem(
            id = id,
            filePath = file.absolutePath,
            createdAt = System.currentTimeMillis(),
            filterId = filterId,
            modeId = mode.id,
            frameId = frame.id,
            isFavorite = false,
            shotCount = mode.shotCount,
            width = bitmap.width,
            height = bitmap.height
        )
        val current = loadPrints().toMutableList()
        current.add(0, item)
        persistIndex(current)
        item
    }

    suspend fun toggleFavorite(id: String): List<PrintItem> = withContext(Dispatchers.IO) {
        val updated = loadPrints().map { item ->
            if (item.id == id) item.copy(isFavorite = !item.isFavorite) else item
        }
        persistIndex(updated)
        updated
    }

    suspend fun deletePrint(id: String): List<PrintItem> = withContext(Dispatchers.IO) {
        val current = loadPrints()
        val target = current.firstOrNull { it.id == id }
        if (target != null) {
            File(target.filePath).delete()
        }
        val remaining = current.filterNot { it.id == id }
        persistIndex(remaining)
        remaining
    }

    suspend fun clearAll(): Unit = withContext(Dispatchers.IO) {
        loadPrints().forEach { File(it.filePath).delete() }
        persistIndex(emptyList())
    }

    suspend fun exportToGallery(item: PrintItem): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val srcFile = File(item.filePath)
            if (!srcFile.exists()) return@runCatching false
            val displayName = srcFile.name
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/Flashbulb"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri: Uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching false
            resolver.openOutputStream(uri)?.use { out ->
                srcFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            } ?: return@runCatching false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        }.getOrDefault(false)
    }

    fun sharePrint(item: PrintItem) {
        val file = File(item.filePath)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Flashbulb Print").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun persistIndex(items: List<PrintItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("filePath", item.filePath)
                    put("createdAt", item.createdAt)
                    put("filterId", item.filterId)
                    put("modeId", item.modeId)
                    put("frameId", item.frameId)
                    put("isFavorite", item.isFavorite)
                    put("shotCount", item.shotCount)
                    put("width", item.width)
                    put("height", item.height)
                }
            )
        }
        indexFile.writeText(arr.toString())
    }
}
