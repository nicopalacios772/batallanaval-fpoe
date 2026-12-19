package com.example.batallanaval.controller;

import com.example.batallanaval.model.Board;
import com.example.batallanaval.model.Coordinate;
import com.example.batallanaval.model.Game;
import com.example.batallanaval.model.GamePhase;
import com.example.batallanaval.model.Orientation;
import com.example.batallanaval.model.Ship;
import com.example.batallanaval.model.ShipType;
import com.example.batallanaval.model.Shot;
import com.example.batallanaval.model.ShotResult;
import com.example.batallanaval.model.Turn;
import com.example.batallanaval.model.exceptions.CellAlreadyShotException;
import com.example.batallanaval.model.exceptions.InvalidPlacementException;
import com.example.batallanaval.persistence.GamePersistence;
import com.example.batallanaval.view.BoardView;
import com.example.batallanaval.view.ClassicFigureFactory;
import com.example.batallanaval.view.FigureFactory;
import com.example.batallanaval.view.Views;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.util.Random;

/**
 * Controlador de la pantalla de juego.
 * <p>
 * Su trabajo es siempre el mismo ciclo: <b>recibir un evento</b> (clic, arrastre,
 * botón, fin de una pausa), <b>pedirle al modelo</b> que haga la jugada,
 * <b>guardar</b> y <b>volver a dibujar</b>. Las reglas del juego no están aquí,
 * están en {@link Game} y {@link Board}.
 * </p>
 */
public class GameController {

    private static final double CELL_SIZE = 36;
    /** Pausa antes de cada disparo de la máquina, para que el jugador alcance a verlo. */
    private static final Duration MACHINE_DELAY = Duration.millis(800);
    /** Ancho útil del panel lateral (220 de ancho menos el relleno de la tarjeta). */
    private static final double SIDE_PANEL_CONTENT_WIDTH = 188;

    @FXML
    private Label playerLabel;
    @FXML
    private Label statusLabel;
    @FXML
    private Label scoreLabel;
    @FXML
    private Label positionHint;
    @FXML
    private Label principalHint;
    @FXML
    private StackPane positionBoardHolder;
    @FXML
    private StackPane principalBoardHolder;
    @FXML
    private VBox sidePanel;
    @FXML
    private HBox placementPanel;
    @FXML
    private ToggleButton revealButton;
    @FXML
    private Button startButton;

    private final FigureFactory figures = new ClassicFigureFactory();
    private final Random random = new Random();
    private BoardView positionBoard;
    private BoardView principalBoard;
    private Game game;
    private GamePersistence persistence;
    private PauseTransition machineDelay;

    /** Orientación con la que salen los barcos del muelle. Se cambia con R o con el botón «Girar». */
    private Orientation dockOrientation = Orientation.HORIZONTAL;
    /** El arrastre en curso, o {@code null} si no se está arrastrando nada. */
    private DragInfo drag;

    /**
     * Datos de un barco que se está arrastrando.
     *
     * @param type        tipo de barco
     * @param orientation orientación con la que quedará al soltarlo
     * @param grabIndex   de qué casilla del barco lo agarró el mouse (0 = la primera).
     *                    Sirve para que el barco caiga justo bajo el cursor.
     * @param ship        el barco del tablero que se está moviendo, o {@code null}
     *                    si viene del muelle (es un barco nuevo)
     */
    private record DragInfo(ShipType type, Orientation orientation, int grabIndex, Ship ship) {
    }

    /**
     * Lo llama el {@code FXMLLoader}: crea los dos tableros y conecta sus eventos.
     */
    @FXML
    private void initialize() {
        positionBoard = new BoardView(CELL_SIZE, figures);
        principalBoard = new BoardView(CELL_SIZE, figures);
        positionBoardHolder.getChildren().setAll(positionBoard);
        principalBoardHolder.getChildren().setAll(principalBoard);

        // HU-2: clic en el tablero principal para disparar.
        principalBoard.setOnCellClicked(this::onPrincipalCellClicked);

        // HU-1: arrastrar y soltar barcos en el tablero de posición.
        positionBoard.setOnDragDetected(this::onBoardDragDetected);
        positionBoard.setOnDragOver(this::onBoardDragOver);
        positionBoard.setOnDragExited(event -> positionBoard.clearPreview());
        positionBoard.setOnDragDropped(this::onBoardDragDropped);
        positionBoard.setOnDragDone(event -> endDrag());
        positionBoard.setOnMouseClicked(this::onPositionBoardClicked);

        // HU-1: soltar sobre el muelle un barco del tablero lo devuelve al muelle.
        sidePanel.setOnDragOver(this::onDockDragOver);
        sidePanel.setOnDragDropped(this::onDockDragDropped);
    }

    /**
     * Recibe la partida que se va a jugar. Lo llama {@link WelcomeController}
     * justo después de cargar esta pantalla.
     *
     * @param game        partida nueva o recuperada
     * @param persistence objeto encargado de guardar la partida
     */
    public void init(Game game, GamePersistence persistence) {
        this.game = game;
        this.persistence = persistence;
        playerLabel.setText("Capitán: " + game.getHuman().getNickname());
        statusLabel.setText(initialMessage());

        // Tecla R: girar los barcos del muelle. Se registra en la escena para que
        // funcione sin importar qué botón tenga el foco.
        statusLabel.getScene().addEventHandler(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.R && game.getPhase() == GamePhase.PLACEMENT) {
                rotateDock();
            }
        });

        refresh();
        if (game.getPhase() == GamePhase.PLAYING && game.getTurn() == Turn.MACHINE) {
            // La partida se guardó justo cuando le tocaba a la máquina.
            scheduleMachineTurn();
        }
    }

    // ------------------------------------------------------------------
    // Fase de colocación: botones
    // ------------------------------------------------------------------

    /** Botón «Colocar al azar». */
    @FXML
    private void onRandomPlacement() {
        game.placeHumanFleetRandomly(random);
        statusLabel.setText("Flota colocada al azar. Puedes moverla, repetir o iniciar la batalla.");
        autoSave();
        refresh();
    }

    /** Botón «Quitar todos»: devuelve todos los barcos al muelle. */
    @FXML
    private void onClearShips() {
        game.clearHumanShips();
        statusLabel.setText("Tablero vacío. Arrastra tus barcos desde el muelle.");
        autoSave();
        refresh();
    }

    /** Botón «Ver flota enemiga» (HU-3). Solo existe durante la colocación. */
    @FXML
    private void onToggleReveal() {
        refresh();
    }

    /** Botón «Iniciar batalla». */
    @FXML
    private void onStartBattle() {
        try {
            game.startBattle();
        } catch (IllegalStateException e) {
            statusLabel.setText(e.getMessage());
            return;
        }
        revealButton.setSelected(false);
        statusLabel.setText("¡Comienza la batalla! Dispara en el tablero principal.");
        autoSave();
        refresh();
    }

    /** Botón «Girar» del muelle o tecla R. */
    private void rotateDock() {
        dockOrientation = dockOrientation.rotate();
        refresh();
    }

    // ------------------------------------------------------------------
    // Fase de colocación: arrastrar y soltar (HU-1)
    //
    // JavaFX maneja el arrastre con eventos, en este orden:
    //  1. DRAG_DETECTED en el nodo de origen: ahí se llama startDragAndDrop().
    //  2. DRAG_OVER en el nodo destino, cada vez que el mouse se mueve encima.
    //     Si el destino acepta, se llama acceptTransferModes().
    //  3. DRAG_DROPPED en el destino cuando se suelta el botón.
    //  4. DRAG_DONE en el origen, al terminar (se haya soltado bien o no).
    // ------------------------------------------------------------------

    /** 1. Empezar a arrastrar un barco que ya está en el tablero (para moverlo). */
    private void onBoardDragDetected(MouseEvent event) {
        // Solo con el botón izquierdo: el derecho es para girar.
        if (game.getPhase() != GamePhase.PLACEMENT || event.getButton() != MouseButton.PRIMARY) {
            return;
        }
        Coordinate cell = positionBoard.coordinateAt(event.getX(), event.getY());
        Ship ship = (cell == null) ? null : humanBoard().getShipAt(cell);
        if (ship == null) {
            return; // Se arrastró sobre agua: no hay nada que mover.
        }
        int grabIndex = ship.getCells().indexOf(cell);
        double along = grabIndex * CELL_SIZE + CELL_SIZE / 2;
        boolean horizontal = ship.getOrientation() == Orientation.HORIZONTAL;
        startDrag(positionBoard, new DragInfo(ship.getType(), ship.getOrientation(), grabIndex, ship),
                horizontal ? along : CELL_SIZE / 2, horizontal ? CELL_SIZE / 2 : along);
        event.consume();
    }

    /** 1. Empezar a arrastrar un barco nuevo desde el muelle. */
    private void onDockShipDragDetected(MouseEvent event, Node source, ShipType type) {
        if (event.getButton() != MouseButton.PRIMARY) {
            return;
        }
        double along = (dockOrientation == Orientation.HORIZONTAL) ? event.getX() : event.getY();
        int grabIndex = Math.max(0, Math.min(type.getSize() - 1, (int) (along / CELL_SIZE)));
        startDrag(source, new DragInfo(type, dockOrientation, grabIndex, null), event.getX(), event.getY());
        event.consume();
    }

    /**
     * Inicia el arrastre: guarda qué se arrastra y pone como imagen una copia
     * de la figura del barco, que sigue al cursor.
     */
    private void startDrag(Node source, DragInfo info, double offsetX, double offsetY) {
        drag = info;
        Dragboard dragboard = source.startDragAndDrop(TransferMode.MOVE);
        ClipboardContent content = new ClipboardContent();
        content.putString(info.type().name()); // JavaFX exige poner algo en el Dragboard.
        dragboard.setContent(content);

        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);
        Image image = figures.createShip(info.type(), info.orientation(), CELL_SIZE).snapshot(params, null);
        dragboard.setDragView(image, offsetX, offsetY);
    }

    /** 2. El barco pasa por encima del tablero: pintar la sombra verde o roja. */
    private void onBoardDragOver(DragEvent event) {
        if (drag == null) {
            return;
        }
        Coordinate origin = dropOrigin(event.getX(), event.getY());
        if (origin == null) {
            positionBoard.clearPreview(); // El mouse está sobre los encabezados.
            return;
        }
        positionBoard.showPreview(Ship.cellsFor(drag.type(), origin, drag.orientation()), canDrop(origin));
        // Se acepta aunque la posición no sea válida: al soltar, el modelo lanza
        // InvalidPlacementException y se le muestra el motivo al jugador.
        event.acceptTransferModes(TransferMode.MOVE);
        event.consume();
    }

    /** 3. Se soltó el barco sobre el tablero: pedirle al modelo que lo coloque o lo mueva. */
    private void onBoardDragDropped(DragEvent event) {
        if (drag == null) {
            return;
        }
        Coordinate origin = dropOrigin(event.getX(), event.getY());
        boolean placed = false;
        if (origin != null) {
            try {
                if (drag.ship() == null) {
                    game.placeHumanShip(new Ship(drag.type(), origin, drag.orientation()));
                    statusLabel.setText(drag.type().getDisplayName() + " colocado." + placementProgress());
                } else {
                    game.moveHumanShip(drag.ship(), origin, drag.orientation());
                    statusLabel.setText(drag.type().getDisplayName() + " movido." + placementProgress());
                }
                placed = true;
                autoSave();
            } catch (InvalidPlacementException e) {
                // Excepción propia marcada: el barco no se coloca y se explica por qué.
                statusLabel.setText(e.getMessage());
            }
        }
        event.setDropCompleted(placed);
        event.consume();
        endDrag();
    }

    /** 2. Un barco del tablero pasa por encima del muelle: se acepta para devolverlo. */
    private void onDockDragOver(DragEvent event) {
        if (drag != null && drag.ship() != null) {
            event.acceptTransferModes(TransferMode.MOVE);
        }
        event.consume();
    }

    /** 3. Se soltó un barco del tablero sobre el muelle: se quita del tablero. */
    private void onDockDragDropped(DragEvent event) {
        if (drag == null || drag.ship() == null) {
            return;
        }
        game.removeHumanShip(drag.ship());
        statusLabel.setText(drag.type().getDisplayName() + " devuelto al muelle.");
        autoSave();
        event.setDropCompleted(true);
        event.consume();
        endDrag();
    }

    /** 4. Terminó el arrastre (bien o mal): limpiar y redibujar. */
    private void endDrag() {
        drag = null;
        positionBoard.clearPreview();
        refresh();
    }

    /** Clic derecho sobre un barco del tablero: girarlo en su sitio. */
    private void onPositionBoardClicked(MouseEvent event) {
        if (game.getPhase() != GamePhase.PLACEMENT || event.getButton() != MouseButton.SECONDARY) {
            return;
        }
        Coordinate cell = positionBoard.coordinateAt(event.getX(), event.getY());
        Ship ship = (cell == null) ? null : humanBoard().getShipAt(cell);
        if (ship == null) {
            return;
        }
        try {
            game.moveHumanShip(ship, ship.getOrigin(), ship.getOrientation().rotate());
            statusLabel.setText(ship.getType().getDisplayName() + " girado.");
            autoSave();
        } catch (InvalidPlacementException e) {
            statusLabel.setText("No se puede girar ahí: " + e.getMessage());
        }
        refresh();
    }

    /**
     * Calcula en qué casilla empezaría el barco si se suelta con el mouse en (x, y).
     * Si el jugador agarró el barco por su tercera casilla, el barco empieza dos
     * casillas antes del cursor.
     *
     * @return la casilla inicial, o {@code null} si el mouse no está sobre una casilla
     */
    private Coordinate dropOrigin(double x, double y) {
        Coordinate cursor = positionBoard.coordinateAt(x, y);
        if (cursor == null) {
            return null;
        }
        return drag.orientation() == Orientation.HORIZONTAL
                ? new Coordinate(cursor.row(), cursor.col() - drag.grabIndex())
                : new Coordinate(cursor.row() - drag.grabIndex(), cursor.col());
    }

    /** Pregunta al modelo si el barco arrastrado cabría empezando en {@code origin}. */
    private boolean canDrop(Coordinate origin) {
        return drag.ship() == null
                ? humanBoard().canPlace(drag.type(), origin, drag.orientation())
                : humanBoard().canMove(drag.ship(), origin, drag.orientation());
    }

    // ------------------------------------------------------------------
    // Eventos de la batalla
    // ------------------------------------------------------------------

    /** Clic en una casilla del tablero principal (HU-2). */
    private void onPrincipalCellClicked(Coordinate target) {
        if (game.getPhase() != GamePhase.PLAYING || game.getTurn() != Turn.HUMAN) {
            return;
        }
        Shot shot;
        try {
            shot = game.humanShoots(target);
        } catch (CellAlreadyShotException e) {
            statusLabel.setText(e.getMessage());
            return;
        }
        statusLabel.setText(describeHumanShot(shot));
        afterEachMove();
    }

    /**
     * Programa el disparo de la máquina después de una pausa (HU-4).
     * Se usa {@link PauseTransition} y no {@code Thread.sleep}: dormir el hilo de
     * JavaFX congelaría la ventana.
     */
    private void scheduleMachineTurn() {
        machineDelay = new PauseTransition(MACHINE_DELAY);
        machineDelay.setOnFinished(event -> {
            Shot shot = game.machineShoots();
            statusLabel.setText(describeMachineShot(shot));
            afterEachMove();
        });
        machineDelay.play();
    }

    /** Lo que pasa después de cualquier disparo, sea del humano o de la máquina. */
    private void afterEachMove() {
        autoSave(); // HU-5: se guarda tras cada jugada.
        refresh();
        if (game.isFinished()) {
            showGameOver();
        } else if (game.getTurn() == Turn.MACHINE) {
            scheduleMachineTurn();
        }
    }

    /** Botón «Menú principal». */
    @FXML
    private void onBackToMenu() {
        if (game.getPhase() == GamePhase.PLAYING) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "La partida queda guardada y podrás continuarla desde el menú.",
                    ButtonType.OK, ButtonType.CANCEL);
            confirm.setTitle("Menú principal");
            confirm.setHeaderText("¿Volver al menú principal?");
            if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
                return;
            }
        }
        if (machineDelay != null) {
            machineDelay.stop();
        }
        try {
            Views.show((Stage) statusLabel.getScene().getWindow(), Views.WELCOME);
        } catch (IOException e) {
            statusLabel.setText("No se pudo abrir el menú: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Dibujo y mensajes
    // ------------------------------------------------------------------

    /** Vuelve a dibujar todo a partir del estado actual del modelo. */
    private void refresh() {
        Board humanBoard = humanBoard();
        Board machineBoard = game.getMachine().getBoard();
        GamePhase phase = game.getPhase();
        boolean placing = phase == GamePhase.PLACEMENT;
        boolean revealing = placing && revealButton.isSelected();
        boolean humanTurn = phase == GamePhase.PLAYING && game.getTurn() == Turn.HUMAN;

        positionBoard.render(humanBoard, true);
        // Al terminar se revela la flota enemiga que quedó a flote.
        principalBoard.render(machineBoard, revealing || phase == GamePhase.FINISHED);
        principalBoard.setActive(humanTurn);

        // Panel lateral: muelle mientras se coloca, leyenda durante la batalla.
        if (placing) {
            buildDock();
        } else {
            buildLegend();
        }
        placementPanel.setVisible(placing);
        placementPanel.setManaged(placing);
        startButton.setDisable(!humanBoard.isFleetComplete());

        positionHint.setText(placing ? "Arrastra aquí tus barcos · clic derecho para girar" : "Tu flota (solo observación)");
        if (placing) {
            principalHint.setText(revealing ? "Modo verificación: flota enemiga visible" : "Territorio enemigo");
        } else if (phase == GamePhase.PLAYING) {
            principalHint.setText(humanTurn ? "Tu turno: elige una casilla" : "Turno de la máquina…");
        } else {
            principalHint.setText("Partida terminada");
        }

        scoreLabel.setText("Barcos enemigos hundidos: " + game.getEnemyShipsSunk() + "/" + ShipType.totalShips()
                + "     Barcos propios perdidos: " + game.getOwnShipsLost() + "/" + ShipType.totalShips());
    }

    /**
     * Dibuja el muelle: los barcos que faltan por colocar, con la orientación
     * actual, listos para arrastrar.
     */
    private void buildDock() {
        Label title = new Label("Muelle");
        title.getStyleClass().add("legend-title");

        Button rotate = new Button("Girar: "
                + (dockOrientation == Orientation.HORIZONTAL ? "horizontal" : "vertical") + "  (R)");
        rotate.setMaxWidth(Double.MAX_VALUE);
        rotate.setOnAction(event -> rotateDock());

        // En horizontal los barcos van uno debajo del otro; en vertical, uno al lado del otro.
        Pane ships = (dockOrientation == Orientation.HORIZONTAL) ? new VBox(10) : new HBox(12);
        for (ShipType type : ShipType.values()) {
            int remaining = type.getCountInFleet() - humanBoard().countPlaced(type);
            if (remaining > 0) {
                ships.getChildren().add(dockEntry(type, remaining));
            }
        }
        if (ships.getChildren().isEmpty()) {
            ships.getChildren().add(smallLabel("¡Flota completa! Ya puedes iniciar la batalla."));
        }

        sidePanel.getChildren().setAll(
                title,
                smallLabel("Arrastra cada barco al tablero de posición."),
                rotate,
                ships,
                smallLabel("Clic derecho sobre un barco del tablero para girarlo. Arrástralo aquí para quitarlo."));
    }

    /** Un barco del muelle: su figura (arrastrable) y cuántos quedan de ese tipo. */
    private Node dockEntry(ShipType type, int remaining) {
        Pane holder = new Pane(figures.createShip(type, dockOrientation, CELL_SIZE));
        holder.getStyleClass().add("dock-ship");
        holder.setOnDragDetected(event -> onDockShipDragDetected(event, holder, type));
        holder.setOnDragDone(event -> endDrag());
        Tooltip.install(holder, new Tooltip(type.getDisplayName() + " · " + type.getSize() + " casilla(s)"));

        if (dockOrientation == Orientation.HORIZONTAL) {
            return new VBox(4, smallLabel(type.getDisplayName() + "  ×" + remaining), holder);
        }
        VBox entry = new VBox(4, holder, smallLabel("×" + remaining));
        entry.setAlignment(Pos.TOP_CENTER);
        return entry;
    }

    private void buildLegend() {
        Label title = new Label("Leyenda");
        title.getStyleClass().add("legend-title");
        sidePanel.getChildren().setAll(
                title,
                legendRow(figures.createWaterMark(26), "Agua"),
                legendRow(figures.createHitMark(26), "Tocado"),
                legendRow(figures.createSunkMark(26), "Hundido"));
    }

    private HBox legendRow(Node figure, String text) {
        HBox row = new HBox(8, figure, new Label(text));
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private Label smallLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().addAll("muted", "small");
        label.setWrapText(true);
        label.setMaxWidth(SIDE_PANEL_CONTENT_WIDTH);
        return label;
    }

    private String placementProgress() {
        int missing = ShipType.totalShips() - humanBoard().getShips().size();
        return missing == 0
                ? " ¡Flota completa! Pulsa «Iniciar batalla»."
                : " Faltan " + missing + " barco(s) por colocar.";
    }

    private String initialMessage() {
        return switch (game.getPhase()) {
            case PLACEMENT -> "Arrastra tus barcos desde el muelle al tablero de posición, o usa «Colocar al azar».";
            case PLAYING -> game.getTurn() == Turn.HUMAN
                    ? "Partida recuperada. Tu turno: dispara en el tablero principal."
                    : "Partida recuperada. Turno de la máquina…";
            case FINISHED -> "La partida terminó.";
        };
    }

    private String describeHumanShot(Shot shot) {
        String text = "Disparaste a " + shot.coordinate().toLabel() + ": " + shot.result().getMessage();
        if (shot.result() == ShotResult.HUNDIDO) {
            ShipType type = game.getMachine().getBoard().getShipAt(shot.coordinate()).getType();
            text += " Hundiste un " + type.getDisplayName() + ".";
        }
        return text + (shot.result().keepsTurn() ? " Sigue disparando." : " Turno de la máquina…");
    }

    private String describeMachineShot(Shot shot) {
        String text = "La máquina disparó a " + shot.coordinate().toLabel() + ": " + shot.result().getMessage();
        if (shot.result() == ShotResult.HUNDIDO) {
            ShipType type = game.getHuman().getBoard().getShipAt(shot.coordinate()).getType();
            text += " Perdiste un " + type.getDisplayName() + ".";
        }
        return text + (shot.result().keepsTurn() ? " La máquina vuelve a disparar…" : " Tu turno.");
    }

    private void showGameOver() {
        boolean won = game.getWinner() == Turn.HUMAN;
        String message = won
                ? "¡Ganaste, " + game.getHuman().getNickname() + "! Hundiste toda la flota enemiga."
                : "La máquina hundió toda tu flota.";
        statusLabel.setText(message);

        Alert alert = new Alert(Alert.AlertType.INFORMATION,
                message + "\n\nVuelve al menú principal para jugar otra vez.");
        alert.setTitle("Fin de la partida");
        alert.setHeaderText(won ? "¡Victoria!" : "Derrota");
        // show() y no showAndWait(): este método puede ejecutarse al final de una
        // animación (PauseTransition), y ahí JavaFX no permite showAndWait().
        alert.show();
    }

    private void autoSave() {
        try {
            persistence.save(game);
        } catch (IOException e) {
            statusLabel.setText(statusLabel.getText() + "  (No se pudo guardar: " + e.getMessage() + ")");
        }
    }

    private Board humanBoard() {
        return game.getHuman().getBoard();
    }
}
