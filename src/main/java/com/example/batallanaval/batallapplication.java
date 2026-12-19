package com.example.batallanaval;

import com.example.batallanaval.view.Views;
import javafx.application.Application;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Punto de entrada del juego Batalla Naval.
 * @author Juan Camilo Morales
 * @author Nicolas Palacios
 * @author Juan Camilo Pinzon
 * @version 1.0
 */
public class batallapplication extends Application {

    /**
     * Abre la ventana con la pantalla de bienvenida.
     *
     * @param stage ventana principal que crea JavaFX
     * @throws IOException si no se puede cargar el FXML
     */
    @Override
    public void start(Stage stage) throws IOException {
        stage.setTitle("Batalla Naval");
        stage.setResizable(false);
        Views.show(stage, Views.WELCOME);
        stage.show();
    }

    /**
     * @param args argumentos de línea de comandos (no se usan)
     */
    public static void main(String[] args) {
        launch(args);
    }
}
