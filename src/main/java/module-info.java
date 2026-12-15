/**
 * Módulo del juego Batalla Naval.
 */
module com.example.batallanaval {
    requires javafx.controls;
    requires javafx.fxml;

    // FXMLLoader necesita acceso por reflexión a los controladores (@FXML).
    opens com.example.batallanaval.controller to javafx.fxml;

    // JavaFX necesita poder instanciar la clase Main (que extiende Application).
    exports com.example.batallanaval;
}
