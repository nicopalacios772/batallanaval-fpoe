package com.example.batallanaval.persistence;

import com.example.batallanaval.model.Coordinate;
import com.example.batallanaval.model.Game;
import com.example.batallanaval.model.ShotResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del guardado y la carga de partidas (HU-5 y HU-6).
 */
class GamePersistenceTest {

    @TempDir
    Path folder;

    @Test
    void savedGameIsRestoredExactly() throws Exception {
        GamePersistence persistence = new GamePersistence(folder);
        Game game = new Game("Ana", new Random(3));
        game.placeHumanFleetRandomly(new Random(4));
        game.startBattle();
        Coordinate target = game.getMachine().getBoard().getShips().get(0).getCells().get(0);
        game.humanShoots(target);

        persistence.save(game);
        Game loaded = persistence.load();

        assertEquals("Ana", loaded.getHuman().getNickname());
        assertEquals(game.getPhase(), loaded.getPhase());
        assertEquals(game.getTurn(), loaded.getTurn());
        ShotResult expected = game.getMachine().getBoard().getShotResult(target);
        assertEquals(expected, loaded.getMachine().getBoard().getShotResult(target));
        assertTrue(persistence.hasUnfinishedGame());
    }

    @Test
    void plainTextFileHasNicknameAndSunkShips() throws Exception {
        GamePersistence persistence = new GamePersistence(folder);
        persistence.save(new Game("Luis", new Random(5)));

        List<String> lines = Files.readAllLines(folder.resolve("player.txt"));
        assertTrue(lines.contains("nickname=Luis"));
        assertTrue(lines.contains("barcosEnemigosHundidos=0"));

        PlayerSummary summary = persistence.readPlayerSummary();
        assertEquals("Luis", summary.nickname());
        assertEquals(0, summary.enemyShipsSunk());
        assertFalse(summary.finished());
    }

    @Test
    void noSavedGameMeansNothingToContinue() {
        GamePersistence persistence = new GamePersistence(folder);
        assertFalse(persistence.hasUnfinishedGame());
        assertThrows(java.io.IOException.class, persistence::load);
    }

    @Test
    void corruptedNumberInPlainFileThrowsNumberFormatException() throws Exception {
        GamePersistence persistence = new GamePersistence(folder);
        Files.write(folder.resolve("player.txt"), List.of("nickname=Eva", "barcosEnemigosHundidos=tres"));
        assertThrows(NumberFormatException.class, persistence::readPlayerSummary);
    }
}
