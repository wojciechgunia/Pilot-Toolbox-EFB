package pl.wojciechgunia.pilottoolbox.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

@Database(
    entities = [AirportEntity::class, ChartEntity::class, ChecklistEntity::class],
    version = 1,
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
    }

    private class DatabaseCallback : RoomDatabase.Callback() {
        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    populateIfEmpty(database)
                }
            }
        }

        suspend fun populateIfEmpty(database: PilotDatabase) {
            val airportDao = database.airportDao()
            val checklistDao = database.checklistDao()
            val chartDao = database.chartDao()

            // 1. NAJPIERW Lotniska (wymagane przed chartami przez ForeignKey!)
            if (airportDao.getAirportOnce("EPPO") == null) {
                val initialAirports = listOf(
                    AirportEntity("EPPO", "Poznań-Ławica", "Poland", "Poznań", "10/28:2504m", "135.900", "119.980", "121.805", "121.805"),
                    AirportEntity("EPKK", "Kraków-Balice", "Poland", "Kraków", "07/25:2550m", "121.080", "123.255", "121.980", "121.980"),
                    AirportEntity("EPGD", "Gdańsk Lech Wałęsa", "Poland", "Gdańsk", "11/29:2800m", "127.280", "118.105", "121.905", "121.905"),
                    AirportEntity("EPWA", "Warsaw Chopin", "Poland", "Warsaw", "15/33:3690m, 11/29:2800m", "128.805", "118.305", "121.905", "121.605"),
                    AirportEntity("EPKT", "Katowice-Pyrzowice", "Poland", "Katowice", "09/27:3200m", "121.080", "129.255", "121.980", "121.980"),
                    AirportEntity("EPWR", "Wrocław-Strachowice", "Poland", "Wrocław", "11/29:2500m", "126.305", "120.255", "121.905", "121.905"),
                    AirportEntity("EDDB", "Berlin Brandenburg", "Germany", "Berlin", "07L/25R:3600m, 07R/25L:4000m", "119.625", "118.805", "121.705", "121.905"),
                    AirportEntity("EDDH", "Hamburg", "Germany", "Hamburg", "05/23:3250m, 15/33:3666m", "119.505", "126.855", "121.805", "121.705"),
                    AirportEntity("EDDF", "Frankfurt am Main", "Germany", "Frankfurt", "07R/25L:4000m, 07C/25C:4000m, 18:4000m", "120.805", "118.780", "121.805", "121.905"),
                    AirportEntity("LKPR", "Václav Havel Prague", "Czechia", "Prague", "06/24:3715m, 12/30:3250m", "127.580", "118.105", "121.905", "121.905"),
                    AirportEntity("LZTT", "Poprad-Tatry", "Slovakia", "Poprad", "09/27:2600m", "119.055", "121.355", "121.355", "121.355"),
                    AirportEntity("LZBR", "Bratislava Milan Rastislav Štefánik", "Slovakia", "Bratislava", "13/31:3190m, 04/22:2900m", "120.905", "118.305", "120.905", "120.905")
                )
                airportDao.insertAll(initialAirports)
            }

            // 2. DRUGIE Charty (gdy lotnisko EPPO już istnieje w bazie)
            if (chartDao.getChartsCountForAirport("EPPO") == 0) {
                val initialCharts = listOf(
                    ChartEntity(1, "EPPO", "AERODROME CHART", "GND", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/02/AD_2_EPPO_2-1.pdf"),
                    ChartEntity(2, "EPPO", "RNAV RWY 10", "SID", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/08/AD_2_EPPO_08-1.pdf"),
                    ChartEntity(3, "EPPO", "RNAV RWY 28", "SID", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/08/AD_2_EPPO_08-5.pdf"),
                    ChartEntity(4, "EPPO", "RNAV RWY 10", "STAR", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/10/AD_2_EPPO_10-3.pdf"),
                    ChartEntity(5, "EPPO", "RNAV RWY 28", "STAR", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/10/AD_2_EPPO_10-7.pdf"),
                    ChartEntity(6, "EPPO", "(RNP) RWY 10 (CAT A,B,C,D)", "APP", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/12/AD_2_EPPO_12-9.pdf"),
                    ChartEntity(7, "EPPO", "(VOR) RWY 10 (CAT A,B,C,D)", "APP", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/12/AD_2_EPPO_12-5.pdf"),
                    ChartEntity(8, "EPPO", "(ILS y CAT II or LOC y) RWY 28 (CAT A,B,C,D)", "APP", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/12/AD_2_EPPO_12-3.pdf"),
                    ChartEntity(9, "EPPO", "(RNP) RWY 28 (CAT A,B,C,D)", "APP", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/12/AD_2_EPPO_12-13.pdf"),
                    ChartEntity(10, "EPPO", "(VOR) RWY 28 (CAT A,B,C,D)", "APP", "https://docs.pansa.pl/ais/eaipifr/AIRAC%20AMDT%2012-26_2026_11_26/documents/Root_WePub/AIP%20IFR/AD/EPPO/12/AD_2_EPPO_12-7.pdf")
                )
                chartDao.insertAll(initialCharts)
            }

            // 3. TRZECIE Checklisty (sprawdzamy, czy tabela jest pusta)
            val existingChecklists = checklistDao.getAllChecklists().firstOrNull()
            if (existingChecklists.isNullOrEmpty()) {
                val baseJson = """{"phases": [{"name": "BEFORE START", "items": [{"task": "Parking Brake", "action": "SET", "state": false}]}]}"""

                val b738Json = """
                {
                  "phases": [
                    {
                      "name": "PRE-FLIGHT",
                      "items": [
                        {"task": "Oxygen", "action": "TESTED 100%", "state": false},
                        {"task": "Flight Instruments", "action": "HDG & ALTIMETER SET", "state": false},
                        {"task": "Parking Brake", "action": "SET", "state": false},
                        {"task": "Flight Deck Door", "action": "CLOSED & LOCKED", "state": false}
                      ]
                    },
                    {
                      "name": "BEFORE START",
                      "items": [
                        {"task": "Fuel", "action": "PUMPS ON", "state": false},
                        {"task": "Passenger Signs", "action": "ON", "state": false},
                        {"task": "Windows", "action": "LOCKED", "state": false},
                        {"task": "MCP", "action": "V2, HDG, ALT SET", "state": false},
                        {"task": "Takeoff Speeds", "action": "V1, VR, V2 SET", "state": false},
                        {"task": "CDU Preflight", "action": "COMPLETED", "state": false},
                        {"task": "Taxi and Takeoff Briefing", "action": "COMPLETED", "state": false},
                        {"task": "Anti-Collision Light", "action": "ON", "state": false}
                      ]
                    },
                    {
                      "name": "BEFORE TAXI",
                      "items": [
                        {"task": "Generators", "action": "ON", "state": false},
                        {"task": "Pitot Heat", "action": "ON", "state": false},
                        {"task": "Anti-Ice", "action": "AS REQ", "state": false},
                        {"task": "Isolation Valve", "action": "AUTO", "state": false},
                        {"task": "Engine Start Switches", "action": "CONT", "state": false},
                        {"task": "Recall", "action": "CHECKED", "state": false},
                        {"task": "Autobrake", "action": "RTO", "state": false},
                        {"task": "Engine Start Levers", "action": "IDLE DETENT", "state": false},
                        {"task": "Flight Controls", "action": "CHECKED", "state": false},
                        {"task": "Ground Equipment", "action": "CLEARED", "state": false}
                      ]
                    },
                    {
                      "name": "BEFORE TAKEOFF",
                      "items": [
                        {"task": "Flaps", "action": "SET, GREEN LIGHT", "state": false},
                        {"task": "Stabilizer Trim", "action": "SET FOR TAKEOFF", "state": false}
                      ]
                    },
                    {
                      "name": "DESCENT",
                      "items": [
                        {"task": "Pressurization", "action": "LANDING ALT SET", "state": false},
                        {"task": "Recall", "action": "CHECKED", "state": false},
                        {"task": "Autobrake", "action": "SET", "state": false},
                        {"task": "Landing Data", "action": "VREF, MINIMA SET", "state": false},
                        {"task": "Approach Briefing", "action": "COMPLETED", "state": false}
                      ]
                    },
                    {
                      "name": "APPROACH",
                      "items": [
                        {"task": "Altimeters", "action": "SET", "state": false}
                      ]
                    },
                    {
                      "name": "LANDING",
                      "items": [
                        {"task": "Engine Start Switches", "action": "CONT", "state": false},
                        {"task": "Speedbrake", "action": "ARMED", "state": false},
                        {"task": "Landing Gear", "action": "DOWN", "state": false},
                        {"task": "Flaps", "action": "SET, GREEN LIGHT", "state": false}
                      ]
                    },
                    {
                      "name": "SHUTDOWN",
                      "items": [
                        {"task": "Fuel Pumps", "action": "OFF", "state": false},
                        {"task": "Probe Heat", "action": "OFF", "state": false},
                        {"task": "Hydraulic Panel", "action": "SET", "state": false},
                        {"task": "Flaps", "action": "UP", "state": false},
                        {"task": "Parking Brake", "action": "SET", "state": false},
                        {"task": "Engine Start Levers", "action": "CUTOFF", "state": false},
                        {"task": "Weather Radar", "action": "OFF", "state": false}
                      ]
                    }
                  ]
                }
                """.trimIndent()

                val initialChecklists = listOf(
                    ChecklistEntity("B738", "Boeing 737-800", b738Json),
                    ChecklistEntity("A20N", "Airbus A320neo", baseJson),
                    ChecklistEntity("B788", "Boeing 787-8 Dreamliner", baseJson),
                    ChecklistEntity("C172", "Cessna 172 Skyhawk", baseJson),
                    ChecklistEntity("SR22", "Cirrus SR22", baseJson),
                    ChecklistEntity("SF50", "Cirrus Vision SF50", baseJson)
                )
                checklistDao.insertAll(initialChecklists)
            }
        }
    }
}