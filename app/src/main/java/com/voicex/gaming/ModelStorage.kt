package com.voicex.gaming

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.voicex.gaming.engine.ModelLoader
import java.io.File

object ModelStorage {

    private val requiredFiles = setOf(
        "phone_extractor.bin",
        "pitch_estimator.bin",
        "waveform_generator.bin",
        "speaker_embeddings.bin",
        "embedding_setter.bin"
    )

    fun importModel(context: Context, treeUri: Uri): File {
        val resolver = context.contentResolver
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)

        val temp = File(context.filesDir, "beatrice-import.tmp")
        val target = File(context.filesDir, "beatrice")
        val backup = File(context.filesDir, "beatrice-backup.tmp")

        temp.deleteRecursively()
        check(temp.mkdirs()) { "Cannot create temporary model folder" }

        try {
            val childrenUri =
                DocumentsContract.buildChildDocumentsUriUsingTree(
                    treeUri, rootId
                )

            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )

            val copied = mutableSetOf<String>()
            var tomlCount = 0

            resolver.query(
                childrenUri, projection, null, null, null
            )?.use { cursor ->

                val idColumn = cursor.getColumnIndexOrThrow(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID
                )
                val nameColumn = cursor.getColumnIndexOrThrow(
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME
                )
                val mimeColumn = cursor.getColumnIndexOrThrow(
                    DocumentsContract.Document.COLUMN_MIME_TYPE
                )

                while (cursor.moveToNext()) {
                    val id = cursor.getString(idColumn)
                    val name = cursor.getString(nameColumn) ?: continue
                    val mime = cursor.getString(mimeColumn)
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        continue
                    }

                    val lower = name.lowercase()
                    val isToml = lower.endsWith(".toml")
                    if (!isToml && lower !in requiredFiles) continue

                    require(
                        name == File(name).name &&
                        name != "." && name != ".." &&
                        '/' !in name && '\\' !in name
                    ) { "Invalid model file name: $name" }

                    require(copied.add(lower)) {
                        "Duplicate file: $name"
                    }

                    if (isToml) tomlCount++

                    val uri = DocumentsContract.buildDocumentUriUsingTree(
                        treeUri, id
                    )

                    val destination = File(temp, name)

                    val input = resolver.openInputStream(uri)
                        ?: error("Cannot open $name")

                    input.use { source ->
                        destination.outputStream().use { output ->
                            source.copyTo(output)
                        }
                    }

                    require(destination.length() > 0L) {
                        "Empty model file: $name"
                    }
                }
            } ?: error("Cannot read selected folder")

            require(tomlCount == 1) {
                "Exactly one TOML file is required"
            }

            val missing = requiredFiles - copied
            require(missing.isEmpty()) {
                "Missing files: ${missing.joinToString()}"
            }

            require(ModelLoader.isModelDir(temp)) {
                "Incomplete model folder"
            }

            val summary = ModelLoader.describe(temp)
                ?: error("Invalid model TOML")

            require(summary.version == ModelLoader.SUPPORTED_VERSION) {
                "Unsupported version: ${summary.version}"
            }

            backup.deleteRecursively()

            if (target.exists()) {
                check(target.renameTo(backup)) {
                    "Cannot preserve previous model"
                }
            }

            if (!temp.renameTo(target)) {
                if (backup.exists()) backup.renameTo(target)
                error("Cannot install model")
            }

            backup.deleteRecursively()
            return target

        } catch (e: Exception) {
            temp.deleteRecursively()

            if (!target.exists() && backup.exists()) {
                backup.renameTo(target)
            }

            throw e
        }
    }

    fun getInstalledModel(context: Context): File? {
        val directory = File(context.filesDir, "beatrice")
        return directory.takeIf { ModelLoader.isModelDir(it) }
    }
}
