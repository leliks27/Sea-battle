package ru.battle;

import org.junit.jupiter.api.Test;
import ru.battle.cli.ConsoleUI;
import ru.battle.cli.GameUI;
import ru.battle.cli.ManualFleetPlacer;
import ru.battle.model.Board;
import ru.battle.model.CellState;
import ru.battle.model.Coordinate;
import ru.battle.model.FixedFleetPlacer;
import ru.battle.model.IFleetPlacer;
import ru.battle.model.RandomFleetPlacer;
import ru.battle.model.Ship;
import ru.battle.model.ShipType;
import ru.battle.model.ShotResult;
import ru.battle.player.BotDifficulty;
import ru.battle.player.BotPlayer;
import ru.battle.player.HumanPlayer;
import ru.battle.player.Player;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BattleTest {

    @Test
    void testMultiDeckShipHitThenKilledAndAlreadyShot() {
        Board board = new Board();
        board.placeShip(new Ship(ShipType.BATTLESHIP), new Coordinate(0, 0), true);

        assertEquals(1, board.getRemainingShips());
        assertEquals(ShotResult.HIT, board.shoot(new Coordinate(0, 0)));
        assertEquals(ShotResult.ALREADY_SHOT, board.shoot(new Coordinate(0, 0)));
        assertEquals(ShotResult.HIT, board.shoot(new Coordinate(1, 0)));
        assertEquals(ShotResult.HIT, board.shoot(new Coordinate(2, 0)));
        assertFalse(board.isAllSunk());

        assertEquals(ShotResult.KILLED, board.shoot(new Coordinate(3, 0)));
        assertEquals(0, board.getRemainingShips());
        assertTrue(board.isAllSunk());
        assertEquals(ShotResult.MISS, board.shoot(new Coordinate(5, 5)));
        assertEquals(ShotResult.ALREADY_SHOT, board.shoot(new Coordinate(5, 5)));
    }

    @Test
    void testKilledShipMarksHaloAsMiss() {
        Board board = new Board();
        board.placeShip(new Ship(ShipType.PATROL_BOAT), new Coordinate(4, 4), true);

        assertEquals(ShotResult.KILLED, board.shoot(new Coordinate(4, 4)));
        assertEquals(CellState.HIT, board.getCellState(new Coordinate(4, 4), true));
        assertEquals(CellState.MISS, board.getCellState(new Coordinate(3, 3), true));
        assertEquals(CellState.MISS, board.getCellState(new Coordinate(5, 5), true));
        assertEquals(ShotResult.ALREADY_SHOT, board.shoot(new Coordinate(4, 5)));
    }

    @Test
    void testShotResultTurnRules() {
        assertTrue(ShotResult.MISS.passesTurn());
        assertFalse(ShotResult.MISS.grantsExtraTurn());

        assertFalse(ShotResult.HIT.passesTurn());
        assertTrue(ShotResult.HIT.grantsExtraTurn());

        assertFalse(ShotResult.KILLED.passesTurn());
        assertTrue(ShotResult.KILLED.grantsExtraTurn());

        assertFalse(ShotResult.ALREADY_SHOT.passesTurn());
        assertFalse(ShotResult.ALREADY_SHOT.grantsExtraTurn());
    }

    @Test
    void testPlaceShipValidation() {
        Board board = new Board();
        Ship boat = new Ship(ShipType.PATROL_BOAT);
        board.placeShip(boat, List.of(new Coordinate(2, 2)));

        assertThrows(IllegalArgumentException.class,
                () -> board.placeShip(boat, List.of(new Coordinate(7, 7))));
        assertThrows(IllegalArgumentException.class,
                () -> board.placeShip(new Ship(ShipType.PATROL_BOAT), List.of(new Coordinate(2, 2))));
        assertThrows(IllegalArgumentException.class,
                () -> board.placeShip(new Ship(ShipType.PATROL_BOAT), List.of(new Coordinate(2, 3))));
        assertThrows(IllegalArgumentException.class,
                () -> board.placeShip(new Ship(ShipType.PATROL_BOAT), List.of(new Coordinate(3, 3))));
        assertThrows(IllegalArgumentException.class,
                () -> board.placeShip(new Ship(ShipType.BATTLESHIP), List.of(new Coordinate(5, 5), new Coordinate(5, 6))));
        assertThrows(IllegalArgumentException.class, () -> board.placeShip(new Ship(ShipType.BATTLESHIP), List.of(
                new Coordinate(5, 5), new Coordinate(6, 5), new Coordinate(6, 6), new Coordinate(7, 6)
        )));
        assertThrows(IllegalArgumentException.class, () -> board.placeShip(new Ship(ShipType.BATTLESHIP), List.of(
                new Coordinate(5, 5), new Coordinate(6, 5), new Coordinate(8, 5), new Coordinate(9, 5)
        )));
    }

    @Test
    void testShipCoordinatesEncapsulation() {
        Board board = new Board();
        Ship boat = new Ship(ShipType.PATROL_BOAT);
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
    void testHardBotUsesCheckerboardOrderFirst() {
        BotPlayer bot = new BotPlayer("Сложный бот", BotDifficulty.HARD, new Random(42));
        Set<Coordinate> seen = new HashSet<>();

        int totalCells = Board.SIZE * Board.SIZE;
        for (int i = 0; i < totalCells; i++) {
            Coordinate move = bot.makeMove().orElseThrow();
            assertTrue(seen.add(move), "Повторный выстрел в " + move);
            if (i < totalCells / 2) {
                assertEquals(0, (move.x() + move.y()) % 2,
                        "Первые 50 выстрелов должны идти в шахматном порядке, получено " + move);
            }
        }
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
        String input = "\\help\nD5\n";
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ConsoleUI ui = new ConsoleUI(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(output, true, StandardCharsets.UTF_8)
        );

        Optional<Coordinate> move = ui.readMove();
        assertEquals(Optional.of(new Coordinate(3, 4)), move);
        assertTrue(output.toString(StandardCharsets.UTF_8).contains("СПРАВКА"));
        assertEquals(Optional.empty(), ui.readMove());
    }

    @Test
    void testBoardCellStateAndShowBoardsHidesEnemyShips() {
        Board playerBoard = new Board();
        playerBoard.placeShip(new Ship(ShipType.PATROL_BOAT), new Coordinate(0, 0), true);

        Board enemyBoard = new Board();
        enemyBoard.placeShip(new Ship(ShipType.PATROL_BOAT), new Coordinate(5, 5), true);
        enemyBoard.shoot(new Coordinate(1, 1));

        assertEquals(CellState.SHIP, playerBoard.getCellState(new Coordinate(0, 0), false));
        assertEquals(CellState.EMPTY, enemyBoard.getCellState(new Coordinate(5, 5), true));
        assertEquals(CellState.MISS, enemyBoard.getCellState(new Coordinate(1, 1), true));

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ConsoleUI ui = new ConsoleUI(
                new ByteArrayInputStream(new byte[0]),
                new PrintStream(output, true, StandardCharsets.UTF_8)
        );
        ui.showBoards(playerBoard, enemyBoard);

        String rendered = output.toString(StandardCharsets.UTF_8);
        assertTrue(rendered.contains("ВАШЕ ПОЛЕ"));
        assertTrue(rendered.contains("ПОЛЕ ПРОТИВНИКА"));
        assertTrue(rendered.contains("S"));
        assertTrue(rendered.contains("*"));
        assertTrue(rendered.contains("Осталось (ваши)"));
    }

    @Test
    void testFleetPlacerStrategiesAndClassicFleet() {
        Board fixedBoard = new Board();
        IFleetPlacer fixed = new FixedFleetPlacer();
        fixed.placeFleet(fixedBoard);
        assertEquals(3, fixedBoard.getShips().size());

        Board classicBoard = new Board();
        IFleetPlacer random = new RandomFleetPlacer(ShipType.classicFleet(), new Random(123));
        random.placeFleet(classicBoard);
        assertEquals(10, classicBoard.getShips().size());
        assertEquals(10, classicBoard.getRemainingShips());
    }

    @Test
    void testManualFleetPlacerWithInvalidInputAndAutoFallback() {
        // Сначала некорректный выход за границу (J1 H для эсминца), затем валидный A1 H, затем auto для катера
        String input = "J1 H\nA1 H\nauto\n";
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ConsoleUI ui = new ConsoleUI(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(output, true, StandardCharsets.UTF_8)
        );

        Board board = new Board();
        IFleetPlacer manual = new ManualFleetPlacer(
                List.of(ShipType.DESTROYER, ShipType.PATROL_BOAT),
                ui,
                new Random(7)
        );
        manual.placeFleet(board);

        assertEquals(2, board.getShips().size());
        assertEquals(CellState.SHIP, board.getCellState(new Coordinate(0, 0), false));
        assertEquals(CellState.SHIP, board.getCellState(new Coordinate(1, 0), false));
    }

    @Test
    void testRemainingShipsByType() {
        Board board = new Board();
        board.placeShip(new Ship(ShipType.BATTLESHIP), new Coordinate(0, 0), true);
        board.placeShip(new Ship(ShipType.CRUISER), new Coordinate(0, 2), true);
        board.placeShip(new Ship(ShipType.PATROL_BOAT), new Coordinate(8, 2), true);

        Map<ShipType, Integer> before = board.getRemainingShipsByType();
        assertEquals(1, before.get(ShipType.BATTLESHIP));
        assertEquals(1, before.get(ShipType.CRUISER));
        assertEquals(1, before.get(ShipType.PATROL_BOAT));

        assertEquals(ShotResult.KILLED, board.shoot(new Coordinate(8, 2)));
        Map<ShipType, Integer> after = board.getRemainingShipsByType();
        assertNull(after.get(ShipType.PATROL_BOAT));
        assertEquals(2, board.getRemainingShips());
    }

    @Test
    void testBotFinishesOffWoundedShip() {
        Board board = new Board();
        board.placeShip(new Ship(ShipType.BATTLESHIP), new Coordinate(4, 4), true);

        BotPlayer bot = new BotPlayer("Бот", new Random(7));
        Coordinate firstHit = new Coordinate(5, 4);
        assertEquals(ShotResult.HIT, board.shoot(firstHit));
        bot.onShotResult(firstHit, ShotResult.HIT);

        Coordinate nextMove = bot.makeMove().orElseThrow();
        int distance = Math.abs(nextMove.x() - firstHit.x()) + Math.abs(nextMove.y() - firstHit.y());
        assertEquals(1, distance, "Бот должен бить в соседнюю клетку после попадания");

        int shots = 1;
        ShotResult res = board.shoot(nextMove);
        bot.onShotResult(nextMove, res);
        while (!board.isAllSunk() && shots < 10) {
            Coordinate move = bot.makeMove().orElseThrow();
            res = board.shoot(move);
            bot.onShotResult(move, res);
            shots++;
        }

        assertTrue(board.isAllSunk(), "Бот должен добить раненый корабль");
        assertTrue(shots <= 7, "Добивание заняло слишком много выстрелов: " + shots);
    }

    @Test
    void testGameLoopExtraTurnTurnSwitchAndWinner() {
        Board firstBoard = new Board();
        firstBoard.placeShip(new Ship(ShipType.PATROL_BOAT), new Coordinate(0, 0), true);

        Board secondBoard = new Board();
        secondBoard.placeShip(new Ship(ShipType.DESTROYER), new Coordinate(5, 5), true);

        // Игрок 1: промах (9,9) -> ход переходит Игроку 2 -> промах (9,9) -> Игрок 1: HIT (5,5) -> доп. ход -> KILLED (6,5)
        Deque<Coordinate> firstMoves = new ArrayDeque<>(List.of(
                new Coordinate(9, 9),
                new Coordinate(5, 5),
                new Coordinate(6, 5)
        ));
        Deque<Coordinate> secondMoves = new ArrayDeque<>(List.of(
                new Coordinate(9, 9)
        ));

        Player first = new HumanPlayer("Первый", () -> Optional.ofNullable(firstMoves.pollFirst()));
        Player second = new HumanPlayer("Второй", () -> Optional.ofNullable(secondMoves.pollFirst()));
        StubUI ui = new StubUI();

        Game game = new Game(first, second, firstBoard, secondBoard, ui);
        Optional<Player> winner = game.start();

        assertEquals(Optional.of(first), winner);
        assertEquals("Первый", ui.winnerName);
        assertEquals(1, ui.extraTurns);
        assertEquals(ShipType.DESTROYER, ui.lastSunkType);
        assertFalse(ui.aborted);
    }

    @Test
    void testGameLoopAbortReturnsEmpty() {
        Board firstBoard = new Board();
        firstBoard.placeShip(new Ship(ShipType.PATROL_BOAT), new Coordinate(0, 0), true);

        Board secondBoard = new Board();
        secondBoard.placeShip(new Ship(ShipType.PATROL_BOAT), new Coordinate(5, 5), true);

        Player first = new HumanPlayer("Первый", Optional::empty);
        Player second = new BotPlayer("Бот", new Random(1));
        StubUI ui = new StubUI();

        Game game = new Game(first, second, firstBoard, secondBoard, ui);
        Optional<Player> winner = game.start();

        assertTrue(winner.isEmpty());
        assertTrue(ui.aborted);
        assertNull(ui.winnerName);
    }

    private static class StubUI implements GameUI {
        String winnerName;
        int extraTurns = 0;
        boolean aborted = false;
        ShipType lastSunkType;

        @Override
        public void showWelcome(String firstPlayerName, String secondPlayerName) {
        }

        @Override
        public void showBoards(Board playerBoard, Board enemyBoard) {
        }

        @Override
        public void showTurn(int turnNumber, String playerName) {
        }

        @Override
        public Optional<Coordinate> readMove() {
            return Optional.empty();
        }

        @Override
        public void showShotResult(String attackerName, Coordinate target, ShotResult result, Optional<ShipType> sunkShipType) {
            sunkShipType.ifPresent(type -> this.lastSunkType = type);
        }

        @Override
        public void showExtraTurn(String playerName) {
            extraTurns++;
        }

        @Override
        public void showWinner(String winnerName) {
            this.winnerName = winnerName;
        }

        @Override
        public void showGameAborted() {
            aborted = true;
        }
    }
}