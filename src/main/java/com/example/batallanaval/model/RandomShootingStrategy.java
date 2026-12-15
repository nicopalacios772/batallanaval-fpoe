package com.example.batallanaval.model;

import java.io.Serial;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Queue;
import java.util.Random;

/**
 * Estrategia de disparo al azar, como pide la HU-4.
 * <p>
 * En vez de sortear una casilla en cada turno (y volver a sortear si ya se
 * había disparado ahí), al inicio se ponen las 100 casillas en orden aleatorio
 * dentro de una <b>cola</b>. En cada turno se saca la primera. Así nunca se
 * repite una casilla y siempre termina.
 * </p>
 */
public class RandomShootingStrategy implements ShootingStrategy {

    @Serial
    private static final long serialVersionUID = 1L;

    /** Cola (FIFO) con las casillas pendientes, ya barajadas. */
    private final Queue<Coordinate> pending = new ArrayDeque<>();

    /**
     * @param random generador aleatorio (con semilla fija en las pruebas)
     */
    public RandomShootingStrategy(Random random) {
        List<Coordinate> all = new ArrayList<>();
        for (int row = 0; row < Board.SIZE; row++) {
            for (int col = 0; col < Board.SIZE; col++) {
                all.add(new Coordinate(row, col));
            }
        }
        Collections.shuffle(all, random);
        pending.addAll(all);
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalStateException si ya se disparó a todas las casillas
     */
    @Override
    public Coordinate nextTarget(Board enemyBoard) {
        while (!pending.isEmpty()) {
            Coordinate candidate = pending.poll();
            if (!enemyBoard.wasShot(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("No quedan casillas por disparar.");
    }
}
