package com.example.batallanaval.model;

/**
 * Resultado de un disparo, con la terminología del enunciado.
 */
public enum ShotResult {
    /** No había barco en la casilla. El turno pasa al oponente. */
    AGUA("¡Agua!"),
    /** Se dañó una parte de un barco de 2 o más casillas. Se vuelve a disparar. */
    TOCADO("¡Tocado!"),
    /** Se destruyó el barco completo. Se vuelve a disparar. */
    HUNDIDO("¡Hundido!");

    private final String message;

    ShotResult(String message) {
        this.message = message;
    }

    /** @return texto corto para mostrar al jugador */
    public String getMessage() {
        return message;
    }

    /**
     * Indica si quien disparó conserva el turno.
     *
     * @return {@code true} para tocado y hundido; {@code false} para agua
     */
    public boolean keepsTurn() {
        return this != AGUA;
    }
}
