package com.example.batallanaval.model;

/**
 * Etapas de una partida.
 */
public enum GamePhase {
    /** El jugador está colocando su flota. Se puede ver la flota enemiga (HU-3). */
    PLACEMENT,
    /** La batalla está en curso. Los barcos ya no se pueden mover. */
    PLAYING,
    /** Alguien hundió toda la flota del otro. */
    FINISHED
}
