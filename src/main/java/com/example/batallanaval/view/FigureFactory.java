package com.example.batallanaval.view;

import com.example.batallanaval.model.Orientation;
import com.example.batallanaval.model.ShipType;
import javafx.scene.Node;

/**
 * Patrón <b>Abstract Factory</b> (creacional): crea la familia de figuras 2D
 * del juego (barcos y marcas de agua, tocado y hundido).
 * <p>
 * {@link BoardView} solo conoce esta interfaz, no la clase concreta. Para
 * cambiar todo el aspecto del juego (otro "tema") basta con escribir otra
 * implementación y pasársela al tablero, sin tocar el resto del código.
 * </p>
 * <p>
 * Todas las figuras se construyen con formas de {@code javafx.scene.shape}
 * (Polygon, Rectangle, Circle, Line, Path...), no con imágenes.
 * </p>
 */
public interface FigureFactory {

    /**
     * @param type        tipo de barco (define el largo)
     * @param orientation horizontal o vertical
     * @param cellSize    tamaño en píxeles de una casilla
     * @return figura del barco, del tamaño exacto de las casillas que ocupa
     */
    Node createShip(ShipType type, Orientation orientation, double cellSize);

    /**
     * @param cellSize tamaño en píxeles de una casilla
     * @return marca de disparo al agua (una X)
     */
    Node createWaterMark(double cellSize);

    /**
     * @param cellSize tamaño en píxeles de una casilla
     * @return marca de barco tocado
     */
    Node createHitMark(double cellSize);

    /**
     * @param cellSize tamaño en píxeles de una casilla
     * @return marca de barco hundido
     */
    Node createSunkMark(double cellSize);
}
