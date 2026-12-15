package com.example.batallanaval.persistence;

import com.example.batallanaval.model.Game;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Patrón <b>Facade</b> (estructural): una sola puerta de entrada para guardar
 * y cargar partidas.
 * <p>
 * Por dentro usa dos formatos distintos (HU-5):
 * </p>
 * <ul>
 *   <li>{@code game.ser}: archivo serializable con el {@link Game} completo
 *       (ambos tableros, turno, fase y estrategia de la máquina).</li>
 *   <li>{@code player.txt}: archivo plano con nickname y barcos hundidos.</li>
 * </ul>
 * <p>
 * Los controladores solo llaman a {@link #save(Game)} y {@link #load()} sin
 * saber nada de streams, rutas ni formatos.
 * </p>
 */
public class GamePersistence {

    private static final String KEY_NICKNAME = "nickname";
    private static final String KEY_ENEMY_SUNK = "barcosEnemigosHundidos";
    private static final String KEY_OWN_LOST = "barcosPropiosPerdidos";
    private static final String KEY_FINISHED = "terminado";

    private final Path gameFile;
    private final Path playerFile;
    private final SerializableFileHandler serializableHandler = new SerializableFileHandler();
    private final PlainTextFileHandler plainTextHandler = new PlainTextFileHandler();

    /**
     * Usa la carpeta {@code saves} en el directorio desde donde se ejecuta el juego.
     */
    public GamePersistence() {
        this(Path.of("saves"));
    }

    /**
     * @param folder carpeta donde se guardan los archivos (en las pruebas, una temporal)
     */
    public GamePersistence(Path folder) {
        this.gameFile = folder.resolve("game.ser");
        this.playerFile = folder.resolve("player.txt");
    }

    /**
     * Guarda la partida en ambos archivos.
     *
     * @param game partida a guardar
     * @throws IOException si no se puede escribir alguno de los archivos
     */
    public void save(Game game) throws IOException {
        serializableHandler.write(game, gameFile);
        plainTextHandler.writeLines(List.of(
                KEY_NICKNAME + "=" + game.getHuman().getNickname(),
                KEY_ENEMY_SUNK + "=" + game.getEnemyShipsSunk(),
                KEY_OWN_LOST + "=" + game.getOwnShipsLost(),
                KEY_FINISHED + "=" + game.isFinished()
        ), playerFile);
    }

    /**
     * Carga la última partida guardada.
     *
     * @return la partida, tal como estaba
     * @throws IOException            si no hay partida guardada o el archivo está dañado
     * @throws ClassNotFoundException si el archivo es de una versión incompatible del juego
     */
    public Game load() throws IOException, ClassNotFoundException {
        Object object = serializableHandler.read(gameFile);
        if (!(object instanceof Game game)) {
            throw new IOException("El archivo de guardado no contiene una partida válida.");
        }
        return game;
    }

    /**
     * Indica si hay una partida guardada que todavía se puede continuar (HU-6).
     * Si la última partida ya terminó, devuelve {@code false} y se debe empezar una nueva.
     *
     * @return {@code true} si existe una partida guardada sin terminar
     */
    public boolean hasUnfinishedGame() {
        if (!Files.exists(gameFile)) {
            return false;
        }
        try {
            return !load().isFinished();
        } catch (IOException | ClassNotFoundException e) {
            // Archivo dañado o de otra versión: se trata como si no hubiera partida.
            return false;
        }
    }

    /**
     * Lee el archivo plano con los datos del jugador.
     *
     * @return resumen del jugador
     * @throws IOException           si el archivo no existe o le falta información
     * @throws NumberFormatException si un número del archivo fue alterado y no es válido
     */
    public PlayerSummary readPlayerSummary() throws IOException {
        Map<String, String> values = new HashMap<>();
        for (String line : plainTextHandler.readLines(playerFile)) {
            int separator = line.indexOf('=');
            if (separator > 0) {
                values.put(line.substring(0, separator), line.substring(separator + 1));
            }
        }
        if (!values.containsKey(KEY_NICKNAME)) {
            throw new IOException("Falta el nickname en " + playerFile);
        }
        return new PlayerSummary(
                values.get(KEY_NICKNAME),
                Integer.parseInt(values.getOrDefault(KEY_ENEMY_SUNK, "0")),
                Integer.parseInt(values.getOrDefault(KEY_OWN_LOST, "0")),
                Boolean.parseBoolean(values.getOrDefault(KEY_FINISHED, "false"))
        );
    }
}
