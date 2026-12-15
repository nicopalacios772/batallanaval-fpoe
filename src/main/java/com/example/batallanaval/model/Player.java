package com.example.batallanaval.model;

import java.io.Serial;
import java.io.Serializable;

/**
 * Un jugador: su nombre y su tablero (su territorio).
 */
public class Player implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** Longitud máxima permitida para el nickname. */
    public static final int MAX_NICKNAME_LENGTH = 15;

    private final String nickname;
    private final Board board = new Board();

    /**
     * @param nickname nombre del jugador
     * @throws IllegalArgumentException si el nickname está vacío o es muy largo
     */
    public Player(String nickname) {
        if (nickname == null || nickname.isBlank()) {
            throw new IllegalArgumentException("Escribe un nickname.");
        }
        String trimmed = nickname.trim();
        if (trimmed.length() > MAX_NICKNAME_LENGTH) {
            throw new IllegalArgumentException(
                    "El nickname puede tener máximo " + MAX_NICKNAME_LENGTH + " caracteres.");
        }
        this.nickname = trimmed;
    }

    /** @return nombre del jugador */
    public String getNickname() {
        return nickname;
    }

    /** @return el tablero donde está la flota de este jugador */
    public Board getBoard() {
        return board;
    }
}
