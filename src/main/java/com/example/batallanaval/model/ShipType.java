package com.example.batallanaval.model;

/**
 * Tipos de barco y composición de la flota, según el enunciado.
 * <p>
 * El orden importa: va del más grande al más pequeño, y así se colocan
 * cuando se reparte la flota al azar (los grandes primero, porque son los
 * que más cuesta acomodar).
 * </p>
 */
public enum ShipType {
    /** 1 portaaviones de 4 casillas. */
    PORTAAVIONES("Portaaviones", 4, 1),
    /** 2 submarinos de 3 casillas. */
    SUBMARINO("Submarino", 3, 2),
    /** 3 destructores de 2 casillas. */
    DESTRUCTOR("Destructor", 2, 3),
    /** 4 fragatas de 1 casilla. */
    FRAGATA("Fragata", 1, 4);

    private final String displayName;
    private final int size;
    private final int countInFleet;

    ShipType(String displayName, int size, int countInFleet) {
        this.displayName = displayName;
        this.size = size;
        this.countInFleet = countInFleet;
    }

    /** @return nombre para mostrar en la interfaz */
    public String getDisplayName() {
        return displayName;
    }

    /** @return cantidad de casillas que ocupa el barco */
    public int getSize() {
        return size;
    }

    /** @return cuántos barcos de este tipo tiene cada flota */
    public int getCountInFleet() {
        return countInFleet;
    }

    /**
     * Calcula el total de barcos de una flota completa.
     *
     * @return 10, según el enunciado
     */
    public static int totalShips() {
        int total = 0;
        for (ShipType type : values()) {
            total += type.countInFleet;
        }
        return total;
    }
}
