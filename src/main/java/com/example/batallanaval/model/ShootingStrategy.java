package com.example.batallanaval.model;

import java.io.Serializable;

/**
 * Patrón <b>Strategy</b> (de comportamiento): define <em>cómo</em> elige la
 * máquina la casilla a la que dispara.
 * <p>
 * {@link MachinePlayer} no sabe qué estrategia concreta está usando; solo le
 * pide la siguiente casilla. Así se puede cambiar la "inteligencia" de la
 * máquina creando otra clase que implemente esta interfaz, sin modificar el
 * resto del juego.
 * </p>
 * <p>
 * Extiende {@link Serializable} porque la estrategia se guarda junto con la
 * partida: así, al continuar, la máquina no repite casillas.
 * </p>
 */
public interface ShootingStrategy extends Serializable {

    /**
     * Elige la próxima casilla a la que disparar.
     *
     * @param enemyBoard tablero del oponente (para no repetir casillas)
     * @return una casilla a la que todavía no se ha disparado
     */
    Coordinate nextTarget(Board enemyBoard);

    /**
     * Informa a la estrategia del resultado de su último disparo.
     * La estrategia aleatoria lo ignora, pero una más inteligente podría usarlo
     * para seguir disparando alrededor de un barco tocado.
     *
     * @param target casilla a la que se disparó
     * @param result resultado obtenido
     */
    default void onShotResult(Coordinate target, ShotResult result) {
        // Por defecto no hace nada.
    }
}
