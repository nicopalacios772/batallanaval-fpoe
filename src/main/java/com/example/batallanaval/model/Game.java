package com.example.batallanaval.model;

import com.example.batallanaval.model.exceptions.CellAlreadyShotException;
import com.example.batallanaval.model.exceptions.InvalidPlacementException;

import java.io.Serial;
import java.io.Serializable;
import java.util.Random;

/**
 * Una partida completa: los dos jugadores, la fase y el turno.
 * <p>
 * Es la "raíz" del modelo: al serializar este objeto se guarda todo lo
 * necesario para continuar la partida exactamente donde quedó (HU-5).
 * </p>
 * <p>
 * Aquí viven las reglas de turnos. Los controladores no deciden a quién le
 * toca; solo le preguntan al juego.
 * </p>
 */
public class Game implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Player human;
    private final MachinePlayer machine;
    private GamePhase phase = GamePhase.PLACEMENT;
    private Turn turn = Turn.HUMAN;
    /** Quién ganó; {@code null} mientras la partida no termine. */
    private Turn winner;

    /**
     * Crea una partida nueva con un generador aleatorio cualquiera.
     *
     * @param nickname nombre del jugador humano
     */
    public Game(String nickname) {
        this(nickname, new Random());
    }

    /**
     * Crea una partida nueva. La máquina coloca su flota de inmediato, así se
     * puede ver desde la fase de colocación (HU-3).
     *
     * @param nickname nombre del jugador humano
     * @param random   generador aleatorio (con semilla fija en las pruebas)
     * @throws IllegalArgumentException si el nickname no es válido
     */
    public Game(String nickname, Random random) {
        this.human = new Player(nickname);
        this.machine = new MachinePlayer(new RandomShootingStrategy(random));
        this.machine.getBoard().placeFleetRandomly(random);
    }

    // ------------------------------------------------------------------
    // Fase de colocación (HU-1)
    // ------------------------------------------------------------------

    /**
     * Coloca un barco del jugador humano.
     *
     * @param ship barco a colocar
     * @throws InvalidPlacementException si la posición no es válida
     * @throws IllegalStateException     si la batalla ya empezó
     */
    public void placeHumanShip(Ship ship) throws InvalidPlacementException {
        requirePhase(GamePhase.PLACEMENT);
        human.getBoard().placeShip(ship);
    }

    /**
     * Mueve o gira un barco ya colocado del jugador humano.
     *
     * @param ship        barco que ya está en el tablero
     * @param origin      nueva casilla inicial
     * @param orientation nueva orientación
     * @return el barco en su nueva posición
     * @throws InvalidPlacementException si la nueva posición no es válida (el barco no se mueve)
     * @throws IllegalStateException     si la batalla ya empezó
     */
    public Ship moveHumanShip(Ship ship, Coordinate origin, Orientation orientation)
            throws InvalidPlacementException {
        requirePhase(GamePhase.PLACEMENT);
        return human.getBoard().moveShip(ship, origin, orientation);
    }

    /**
     * Quita un barco del jugador humano (vuelve al muelle).
     *
     * @param ship barco a quitar
     * @throws IllegalStateException si la batalla ya empezó
     */
    public void removeHumanShip(Ship ship) {
        requirePhase(GamePhase.PLACEMENT);
        human.getBoard().removeShip(ship);
    }

    /**
     * Quita todos los barcos del jugador humano.
     *
     * @throws IllegalStateException si la batalla ya empezó
     */
    public void clearHumanShips() {
        requirePhase(GamePhase.PLACEMENT);
        human.getBoard().clearShips();
    }

    /**
     * Reparte al azar la flota del jugador humano.
     *
     * @param random generador aleatorio
     * @throws IllegalStateException si la batalla ya empezó
     */
    public void placeHumanFleetRandomly(Random random) {
        requirePhase(GamePhase.PLACEMENT);
        human.getBoard().placeFleetRandomly(random);
    }

    /**
     * Termina la colocación y empieza la batalla. Desde aquí los barcos
     * ya no se pueden mover.
     *
     * @throws IllegalStateException si no es la fase de colocación o faltan barcos
     */
    public void startBattle() {
        requirePhase(GamePhase.PLACEMENT);
        if (!human.getBoard().isFleetComplete()) {
            throw new IllegalStateException("Todavía faltan barcos por colocar.");
        }
        phase = GamePhase.PLAYING;
        turn = Turn.HUMAN;
    }

    // ------------------------------------------------------------------
    // Batalla (HU-2 y HU-4)
    // ------------------------------------------------------------------

    /**
     * El jugador humano dispara al tablero de la máquina.
     *
     * @param target casilla elegida
     * @return el disparo con su resultado
     * @throws CellAlreadyShotException si ya había disparado ahí (el turno no cambia)
     * @throws IllegalStateException    si no es el turno del humano
     */
    public Shot humanShoots(Coordinate target) {
        requireTurn(Turn.HUMAN);
        ShotResult result = machine.getBoard().shoot(target);
        afterShot(result, machine.getBoard(), Turn.HUMAN);
        return new Shot(target, result);
    }

    /**
     * La máquina elige una casilla con su estrategia y dispara al tablero del humano.
     *
     * @return el disparo con su resultado
     * @throws IllegalStateException si no es el turno de la máquina
     */
    public Shot machineShoots() {
        requireTurn(Turn.MACHINE);
        Coordinate target = machine.chooseTarget(human.getBoard());
        ShotResult result = human.getBoard().shoot(target);
        machine.notifyResult(target, result);
        afterShot(result, human.getBoard(), Turn.MACHINE);
        return new Shot(target, result);
    }

    /**
     * Aplica las reglas después de cada disparo: si se hundió toda la flota
     * termina la partida; si fue agua, el turno pasa al oponente.
     */
    private void afterShot(ShotResult result, Board targetBoard, Turn shooter) {
        if (targetBoard.allShipsSunk()) {
            phase = GamePhase.FINISHED;
            winner = shooter;
        } else if (!result.keepsTurn()) {
            turn = shooter.opponent();
        }
    }

    // ------------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------------

    /** @return el jugador humano */
    public Player getHuman() {
        return human;
    }

    /** @return el jugador máquina */
    public MachinePlayer getMachine() {
        return machine;
    }

    /** @return fase actual */
    public GamePhase getPhase() {
        return phase;
    }

    /** @return a quién le toca */
    public Turn getTurn() {
        return turn;
    }

    /** @return quién ganó, o {@code null} si la partida no ha terminado */
    public Turn getWinner() {
        return winner;
    }

    /** @return {@code true} si la partida terminó */
    public boolean isFinished() {
        return phase == GamePhase.FINISHED;
    }

    /** @return barcos de la máquina que el humano ha hundido */
    public int getEnemyShipsSunk() {
        return machine.getBoard().getSunkCount();
    }

    /** @return barcos del humano que la máquina ha hundido */
    public int getOwnShipsLost() {
        return human.getBoard().getSunkCount();
    }

    private void requirePhase(GamePhase expected) {
        if (phase != expected) {
            throw new IllegalStateException("Acción no permitida en la fase " + phase + ".");
        }
    }

    private void requireTurn(Turn expected) {
        requirePhase(GamePhase.PLAYING);
        if (turn != expected) {
            throw new IllegalStateException("No es el turno de " + expected + ".");
        }
    }
}
