package com.example.batallanaval.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Un barco colocado en el tablero.
 * <p>
 * Su posición no cambia una vez creado: para "mover" un barco durante la
 * colocación se quita del tablero y se crea uno nuevo en la nueva posición.
 * Lo único que cambia durante la partida son las casillas tocadas.
 * </p>
 */
public class Ship implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final ShipType type;
    private final Coordinate origin;
    private final Orientation orientation;
    /** Casillas del barco que ya recibieron un disparo. */
    private final Set<Coordinate> hits = new HashSet<>();

    /**
     * Crea un barco.
     *
     * @param type        tipo de barco (define su tamaño)
     * @param origin      casilla donde empieza el barco (su extremo izquierdo o superior)
     * @param orientation hacia dónde crece el barco desde {@code origin}
     * @throws NullPointerException si algún parámetro es {@code null}
     */
    public Ship(ShipType type, Coordinate origin, Orientation orientation) {
        this.type = Objects.requireNonNull(type, "type");
        this.origin = Objects.requireNonNull(origin, "origin");
        this.orientation = Objects.requireNonNull(orientation, "orientation");
    }

    /**
     * Calcula las casillas que ocuparía un barco, sin necesidad de crearlo.
     * Algunas pueden quedar fuera del tablero: eso lo valida {@link Board}.
     *
     * @param type        tipo de barco
     * @param origin      casilla inicial
     * @param orientation orientación
     * @return lista de casillas, desde {@code origin} en adelante
     */
    public static List<Coordinate> cellsFor(ShipType type, Coordinate origin, Orientation orientation) {
        List<Coordinate> cells = new ArrayList<>();
        for (int i = 0; i < type.getSize(); i++) {
            int row = origin.row() + (orientation == Orientation.VERTICAL ? i : 0);
            int col = origin.col() + (orientation == Orientation.HORIZONTAL ? i : 0);
            cells.add(new Coordinate(row, col));
        }
        return cells;
    }

    /** @return las casillas que ocupa este barco */
    public List<Coordinate> getCells() {
        return cellsFor(type, origin, orientation);
    }

    /**
     * @param coordinate casilla a consultar
     * @return {@code true} si el barco ocupa esa casilla
     */
    public boolean occupies(Coordinate coordinate) {
        return getCells().contains(coordinate);
    }

    /**
     * Registra un impacto. Solo lo llama {@link Board#shoot(Coordinate)},
     * por eso no es público.
     *
     * @param coordinate casilla impactada
     * @throws IllegalArgumentException si la casilla no pertenece al barco
     */
    void registerHit(Coordinate coordinate) {
        if (!occupies(coordinate)) {
            throw new IllegalArgumentException(coordinate.toLabel() + " no pertenece a este barco");
        }
        hits.add(coordinate);
    }

    /**
     * @param coordinate casilla a consultar
     * @return {@code true} si esa casilla del barco ya fue tocada
     */
    public boolean isHitAt(Coordinate coordinate) {
        return hits.contains(coordinate);
    }

    /** @return {@code true} si todas sus casillas fueron tocadas */
    public boolean isSunk() {
        return hits.size() == type.getSize();
    }

    /** @return tipo del barco */
    public ShipType getType() {
        return type;
    }

    /** @return casilla donde empieza el barco */
    public Coordinate getOrigin() {
        return origin;
    }

    /** @return orientación del barco */
    public Orientation getOrientation() {
        return orientation;
    }
}
