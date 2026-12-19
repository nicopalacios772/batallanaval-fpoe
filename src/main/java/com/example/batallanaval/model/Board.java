package com.example.batallanaval.model;

import com.example.batallanaval.model.exceptions.CellAlreadyShotException;
import com.example.batallanaval.model.exceptions.InvalidPlacementException;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Tablero de 10x10 de un jugador: sus barcos y los disparos que ha recibido.
 * <p>
 * Estructuras de datos que usa:
 * </p>
 * <ul>
 *   <li><b>Matriz</b> {@code grid}: qué barco hay en cada casilla, en tiempo O(1).</li>
 *   <li><b>Lista</b> {@code ships}: los barcos colocados.</li>
 *   <li><b>Tabla hash</b> {@code shots}: resultado de cada disparo recibido.</li>
 * </ul>
 */
public class Board implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** Número de filas y de columnas del tablero. */
    public static final int SIZE = 10;

    private final Ship[][] grid = new Ship[SIZE][SIZE];
    private final List<Ship> ships = new ArrayList<>();
    private final Map<Coordinate, ShotResult> shots = new HashMap<>();

    // ------------------------------------------------------------------
    // Colocación de barcos (HU-1 y HU-4)
    // ------------------------------------------------------------------

    /**
     * Coloca un barco validando las reglas del enunciado.
     *
     * @param ship barco a colocar
     * @throws InvalidPlacementException si se sale del tablero, se superpone con
     *                                   otro barco o ya están todos los de su tipo
     */
    public void placeShip(Ship ship) throws InvalidPlacementException {
        validatePlacement(ship.getType(), ship.getCells(), null);
        addShip(ship);
    }

    /**
     * Pregunta si un barco cabría en una posición, sin colocarlo.
     * Útil para pintar en verde o rojo la sombra de un barco mientras se arrastra.
     *
     * @param type        tipo de barco
     * @param origin      casilla inicial
     * @param orientation orientación
     * @return {@code true} si la colocación sería válida
     */
    public boolean canPlace(ShipType type, Coordinate origin, Orientation orientation) {
        try {
            validatePlacement(type, Ship.cellsFor(type, origin, orientation), null);
            return true;
        } catch (InvalidPlacementException e) {
            return false;
        }
    }

    /**
     * Pregunta si un barco ya colocado podría moverse a otra posición.
     * El barco no choca consigo mismo: puede correrse una casilla aunque la
     * nueva posición se cruce con la que ocupa ahora.
     *
     * @param ship        barco que ya está en el tablero
     * @param origin      nueva casilla inicial
     * @param orientation nueva orientación
     * @return {@code true} si el movimiento sería válido
     */
    public boolean canMove(Ship ship, Coordinate origin, Orientation orientation) {
        try {
            validatePlacement(ship.getType(), Ship.cellsFor(ship.getType(), origin, orientation), ship);
            return true;
        } catch (InvalidPlacementException e) {
            return false;
        }
    }

    /**
     * Mueve o gira un barco ya colocado. Si la nueva posición no es válida,
     * el barco se queda exactamente donde estaba.
     *
     * @param ship        barco que ya está en el tablero
     * @param origin      nueva casilla inicial
     * @param orientation nueva orientación (la misma para solo moverlo, la contraria para girarlo)
     * @return el barco en su nueva posición (es un objeto nuevo, porque {@link Ship} no cambia)
     * @throws InvalidPlacementException si la nueva posición se sale o se superpone con otro barco
     * @throws IllegalArgumentException  si el barco no está en este tablero
     * @throws IllegalStateException     si el tablero ya recibió disparos
     */
    public Ship moveShip(Ship ship, Coordinate origin, Orientation orientation) throws InvalidPlacementException {
        requireNoShots();
        if (!ships.contains(ship)) {
            throw new IllegalArgumentException("Ese barco no está en este tablero.");
        }
        Ship moved = new Ship(ship.getType(), origin, orientation);
        // Primero se valida; solo si todo está bien se cambia el tablero.
        validatePlacement(moved.getType(), moved.getCells(), ship);
        removeShip(ship);
        addShip(moved);
        return moved;
    }

    /**
     * Revisa las tres reglas de colocación. Es el único lugar donde están,
     * para no repetirlas en {@link #placeShip}, {@link #canPlace} y {@link #moveShip}.
     *
     * @param ignored barco que se está moviendo y que por tanto no cuenta como
     *                obstáculo ni como "ya colocado"; {@code null} si es un barco nuevo
     */
    private void validatePlacement(ShipType type, List<Coordinate> cells, Ship ignored)
            throws InvalidPlacementException {
        int alreadyPlaced = countPlaced(type);
        if (ignored != null && ignored.getType() == type) {
            alreadyPlaced--;
        }
        if (alreadyPlaced >= type.getCountInFleet()) {
            throw new InvalidPlacementException(
                    "Ya colocaste todos los barcos de tipo " + type.getDisplayName() + ".");
        }
        for (Coordinate cell : cells) {
            if (!cell.isInside()) {
                throw new InvalidPlacementException("El barco se sale del tablero.");
            }
            Ship occupant = grid[cell.row()][cell.col()];
            if (occupant != null && occupant != ignored) {
                throw new InvalidPlacementException(
                        "El barco se superpone con otro en " + cell.toLabel() + ".");
            }
        }
    }

    /** Agrega un barco ya validado a la lista y a la matriz. */
    private void addShip(Ship ship) {
        ships.add(ship);
        for (Coordinate cell : ship.getCells()) {
            grid[cell.row()][cell.col()] = ship;
        }
    }

    /**
     * Quita un barco del tablero (por ejemplo, para devolverlo al muelle).
     *
     * @param ship barco a quitar
     * @throws IllegalStateException si el tablero ya recibió disparos
     */
    public void removeShip(Ship ship) {
        requireNoShots();
        if (ships.remove(ship)) {
            for (Coordinate cell : ship.getCells()) {
                grid[cell.row()][cell.col()] = null;
            }
        }
    }

    /**
     * Quita todos los barcos.
     *
     * @throws IllegalStateException si el tablero ya recibió disparos
     */
    public void clearShips() {
        requireNoShots();
        for (Ship ship : new ArrayList<>(ships)) {
            removeShip(ship);
        }
    }

    /**
     * Borra los barcos actuales y coloca la flota completa al azar.
     * La usa la máquina (HU-4) y también sirve para un botón de "colocar al azar".
     *
     * @param random generador de números aleatorios (se recibe para poder
     *               repetir resultados en las pruebas usando una semilla)
     */
    public void placeFleetRandomly(Random random) {
        clearShips();
        for (ShipType type : ShipType.values()) {
            for (int i = 0; i < type.getCountInFleet(); i++) {
                boolean placed = false;
                while (!placed) {
                    Orientation orientation = random.nextBoolean() ? Orientation.HORIZONTAL : Orientation.VERTICAL;
                    Coordinate origin = new Coordinate(random.nextInt(SIZE), random.nextInt(SIZE));
                    try {
                        placeShip(new Ship(type, origin, orientation));
                        placed = true;
                    } catch (InvalidPlacementException e) {
                        // No cabe ahí: se intenta con otra posición al azar.
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Disparos (HU-2 y HU-4)
    // ------------------------------------------------------------------

    /**
     * Recibe un disparo en una casilla.
     * Si el disparo hunde un barco, todas sus casillas quedan marcadas como
     * {@link ShotResult#HUNDIDO}, para que la vista lo dibuje completo.
     *
     * @param target casilla a la que se dispara
     * @return agua, tocado o hundido
     * @throws IllegalArgumentException si la casilla está fuera del tablero
     * @throws CellAlreadyShotException si ya se había disparado a esa casilla
     */
    public ShotResult shoot(Coordinate target) {
        if (!target.isInside()) {
            throw new IllegalArgumentException("Casilla fuera del tablero: " + target);
        }
        if (shots.containsKey(target)) {
            throw new CellAlreadyShotException(target);
        }

        Ship ship = grid[target.row()][target.col()];
        if (ship == null) {
            shots.put(target, ShotResult.AGUA);
            return ShotResult.AGUA;
        }

        ship.registerHit(target);
        if (ship.isSunk()) {
            for (Coordinate cell : ship.getCells()) {
                shots.put(cell, ShotResult.HUNDIDO);
            }
            return ShotResult.HUNDIDO;
        }
        shots.put(target, ShotResult.TOCADO);
        return ShotResult.TOCADO;
    }

    /**
     * @param coordinate casilla a consultar
     * @return el resultado del disparo en esa casilla, o {@code null} si no ha recibido disparos
     */
    public ShotResult getShotResult(Coordinate coordinate) {
        return shots.get(coordinate);
    }

    /**
     * @param coordinate casilla a consultar
     * @return {@code true} si esa casilla ya recibió un disparo
     */
    public boolean wasShot(Coordinate coordinate) {
        return shots.containsKey(coordinate);
    }

    // ------------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------------

    /**
     * @param coordinate casilla a consultar
     * @return el barco en esa casilla, o {@code null} si hay agua
     */
    public Ship getShipAt(Coordinate coordinate) {
        return grid[coordinate.row()][coordinate.col()];
    }

    /** @return lista de solo lectura con los barcos colocados */
    public List<Ship> getShips() {
        return Collections.unmodifiableList(ships);
    }

    /**
     * @param type tipo de barco
     * @return cuántos barcos de ese tipo hay colocados
     */
    public int countPlaced(ShipType type) {
        int count = 0;
        for (Ship ship : ships) {
            if (ship.getType() == type) {
                count++;
            }
        }
        return count;
    }

    /** @return {@code true} si los 10 barcos ya están colocados */
    public boolean isFleetComplete() {
        return ships.size() == ShipType.totalShips();
    }

    /** @return cuántos barcos de este tablero han sido hundidos */
    public int getSunkCount() {
        int count = 0;
        for (Ship ship : ships) {
            if (ship.isSunk()) {
                count++;
            }
        }
        return count;
    }

    /** @return {@code true} si la flota está completa y toda hundida */
    public boolean allShipsSunk() {
        return isFleetComplete() && getSunkCount() == ships.size();
    }

    private void requireNoShots() {
        if (!shots.isEmpty()) {
            throw new IllegalStateException("No se pueden mover barcos después de iniciar la partida.");
        }
    }
}
