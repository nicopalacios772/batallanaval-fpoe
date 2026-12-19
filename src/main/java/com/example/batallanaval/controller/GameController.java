package com.example.batallanaval.controller;

import com.example.batallanaval.model.Board;
import com.example.batallanaval.model.Coordinate;
import com.example.batallanaval.model.Game;
import com.example.batallanaval.model.GamePhase;
import com.example.batallanaval.model.Shot;
import com.example.batallanaval.model.ShotResult;
import com.example.batallanaval.model.ShipType;
import com.example.batallanaval.model.Turn;
import com.example.batallanaval.model.exceptions.CellAlreadyShotException;
import com.example.batallanaval.persistence.GamePersistence;
import com.example.batallanaval.view.BoardView;
import com.example.batallanaval.view.ClassicFigureFactory;
import com.example.batallanaval.view.FigureFactory;
import com.example.batallanaval.view.Views;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.util.Random;

/**
 * Controlador de la pantalla de juego.
 * <p>
 * Su trabajo es siempre el mismo ciclo: <b>recibir un evento</b> (clic, botón,
 * fin de una pausa), <b>pedirle al modelo</b> que haga la jugada, <b>guardar</b>
 * y <b>volver a dibujar</b> los tableros. Las reglas del juego no están aquí,
 * están en {@link Game}.
 * </p>
 */
public class GameController {

    private static final double CELL_SIZE = 36;
    /** Pausa antes de cada disparo de la máquina, para que el jugador alcance a verlo. */
    private static final Duration MACHINE_DELAY = Duration.millis(800);

    @FXML
    private Label playerLabel;
    @FXML
    private Label statusLabel;
    @FXML
    private Label scoreLabel;
    @FXML
    private Label principalHint;
    @FXML
    private Label positionHint;
    @FXML
    private StackPane positionBoardHolder;
    @FXML
    private StackPane principalBoardHolder;
    @FXML
    private VBox legendBox;
    @FXML
    private HBox placementPanel;
    @FXML
    private ToggleButton revealButton;
    @FXML
    private Button startButton;
    @FXML
    private Pane dock;
    @FXML
    private Pane dragLayer;

    private final FigureFactory figures = new ClassicFigureFactory();
    private final Random random = new Random();
    private BoardView positionBoard;
    private BoardView principalBoard;
    private ShipDragHandler shipDrag;
    private Game game;
    private GamePersistence persistence;
    private PauseTransition machineDelay;

    /**
     * Lo llama el {@code FXMLLoader}: crea los dos tableros y la leyenda.
     */
    @FXML
    private void initialize() {
        positionBoard = new BoardView(CELL_SIZE, figures);
        principalBoard = new BoardView(CELL_SIZE, figures);
        positionBoardHolder.getChildren().setAll(positionBoard);
        principalBoardHolder.getChildren().setAll(principalBoard);
        principalBoard.setOnCellClicked(this::onPrincipalCellClicked);
        buildLegend();

        // HU-1: arrastrar y soltar los barcos en el tablero de posición.
        // Después de mover un barco se guarda la partida y se redibuja todo.
        shipDrag = new ShipDragHandler(positionBoard, dock, dragLayer, figures,
                () -> {
                    autoSave();
                    refresh();
                },
                statusLabel::setText);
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
        shipDrag.setGame(game);
        // La tecla R (girar el barco que se arrastra) se escucha en toda la ventana.
        statusLabel.getScene().addEventFilter(KeyEvent.KEY_PRESSED, shipDrag::onKeyPressed);
        playerLabel.setText("Capitán: " + game.getHuman().getNickname());
        statusLabel.setText(initialMessage());
        refresh();
        // La ventana se midió antes de llenar el muelle: se vuelve a medir para que quepa todo.
        statusLabel.getScene().getWindow().sizeToScene();
        if (game.getPhase() == GamePhase.PLAYING && game.getTurn() == Turn.MACHINE) {
            // La partida se guardó justo cuando le tocaba a la máquina.
            scheduleMachineTurn();
        }
    }

    // ------------------------------------------------------------------
    // Eventos de la fase de colocación
    // ------------------------------------------------------------------

    /** Botón «Colocar al azar». */
    @FXML
    private void onRandomPlacement() {
        game.placeHumanFleetRandomly(random);
        statusLabel.setText("Flota colocada al azar. Puedes arrastrar los barcos para moverlos o iniciar la batalla.");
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
        Board humanBoard = game.getHuman().getBoard();
        Board machineBoard = game.getMachine().getBoard();
        GamePhase phase = game.getPhase();
        boolean revealing = phase == GamePhase.PLACEMENT && revealButton.isSelected();
        boolean humanTurn = phase == GamePhase.PLAYING && game.getTurn() == Turn.HUMAN;

        positionBoard.render(humanBoard, true);
        // Al terminar se revela la flota enemiga que quedó a flote.
        principalBoard.render(machineBoard, revealing || phase == GamePhase.FINISHED);
        principalBoard.setActive(humanTurn);

        // Botones de colocación y muelle: solo antes de iniciar la batalla.
        boolean placing = phase == GamePhase.PLACEMENT;
        placementPanel.setVisible(placing);
        placementPanel.setManaged(placing);
        dock.setVisible(placing);
        dock.setManaged(placing);
        if (placing) {
            shipDrag.refresh();
        }
        positionHint.setText(placing
                ? "Arrastra los barcos aquí · tecla R para girar"
                : "Tu flota (solo observación)");
        startButton.setDisable(!humanBoard.isFleetComplete());

        if (phase == GamePhase.PLACEMENT) {
            principalHint.setText(revealing ? "Modo verificación: flota enemiga visible" : "Territorio enemigo");
        } else if (phase == GamePhase.PLAYING) {
            principalHint.setText(humanTurn ? "Tu turno: elige una casilla" : "Turno de la máquina…");
        } else {
            principalHint.setText("Partida terminada");
        }

        scoreLabel.setText("Barcos enemigos hundidos: " + game.getEnemyShipsSunk() + "/" + ShipType.totalShips()
                + "     Barcos propios perdidos: " + game.getOwnShipsLost() + "/" + ShipType.totalShips());
    }

    private String initialMessage() {
        return switch (game.getPhase()) {
            case PLACEMENT -> "Arrastra tus barcos desde el muelle al tablero de posición y pulsa «Iniciar batalla».";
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

    private void buildLegend() {
        Label title = new Label("Leyenda");
        title.getStyleClass().add("legend-title");
        legendBox.getChildren().setAll(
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
}
