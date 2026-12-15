package com.example.batallanaval.persistence;

/**
 * Datos del archivo plano {@code player.txt}.
 *
 * @param nickname        nombre del jugador
 * @param enemyShipsSunk  barcos de la máquina que hundió el jugador
 * @param ownShipsLost    barcos del jugador que hundió la máquina
 * @param finished        si la partida ya terminó
 */
public record PlayerSummary(String nickname, int enemyShipsSunk, int ownShipsLost, boolean finished) {
}
