package com.raival.compose.file.explorer.screen.viewer

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.FileProvider.getUriForFile
import com.anggrayudi.storage.extension.toDocumentFile
import com.raival.compose.file.explorer.App.Companion.globalClass
import com.raival.compose.file.explorer.App.Companion.logger
import com.raival.compose.file.explorer.R
import com.raival.compose.file.explorer.common.getMimeType
import com.raival.compose.file.explorer.common.name
import com.raival.compose.file.explorer.screen.main.tab.files.holder.LocalFileHolder
import java.io.File

object ViewerFileActions {
    fun displayName(uri: Uri): String {
        return uri.name
            ?: uri.lastPathSegment?.substringAfterLast('/')
            ?: globalClass.getString(R.string.file)
    }

    fun resolveLocalFile(uri: Uri, parentDir: String?): File? {
        if (uri.scheme == "file") {
            uri.path?.let { path ->
                File(path).takeIf { it.isFile }?.let { return it }
            }
        }

        val name = displayName(uri)
        if (!parentDir.isNullOrBlank()) {
            File(parentDir, name).takeIf { it.isFile }?.let { return it }
        }

        uri.path?.let { path ->
            val withoutRoot = path.removePrefix("/storage_root")
            File(withoutRoot).takeIf { it.isFile }?.let { return it }
            File(path).takeIf { it.isFile }?.let { return it }
        }

        runCatching {
            uri.toDocumentFile(globalClass)?.uri?.path?.let { docPath ->
                File(docPath).takeIf { it.isFile }
            }
        }.getOrNull()?.let { return it }

        return null
    }

    fun shareableUri(context: Context, uri: Uri, parentDir: String?): Uri {
        val local = resolveLocalFile(uri, parentDir) ?: return uri
        return runCatching {
            getUriForFile(context, "${context.packageName}.provider", local)
        }.getOrDefault(uri)
    }

    fun siblingUris(
        context: Context,
        parentDir: String?,
        currentUri: Uri,
        extensions: Collection<String>
    ): List<Uri> {
        val parent = parentDir?.let { File(it) } ?: return listOf(currentUri)
        val current = resolveLocalFile(currentUri, parentDir)
        val prefs = current?.parentFile?.let { folder ->
            globalClass.preferencesManager.getSortingPrefsFor(LocalFileHolder(folder))
        } ?: globalClass.preferencesManager.getDefaultSortingPrefs()
        val siblings = ViewerLocalFiles.listSiblingFiles(
            parentDir = parent,
            extensions = extensions,
            showHiddenFiles = globalClass.preferencesManager.showHiddenFiles,
            sortingPrefs = prefs
        )
        if (siblings.isEmpty()) return listOf(currentUri)
        return siblings.map { file ->
            runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            }.getOrElse { Uri.fromFile(file) }
        }
    }

    fun indexOfCurrent(uris: List<Uri>, currentUri: Uri, parentDir: String?): Int {
        val currentFile = resolveLocalFile(currentUri, parentDir)
        if (currentFile != null) {
            val index = uris.indexOfFirst { uri ->
                resolveLocalFile(uri, parentDir)?.absolutePath == currentFile.absolutePath
            }
            if (index >= 0) return index
        }
        val name = displayName(currentUri)
        val byName = uris.indexOfFirst { displayName(it) == name }
        return if (byName >= 0) byName else 0
    }

    fun share(context: Context, uri: Uri, parentDir: String?) {
        val shareUri = shareableUri(context, uri, parentDir)
        val mime = runCatching { uri.getMimeType(context) }.getOrDefault("*/*")
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, shareUri)
            clipData = ClipData.newUri(context.contentResolver, displayName(uri), shareUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startChooser(context, intent, context.getString(R.string.share))
    }

    fun openWith(context: Context, uri: Uri, parentDir: String?) {
        val viewUri = shareableUri(context, uri, parentDir)
        val mime = runCatching { uri.getMimeType(context) }.getOrDefault("*/*")
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(viewUri, mime)
            clipData = ClipData.newUri(context.contentResolver, displayName(uri), viewUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startChooser(context, intent, context.getString(R.string.open_with))
    }

    fun copyToUri(
        context: Context,
        source: Uri,
        destination: Uri,
        parentDir: String? = null
    ): Boolean {
        return try {
            val input = context.contentResolver.openInputStream(source)
                ?: resolveLocalFile(source, parentDir)?.inputStream()
                ?: return false
            input.use { sourceStream ->
                context.contentResolver.openOutputStream(destination)?.use { output ->
                    sourceStream.copyTo(output)
                    true
                } ?: false
            }
        } catch (e: Exception) {
            logger.logError(e)
            false
        }
    }

    fun deleteLocalFile(file: File): Boolean {
        val prefs = globalClass.preferencesManager
        return try {
            if (prefs.moveToRecycleBin && !prefs.disableRecycleBin) {
                moveToRecycleBin(file)
            } else {
                file.delete()
            }
        } catch (e: Exception) {
            logger.logError(e)
            false
        }
    }

    private fun moveToRecycleBin(file: File): Boolean {
        val destDir = File(
            globalClass.recycleBinDir.file,
            System.currentTimeMillis().toString()
        )
        if (!destDir.exists() && !destDir.mkdirs()) return false
        val dest = File(destDir, file.name)
        if (file.renameTo(dest)) return true
        return try {
            file.copyTo(dest, overwrite = false)
            file.delete()
        } catch (e: Exception) {
            logger.logError(e)
            dest.delete()
            false
        }
    }

    private fun startChooser(context: Context, intent: Intent, title: String) {
        try {
            context.startActivity(Intent.createChooser(intent, title))
        } catch (_: ActivityNotFoundException) {
            globalClass.showMsg(R.string.no_app_can_open_file)
        } catch (e: Exception) {
            logger.logError(e)
            globalClass.showMsg(R.string.failed_to_open_this_file)
        }
    }
}
