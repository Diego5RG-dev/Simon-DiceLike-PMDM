package com.example.simondicelike20

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import kotlinx.coroutines.flow.flowOf

class MainActivity : ComponentActivity() {

    private lateinit var audioController: AudioController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val db = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java, "simon-ranking-db"
        ).build()

        val factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MyViewModel(db.scoreDao()) as T
            }
        }
        val miViewModel = ViewModelProvider(this, factory)[MyViewModel::class.java]

        audioController = AudioController(this)

        enableEdgeToEdge()
        setContent {
            IU(miViewModel, audioController)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        audioController.stopMusicaFondo()
    }
}

// --- Mocks para la Preview ---
class MockScoreDao : ScoreDao {
    override fun getTopScores() = flowOf(emptyList<ScoreEntity>())
    override suspend fun insertScore(score: ScoreEntity) {}
}

@Preview(showBackground = true)
@Composable
fun FunPreview() {
    val miViewModel = MyViewModel(MockScoreDao())
}