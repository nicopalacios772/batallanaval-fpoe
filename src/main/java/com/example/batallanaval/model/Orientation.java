package com.example.batallanaval.model;

/**
 * Orientación de un barco en el tablero.
 */
public enum Orientation {
    /** El barco crece hacia la derecha (aumenta la columna). */
    HORIZONTAL,
    /** El barco crece hacia abajo (aumenta la fila). */
    VERTICAL;

    /**
     * Devuelve la orientación contraria. Útil para un botón o tecla de "rotar".
     *
     * @return {@code VERTICAL} si era {@code HORIZONTAL} y viceversa
     */
    public Orientation rotate() {
        return this == HORIZONTAL ? VERTICAL : HORIZONTAL;
    }
}
