package com.example.batallanaval.view;

import com.example.batallanaval.model.Orientation;
import com.example.batallanaval.model.ShipType;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.Line;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.QuadCurve;
import javafx.scene.shape.QuadCurveTo;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;

/**
 * Implementación concreta de {@link FigureFactory}: barcos grises,
 * X roja para el agua, bomba para tocado y llama para hundido.
 * <p>
 * Todas las medidas son proporcionales a {@code cellSize}, así las figuras se
 * ven bien con cualquier tamaño de casilla (por ejemplo, en la leyenda).
 * </p>
 */
public class ClassicFigureFactory implements FigureFactory {

    private static final Color HULL = Color.web("#5c6b7a");
    private static final Color DECK = Color.web("#b0bec5");
    private static final Color OUTLINE = Color.web("#263238");
    private static final Color WATER_MARK = Color.web("#d62828");

    @Override
    public Node createShip(ShipType type, Orientation orientation, double cellSize) {
        boolean vertical = orientation == Orientation.VERTICAL;
        double length = type.getSize() * cellSize;
        double margin = cellSize * 0.1;

        // Casco: un polígono con la popa recta y la proa en punta.
        // Se describe "a lo largo" y "a lo ancho" del barco; addPoint lo gira si es vertical.
        Polygon hull = new Polygon();
        addPoint(hull, margin, cellSize * 0.22, vertical);
        addPoint(hull, length - cellSize * 0.5, cellSize * 0.22, vertical);
        addPoint(hull, length - margin, cellSize * 0.5, vertical);
        addPoint(hull, length - cellSize * 0.5, cellSize * 0.78, vertical);
        addPoint(hull, margin, cellSize * 0.78, vertical);
        hull.setFill(HULL);
        hull.setStroke(OUTLINE);
        hull.setStrokeWidth(1.5);

        // Cabina sobre la cubierta.
        Rectangle cabin = rectangle(length * 0.22, cellSize * 0.36,
                Math.max(length * 0.3, cellSize * 0.2), cellSize * 0.28, vertical);
        cabin.setFill(DECK);
        cabin.setStroke(OUTLINE);
        cabin.setArcWidth(4);
        cabin.setArcHeight(4);

        Group ship = framed(vertical ? cellSize : length, vertical ? length : cellSize, hull, cabin);

        // Torreta de cañón, solo en barcos de 2 o más casillas.
        if (type.getSize() >= 2) {
            double along = length - cellSize * 0.8;
            double across = cellSize * 0.5;
            Circle turret = new Circle(vertical ? across : along, vertical ? along : across, cellSize * 0.1, DECK);
            turret.setStroke(OUTLINE);
            ship.getChildren().add(turret);
        }
        return ship;
    }

    @Override
    public Node createWaterMark(double cellSize) {
        double m = cellSize * 0.25;
        Line first = new Line(m, m, cellSize - m, cellSize - m);
        Line second = new Line(cellSize - m, m, m, cellSize - m);
        for (Line line : new Line[]{first, second}) {
            line.setStroke(WATER_MARK);
            line.setStrokeWidth(cellSize * 0.09);
            line.setStrokeLineCap(StrokeLineCap.ROUND);
        }
        return framed(cellSize, cellSize, first, second);
    }

    @Override
    public Node createHitMark(double cellSize) {
        double c = cellSize;
        Circle body = new Circle(c * 0.46, c * 0.58, c * 0.24, Color.web("#1b1b1b"));
        Circle shine = new Circle(c * 0.38, c * 0.5, c * 0.06, Color.web("#ffffff", 0.55));
        Rectangle cap = new Rectangle(c * 0.52, c * 0.28, c * 0.12, c * 0.1);
        cap.setFill(Color.web("#424242"));

        QuadCurve fuse = new QuadCurve(c * 0.58, c * 0.28, c * 0.64, c * 0.12, c * 0.78, c * 0.16);
        fuse.setFill(null);
        fuse.setStroke(Color.web("#8d6e63"));
        fuse.setStrokeWidth(c * 0.04);

        Polygon spark = star(c * 0.8, c * 0.15, c * 0.11, c * 0.045, 6);
        spark.setFill(Color.web("#ffca28"));
        spark.setStroke(Color.web("#ff6f00"));

        return framed(c, c, body, shine, cap, fuse, spark);
    }

    @Override
    public Node createSunkMark(double cellSize) {
        double c = cellSize;
        // Llama exterior: una curva cerrada hecha con curvas cuadráticas.
        Path outer = quadPath(c, 0.50, 0.08,
                new double[]{0.80, 0.38, 0.74, 0.62},
                new double[]{0.70, 0.90, 0.50, 0.92},
                new double[]{0.30, 0.90, 0.26, 0.62},
                new double[]{0.24, 0.42, 0.40, 0.30},
                new double[]{0.40, 0.46, 0.48, 0.50},
                new double[]{0.42, 0.28, 0.50, 0.08});
        outer.setFill(Color.web("#f4511e"));
        outer.setStroke(Color.web("#b71c1c"));
        outer.setStrokeWidth(1.2);

        // Llama interior, más clara.
        Path inner = quadPath(c, 0.50, 0.46,
                new double[]{0.64, 0.62, 0.62, 0.74},
                new double[]{0.60, 0.88, 0.50, 0.88},
                new double[]{0.40, 0.88, 0.38, 0.74},
                new double[]{0.38, 0.62, 0.50, 0.46});
        inner.setFill(Color.web("#ffd54f"));

        return framed(c, c, outer, inner);
    }

    // ------------------------------------------------------------------
    // Ayudantes
    // ------------------------------------------------------------------

    /**
     * Agrupa las formas sobre un rectángulo transparente del tamaño indicado.
     * Ese rectángulo fija el tamaño de la figura para que el tablero la alinee
     * exactamente con sus casillas. La figura ignora el mouse para que los
     * clics lleguen a la casilla de abajo.
     */
    private static Group framed(double width, double height, Node... shapes) {
        Group group = new Group(new Rectangle(width, height, Color.TRANSPARENT));
        group.getChildren().addAll(shapes);
        group.setMouseTransparent(true);
        return group;
    }

    /** Añade un punto expresado como (a lo largo, a lo ancho), girándolo si el barco es vertical. */
    private static void addPoint(Polygon polygon, double along, double across, boolean vertical) {
        if (vertical) {
            polygon.getPoints().addAll(across, along);
        } else {
            polygon.getPoints().addAll(along, across);
        }
    }

    /** Crea un rectángulo expresado como (a lo largo, a lo ancho), girándolo si el barco es vertical. */
    private static Rectangle rectangle(double along, double across, double alongSize, double acrossSize,
                                       boolean vertical) {
        return vertical
                ? new Rectangle(across, along, acrossSize, alongSize)
                : new Rectangle(along, across, alongSize, acrossSize);
    }

    /** Estrella de {@code points} puntas centrada en (cx, cy). */
    private static Polygon star(double cx, double cy, double outerRadius, double innerRadius, int points) {
        Polygon star = new Polygon();
        for (int i = 0; i < points * 2; i++) {
            double radius = (i % 2 == 0) ? outerRadius : innerRadius;
            double angle = Math.PI * i / points - Math.PI / 2;
            star.getPoints().addAll(cx + radius * Math.cos(angle), cy + radius * Math.sin(angle));
        }
        return star;
    }

    /**
     * Crea un camino cerrado de curvas cuadráticas. Las coordenadas van de 0 a 1
     * y se multiplican por {@code size}. Cada curva es {controlX, controlY, x, y}.
     */
    private static Path quadPath(double size, double startX, double startY, double[]... curves) {
        Path path = new Path();
        path.getElements().add(new MoveTo(startX * size, startY * size));
        for (double[] q : curves) {
            path.getElements().add(new QuadCurveTo(q[0] * size, q[1] * size, q[2] * size, q[3] * size));
        }
        path.getElements().add(new ClosePath());
        return path;
    }
}
