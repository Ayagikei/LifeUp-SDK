package net.lifeupapp.lifeup.http.service

import android.content.ActivityNotFoundException
import android.content.Intent
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.http.content.streamProvider
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.request.receiveMultipart
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import net.lifeupapp.lifeup.api.Val
import net.lifeupapp.lifeup.http.base.appCtx
import net.lifeupapp.lifeup.http.utils.getUriForFile
import net.lifeupapp.lifeup.http.vo.HttpResponse
import java.io.File
import java.io.IOException
import java.io.InputStream

private val extensionPattern = Regex("[a-z0-9]+")

/** The multipart name is metadata, never a path or a shared file name. */
internal fun storeUpload(dir: File, originalName: String?, input: InputStream, backup: Boolean): File {
    val extension = originalName?.substringAfterLast('.', "")?.lowercase()
        ?.takeIf { extensionPattern.matches(it) }
    val suffix = when {
        !backup -> "." + (extension ?: "jpg")
        extension == "db" -> ".db"
        else -> ".lfbak"
    }
    val file = File.createTempFile(if (backup) "import-" else "upload-", suffix, dir)
    var complete = false
    try {
        file.outputStream().buffered().use { input.copyTo(it) }
        complete = true
        return file
    } finally {
        if (!complete) file.delete()
    }
}

private suspend fun ApplicationCall.receiveFiles(
    cacheDir: () -> File?,
    backup: Boolean,
    onReady: (List<File>) -> Unit
): Boolean {
    val files = mutableListOf<File>()
    var delivered = false
    try {
        receiveMultipart().forEachPart { part ->
            try {
                if (part is PartData.FileItem) {
                    withContext(Dispatchers.IO) {
                        val dir = cacheDir() ?: throw IOException("Upload storage is unavailable")
                        part.streamProvider().use { input ->
                            files.add(storeUpload(dir, part.originalFileName, input, backup))
                        }
                    }
                }
            } finally {
                part.dispose()
            }
        }
        if (files.isEmpty()) {
            respond(HttpResponse.error<String>(if (backup) "No file received" else "No files received"))
            return false
        }
        withContext(Dispatchers.IO) {
            onReady(files)
            // Mark the handoff before a cancelled call can discard the result of withContext.
            delivered = true
        }
        return true
    } finally {
        if (!delivered || (backup && files.size > 1)) {
            withContext(NonCancellable + Dispatchers.IO) {
                // Import historically consumes the last file. Never remove a file in use by LifeUp.
                files.dropLast(if (delivered) 1 else 0).forEach { it.delete() }
            }
        }
    }
}

private fun openBackup(file: File) {
    val uri = file.getUriForFile()
    appCtx.startActivity(Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/octet-stream")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        setPackage(Val.LIFEUP_PACKAGE_NAME)
    })
}

internal fun Route.registerUploadRoutes(
    cacheDir: () -> File? = { appCtx.externalCacheDir },
    launch: (File) -> Unit = ::openBackup
) {
    post("/files/upload") {
        var uris = emptyList<String>()
        if (call.receiveFiles(cacheDir, backup = false) { files ->
                uris = files.map { it.getUriForFile().toString() }
            }
        ) call.respond(HttpResponse.success(uris))
    }
    post("/data/import") {
        try {
            val launched = call.receiveFiles(cacheDir, backup = true) { launch(it.last()) }
            if (launched) call.respond(HttpResponse.success("File uploaded and BackupActivity launched"))
        } catch (_: ActivityNotFoundException) {
            call.cannotOpenBackup()
        } catch (_: SecurityException) {
            call.cannotOpenBackup()
        }
    }
}

private suspend fun ApplicationCall.cannotOpenBackup() {
    val status = HttpStatusCode.UnprocessableEntity
    respond(status, HttpResponse.error<String>("LifeUp could not open this backup", status.value))
}
