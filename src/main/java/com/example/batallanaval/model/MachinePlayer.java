package com.example.batallanaval.model;

import java.io.Serial;
import java.util.Objects;

/**
 * El jugador máquina. Es un {@link Player} que además sabe elegir dónde
 * disparar, delegando esa decisión en una {@link ShootingStrategy}.
 */
public class MachinePlayer extends Player {

    @Serial
    private static final long serialVersionUID = 1L;

    private final ShootingStrategy strategy;

    /**
     * @param strategy forma en que la máquina elige sus disparos
     */
    public MachinePlayer(ShootingStrategy strategy) {
        super("Máquina");
        this.strategy = Objects.requireNonNull(strategy, "strategy");
    }

    /**
     * @param enemyBoard tablero del jugador humano
     * @return la casilla a la que la máquina va a disparar
     */
    public Coordinate chooseTarget(Board enemyBoard) {
        return strategy.nextTarget(enemyBoard);
    }

    /**
     * Le cuenta a la estrategia cómo le fue con su disparo.
     *
     * @param target casilla disparada
     * @param result resultado
     */
    public void notifyResult(Coordinate target, ShotResult result) {
        strategy.onShotResult(target, result);
    }
}
