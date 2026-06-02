package com.example.simondicelike20

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MyViewModel(private val scoreDao: ScoreDao) : ViewModel() { // <--- AÑADIDO EL DAO EN EL CONSTRUCTOR
    var estadoLiveData: MutableLiveData<Estados> = MutableLiveData(Estados.INICIO)
    var _numbers = mutableStateOf(0)

    val topScores = scoreDao.getTopScores().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun crearRandom() {
        Datos.secuenciaJugador.clear()
        Datos.isPrinted.value = false
        estadoLiveData.value = Estados.ESPERANDO
        _numbers.value = (0..3).random()
        Datos.secuenciaMaquina.add(_numbers.value)
        estadoLiveData.value = Estados.GENERANDO
    }

    fun aplicarBonus(bonus: Bonus) {
        Datos.bonusActivo.value = bonus
        Datos.puntuacionDoble.value = false
        Datos.tieneVidaExtra.value = false
        Datos.dobleONada.value = false

        when (bonus) {
            Bonus.VIDA_EXTRA -> Datos.tieneVidaExtra.value = true
            Bonus.PUNTUACION_DOBLE -> Datos.puntuacionDoble.value = true
            Bonus.MODO_INFIERNO -> Datos.modoInfierno.value = true
            Bonus.DOBLE_O_NADA -> Datos.dobleONada.value = true
            Bonus.RECOMPENSA_DIRECTA -> {
                Datos.puntuacionTotal.value += 800
                Datos.bonusActivo.value = null
            }
            Bonus.AMNESIA_TOTAL -> {
                val tamañoActual = Datos.secuenciaMaquina.size
                Datos.secuenciaMaquina.clear()
                repeat(tamañoActual) { Datos.secuenciaMaquina.add((0..3).random()) }
            }
        }
        crearRandom()
    }

    fun comprobar(ordinal: Int) {
        Datos.secuenciaJugador.add(ordinal)
        val index = Datos.secuenciaJugador.lastIndex

        //  LÓGICA DE FALLO
        if (Datos.secuenciaJugador[index] != Datos.secuenciaMaquina[index]) {
            if (Datos.tieneVidaExtra.value) {
                Datos.tieneVidaExtra.value = false
                Datos.bonusActivo.value = null
                Datos.secuenciaJugador.clear()
                Datos.isPrinted.value = false
                estadoLiveData.value = Estados.GENERANDO
                return
            }

            if (Datos.dobleONada.value) Datos.puntuacionTotal.value = 0

            Datos.derrotas.value++
            Datos.rondasSuperadas.value = Datos.puntuacionTotal.value

            viewModelScope.launch {
                scoreDao.insertScore(ScoreEntity(score = Datos.puntuacionTotal.value))
            }

            estadoLiveData.value = Estados.ERROR
            return
        }

        if (Datos.secuenciaJugador.size < Datos.secuenciaMaquina.size) return

//Victoria
        val puntos = when {
            Datos.modoInfierno.value -> 500
            Datos.dobleONada.value -> 600
            Datos.puntuacionDoble.value -> 200
            else -> 100
        }
        Datos.puntuacionTotal.value += puntos
        Datos.victorias.value++

        if (Datos.bonusActivo.value?.esTemporal == true) {
            Datos.bonusActivo.value = null
            Datos.puntuacionDoble.value = false
            Datos.dobleONada.value = false
        }

        if (Datos.victorias.value % 3 == 0) {
            Datos.listaBonusSeleccionados.value = Bonus.entries.shuffled().take(3)
            estadoLiveData.value = Estados.BONUS
        } else {
            crearRandom()
        }
    }

    fun reiniciarJuego() {
        Datos.secuenciaMaquina.clear()
        Datos.secuenciaJugador.clear()
        Datos.victorias.value = 0
        Datos.puntuacionTotal.value = 0
        Datos.isPrinted.value = false
        Datos.modoInfierno.value = false
        Datos.puntuacionDoble.value = false
        Datos.tieneVidaExtra.value = false
        Datos.dobleONada.value = false
        Datos.bonusActivo.value = null
        estadoLiveData.value = Estados.INICIO
    }
}