package com.example.batallanaval.model;

import com.example.batallanaval.model.exceptions.CellAlreadyShotException;
import com.example.batallanaval.model.exceptions.InvalidPlacementException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de las reglas de colocación y disparo del tablero.
 */
class BoardTest {

    private Board board;

    @BeforeEach
    void setUp() {
        board = new Board();
    }

    @Test
    void placeShipOutsideBoardIsRejected() {
        Ship ship = new Ship(ShipType.PORTAAVIONES, new Coordinate(0, 8), Orientation.HORIZONTAL);
        assertThrows(InvalidPlacementException.class, () -> board.placeShip(ship));
        assertTrue(board.getShips().isEmpty());
    }

    @Test
    void overlappingShipsAreRejected() throws InvalidPlacementException {
        board.placeShip(new Ship(ShipType.SUBMARINO, new Coordinate(2, 2), Orientation.HORIZONTAL));
        Ship crossing = new Ship(ShipType.DESTRUCTOR, new Coordinate(1, 3), Orientation.VERTICAL);
        assertThrows(InvalidPlacementException.class, () -> board.placeShip(crossing));
    }

    @Test
    void cannotPlaceMoreShipsOfATypeThanTheFleetAllows() throws InvalidPlacementException {
        board.placeShip(new Ship(ShipType.PORTAAVIONES, new Coordinate(0, 0), Orientation.HORIZONTAL));
        Ship second = new Ship(ShipType.PORTAAVIONES, new Coordinate(5, 0), Orientation.HORIZONTAL);
        assertThrows(InvalidPlacementException.class, () -> board.placeShip(second));
    }

    @Test
    void canPlaceDoesNotModifyTheBoard() {
        assertTrue(board.canPlace(ShipType.SUBMARINO, new Coordinate(9, 7), Orientation.HORIZONTAL));
        assertFalse(board.canPlace(ShipType.SUBMARINO, new Coordinate(9, 8), Orientation.HORIZONTAL));
        assertTrue(board.getShips().isEmpty());
    }

    @Test
    void shotsReportWaterHitAndSunk() throws InvalidPlacementException {
        board.placeShip(new Ship(ShipType.DESTRUCTOR, new Coordinate(4, 4), Orientation.VERTICAL));

        assertEquals(ShotResult.AGUA, board.shoot(new Coordinate(0, 0)));
        assertEquals(ShotResult.TOCADO, board.shoot(new Coordinate(4, 4)));
        assertEquals(ShotResult.HUNDIDO, board.shoot(new Coordinate(5, 4)));

        // Al hundirse, todas las casillas del barco quedan marcadas como hundidas.
        assertEquals(ShotResult.HUNDIDO, board.getShotResult(new Coordinate(4, 4)));
        assertEquals(1, board.getSunkCount());
    }

    @Test
    void frigateSinksWithOneShot() throws InvalidPlacementException {
        board.placeShip(new Ship(ShipType.FRAGATA, new Coordinate(9, 9), Orientation.HORIZONTAL));
        assertEquals(ShotResult.HUNDIDO, board.shoot(new Coordinate(9, 9)));
    }

    @Test
    void shootingTheSameCellTwiceThrows() {
        board.shoot(new Coordinate(3, 3));
        assertThrows(CellAlreadyShotException.class, () -> board.shoot(new Coordinate(3, 3)));
    }

    @Test
    void shootingOutsideTheBoardThrows() {
        assertThrows(IllegalArgumentException.class, () -> board.shoot(new Coordinate(10, 0)));
    }

    @Test
    void shipsCannotBeMovedAfterBeingShot() throws InvalidPlacementException {
        Ship ship = new Ship(ShipType.FRAGATA, new Coordinate(0, 0), Orientation.HORIZONTAL);
        board.placeShip(ship);
        board.shoot(new Coordinate(5, 5));
        assertThrows(IllegalStateException.class, () -> board.removeShip(ship));
    }

    @Test
    void randomFleetIsCompleteAndValid() {
        for (long seed = 0; seed < 50; seed++) {
            Board randomBoard = new Board();
            randomBoard.placeFleetRandomly(new Random(seed));

            assertTrue(randomBoard.isFleetComplete());
            Set<Coordinate> occupied = new HashSet<>();
            for (Ship ship : randomBoard.getShips()) {
                for (Coordinate cell : ship.getCells()) {
                    assertTrue(cell.isInside(), "Casilla fuera del tablero: " + cell);
                    assertTrue(occupied.add(cell), "Barcos superpuestos en " + cell);
                }
            }
            assertEquals(20, occupied.size());
        }
    }

    @Test
    void unshotCellHasNoResult() {
        assertNull(board.getShotResult(new Coordinate(1, 1)));
    }

    @Test
    void shipCanMoveOverItsOwnCells() throws InvalidPlacementException {
        Ship ship = new Ship(ShipType.SUBMARINO, new Coordinate(0, 0), Orientation.HORIZONTAL);
        board.placeShip(ship);

        // Correrlo una casilla a la derecha: A1-C1 pasa a B1-D1 (se cruza consigo mismo).
        assertTrue(board.canMove(ship, new Coordinate(0, 1), Orientation.HORIZONTAL));
        Ship moved = board.moveShip(ship, new Coordinate(0, 1), Orientation.HORIZONTAL);

        assertNull(board.getShipAt(new Coordinate(0, 0)));
        assertEquals(moved, board.getShipAt(new Coordinate(0, 3)));
        assertEquals(1, board.getShips().size());
    }

    @Test
    void movingTheOnlyCarrierDoesNotCountAsASecondOne() throws InvalidPlacementException {
        Ship carrier = new Ship(ShipType.PORTAAVIONES, new Coordinate(0, 0), Orientation.HORIZONTAL);
        board.placeShip(carrier);
        assertTrue(board.canMove(carrier, new Coordinate(5, 5), Orientation.VERTICAL));
    }

    @Test
    void invalidMoveLeavesTheShipWhereItWas() throws InvalidPlacementException {
        Ship ship = new Ship(ShipType.DESTRUCTOR, new Coordinate(0, 0), Orientation.HORIZONTAL);
        board.placeShip(ship);
        board.placeShip(new Ship(ShipType.FRAGATA, new Coordinate(5, 5), Orientation.HORIZONTAL));

        assertThrows(InvalidPlacementException.class,
                () -> board.moveShip(ship, new Coordinate(5, 4), Orientation.HORIZONTAL));
        assertThrows(InvalidPlacementException.class,
                () -> board.moveShip(ship, new Coordinate(0, 9), Orientation.HORIZONTAL));

        assertEquals(ship, board.getShipAt(new Coordinate(0, 0)));
        assertEquals(ship, board.getShipAt(new Coordinate(0, 1)));
    }

    @Test
    void shipCanBeRotatedInPlace() throws InvalidPlacementException {
        Ship ship = new Ship(ShipType.SUBMARINO, new Coordinate(2, 2), Orientation.HORIZONTAL);
        board.placeShip(ship);

        Ship rotated = board.moveShip(ship, ship.getOrigin(), ship.getOrientation().rotate());

        assertEquals(Orientation.VERTICAL, rotated.getOrientation());
        assertEquals(rotated, board.getShipAt(new Coordinate(4, 2)));
        assertNull(board.getShipAt(new Coordinate(2, 4)));
    }
}
