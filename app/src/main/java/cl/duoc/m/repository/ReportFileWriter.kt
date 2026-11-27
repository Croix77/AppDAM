package cl.duoc.m.repository

import android.content.ContentResolver
import android.net.Uri
import java.io.IOException

class ReportFileWriter(private val resolver: ContentResolver) {
    fun write(destination: Uri, report: String) {
        val output = resolver.openOutputStream(destination, "wt")
            ?: throw IOException("No se pudo abrir el destino del informe")
        output.bufferedWriter(Charsets.UTF_8).use { it.write(report) }
    }
}
