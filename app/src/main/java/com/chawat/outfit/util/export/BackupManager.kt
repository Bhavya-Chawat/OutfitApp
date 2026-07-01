package com.chawat.outfit.util.export

import android.content.Context
import android.net.Uri
import androidx.sqlite.db.SimpleSQLiteQuery
import com.chawat.outfit.data.local.OutfitDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object BackupManager {

    suspend fun backupDatabase(context: Context, targetUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val db = OutfitDatabase.getDatabase(context)
            // Checkpoint the Write-Ahead Log so all data is flushed into the main .db file
            db.openHelper.writableDatabase.query(SimpleSQLiteQuery("PRAGMA wal_checkpoint(FULL)")).moveToNext()

            val dbFile = context.getDatabasePath("outfit_database")
            if (!dbFile.exists()) {
                return@withContext Result.failure(Exception("Database file not found"))
            }

            context.contentResolver.openOutputStream(targetUri)?.use { outputStream ->
                FileInputStream(dbFile).use { inputStream ->
                    inputStream.copyTo(outputStream)
                }
            } ?: return@withContext Result.failure(Exception("Failed to open output stream"))

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreDatabase(context: Context, sourceUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val db = OutfitDatabase.getDatabase(context)
            db.close() // Close the current connection

            val dbFile = context.getDatabasePath("outfit_database")
            val walFile = context.getDatabasePath("outfit_database-wal")
            val shmFile = context.getDatabasePath("outfit_database-shm")

            // Delete WAL and SHM files so they don't corrupt the restored DB
            if (walFile.exists()) walFile.delete()
            if (shmFile.exists()) shmFile.delete()

            // Overwrite main DB file with the backup
            context.contentResolver.openInputStream(sourceUri)?.use { inputStream ->
                FileOutputStream(dbFile).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            } ?: return@withContext Result.failure(Exception("Failed to read backup file"))

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
