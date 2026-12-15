package com.example.batallanaval.model;

import java.io.Serializable;

/**
 * Posición de una casilla en un tablero de {@value Board#SIZE}x{@value Board#SIZE}.
 * <p>
 * Es un {@code record}: Java genera automáticamente el constructor, los métodos
 * {@code row()} y {@code col()}, y también {@code equals} y {@code hashCode}.
 * Estos dos últimos son indispensables para poder usar una coordenada como clave
 * de un {@link java.util.HashMap} o guardarla en un {@link java.util.HashSet}.
 * </p>
 * <p>
 * No valida los límites al construirse, porque a veces necesitamos calcular
 * coordenadas que se salen del tablero para saber que un barco no cabe.
 * Para eso existe {@link #isInside()}.
 * </p>
 *
 * @param row fila, de 0 a 9 (el jugador la ve como 1..10)
 * @param col columna, de 0 a 9 (el jugador la ve como A..J)
 */
public record Coordinate(int row, int col) implements Serializable {

    /**
     * Indica si la coordenada cae dentro del tablero.
     *
     * @return {@code true} si fila y columna están entre 0 y {@code Board.SIZE - 1}
     */
    public boolean isInside() {
        return row >= 0 && row < Board.SIZE && col >= 0 && col < Board.SIZE;
    }

    /**
     * Devuelve la coordenada tal como la ve el jugador.
     *
     * @return por ejemplo {@code "B7"} para la fila 6, columna 1
     */
    public String toLabel() {
        return "" + (char) ('A' + col) + (row + 1);
    }
}
