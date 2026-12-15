package com.example.batallanaval.model.exceptions;

import java.io.Serial;

/**
 * Excepción <b>propia y marcada</b> (checked): se lanza cuando un barco no puede
 * colocarse porque se sale del tablero, se superpone con otro o ya se colocaron
 * todos los barcos de su tipo.
 * <p>
 * Es marcada porque es un error <em>esperable</em> del usuario (soltar un barco
 * en un mal lugar) y el compilador obliga a quien coloca barcos a manejarlo,
 * por ejemplo devolviendo el barco a su sitio y mostrando el mensaje.
 * </p>
 */
public class InvalidPlacementException extends Exception {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * @param message explicación para mostrar al jugador
     */
    public InvalidPlacementException(String message) {
        super(message);
    }
}
