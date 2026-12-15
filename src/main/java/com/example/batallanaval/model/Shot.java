package com.example.batallanaval.model;

/**
 * Un disparo ya realizado: dónde fue y qué pasó.
 * La vista lo usa para mostrar mensajes como "La máquina disparó a C4: ¡Agua!".
 *
 * @param coordinate casilla a la que se disparó
 * @param result     resultado del disparo
 */
public record Shot(Coordinate coordinate, ShotResult result) {
}
