package pl.wojciechgunia.pilottoolbox.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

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

            return INSTANCE ?: synchronized(this) {

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PilotDatabase::class.java,
                    "pilot_toolbox_database"
                )
                    .addCallback(DatabaseCallback())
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

    private class DatabaseCallback : RoomDatabase.Callback() {

        override fun onOpen(db: SupportSQLiteDatabase) {

            super.onOpen(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {

                    populateDatabase(database)
                }
            }
        }

        suspend fun populateDatabase(database: PilotDatabase) {

            val airportDao = database.airportDao()
            val checklistDao = database.checklistDao()
            val chartDao = database.chartDao()

            // 1. NAJPIERW Lotniska (wymagane przed chartami przez ForeignKey!)
            // Upsert (REPLACE) — lotniska nie są edytowalne w aplikacji,
            // więc seed można bezpiecznie odświeżać przy każdym otwarciu bazy.
            airportDao.insertAll(SeedData.airports)

            // 2. DRUGIE Charty — per lotnisko: dopisujemy tylko gdy dane ICAO nie ma jeszcze chartów
            SeedData.charts.groupBy { it.airportIcao }.forEach { (icao, airportCharts) ->

                if (chartDao.getChartsCountForAirport(icao) == 0) {

                    chartDao.insertAll(airportCharts)
                }
            }

            // 3. TRZECIE Checklisty — dopisujemy tylko brakujące kody samolotów,
            //    żeby nie nadpisywać postępu użytkownika (zaznaczonych pozycji).
            val missingChecklists = SeedData.checklists.filter {
                checklistDao.getChecklistOnce(it.aircraftCode) == null
            }
            if (missingChecklists.isNotEmpty()) {

                checklistDao.insertAll(missingChecklists)
            }
        }
    }
}
