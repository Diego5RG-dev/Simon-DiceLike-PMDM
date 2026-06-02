package com.example.simondicelike20

import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow

object Datos {
    var secuenciaMaquina = mutableListOf<Int>()
    var secuenciaJugador = mutableListOf<Int>()

    val victorias = MutableStateFlow(0)
    val puntuacionTotal = MutableStateFlow(0) // Puntuación arcade
    var derrotas = MutableStateFlow(0)
    val rondasSuperadas = MutableStateFlow(0)
    val isPrinted = MutableStateFlow(false)

    // --- Sistema Roguelike ---
    val bonusActivo = MutableStateFlow<Bonus?>(null)
    val listaBonusSeleccionados = MutableStateFlow<List<Bonus>>(emptyList()) // Sorteo de 3

    // Flags de mecánicas
    val tieneVidaExtra = MutableStateFlow(false)
    val puntuacionDoble = MutableStateFlow(false)
    val modoInfierno = MutableStateFlow(false)
    val dobleONada = MutableStateFlow(false) // Nuevo

    const val DELAY_NORMAL = 1000L
    const val DELAY_INFIERNO = 300L
    fun delayActual() = if (modoInfierno.value) DELAY_INFIERNO else DELAY_NORMAL
}

// Bonus
enum class Bonus(val titulo: String, val descripcion: String, val esTemporal: Boolean) {
    VIDA_EXTRA("❤️ Vida Extra", "Si fallas, repites la secuencia", true),
    PUNTUACION_DOBLE("⭐ Puntuación Doble", "Esta ronda vale 200 puntos", true),
    MODO_INFIERNO("🔥 Modo Infierno", "Velocidad rápida y +500 puntos (Permanente)", false),
    RECOMPENSA_DIRECTA("💰 Recompensa", "+800 puntos inmediatos", true),
    AMNESIA_TOTAL("🎲 Amnesia", "Cambia toda la secuencia actual de la máquina", true),
    DOBLE_O_NADA("🎭 Doble o Nada", "Gana 600 puntos o pierde TODOS si fallas", true)
}

enum class Colores(val id: Int, val color: Color, val color_suave: Color = Color.Transparent, val txt: String) {
    CLASE_ROJO(0, color = Color(0xFF8B0000), color_suave = Color(0xFFFF1744), txt = "rojo"),
    CLASE_VERDE(1, color = Color(0xFF1B5E20), color_suave = Color(0xFF69F0AE), txt = "verde"),
    CLASE_AZUL(2, color = Color(0xFF0D47A1), color_suave = Color(0xFF40C4FF), txt = "azul"),
    CLASE_AMARILLO(3, color = Color(0xFFE65100), color_suave = Color(0xFFFFFF00), txt = "amarillo"),
    CLASE_START(4, color = Color.Transparent, color_suave = Color.Red, txt = "Start")
}

enum class Estados(val start_activo: Boolean, val boton_activo: Boolean, val colorearSecuencia: Boolean) {
    INICIO(true, false, false), ESPERANDO(false, false, false),
    GENERANDO(false, false, true), ADIVINANDO(false, true, false),
    BONUS(false, false, false), RECORD(false, true, false), ERROR(false, false, false)
}