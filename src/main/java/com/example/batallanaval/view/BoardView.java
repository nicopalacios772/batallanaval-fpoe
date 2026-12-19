package com.example.batallanaval.view;

import com.example.batallanaval.model.Board;
import com.example.batallanaval.model.Coordinate;
import com.example.batallanaval.model.Orientation;
import com.example.batallanaval.model.Ship;
import com.example.batallanaval.model.ShotResult;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Componente visual que dibuja un {@link Board}: encabezados A-J y 1-10,
 * casillas de agua, barcos y marcas de disparo.
 * <p>
 * No contiene reglas del juego: solo dibuja lo que hay en el modelo y avisa
 * al controlador cuando el usuario hace clic en una casilla.
 * </p>
 */
public class BoardView extends GridPane {

    private final double cellSize;
    private final FigureFactory figures;
    /** Casillas de agua. Se crean una sola vez y son las que reciben el mouse. */
    private final StackPane[][] cells = new StackPane[Board.SIZE][Board.SIZE];
    /** Barcos y marcas dibujados por el último {@link #render}, para poder borrarlos. */
    private final List<Node> drawnFigures = new ArrayList<>();
    /** Casillas verdes o rojas de la vista previa al arrastrar un barco (HU-1). */
    private final List<Node> previewCells = new ArrayList<>();
    private Consumer<Coordinate> onCellClicked;
    private boolean active;

    /**
     * @param cellSize tamaño en píxeles de cada casilla
     * @param figures  fábrica que crea las figuras 2D
     */
    public BoardView(double cellSize, FigureFactory figures) {
        this.cellSize = cellSize;
        this.figures = figures;
        getStyleClass().add("board");

        // Todas las filas y columnas miden exactamente lo mismo (la primera es
        // para los encabezados). Así un barco que ocupa 3 columnas encaja justo.
        for (int i = 0; i <= Board.SIZE; i++) {
            getColumnConstraints().add(new ColumnConstraints(cellSize));
            getRowConstraints().add(new RowConstraints(cellSize));
        }

        // Encabezados (letras arriba, números a la izquierda) y casillas de agua.
        // Se crean aquí una sola vez y render() no los borra: así, si el jugador
        // está arrastrando un barco que agarró de una casilla, esa casilla sigue
        // en pantalla y le sigue llegando el movimiento del mouse.
        for (int i = 0; i < Board.SIZE; i++) {
            add(header(String.valueOf((char) ('A' + i))), i + 1, 0);
            add(header(String.valueOf(i + 1)), 0, i + 1);
        }
        for (int row = 0; row < Board.SIZE; row++) {
            for (int col = 0; col < Board.SIZE; col++) {
                cells[row][col] = createCell(new Coordinate(row, col));
                add(cells[row][col], col + 1, row + 1);
            }
        }
    }

    /**
     * Vuelve a dibujar los barcos y los disparos a partir del modelo.
     *
     * @param board     tablero a dibujar
     * @param showShips {@code true} para mostrar todos los barcos (tablero propio o
     *                  modo verificación); si es {@code false} solo se ven los hundidos
     */
    public void render(Board board, boolean showShips) {
        getChildren().removeAll(drawnFigures);
        drawnFigures.clear();

        // 1. Casillas ya disparadas: el CSS no las resalta al pasar el mouse.
        for (int row = 0; row < Board.SIZE; row++) {
            for (int col = 0; col < Board.SIZE; col++) {
                StackPane cell = cells[row][col];
                cell.getStyleClass().remove("shot");
                if (board.wasShot(new Coordinate(row, col))) {
                    cell.getStyleClass().add("shot");
                }
            }
        }

        // 2. Barcos: cada uno ocupa varias casillas (column span o row span).
        for (Ship ship : board.getShips()) {
            if (showShips || ship.isSunk()) {
                boolean horizontal = ship.getOrientation() == Orientation.HORIZONTAL;
                int size = ship.getType().getSize();
                Node figure = figures.createShip(ship.getType(), ship.getOrientation(), cellSize);
                draw(figure, ship.getOrigin(), horizontal ? size : 1, horizontal ? 1 : size);
            }
        }

        // 3. Marcas de disparo, encima de los barcos.
        for (int row = 0; row < Board.SIZE; row++) {
            for (int col = 0; col < Board.SIZE; col++) {
                Coordinate coordinate = new Coordinate(row, col);
                ShotResult result = board.getShotResult(coordinate);
                if (result != null) {
                    draw(markFor(result), coordinate, 1, 1);
                }
            }
        }
    }

    /**
     * Pinta de verde o de rojo las casillas donde caería un barco que se está
     * arrastrando (HU-1). Las casillas que quedan fuera del tablero no se pintan.
     *
     * @param shipCells casillas que ocuparía el barco
     * @param valid     {@code true} si el barco cabe ahí (verde), {@code false} si no (rojo)
     */
    public void showPreview(List<Coordinate> shipCells, boolean valid) {
        clearPreview();
        for (Coordinate coordinate : shipCells) {
            if (coordinate.isInside()) {
                Region shade = new Region();
                shade.getStyleClass().addAll("preview", valid ? "valid" : "invalid");
                shade.setMouseTransparent(true);
                previewCells.add(shade);
                add(shade, coordinate.col() + 1, coordinate.row() + 1);
            }
        }
    }

    /** Borra la vista previa verde o roja. */
    public void clearPreview() {
        getChildren().removeAll(previewCells);
        previewCells.clear();
    }

    /**
     * Activa o desactiva los clics (por ejemplo, durante el turno de la máquina).
     *
     * @param active {@code true} si el usuario puede disparar en este tablero
     */
    public void setActive(boolean active) {
        this.active = active;
        getStyleClass().remove("active");
        if (active) {
            getStyleClass().add("active");
        }
    }

    /**
     * @param handler acción a ejecutar cuando se hace clic en una casilla
     */
    public void setOnCellClicked(Consumer<Coordinate> handler) {
        this.onCellClicked = handler;
    }

    /**
     * Convierte una posición en píxeles (relativa a este tablero) en una casilla.
     * Lo usa el arrastrar y soltar de la HU-1 para saber sobre qué casilla está el mouse.
     *
     * @param x posición horizontal dentro del tablero
     * @param y posición vertical dentro del tablero
     * @return la casilla, o {@code null} si el punto cae en los encabezados o fuera
     */
    public Coordinate coordinateAt(double x, double y) {
        int col = (int) Math.floor(x / cellSize) - 1;
        int row = (int) Math.floor(y / cellSize) - 1;
        Coordinate coordinate = new Coordinate(row, col);
        return coordinate.isInside() ? coordinate : null;
    }

    /** @return tamaño de cada casilla en píxeles */
    public double getCellSize() {
        return cellSize;
    }

    /** Agrega una figura en la casilla indicada y la recuerda para borrarla en el próximo render. */
    private void draw(Node figure, Coordinate coordinate, int colSpan, int rowSpan) {
        drawnFigures.add(figure);
        add(figure, coordinate.col() + 1, coordinate.row() + 1, colSpan, rowSpan);
    }

    private StackPane createCell(Coordinate coordinate) {
        StackPane cell = new StackPane();
        cell.getStyleClass().add("board-cell");
        cell.setOnMouseClicked(event -> {
            if (active && onCellClicked != null) {
                onCellClicked.accept(coordinate);
            }
        });
        return cell;
    }

    private Node markFor(ShotResult result) {
        return switch (result) {
            case AGUA -> figures.createWaterMark(cellSize);
            case TOCADO -> figures.createHitMark(cellSize);
            case HUNDIDO -> figures.createSunkMark(cellSize);
        };
    }

    private Label header(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("board-header");
        label.setAlignment(Pos.CENTER);
        label.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        return label;
    }
}
