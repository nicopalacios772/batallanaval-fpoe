package com.example.batallanaval.view;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.Objects;

/**
 * Carga las pantallas FXML y las pone en la ventana.
 */
public final class Views {

    /** Pantalla de bienvenida: nickname, continuar o nuevo juego. */
    public static final String WELCOME = "welcome-view.fxml";
    /** Pantalla de juego: los dos tableros. */
    public static final String GAME = "game-view.fxml";

    private static final String BASE = "/com/example/batallanaval/";

    private Views() {
        // Clase de utilidades: no se instancia.
    }

    /**
     * Carga un FXML, lo muestra en la ventana y devuelve su controlador.
     *
     * @param stage ventana donde se muestra
     * @param fxml  nombre del archivo, por ejemplo {@link #GAME}
     * @param <T>   tipo del controlador
     * @return el controlador creado por el {@link FXMLLoader}
     * @throws IOException si el FXML no existe o tiene errores
     */
    public static <T> T show(Stage stage, String fxml) throws IOException {
        FXMLLoader loader = new FXMLLoader(resource(fxml));
        Parent root = loader.load();
        Scene scene = new Scene(root);
        scene.getStylesheets().add(resource("styles.css").toExternalForm());
        stage.setScene(scene);
        stage.sizeToScene();
        stage.centerOnScreen();
        return loader.getController();
    }

    private static URL resource(String name) {
        return Objects.requireNonNull(Views.class.getResource(BASE + name), "No se encontró el recurso " + name);
    }
}
