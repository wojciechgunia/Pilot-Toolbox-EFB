package pl.wojciechgunia.pilottoolbox.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

@Database(
    entities = [AirportEntity::class, ChartEntity::class, ChecklistEntity::class],
    version = 2,
    exportSchema = false
)
abstract class PilotDatabase : RoomDatabase() {

    abstract fun airportDao(): AirportDao
    abstract fun chartDao(): ChartDao
    abstract fun checklistDao(): ChecklistDao

    companion object {

        @Volatile
        private var INSTANCE: PilotDatabase? = null

        fun getDatabase(context: Context): PilotDatabase {
            val appContext = context.applicationContext
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    appContext,
                    PilotDatabase::class.java,
                    "pilot_toolbox_database"
                )
                    .addCallback(DatabaseCallback(appContext))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        data class IlsEntry(
            val runway: String,
            val category: String,
            val frequency: String
        )

        fun parseIlsEntries(rawIls: String?): List<IlsEntry> {
            if (rawIls.isNullOrBlank()) return emptyList()
            return rawIls.split(";")
                .mapNotNull { chunk ->
                    val parts = chunk.split(",").map { it.trim() }
                    if (parts.size >= 3 && parts[0].isNotEmpty()) {
                        IlsEntry(
                            runway = parts[0],
                            category = parts[1],
                            frequency = parts[2]
                        )
                    } else {
                        null
                    }
                }
        }
    }

    private class DatabaseCallback(
        private val appContext: Context
    ) : RoomDatabase.Callback() {

        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    seedDefaultPacksIfEmpty(appContext, database)
                }
            }
        }

        private suspend fun seedDefaultPacksIfEmpty(
            context: Context,
            database: PilotDatabase
        ) {
            val packManager = ContentPackManager(context, database)
            val airportsDir = packManager.getFolder(PackCategory.AIRPORTS)
            val checklistsDir = packManager.getFolder(PackCategory.CHECKLISTS)

            val hasAirportPacks = airportsDir.listFiles()?.any { it.extension.equals("json", true) } == true
            val hasChecklistPacks = checklistsDir.listFiles()?.any { it.extension.equals("json", true) } == true

            if (!hasAirportPacks) {
                copyAssetFolder(context, "default_packs/airports", airportsDir)
            }
            if (!hasChecklistPacks) {
                copyAssetFolder(context, "default_packs/checklists", checklistsDir)
            }

            if (!hasAirportPacks || !hasChecklistPacks) {
                packManager.rebuildDatabaseFromFiles()
            }
        }

        private fun copyAssetFolder(context: Context, assetPath: String, targetDir: File) {
            val files = context.assets.list(assetPath).orEmpty()
            for (fileName in files) {
                if (!fileName.endsWith(".json", ignoreCase = true)) continue
                context.assets.open("$assetPath/$fileName").use { input ->
                    File(targetDir, fileName).outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            }
        }
    }
}