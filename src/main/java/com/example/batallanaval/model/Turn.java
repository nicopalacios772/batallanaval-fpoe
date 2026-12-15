package com.example.batallanaval.model;

/**
 * A quién le toca disparar.
 */
public enum Turn {
    /** Turno del jugador humano. */
    HUMAN,
    /** Turno de la máquina. */
    MACHINE;

    /** @return el turno del otro jugador */
    public Turn opponent() {
        return this == HUMAN ? MACHINE : HUMAN;
    }
}
