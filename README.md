# Batalla Naval: Mini proyecto 4 (FPOE)

Juego de Batalla Naval humano contra máquina en **Java 17+ y JavaFX 21**, con arquitectura **MVC**.

El diagrama de clases, los patrones, las excepciones y las estructuras de datos están en [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md).

## Cómo abrirlo y ejecutarlo

1. En IntelliJ IDEA: **File → Open…** y elegir la carpeta del proyecto (la que tiene `pom.xml`).
2. Esperar a que Maven descargue las dependencias.
3. Ejecutar `Main` (`src/main/java/com/example/batallanaval/Main.java`), o desde la pestaña Maven: **Plugins → javafx → javafx:run**.

Las pruebas están en `src/test/java` y se corren con **Maven → Lifecycle → test**.

Las partidas se guardan en la carpeta `saves/` (`game.ser` y `player.txt`), que está en `.gitignore`.

## Estructura

```
src/main/java/com/example/batallanaval/
├── Main.java                 Punto de entrada
├── model/                    Reglas del juego (sin JavaFX, todo Serializable)
│   ├── Board, Ship, ShipType, Coordinate, Orientation, ShotResult, Shot
│   ├── Player, MachinePlayer, Game, GamePhase, Turn
│   ├── ShootingStrategy, RandomShootingStrategy      ← Strategy
│   └── exceptions/  InvalidPlacementException (marcada), CellAlreadyShotException (no marcada)
├── persistence/              GamePersistence ← Facade, SerializableFileHandler, PlainTextFileHandler
├── view/                     BoardView, FigureFactory ← Abstract Factory, ClassicFigureFactory, Views
└── controller/               WelcomeController, GameController, ShipDragHandler (arrastrar y soltar)
src/main/resources/com/example/batallanaval/
├── welcome-view.fxml, game-view.fxml   (se pueden abrir con Scene Builder)
└── styles.css
```

## Estado de las historias de usuario

| HU | Estado | Notas |
|---|---|---|
| HU-1 Colocación de barcos | ✅ | Se arrastran desde el muelle al tablero de posición (`ShipDragHandler`). Mientras se arrastra, las casillas se pintan de verde si el barco cabe y de rojo si no; la tecla **R** lo gira. Un barco ya colocado se puede mover, o quitar soltándolo fuera del tablero. También existe **«Colocar al azar»**. |
| HU-2 Disparos | ✅ | Agua (X), tocado (bomba) y hundido (llama, con el barco completo). El turno se conserva al acertar. |
| HU-3 Ver flota enemiga | ✅ | Botón «Ver flota enemiga», disponible solo antes de iniciar la batalla. |
| HU-4 IA de la máquina | ✅ | Coloca su flota al azar y dispara al azar sin repetir casillas (cola barajada). |
| HU-5 Guardado automático | ✅ | Se guarda tras cada disparo, del humano o de la máquina. |
| HU-6 Inicio del juego | ✅ | Ofrece continuar solo si la última partida no terminó. |

## Pendientes sugeridos

- [ ] Mejorar las figuras 2D en `ClassicFigureFactory` si el grupo quiere un estilo propio.
- [ ] Revisar y completar el Javadoc (**Tools → Generate JavaDoc…** en IntelliJ).
- [ ] Preguntar al profesor si los barcos pueden quedar pegados (hoy está permitido).
- [ ] Crear el repositorio en GitHub con una rama por integrante y trabajar por Pull Requests.

## Flujo de trabajo con Git (sugerido)

```
main            ← solo recibe PR revisados
└── develop     ← integración
    ├── feature/hu1-drag-and-drop      (integrante A)
    ├── feature/figuras-y-ux           (integrante B)
    └── feature/javadoc-y-pruebas      (integrante C)
```

Cada integrante trabaja en su rama, hace commits pequeños con mensajes claros y abre un **Pull Request hacia `develop`**, que otro integrante revisa antes de aprobarlo.
