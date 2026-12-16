package com.example.turnipcrossing.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.turnipcrossing.domain.PriceRules

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nickname: String,
    val iconPath: String? = null,
    val islandName: String = "",
    val playerName: String = "",
    val xUsername: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "stalk_records",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("userId")],
)
data class StalkRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val buyPrice: Int?,
    val monAm: Int?,
    val monPm: Int?,
    val tueAm: Int?,
    val tuePm: Int?,
    val wedAm: Int?,
    val wedPm: Int?,
    val thuAm: Int?,
    val thuPm: Int?,
    val friAm: Int?,
    val friPm: Int?,
    val satAm: Int?,
    val satPm: Int?,
    val location: String = "",
    val memo: String = "",
    val shopShotPath: String? = null,
    val portalShotPath: String? = null,
    val islandName: String = "",
    val playerName: String = "",
    val realDate: String,
    val gameDate: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

fun StalkRecordEntity.sellPrices(): List<Int?> = listOf(
    monAm, monPm, tueAm, tuePm, wedAm, wedPm, thuAm, thuPm, friAm, friPm, satAm, satPm,
)

fun StalkRecordEntity.highestPrice(): Int? = PriceRules.maxOf(sellPrices())

@Entity(
    tableName = "visit_records",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("userId")],
)
data class VisitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val date: String,
    val islandName: String,
    val price: Int?,
    val shot1: String? = null,
    val shot2: String? = null,
    val shot3: String? = null,
    val shot4: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

fun VisitEntity.shots(): List<String> = listOfNotNull(shot1, shot2, shot3, shot4)

@Entity(
    tableName = "island_sets",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("userId")],
)
data class IslandSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val islandName: String,
    val playerName: String,
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "stalk_notes",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("userId")],
)
data class StalkNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val body: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

fun StalkRecordEntity.matchesSet(set: IslandSetEntity): Boolean =
    islandName == set.islandName && playerName == set.playerName

@Entity(tableName = "guide_entries")
data class GuideEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val note: String = "",
    val imagePath: String? = null,
    val youtubeUrl: String = "",
    val sortOrder: Int = 0,
)
