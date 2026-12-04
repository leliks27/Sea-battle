package ru.battle;

import org.junit.jupiter.api.Test;
import ru.battle.cli.ConsoleUI;
import ru.battle.model.Battleship;
import ru.battle.model.Board;
import ru.battle.model.Coordinate;
import ru.battle.model.PatrolBoat;
import ru.battle.model.Ship;
import ru.battle.model.ShotResult;
import ru.battle.player.BotPlayer;
import ru.battle.player.HumanPlayer;
import ru.battle.player.Player;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BattleTest {

    @Test
    void testMultiDeckShipHitThenKilledAndAlreadyShot() {
        Board board = new Board();
        board.placeShip(new Battleship(), new Coordinate(0, 0), true);

        assertEquals(ShotResult.HIT, board.shoot(new Coordinate(0, 0)));
        assertEquals(ShotResult.ALREADY_SHOT, board.shoot(new Coordinate(0, 0)));
        assertEquals(ShotResult.HIT, board.shoot(new Coordinate(1, 0)));
        assertEquals(ShotResult.HIT, board.shoot(new Coordinate(2, 0)));
        assertFalse(board.isAllSunk());

        assertEquals(ShotResult.KILLED, board.shoot(new Coordinate(3, 0)));
        assertTrue(board.isAllSunk());
        assertEquals(ShotResult.MISS, board.shoot(new Coordinate(5, 5)));
        assertEquals(ShotResult.ALREADY_SHOT, board.shoot(new Coordinate(5, 5)));
    }

    @Test
    void testPlaceShipValidation() {
        Board board = new Board();
        Ship boat = new PatrolBoat();
        board.placeShip(boat, List.of(new Coordinate(2, 2)));

        // Повторное размещение того же объекта Ship
        assertThrows(IllegalArgumentException.class,
                () -> board.placeShip(boat, List.of(new Coordinate(7, 7))));

        // Пересечение
        assertThrows(IllegalArgumentException.class,
                () -> board.placeShip(new PatrolBoat(), List.of(new Coordinate(2, 2))));

        // Соседство по стороне и по диагонали
        assertThrows(IllegalArgumentException.class,
                () -> board.placeShip(new PatrolBoat(), List.of(new Coordinate(2, 3))));
        assertThrows(IllegalArgumentException.class,
                () -> board.placeShip(new PatrolBoat(), List.of(new Coordinate(3, 3))));

        // Несовпадение размера
        assertThrows(IllegalArgumentException.class,
                () -> board.placeShip(new Battleship(), List.of(new Coordinate(5, 5), new Coordinate(5, 6))));

        // Не прямая линия (уголком) и линия с разрывом
        assertThrows(IllegalArgumentException.class, () -> board.placeShip(new Battleship(), List.of(
                new Coordinate(5, 5), new Coordinate(6, 5), new Coordinate(6, 6), new Coordinate(7, 6)
        )));
        assertThrows(IllegalArgumentException.class, () -> board.placeShip(new Battleship(), List.of(
                new Coordinate(5, 5), new Coordinate(6, 5), new Coordinate(8, 5), new Coordinate(9, 5)
        )));
    }

    @Test
    void testShipCoordinatesEncapsulation() {
        Board board = new Board();
        Ship boat = new PatrolBoat();
        board.placeShip(boat, new Coordinate(0, 0), true);

        List<Coordinate> coords = boat.getCoordinates();
        assertThrows(UnsupportedOperationException.class, () -> coords.add(new Coordinate(1, 1)));
    }

    @Test
    void testBotNeverRepeatsShots() {
        BotPlayer bot = new BotPlayer("Бот", new Random(42));
        Set<Coordinate> seen = new HashSet<>();

        int totalCells = Board.SIZE * Board.SIZE;
        for (int i = 0; i < totalCells; i++) {
            Optional<Coordinate> move = bot.makeMove();
            assertTrue(move.isPresent());
            assertTrue(seen.add(move.get()), "Бот выстрелил повторно в " + move.get());
        }

        assertEquals(totalCells, seen.size());
        assertTrue(bot.makeMove().isEmpty());
    }

    @Test
    void testPlayerPolymorphism() {
        Coordinate expectedHumanMove = new Coordinate(4, 7);
        List<Player> players = List.of(
                new HumanPlayer("Человек", () -> Optional.of(expectedHumanMove)),
                new BotPlayer("Бот", new Random(1))
        );

        Optional<Coordinate> humanResult = players.get(0).makeMove();
        Optional<Coordinate> botResult = players.get(1).makeMove();

        assertEquals(Optional.of(expectedHumanMove), humanResult);
        assertTrue(botResult.isPresent());
        assertNotEquals(players.get(0).getName(), players.get(1).getName());
    }

    @Test
    void testConsoleUiHelpAndEof() {
        String input = "\\help\n3 4\n";
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ConsoleUI ui = new ConsoleUI(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(output, true, StandardCharsets.UTF_8)
        );

        Optional<Coordinate> move = ui.readMove();
        assertEquals(Optional.of(new Coordinate(3, 4)), move);
        assertTrue(output.toString(StandardCharsets.UTF_8).contains("СПРАВКА"));

        // Следующее чтение на пустом потоке (EOF) не должно падать с исключением
        assertEquals(Optional.empty(), ui.readMove());
    }
}