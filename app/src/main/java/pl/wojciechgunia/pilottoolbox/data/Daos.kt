package pl.wojciechgunia.pilottoolbox.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AirportDao {

    @Query("SELECT * FROM airports WHERE icao = :icao LIMIT 1")
    suspend fun getAirportOnce(icao: String): AirportEntity?
    @Query("SELECT * FROM airports WHERE icao = :icao LIMIT 1")
    fun getAirportFlow(icao: String): Flow<AirportEntity?>

    @Query("""
    SELECT * FROM airports 
    WHERE icao LIKE '%' || :query || '%' 
       OR fullName LIKE '%' || :query || '%' 
       OR city LIKE '%' || :query || '%'
    ORDER BY icao ASC
""")
    fun searchAirports(query: String): Flow<List<AirportEntity>>

    @Query("SELECT * FROM airports ORDER BY icao ASC")
    fun getAllAirports(): Flow<List<AirportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(airports: List<AirportEntity>)

    @Query("DELETE FROM airports")
    suspend fun deleteAll()

    @Query("SELECT * FROM airports")
    suspend fun getAllAirportsOnce(): List<AirportEntity>
}

@Dao
interface ChartDao {

    @Query("SELECT COUNT(*) FROM charts WHERE airportIcao = :icao")
    suspend fun getChartsCountForAirport(icao: String): Int
    @Query("SELECT * FROM charts WHERE airportIcao = :icao")
    fun getChartsForAirport(icao: String): Flow<List<ChartEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(charts: List<ChartEntity>)

    @Query("DELETE FROM charts")
    suspend fun deleteAll()
}

@Dao
interface ChecklistDao {
    @Query("SELECT * FROM checklists")
    fun getAllChecklists(): Flow<List<ChecklistEntity>>

    @Query("SELECT * FROM checklists WHERE aircraftCode = :code LIMIT 1")
    fun getChecklistByCode(code: String): Flow<ChecklistEntity?>

    @Query("SELECT * FROM checklists WHERE aircraftCode = :code LIMIT 1")
    suspend fun getChecklistOnce(code: String): ChecklistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(checklists: List<ChecklistEntity>)

    @Query("DELETE FROM checklists")
    suspend fun deleteAll()

    @Query("SELECT * FROM checklists")
    suspend fun getAllChecklistsOnce(): List<ChecklistEntity>
}