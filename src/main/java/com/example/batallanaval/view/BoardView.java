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
    private Consumer<Coordinate> onCellClicked;
    private boolean active;
    /** Casillas de la sombra que se ve mientras se arrastra un barco. */
    private final List<Node> previewCells = new ArrayList<>();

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
    }

    /**
     * Vuelve a dibujar el tablero completo a partir del modelo.
     *
     * @param board     tablero a dibujar
     * @param showShips {@code true} para mostrar todos los barcos (tablero propio o
     *                  modo verificación); si es {@code false} solo se ven los hundidos
     */
    public void render(Board board, boolean showShips) {
        getChildren().clear();
        previewCells.clear();

        // 1. Encabezados: letras arriba, números a la izquierda.
        for (int i = 0; i < Board.SIZE; i++) {
            add(header(String.valueOf((char) ('A' + i))), i + 1, 0);
            add(header(String.valueOf(i + 1)), 0, i + 1);
        }

        // 2. Casillas de agua: son las que reciben los clics.
        for (int row = 0; row < Board.SIZE; row++) {
            for (int col = 0; col < Board.SIZE; col++) {
                Coordinate coordinate = new Coordinate(row, col);
                add(createCell(coordinate, board.wasShot(coordinate)), col + 1, row + 1);
            }
        }

        // 3. Barcos: cada uno ocupa varias casillas (column span o row span).
        for (Ship ship : board.getShips()) {
            if (showShips || ship.isSunk()) {
                boolean horizontal = ship.getOrientation() == Orientation.HORIZONTAL;
                int size = ship.getType().getSize();
                Node figure = figures.createShip(ship.getType(), ship.getOrientation(), cellSize);
                add(figure, ship.getOrigin().col() + 1, ship.getOrigin().row() + 1,
                        horizontal ? size : 1, horizontal ? 1 : size);
            }
        }

        // 4. Marcas de disparo, encima de todo lo anterior.
        for (int row = 0; row < Board.SIZE; row++) {
            for (int col = 0; col < Board.SIZE; col++) {
                ShotResult result = board.getShotResult(new Coordinate(row, col));
                if (result != null) {
                    add(markFor(result), col + 1, row + 1);
                }
            }
        }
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
     * Pensado para el arrastrar y soltar de la HU-1: con el evento del mouse se
     * obtiene {@code x} e {@code y} y de aquí sale la casilla donde cayó el barco.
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

    /**
     * Pinta la "sombra" del barco que se está arrastrando: verde si cabe ahí,
     * roja si no. Las casillas fuera del tablero simplemente no se pintan.
     *
     * @param cells casillas que ocuparía el barco
     * @param valid {@code true} si la posición es válida
     */
    public void showPreview(List<Coordinate> cells, boolean valid) {
        clearPreview();
        for (Coordinate cell : cells) {
            if (cell.isInside()) {
                Region shade = new Region();
                shade.getStyleClass().add(valid ? "preview-valid" : "preview-invalid");
                shade.setMouseTransparent(true);
                add(shade, cell.col() + 1, cell.row() + 1);
                previewCells.add(shade);
            }
        }
    }

    /** Borra la sombra del barco arrastrado. */
    public void clearPreview() {
        getChildren().removeAll(previewCells);
        previewCells.clear();
    }

    private StackPane createCell(Coordinate coordinate, boolean shot) {
        StackPane cell = new StackPane();
        cell.getStyleClass().add("board-cell");
        if (shot) {
            cell.getStyleClass().add("shot");
        }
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
