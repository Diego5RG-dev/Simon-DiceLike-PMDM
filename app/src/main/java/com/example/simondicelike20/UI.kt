package com.example.simondicelike20

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun IU(miViewModel: MyViewModel, audioController: AudioController) {
    val estadoActual by miViewModel.estadoLiveData.observeAsState(Estados.INICIO)
    val modoInfiernoActivo by Datos.modoInfierno.collectAsState()

    val redButtonColor = remember { mutableStateOf(Colores.CLASE_ROJO.color) }
    val greenButtonColor = remember { mutableStateOf(Colores.CLASE_VERDE.color) }
    val blueButtonColor = remember { mutableStateOf(Colores.CLASE_AZUL.color) }
    val yellowButtonColor = remember { mutableStateOf(Colores.CLASE_AMARILLO.color) }

    LaunchedEffect(modoInfiernoActivo, estadoActual) {
        when (estadoActual) {
            Estados.ERROR -> {
                audioController.stopMusicaFondo()
            }
            else -> {
                if (modoInfiernoActivo) {
                    audioController.playMusicaInfierno()
                } else {
                    audioController.playMusicaNormal()
                }
            }
        }
    }

    // Lógica de parpadeo de la máquina
    LaunchedEffect(estadoActual) {
        if (estadoActual == Estados.GENERANDO && !Datos.isPrinted.value) {
            Datos.isPrinted.value = true
            val tiempo = Datos.delayActual()

            for (idColor in Datos.secuenciaMaquina) {
                delay(tiempo / 2)
                when (idColor) {
                    0 -> { redButtonColor.value = Colores.CLASE_ROJO.color_suave; delay(tiempo); redButtonColor.value = Colores.CLASE_ROJO.color }
                    1 -> { greenButtonColor.value = Colores.CLASE_VERDE.color_suave; delay(tiempo); greenButtonColor.value = Colores.CLASE_VERDE.color }
                    2 -> { blueButtonColor.value = Colores.CLASE_AZUL.color_suave; delay(tiempo); blueButtonColor.value = Colores.CLASE_AZUL.color }
                    3 -> { yellowButtonColor.value = Colores.CLASE_AMARILLO.color_suave; delay(tiempo); yellowButtonColor.value = Colores.CLASE_AMARILLO.color }
                }
            }
            miViewModel.estadoLiveData.value = Estados.ADIVINANDO
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (estadoActual != Estados.INICIO && estadoActual != Estados.ERROR) {
            val victorias by Datos.victorias.collectAsState()
            val puntos by Datos.puntuacionTotal.collectAsState()
            val bonus by Datos.bonusActivo.collectAsState()

            Text(text = "RONDA: $victorias", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "SCORE: ${puntos.toString().padStart(6, '0')}",
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                color = if (modoInfiernoActivo) Color.Red else Color(0xFF388E3C)
            )

            bonus?.let {
                Text(text = "[ ${it.titulo} ]", color = Color.Gray, fontSize = 14.sp)
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        when (estadoActual) {
            Estados.INICIO -> {
                Text(text = "SIMON DICE", fontSize = 35.sp, fontWeight = FontWeight.ExtraBold)
                Text(text = "ROGUELIKE EDITION", fontSize = 14.sp, color = Color.Gray, letterSpacing = 2.sp)
                Spacer(modifier = Modifier.height(20.dp))

                RankingUI(miViewModel, isDarkBackground = false)

                Boton_Start(miViewModel)
            }
            Estados.GENERANDO, Estados.ADIVINANDO -> {
                CuadriculaBotones(miViewModel, redButtonColor, greenButtonColor, blueButtonColor, yellowButtonColor)
                val msg = if (estadoActual == Estados.GENERANDO) "MEMORIZA..." else "¡TU TURNO!"
                Text(text = msg, modifier = Modifier.padding(15.dp), fontWeight = FontWeight.Medium)
            }
            Estados.BONUS -> BonusScreen(miViewModel)
            Estados.ERROR -> PantallaGameOver(miViewModel)
            else -> {}
        }
    }
}

@Composable
fun RankingUI(miViewModel: MyViewModel, isDarkBackground: Boolean) {
    val topScores by miViewModel.topScores.collectAsState()
    val textColor = if (isDarkBackground) Color.White else Color.DarkGray

    if (topScores.isNotEmpty()) {
        Column(
            modifier = Modifier
                .padding(vertical = 10.dp)
                .background(Color.Black.copy(alpha = if (isDarkBackground) 0.3f else 0.05f))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("HALL OF FAME", fontWeight = FontWeight.Black, color = textColor)
            Spacer(modifier = Modifier.height(8.dp))
            topScores.forEachIndexed { index, entity ->
                Text(
                    text = "${index + 1}. ${entity.score.toString().padStart(6, '0')} PTS",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (index == 0) Color(0xFFFFD700) else textColor
                )
            }
        }
    }
}

@Composable
fun CuadriculaBotones(miViewModel: MyViewModel, r: MutableState<Color>, g: MutableState<Color>, b: MutableState<Color>, y: MutableState<Color>) {
    Column {
        Row {
            Boton(miViewModel, Colores.CLASE_ROJO, r)
            Boton(miViewModel, Colores.CLASE_VERDE, g)
        }
        Row {
            Boton(miViewModel, Colores.CLASE_AZUL, b)
            Boton(miViewModel, Colores.CLASE_AMARILLO, y)
        }
    }
}

@Composable
fun Boton(miViewModel: MyViewModel, enumC: Colores, estadoColor: MutableState<Color>) {
    val estadoActual by miViewModel.estadoLiveData.observeAsState()
    Button(
        enabled = estadoActual?.boton_activo ?: false,
        shape = RectangleShape,
        colors = ButtonDefaults.buttonColors(containerColor = estadoColor.value, disabledContainerColor = estadoColor.value),
        onClick = { miViewModel.comprobar(enumC.id) }, // <--- AÑADIDO: Sin el controlador de audio aquí
        modifier = Modifier.size(145.dp).padding(6.dp)
    ) {}
}

@Composable
fun Boton_Start(miViewModel: MyViewModel) {
    var colorStart by remember { mutableStateOf(Color.Red) }
    LaunchedEffect(Unit) {
        while (true) {
            colorStart = Color.Red; delay(600); colorStart = Color.Black; delay(600)
        }
    }
    Button(
        onClick = { miViewModel.crearRandom() },
        colors = ButtonDefaults.buttonColors(containerColor = colorStart),
        modifier = Modifier.padding(top = 40.dp).width(200.dp).height(55.dp)
    ) {
        Text(text = "INICIAR PARTIDA", fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
fun BonusScreen(miViewModel: MyViewModel) {
    val opciones by Datos.listaBonusSeleccionados.collectAsState()

    Card(modifier = Modifier.fillMaxWidth().padding(16.dp), elevation = CardDefaults.cardElevation(10.dp)) {
        Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("¡BOTÍN DISPONIBLE!", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text("Escoge sabiamente tu ventaja:", fontSize = 12.sp, color = Color.DarkGray)
            Spacer(modifier = Modifier.height(15.dp))

            opciones.forEach { bonus ->
                Button(
                    onClick = { miViewModel.aplicarBonus(bonus) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF333333))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(bonus.titulo, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(bonus.descripcion, fontSize = 10.sp, color = Color.LightGray)
                    }
                }
            }
        }
    }
}

@Composable
fun PantallaGameOver(miViewModel: MyViewModel) {
    val scoreFinal by Datos.rondasSuperadas.collectAsState()
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF2B0000)), modifier = Modifier.padding(16.dp)) {
        Column(modifier = Modifier.padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("GAME OVER", fontSize = 32.sp, color = Color.Red, fontWeight = FontWeight.Black)
            Spacer(modifier = Modifier.height(10.dp))
            Text("PUNTUACIÓN TOTAL", color = Color.White, fontSize = 12.sp)
            Text(scoreFinal.toString().padStart(6, '0'), fontSize = 45.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)

            RankingUI(miViewModel, isDarkBackground = true)

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = { miViewModel.reiniciarJuego() },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
            ) { Text("VOLVER A INTENTAR", color = Color.White) }
        }
    }
}