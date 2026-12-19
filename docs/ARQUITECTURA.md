# Arquitectura: Batalla Naval

## Diagrama de clases

```mermaid
classDiagram
    direction TB

    %% ================= MODELO =================
    namespace model {
        class Coordinate {
            <<record>>
            +int row
            +int col
            +isInside() boolean
            +toLabel() String
        }
        class Orientation {
            <<enum>>
            HORIZONTAL
            VERTICAL
            +rotate() Orientation
        }
        class ShipType {
            <<enum>>
            PORTAAVIONES
            SUBMARINO
            DESTRUCTOR
            FRAGATA
            +getSize() int
            +getCountInFleet() int
        }
        class ShotResult {
            <<enum>>
            AGUA
            TOCADO
            HUNDIDO
        }
        class Ship {
            -ShipType type
            -Coordinate origin
            -Orientation orientation
            -Set~Coordinate~ hits
            +getCells() List~Coordinate~
            +occupies(Coordinate) boolean
            +registerHit(Coordinate)
            +isSunk() boolean
        }
        class Board {
            +int SIZE$
            -Ship[][] grid
            -List~Ship~ ships
            -HashMap shots
            +canPlace(ShipType, Coordinate, Orientation) boolean
            +canMove(Ship, Coordinate, Orientation) boolean
            +placeShip(Ship)
            +moveShip(Ship, Coordinate, Orientation) Ship
            +removeShip(Ship)
            +placeFleetRandomly(Random)
            +shoot(Coordinate) ShotResult
            +isFleetComplete() boolean
            +allShipsSunk() boolean
            +getSunkCount() int
        }
        class Player {
            -String nickname
            -Board board
        }
        class MachinePlayer {
            -ShootingStrategy strategy
            +chooseTarget(Board) Coordinate
        }
        class Game {
            -Player human
            -MachinePlayer machine
            -GamePhase phase
            -Turn turn
            +placeHumanShip(Ship)
            +moveHumanShip(Ship, Coordinate, Orientation) Ship
            +removeHumanShip(Ship)
            +startBattle()
            +humanShoots(Coordinate) Shot
            +machineShoots() Shot
            +isFinished() boolean
        }
        class Shot {
            <<record>>
            +Coordinate coordinate
            +ShotResult result
        }
        class GamePhase {
            <<enum>>
            PLACEMENT
            PLAYING
            FINISHED
        }
        class Turn {
            <<enum>>
            HUMAN
            MACHINE
        }
        class ShootingStrategy {
            <<interface>>
            +nextTarget(Board) Coordinate
        }
        class RandomShootingStrategy {
            -Deque~Coordinate~ pending
        }
    }

    %% ================= EXCEPCIONES =================
    namespace exceptions {
        class InvalidPlacementException {
            <<checked, propia>>
        }
        class CellAlreadyShotException {
            <<unchecked, propia>>
        }
    }

    %% ================= PERSISTENCIA =================
    namespace persistence {
        class GamePersistence {
            <<Facade>>
            +save(Game)
            +load() Game
            +hasUnfinishedGame() boolean
            +readPlayerSummary() String
        }
        class SerializableFileHandler {
            +write(Object, Path)
            +read(Path) Object
        }
        class PlainTextFileHandler {
            +writeLines(List~String~, Path)
            +readLines(Path) List~String~
        }
    }

    %% ================= VISTA =================
    namespace view {
        class BoardView {
            +render(Board, boolean showShips)
            +setOnCellClicked(Consumer~Coordinate~)
            +showPreview(List~Coordinate~, boolean valid)
            +clearPreview()
        }
        class FigureFactory {
            <<interface, Abstract Factory>>
            +createShip(ShipType, Orientation, double) Node
            +createWaterMark(double) Node
            +createHitMark(double) Node
            +createSunkMark(double) Node
        }
        class ClassicFigureFactory
    }

    %% ================= CONTROLADOR =================
    namespace controller {
        class WelcomeController
        class GameController
    }

    Ship --> ShipType
    Ship --> Orientation
    Ship --> "1..*" Coordinate
    Board "1" o-- "0..10" Ship : ships (Lista)
    Board --> ShotResult : shots (Tabla)
    Player "1" *-- "1" Board
    MachinePlayer --|> Player
    MachinePlayer --> ShootingStrategy : Strategy
    RandomShootingStrategy ..|> ShootingStrategy
    Game *-- Player : human
    Game *-- MachinePlayer : machine
    Game --> GamePhase
    Game --> Turn
    Game ..> Shot
    Board ..> InvalidPlacementException : throws
    Board ..> CellAlreadyShotException : throws

    GamePersistence --> SerializableFileHandler : game.ser
    GamePersistence --> PlainTextFileHandler : player.txt
    GamePersistence ..> Game

    ClassicFigureFactory ..|> FigureFactory
    BoardView --> FigureFactory

    WelcomeController --> GamePersistence
    WelcomeController ..> GameController : abre
    GameController --> Game
    GameController --> BoardView : 2 tableros
    GameController --> GamePersistence : autoguardado
```

## Capas (MVC)

| Paquete | Responsabilidad | ¿Conoce JavaFX? |
|---|---|---|
| `model` | Reglas del juego: tableros, barcos, disparos, turnos e IA | **No**, y por eso se puede serializar |
| `model.exceptions` | Excepciones propias | No |
| `persistence` | Guardar y cargar (archivos `.ser` y `.txt`) | No |
| `view` | Dibujar los tableros y las figuras 2D | Sí |
| `controller` | Recibir eventos de la vista, llamar al modelo y refrescar la vista | Sí |

Regla de oro: **el modelo nunca importa nada de `javafx`**. Si lo hace, `ObjectOutputStream` falla al serializar.

## Patrones de diseño

| Tipo | Patrón | Clases | Por qué |
|---|---|---|---|
| Creacional | **Abstract Factory** | `FigureFactory` → `ClassicFigureFactory` | Crea la "familia" de figuras 2D (barco, agua, tocado, hundido). Un tema visual nuevo es otra fábrica, sin tocar `BoardView`. |
| Estructural | **Facade** | `GamePersistence` → `SerializableFileHandler` y `PlainTextFileHandler` | El controlador solo llama a `save(game)` y `load()`, sin saber que hay dos archivos y dos formatos. |
| Comportamiento | **Strategy** | `ShootingStrategy` → `RandomShootingStrategy` | La forma de disparar de la máquina es intercambiable. Una IA más lista es otra clase. |

## Estructuras de datos

| Estructura | Dónde | Uso |
|---|---|---|
| **Lista** (`ArrayList<Ship>`) | `Board.ships` | Los barcos colocados |
| **Tabla hash** (`HashMap<Coordinate, ShotResult>`) | `Board.shots` | Resultado de cada disparo recibido |
| **Cola** (`ArrayDeque<Coordinate>`) | `RandomShootingStrategy.pending` | Casillas barajadas que faltan por disparar, sin repetir nunca |
| Matriz (`Ship[10][10]`) | `Board.grid` | Saber en O(1) qué barco hay en una casilla |

## Excepciones

| Tipo | Clase | Se lanza en | Se atrapa en |
|---|---|---|---|
| Propia, **marcada** | `InvalidPlacementException extends Exception` | `Board.placeShip`, `Board.moveShip` | `GameController`, al soltar o girar un barco en un lugar inválido: muestra el motivo |
| Propia, **no marcada** | `CellAlreadyShotException extends RuntimeException` | `Board.shoot` | `GameController`, al hacer clic en una casilla ya disparada |
| Java, **marcada** | `IOException`, `ClassNotFoundException` | `GamePersistence` | Los controladores, que muestran una alerta |
| Java, **no marcada** | `IllegalArgumentException`, `IllegalStateException` | `Coordinate`, `Game`, `Player` | Errores de programación, como disparar fuera de turno |

## Archivos generados (carpeta `saves/` junto al proyecto)

| Archivo | Tipo | Contenido |
|---|---|---|
| `game.ser` | Serializable | El objeto `Game` completo: ambos tableros, turno, fase e IA |
| `player.txt` | Plano | `nickname`, barcos enemigos hundidos y barcos propios perdidos |

## Flujo de pantallas

1. **Bienvenida** (`welcome-view.fxml`): si hay una partida sin terminar, ofrece **Continuar** (HU-6). Si no, pide el nickname y permite **Nuevo juego**.
2. **Juego** (`game-view.fxml`), fase **PLACEMENT**: el jugador coloca su flota (HU-1) arrastrando los barcos desde el **muelle** al tablero de posición. Mientras arrastra ve una sombra verde (cabe) o roja (no cabe). Puede mover un barco ya colocado, girarlo con clic derecho, devolverlo al muelle arrastrándolo hasta allí, cambiar la orientación del muelle con la tecla **R**, o usar «Colocar al azar» y «Quitar todos». Desde aquí puede **ver la flota enemiga** (HU-3). Botón **Iniciar batalla**.

### Cómo funciona arrastrar y soltar (HU-1)

| Evento de JavaFX | Nodo | Qué hace `GameController` |
|---|---|---|
| `DRAG_DETECTED` | Barco del muelle o tablero de posición | Guarda qué se arrastra (`DragInfo`) y llama `startDragAndDrop` con una imagen del barco |
| `DRAG_OVER` | Tablero de posición | Calcula la casilla inicial y pide a `Board.canPlace`/`canMove` si cabe. Pinta la sombra con `BoardView.showPreview` |
| `DRAG_DROPPED` | Tablero de posición | `Game.placeHumanShip` o `moveHumanShip` en un `try/catch` de `InvalidPlacementException`. Luego guarda |
| `DRAG_DROPPED` | Muelle (panel lateral) | `Game.removeHumanShip`: el barco vuelve al muelle |
| `DRAG_DONE` | Origen del arrastre | Limpia la sombra y redibuja |
| `MOUSE_CLICKED` (botón derecho) | Tablero de posición | Gira el barco en su sitio con `moveHumanShip` |
3. **Juego**, fase **PLAYING**: clic en el tablero principal para disparar (HU-2). La máquina responde (HU-4). Se guarda tras cada disparo (HU-5).
4. **Juego**, fase **FINISHED**: se anuncia el ganador. Al volver a abrir el juego empieza una partida nueva (HU-6).
