package com.example.batallanaval.model;

import com.example.batallanaval.model.exceptions.InvalidPlacementException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de las reglas de turnos y fin de partida.
 */
class GameTest {

    private Game game;

    @BeforeEach
    void setUp() {
        game = new Game("Tester", new Random(42));
    }

    @Test
    void machineFleetIsPlacedFromTheStart() {
        assertTrue(game.getMachine().getBoard().isFleetComplete());
        assertEquals(GamePhase.PLACEMENT, game.getPhase());
    }

    @Test
    void battleCannotStartWithIncompleteFleet() {
        assertThrows(IllegalStateException.class, () -> game.startBattle());
    }

    @Test
    void shipsCannotBePlacedAfterBattleStarts() {
        game.placeHumanFleetRandomly(new Random(1));
        game.startBattle();
        Ship ship = new Ship(ShipType.FRAGATA, new Coordinate(0, 0), Orientation.HORIZONTAL);
        assertThrows(IllegalStateException.class, () -> game.placeHumanShip(ship));

        Ship placed = game.getHuman().getBoard().getShips().get(0);
        assertThrows(IllegalStateException.class,
                () -> game.moveHumanShip(placed, new Coordinate(0, 0), Orientation.VERTICAL));
        assertThrows(IllegalStateException.class, () -> game.removeHumanShip(placed));
        assertThrows(IllegalStateException.class, () -> game.clearHumanShips());
    }

    @Test
    void waterPassesTheTurnAndHitKeepsIt() {
        startBattle();
        Board machineBoard = game.getMachine().getBoard();

        Coordinate shipCell = machineBoard.getShips().get(0).getCells().get(0);
        game.humanShoots(shipCell);
        assertEquals(Turn.HUMAN, game.getTurn(), "Tocado o hundido: el humano sigue disparando");

        game.humanShoots(findWaterCell(machineBoard));
        assertEquals(Turn.MACHINE, game.getTurn(), "Agua: el turno pasa a la máquina");
    }

    @Test
    void humanCannotShootDuringMachineTurn() {
        startBattle();
        game.humanShoots(findWaterCell(game.getMachine().getBoard()));
        assertThrows(IllegalStateException.class, () -> game.humanShoots(new Coordinate(0, 0)));
    }

    @Test
    void sinkingTheWholeFleetWinsTheGame() {
        startBattle();
        for (Ship ship : game.getMachine().getBoard().getShips()) {
            for (Coordinate cell : ship.getCells()) {
                game.humanShoots(cell);
            }
        }
        assertTrue(game.isFinished());
        assertEquals(Turn.HUMAN, game.getWinner());
        assertEquals(10, game.getEnemyShipsSunk());
    }

    @Test
    void machineNeverRepeatsACell() {
        startBattle();
        Set<Coordinate> targets = new HashSet<>();
        // Se juega hasta que alguien gane. El humano dispara al agua mientras
        // pueda, para darle muchos turnos a la máquina.
        while (!game.isFinished()) {
            if (game.getTurn() == Turn.HUMAN) {
                Board machineBoard = game.getMachine().getBoard();
                Coordinate water = findWaterCell(machineBoard);
                game.humanShoots(water != null ? water : findFreeCell(machineBoard));
            } else {
                Shot shot = game.machineShoots();
                assertTrue(targets.add(shot.coordinate()), "Repitió " + shot.coordinate());
            }
        }
    }

    @Test
    void placingShipsManuallyCompletesTheFleet() throws InvalidPlacementException {
        int row = 0;
        for (ShipType type : ShipType.values()) {
            for (int i = 0; i < type.getCountInFleet(); i++) {
                game.placeHumanShip(new Ship(type, new Coordinate(row, 0), Orientation.HORIZONTAL));
                row++;
            }
        }
        assertTrue(game.getHuman().getBoard().isFleetComplete());
        game.startBattle();
        assertEquals(GamePhase.PLAYING, game.getPhase());
    }

    private void startBattle() {
        game.placeHumanFleetRandomly(new Random(7));
        game.startBattle();
    }

    /** @return una casilla de agua sin disparar, o {@code null} si ya no quedan */
    private static Coordinate findWaterCell(Board board) {
        for (int row = 0; row < Board.SIZE; row++) {
            for (int col = 0; col < Board.SIZE; col++) {
                Coordinate c = new Coordinate(row, col);
                if (board.getShipAt(c) == null && !board.wasShot(c)) {
                    return c;
                }
            }
        }
        return null;
    }

    private static Coordinate findFreeCell(Board board) {
        for (int row = 0; row < Board.SIZE; row++) {
            for (int col = 0; col < Board.SIZE; col++) {
                Coordinate c = new Coordinate(row, col);
                if (!board.wasShot(c)) {
                    return c;
                }
            }
        }
        throw new IllegalStateException("No hay casillas libres");
    }
}
