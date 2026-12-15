package com.example.batallanaval.controller;

import com.example.batallanaval.model.Game;
import com.example.batallanaval.persistence.GamePersistence;
import com.example.batallanaval.persistence.PlayerSummary;
import com.example.batallanaval.view.Views;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Controlador de la pantalla de bienvenida (HU-6).
 * <p>
 * Si hay una partida guardada sin terminar, ofrece continuarla. Si no la hay,
 * o la última ya terminó, solo permite empezar un juego nuevo.
 * </p>
 */
public class WelcomeController {

    @FXML
    private VBox savedGameBox;
    @FXML
    private Label savedGameLabel;
    @FXML
    private TextField nicknameField;
    @FXML
    private Label errorLabel;

    private final GamePersistence persistence = new GamePersistence();

    /**
     * Lo llama el {@code FXMLLoader} después de inyectar los campos {@code @FXML}.
     */
    @FXML
    private void initialize() {
        boolean canContinue = persistence.hasUnfinishedGame();
        savedGameBox.setVisible(canContinue);
        savedGameBox.setManaged(canContinue);
        if (canContinue) {
            savedGameLabel.setText(describeSavedGame());
        }
    }

    /** Botón «Continuar partida». */
    @FXML
    private void onContinue() {
        try {
            openGame(persistence.load());
        } catch (IOException | ClassNotFoundException e) {
            showError("No se pudo cargar la partida guardada.", e);
        }
    }

    /** Botón «Empezar nuevo juego» (o Enter en el campo de nickname). */
    @FXML
    private void onNewGame() {
        if (savedGameBox.isVisible() && !confirmReplaceSavedGame()) {
            return;
        }

        Game game;
        try {
            game = new Game(nicknameField.getText());
        } catch (IllegalArgumentException e) {
            errorLabel.setText(e.getMessage());
            nicknameField.requestFocus();
            return;
        }

        try {
            persistence.save(game); // Reemplaza la partida anterior.
        } catch (IOException e) {
            showError("No se pudo crear el archivo de guardado.", e);
        }
        openGame(game);
    }

    private void openGame(Game game) {
        try {
            Stage stage = (Stage) nicknameField.getScene().getWindow();
            GameController controller = Views.show(stage, Views.GAME);
            controller.init(game, persistence);
        } catch (IOException e) {
            showError("No se pudo abrir la pantalla de juego.", e);
        }
    }

    private String describeSavedGame() {
        try {
            PlayerSummary summary = persistence.readPlayerSummary();
            nicknameField.setText(summary.nickname());
            return summary.nickname()
                    + "  ·  barcos enemigos hundidos: " + summary.enemyShipsSunk()
                    + "  ·  barcos propios perdidos: " + summary.ownShipsLost();
        } catch (IOException | NumberFormatException e) {
            return "Hay una partida sin terminar.";
        }
    }

    private boolean confirmReplaceSavedGame() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Si empiezas un juego nuevo, la partida guardada se perderá.",
                ButtonType.OK, ButtonType.CANCEL);
        confirm.setTitle("Nuevo juego");
        confirm.setHeaderText("¿Reemplazar la partida guardada?");
        return confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    private void showError(String header, Exception e) {
        Alert alert = new Alert(Alert.AlertType.ERROR, e.getMessage());
        alert.setTitle("Error");
        alert.setHeaderText(header);
        alert.showAndWait();
    }
}
