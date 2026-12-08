package pl.wojciechgunia.pilottoolbox.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.Index

@Entity(tableName = "airports")
data class AirportEntity(
    @PrimaryKey val icao: String,
    val fullName: String,
    val country: String,
    val city: String,
    val runways: String, // np. "10/28:2504m, 11/29:2500m"
    val freqApp: String,
    val freqTwr: String,
    val freqGnd: String,
    val freqDel: String,
    val elevation: String = "",
    val ils: String = ""
)

@Entity(
    tableName = "charts",
    foreignKeys = [
        ForeignKey(
            entity = AirportEntity::class,
            parentColumns = ["icao"],
            childColumns = ["airportIcao"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("airportIcao")]
)
data class ChartEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val airportIcao: String,
    val name: String,
    val type: String, // GND, SID, STAR, APP, GEN
    val url: String
)

@Entity(tableName = "checklists")
data class ChecklistEntity(
    @PrimaryKey val aircraftCode: String,
    val aircraftFullName: String,
    val checklistJson: String
)