package com.example.simondicelike20

import androidx.room.*
import kotlinx.coroutines.flow.Flow


@Entity(tableName = "ranking_table")
data class ScoreEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val score: Int
)

@Dao
interface ScoreDao {
    // Obtiene los 5 mejores resultados ordenados de mayor a menor
    @Query("SELECT * FROM ranking_table ORDER BY score DESC LIMIT 5")
    fun getTopScores(): Flow<List<ScoreEntity>>

    // Inserta una nueva puntuación
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScore(score: ScoreEntity)
}

@Database(entities = [ScoreEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun scoreDao(): ScoreDao
}