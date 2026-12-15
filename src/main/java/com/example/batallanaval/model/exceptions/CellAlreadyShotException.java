package com.example.batallanaval.model.exceptions;

import com.example.batallanaval.model.Coordinate;

import java.io.Serial;

/**
 * Excepción <b>propia y no marcada</b> (unchecked): se lanza al disparar a una
 * casilla que ya había recibido un disparo.
 * <p>
 * Es no marcada porque hereda de {@link RuntimeException}: el compilador no
 * obliga a atraparla. Aun así, el controlador la atrapa para avisarle al
 * jugador en vez de dejar que el programa falle.
 * </p>
 */
public class CellAlreadyShotException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient Coordinate coordinate;

    /**
     * @param coordinate casilla que ya había sido disparada
     */
    public CellAlreadyShotException(Coordinate coordinate) {
        super("Ya disparaste a la casilla " + coordinate.toLabel() + ". Elige otra.");
        this.coordinate = coordinate;
    }

    /** @return la casilla repetida */
    public Coordinate getCoordinate() {
        return coordinate;
    }
}
