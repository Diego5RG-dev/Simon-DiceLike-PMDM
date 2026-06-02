# 🎮 Simon Dice: Roguelike Edition

> Una reimaginación del clásico Simon Says para Android con mecánicas roguelike, sistema de bonus estratégico y persistencia de puntuaciones — construido con Kotlin y Jetpack Compose.

---

## 📋 Índice

1. [Descripción General](#descripción-general)
2. [Arquitectura MVVM](#arquitectura-mvvm)
3. [Máquina de Estados](#máquina-de-estados)
4. [Clases y Funciones Principales](#clases-y-funciones-principales)
   - [Datos.kt — Estado Global](#datoskt--estado-global)
   - [MyViewModel.kt — Lógica de Negocio](#myviewmodelkt--lógica-de-negocio)
   - [AudioController.kt — Gestión de Audio](#audiocontrollerkt--gestión-de-audio)
   - [RoomComponentes.kt — Persistencia](#roomcomponenteskt--persistencia)
   - [UI.kt — Interfaz de Usuario](#uikt--interfaz-de-usuario)
   - [MainActivity.kt — Punto de Entrada](#mainactivitykt--punto-de-entrada)
5. [Sistema de Bonus Roguelike](#sistema-de-bonus-roguelike)
6. [Sistema de Puntuación](#sistema-de-puntuación)
7. [Tecnologías Utilizadas](#tecnologías-utilizadas)

---

## Descripción General

**Simon Dice: Roguelike Edition** es una evolución del juego de memoria clásico donde el jugador debe reproducir secuencias de colores cada vez más largas. Lo que diferencia esta versión es su capa de mecánicas roguelike: cada tres rondas superadas, el jugador elige entre tres bonificadores aleatorios que modifican las reglas del juego, ofreciendo decisiones estratégicas de riesgo y recompensa.

La partida termina cuando el jugador falla una secuencia (salvo que disponga de bonuses defensivos). La puntuación obtenida se registra automáticamente en una base de datos local, alimentando un ranking de mejores puntuaciones persistente entre sesiones.

---

## Arquitectura MVVM

El proyecto implementa el patrón **Model-View-ViewModel**, dividiendo las responsabilidades en tres capas bien definidas:

```
┌─────────────────────────────────────────────────────────────────┐
│  VIEW  →  UI.kt + MainActivity.kt                               │
│           Composables reactivos que observan el estado          │
├─────────────────────────────────────────────────────────────────┤
│  VIEWMODEL  →  MyViewModel.kt                                   │
│               Lógica de juego, transiciones de estado,          │
│               gestión de bonus y escritura en base de datos     │
├─────────────────────────────────────────────────────────────────┤
│  MODEL  →  Datos.kt + RoomComponentes.kt                        │
│            Estado global reactivo (StateFlow) y                 │
│            persistencia local con Room Database                 │
└─────────────────────────────────────────────────────────────────┘
```

Esta separación garantiza que la UI nunca contiene lógica de negocio, el ViewModel no referencia contextos de Android (salvo a través del DAO), y el modelo es completamente independiente de la presentación.

---

## Máquina de Estados

El flujo completo del juego está gobernado por el `enum class Estados`. Cada estado define tres propiedades de comportamiento que la UI lee directamente, sin necesidad de lógica condicional adicional:

| Propiedad         | Descripción                                               |
|-------------------|-----------------------------------------------------------|
| `start_activo`    | Si el botón "Iniciar Partida" está visible y habilitado   |
| `boton_activo`    | Si los cuatro botones de colores responden a pulsaciones  |
| `colorearSecuencia` | Si la animación de parpadeo de la máquina está activa   |

### Diagrama de Transiciones

```
         ┌──────────────────────────────────────────────────────┐
         │                                                      │
         ▼                                                      │
    ┌─────────┐  pulsaStart()   ┌───────────┐                  │
    │  INICIO │ ──────────────► │ ESPERANDO │                  │
    └─────────┘                 └───────────┘                  │
                                      │                        │
                              crearRandom()                    │
                                      ▼                        │
                              ┌────────────┐                   │
                              │ GENERANDO  │ ◄──────────────┐  │
                              └────────────┘                │  │
                                      │                     │  │
                         (animación completa)               │  │
                                      ▼                     │  │
                              ┌────────────┐                │  │
                              │ ADIVINANDO │                │  │
                              └────────────┘                │  │
                               /           \                │  │
                          fallo            acierto          │  │
                            /               \               │  │
                    ┌───────┐        (cada 3 rondas)        │  │
                    │ ERROR │          ┌───────┐            │  │
                    └───────┘          │ BONUS │            │  │
                         │             └───────┘            │  │
                    reiniciar()              │               │  │
                         │          elige bonus              │  │
                         └──────────►       └───────────────┘  │
                                                               │
                         (resto de rondas sin bonus)           │
                                   └──────────────────────────┘
```

### Descripción Detallada de Cada Estado

**`INICIO`** — `start_activo=true, boton_activo=false, colorearSecuencia=false`
Es la pantalla de bienvenida. Se muestra el título del juego, el Hall of Fame con el Top 5 histórico y el botón animado "INICIAR PARTIDA". Los botones de colores están deshabilitados. La música de fondo comienza a reproducirse en cuanto se muestra esta pantalla.

**`ESPERANDO`** — `start_activo=false, boton_activo=false, colorearSecuencia=false`
Estado de transición interno. Se activa brevemente mientras `crearRandom()` prepara la nueva secuencia: limpia la lista del jugador, reinicia el flag `isPrinted` y genera el nuevo número aleatorio antes de pasar a `GENERANDO`. No tiene representación visual propia.

**`GENERANDO`** — `start_activo=false, boton_activo=false, colorearSecuencia=true`
La máquina "habla". Se reproduce la secuencia completa mediante parpadeos de los botones de colores. El `LaunchedEffect` en la UI itera sobre `secuenciaMaquina` y alterna el color de cada botón entre su tono oscuro (normal) y su tono brillante (iluminado) con retardos determinados por el modo de velocidad activo. Los botones están bloqueados para el usuario. Al terminar la animación, transiciona automáticamente a `ADIVINANDO`.

**`ADIVINANDO`** — `start_activo=false, boton_activo=true, colorearSecuencia=false`
El turno del jugador. Los cuatro botones de colores se habilitan para recibir pulsaciones. Cada pulsación invoca `comprobar()` en el ViewModel, que valida el índice pulsado contra la secuencia de la máquina en tiempo real. El texto de cabecera cambia a "¡TU TURNO!".

**`BONUS`** — `start_activo=false, boton_activo=false, colorearSecuencia=false`
Se activa cuando `victorias % 3 == 0`. El flujo del juego se pausa completamente y se muestra la pantalla de selección de botín. Se sortean 3 bonus aleatorios del enum `Bonus` y se presentan como tarjetas interactivas. El juego no continúa hasta que el jugador elige uno.

**`ERROR`** — `start_activo=false, boton_activo=false, colorearSecuencia=false`
Pantalla de Game Over. Se muestra la puntuación final, el ranking histórico actualizado (Room ya ha guardado la nueva entrada) y el botón para reiniciar. La música de fondo se detiene completamente al entrar en este estado.

---

## Clases y Funciones Principales

### `Datos.kt` — Estado Global

Objeto singleton que actúa como fuente única de verdad del estado de juego en tiempo de ejecución. Todas sus propiedades reactivas son `MutableStateFlow`, lo que permite que cualquier Composable que las observe se recomponga automáticamente ante cambios.

#### Propiedades de Estado

```kotlin
var secuenciaMaquina: MutableList<Int>
```
Lista que acumula los IDs de color que forman la secuencia a memorizar. Comienza vacía y crece un elemento por ronda. Nunca se borra durante la partida (salvo con el bonus `AMNESIA_TOTAL`), solo se reinicia al perder.

```kotlin
var secuenciaJugador: MutableList<Int>
```
Lista que registra los colores que el jugador va pulsando en el estado `ADIVINANDO`. Se compara con `secuenciaMaquina` en tiempo real. Se limpia al inicio de cada ronda nueva.

```kotlin
val victorias: MutableStateFlow<Int>
val puntuacionTotal: MutableStateFlow<Int>
val derrotas: MutableStateFlow<Int>
val rondasSuperadas: MutableStateFlow<Int>
```
Contadores del scoreboard. `rondasSuperadas` almacena el valor de `puntuacionTotal` en el momento del fallo, para mostrarlo en la pantalla de Game Over sin que el valor cambie si el ViewModel lo modifica.

```kotlin
val isPrinted: MutableStateFlow<Boolean>
```
Flag de control para evitar que la animación de `GENERANDO` se ejecute más de una vez por ronda. Se pone a `true` cuando comienza la animación y vuelve a `false` al inicio de cada nueva ronda.

```kotlin
val bonusActivo: MutableStateFlow<Bonus?>
val listaBonusSeleccionados: MutableStateFlow<List<Bonus>>
```
El bonus actualmente equipado por el jugador (puede ser nulo) y la lista de tres opciones sorteadas para la pantalla de selección.

```kotlin
val tieneVidaExtra: MutableStateFlow<Boolean>
val puntuacionDoble: MutableStateFlow<Boolean>
val modoInfierno: MutableStateFlow<Boolean>
val dobleONada: MutableStateFlow<Boolean>
```
Flags de las mecánicas activas. El `modoInfierno` es permanente para la sesión; los demás son temporales y se desactivan al superar la ronda en que se usaron.

#### Constantes de Tiempo

```kotlin
const val DELAY_NORMAL = 1000L   // 1 segundo entre colores
const val DELAY_INFIERNO = 300L  // 300ms entre colores (x3.3 más rápido)
fun delayActual() = if (modoInfierno.value) DELAY_INFIERNO else DELAY_NORMAL
```

---

### `MyViewModel.kt` — Lógica de Negocio

El cerebro de la aplicación. Extiende `ViewModel` para sobrevivir a los cambios de configuración (rotaciones de pantalla). Recibe el `ScoreDao` por inyección de dependencias desde `MainActivity`.

#### `crearRandom()`

```kotlin
fun crearRandom()
```
Función de avance de ronda. Realiza cuatro acciones en secuencia:
1. Limpia `secuenciaJugador` para el nuevo turno
2. Pone `isPrinted` a `false` para habilitar la animación
3. Transiciona el estado a `ESPERANDO`
4. Genera un entero aleatorio entre 0 y 3 (los IDs de `Colores`), lo añade a `secuenciaMaquina` y transiciona a `GENERANDO`

#### `comprobar(ordinal: Int)`

```kotlin
fun comprobar(ordinal: Int)
```
Función central de validación, invocada con cada pulsación del jugador. Su lógica en orden de prioridad:

**Validación de fallo:** Compara el último elemento añadido a `secuenciaJugador` con el mismo índice en `secuenciaMaquina`. Si no coinciden:
- Si `tieneVidaExtra` está activo: absorbe el fallo, desactiva el bonus, limpia la secuencia del jugador y reinicia la animación desde el principio de la misma ronda (sin añadir nuevo color).
- Si `dobleONada` está activo: pone `puntuacionTotal` a cero antes de registrar la derrota.
- En cualquier caso de fallo definitivo: incrementa `derrotas`, guarda `puntuacionTotal` en `rondasSuperadas`, lanza una corrutina para insertar la puntuación en Room y transiciona a `ERROR`.

**Validación de secuencia incompleta:** Si el jugador ha acertado hasta el índice actual pero aún quedan colores por adivinar (`secuenciaJugador.size < secuenciaMaquina.size`), retorna sin hacer nada.

**Victoria de ronda:** Si la secuencia del jugador está completa y es correcta, calcula los puntos según el modo activo (ver tabla en [Sistema de Puntuación](#sistema-de-puntuación)), incrementa `victorias`, desactiva los bonus temporales y decide si activar la pantalla de `BONUS` (cada 3 victorias) o continuar con `crearRandom()`.

#### `aplicarBonus(bonus: Bonus)`

```kotlin
fun aplicarBonus(bonus: Bonus)
```
Procesa la elección del jugador en la pantalla de bonus. Primero resetea todos los flags de mecánicas a `false` para evitar acumulaciones involuntarias, luego activa el efecto específico de cada bonus (ver detalle en [Sistema de Bonus Roguelike](#sistema-de-bonus-roguelike)) y finaliza siempre llamando a `crearRandom()` para continuar el juego.

#### `reiniciarJuego()`

```kotlin
fun reiniciarJuego()
```
Restaura el estado completo a los valores iniciales: limpia ambas secuencias, pone todos los contadores y flags a cero/false y transiciona a `INICIO`. La base de datos no se modifica; las puntuaciones del ranking persisten entre partidas.

#### `topScores` (StateFlow del ranking)

```kotlin
val topScores = scoreDao.getTopScores()
    .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
```
Convierte el `Flow` reactivo de Room en un `StateFlow` ligado al ciclo de vida del ViewModel. Cualquier nueva entrada en la base de datos actualiza automáticamente la UI del ranking sin necesidad de relanzar consultas manualmente.

---

### `AudioController.kt` — Gestión de Audio

Clase encargada de reproducir y gestionar la música de fondo. Se instancia en `MainActivity` y se pasa a la función composable `IU` como parámetro.

#### `playMusicaNormal()` / `playMusicaInfierno()`

Métodos públicos que delegan en `cambiarMusica()` con el ID del recurso de audio correspondiente (`R.raw.musica_normal` o `R.raw.musica_infierno`).

#### `cambiarMusica(resId: Int)`

```kotlin
private fun cambiarMusica(resId: Int)
```
Método interno con optimización de rendimiento: si el recurso solicitado ya está reproduciéndose, no hace nada (evita reiniciar la música en cada recomposición). En caso contrario, detiene y libera el `MediaPlayer` anterior, crea uno nuevo con el recurso indicado, activa el bucle infinito (`isLooping = true`) y lo inicia. Todo el proceso está sincronizado para evitar condiciones de carrera si se llama desde corrutinas.

#### `stopMusicaFondo()`

Detiene y libera el `MediaPlayer` activo, reseteando también el ID del recurso actual. Se llama desde `onDestroy()` de `MainActivity` para liberar recursos del sistema y desde la UI cuando el estado cambia a `ERROR`.

---

### `RoomComponentes.kt` — Persistencia

Define la capa de datos persistente mediante Room, la librería de abstracción sobre SQLite de Jetpack.

#### `ScoreEntity`

```kotlin
@Entity(tableName = "ranking_table")
data class ScoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val score: Int
)
```
Representa una fila en la tabla `ranking_table`. El ID se genera automáticamente; solo se persiste la puntuación numérica obtenida al final de cada partida.

#### `ScoreDao`

```kotlin
@Dao
interface ScoreDao
```
Interfaz de acceso a datos con dos operaciones:

`getTopScores()` — Consulta reactiva que devuelve un `Flow<List<ScoreEntity>>` con las 5 puntuaciones más altas ordenadas de mayor a menor. Room observa la tabla y emite una nueva lista automáticamente cada vez que se inserta una entrada.

`insertScore(score: ScoreEntity)` — Función suspendida que inserta una nueva puntuación. La estrategia `OnConflictStrategy.REPLACE` reemplaza entradas duplicadas por ID (aunque en la práctica el ID siempre es nuevo al ser autoincremental).

#### `AppDatabase`

```kotlin
@Database(entities = [ScoreEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase()
```
Clase abstracta que Room implementa en tiempo de compilación mediante KSP. Expone el `ScoreDao` y define la versión del esquema.

---

### `UI.kt` — Interfaz de Usuario

Contiene todos los Composables de la aplicación. La función raíz `IU` orquesta la música y delega en composables específicos según el estado activo.

#### `IU(miViewModel, audioController)`

Composable raíz. Observa `estadoLiveData` y `modoInfierno` mediante `observeAsState` y `collectAsState`. Contiene dos `LaunchedEffect`:

El primero responde a cambios de estado y modo de infierno para gestionar la música: silencio en `ERROR`, `playMusicaInfierno()` si el modo está activo, `playMusicaNormal()` en cualquier otro caso.

El segundo gestiona la animación de parpadeo en `GENERANDO`: itera la secuencia y alterna los `MutableState<Color>` de cada botón con retardos apropiados. El flag `isPrinted` garantiza que la animación no se repita si el estado `GENERANDO` se reobserva sin haber cambiado realmente.

#### `CuadriculaBotones` y `Boton`

`CuadriculaBotones` organiza los cuatro botones en una cuadrícula 2×2. Cada `Boton` composable recibe su `Colores` enum y un `MutableState<Color>` que la animación de la máquina modifica externamente. El estado `boton_activo` del estado actual habilita o deshabilita los botones de forma automática.

#### `BonusScreen`

Renderiza la pantalla de selección de botín. Observa `listaBonusSeleccionados` y genera un botón por cada opción sorteada, mostrando título y descripción del bonus. Al pulsar, llama a `aplicarBonus()` en el ViewModel.

#### `PantallaGameOver`

Muestra la puntuación final, el ranking (a través de `RankingUI`) y el botón de reinicio sobre un fondo rojo oscuro que refuerza la sensación de derrota.

#### `RankingUI`

Composable reutilizable que muestra el Top 5 del Hall of Fame. Se usa tanto en `INICIO` (fondo claro) como en `ERROR` (fondo oscuro), adaptando el color del texto mediante el parámetro `isDarkBackground`. El primer puesto se destaca en color dorado.

---

### `MainActivity.kt` — Punto de Entrada

Gestiona el ciclo de vida de la aplicación Android. En `onCreate()`:
1. Construye la base de datos Room con `databaseBuilder`
2. Crea el `ViewModel` mediante una `ViewModelProvider.Factory` personalizada que inyecta el `ScoreDao`
3. Instancia el `AudioController` con el contexto de la Activity
4. Llama a `setContent` con el composable raíz `IU`

En `onDestroy()` llama a `stopMusicaFondo()` para liberar el `MediaPlayer` cuando la aplicación se cierra.

---

## Sistema de Bonus Roguelike

Cada tres rondas superadas, el juego sortea 3 bonus aleatorios del enum `Bonus`. El jugador elige uno. Los bonus están clasificados en **temporales** (duran hasta que falla o acaba la siguiente ronda) y **permanentes** (activos para el resto de la sesión).

### ❤️ Vida Extra
`esTemporal: true`

Activa el flag `tieneVidaExtra`. Si el jugador falla la secuencia con este bonus activo, en lugar de terminar la partida, el juego absorbe el error: desactiva el bonus, limpia la secuencia del jugador y reinicia la animación de la ronda actual desde el principio (la máquina vuelve a mostrar la misma secuencia sin añadir un color nuevo). El jugador tiene una segunda oportunidad para memorizar y repetirla correctamente. Solo funciona una vez.

### ⭐ Puntuación Doble
`esTemporal: true`

Activa el flag `puntuacionDoble`. Durante la siguiente ronda superada, los puntos otorgados son 200 en lugar de los 100 habituales. Se desactiva automáticamente al superar la ronda, volviendo a la puntuación normal.

### 🔥 Modo Infierno
`esTemporal: false`

Activa el flag `modoInfierno` de forma **permanente** para el resto de la sesión. Reduce el tiempo de animación de cada color de 1000ms a 300ms, haciendo la secuencia más de tres veces más rápida. A cambio, cada ronda superada en este modo otorga 500 puntos en lugar de 100. También cambia la música de fondo a la pista de infierno y colorea el marcador de puntuación en rojo. No puede desactivarse una vez elegido.

### 💰 Recompensa Directa
`esTemporal: true`

El único bonus con efecto inmediato. Al elegirlo, suma 800 puntos a `puntuacionTotal` al instante y se marca como `null` sin necesidad de superar ninguna ronda. Es la opción más segura cuando el jugador prefiere garantizar puntos sin asumir riesgos.

### 🎲 Amnesia Total
`esTemporal: true`

Reemplaza completamente la secuencia de la máquina manteniendo su longitud actual: borra `secuenciaMaquina` y la regenera con el mismo número de colores aleatorios. Útil cuando la secuencia actual es muy difícil; ofrece una nueva secuencia de la misma dificultad con la esperanza de que sea más fácil de memorizar.

### 🎭 Doble o Nada
`esTemporal: true`

El bonus de mayor riesgo y recompensa. Activa el flag `dobleONada`. Si el jugador supera la siguiente ronda, obtiene 600 puntos. Si falla, además de terminar la partida, `puntuacionTotal` se pone a cero antes de guardarse en el ranking. Los jugadores que eligen este bonus apuestan todo lo acumulado hasta el momento.

---

## Sistema de Puntuación

La puntuación se calcula al superar cada ronda según la tabla de prioridad:

| Condición activa                    | Puntos por ronda |
|-------------------------------------|------------------|
| `modoInfierno`                      | 500 pts          |
| `dobleONada` (y acierto)            | 600 pts          |
| `puntuacionDoble`                   | 200 pts          |
| Sin bonus (modo normal)             | 100 pts          |

La prioridad está codificada como una expresión `when` en `comprobar()`. El modo infierno tiene la mayor prioridad; si está activo, los otros modificadores no se evalúan.

Al finalizar la partida (estado `ERROR`), la puntuación se guarda en Room mediante una corrutina en `viewModelScope`, garantizando que la operación de base de datos no bloquea el hilo principal. El ranking se actualiza en tiempo real gracias al `Flow` reactivo de Room.

---

## Tecnologías Utilizadas

| Tecnología | Versión | Uso en el proyecto |
|---|---|---|
| **Kotlin** | — | Lenguaje principal de desarrollo |
| **Jetpack Compose** | — | Framework de UI declarativa reactiva |
| **ViewModel** | Jetpack | Supervivencia de estado ante cambios de configuración |
| **LiveData** | Jetpack | Observación del estado de juego desde la UI |
| **StateFlow** | Kotlin Coroutines | Estado reactivo del modelo de datos global |
| **Room Persistence Library** | Jetpack | Base de datos SQLite gestionada para el ranking |
| **KSP** | — | Procesamiento de anotaciones de Room en tiempo de compilación |
| **Coroutines** (`viewModelScope`) | Kotlin | Operaciones asíncronas de base de datos sin bloquear la UI |
| **MediaPlayer** | Android SDK | Reproducción de música de fondo en bucle |

---

*Simon Dice: Roguelike Edition — Un proyecto de estudio que demuestra la integración de MVVM, Jetpack Compose, Room y mecánicas de diseño de juegos en Android.*
