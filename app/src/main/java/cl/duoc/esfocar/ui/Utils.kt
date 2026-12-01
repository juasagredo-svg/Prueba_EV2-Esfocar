package cl.duoc.esfocar.ui

import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.core.content.FileProvider
import cl.duoc.esfocar.data.DocumentEntity
import java.io.File

const val MAX_FILE_BYTES = 20L * 1024 * 1024

fun ContentResolver.fileInfo(uri: Uri): Pair<String, Long> {
    var name = "documento"
    var size = 0L
    query(uri, null, null, null, null)?.use { c ->
        if (c.moveToFirst()) {
            val n = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val s = c.getColumnIndex(OpenableColumns.SIZE)
            if (n >= 0) name = c.getString(n) ?: name
            if (s >= 0 && !c.isNull(s)) size = c.getLong(s)
        }
    }
    return name to size
}

fun openDocument(ctx: Context, doc: DocumentEntity) {
    val file = File(doc.path)
    if (!file.exists()) {
        Toast.makeText(ctx, "El archivo ya no existe en el teléfono", Toast.LENGTH_SHORT).show()
        return
    }
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, doc.mimeType)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        ctx.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(ctx, "No hay una app para abrir este archivo", Toast.LENGTH_SHORT).show()
    }
}
