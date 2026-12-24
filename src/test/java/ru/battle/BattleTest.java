package ru.battle;

import org.junit.jupiter.api.Test;
import ru.battle.cli.ConsoleUI;
import ru.battle.cli.GameUI;
import ru.battle.cli.IPlacementInput;
import ru.battle.cli.ManualFleetPlacer;
import ru.battle.model.Board;
import ru.battle.model.CellState;
import ru.battle.model.Coordinate;
import ru.battle.model.IFleetPlacer;
import ru.battle.model.InvalidPlacementException;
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
import java.util.ArrayList;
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
    void testCoordinateNeighbors() {
        Coordinate corner = new Coordinate(0, 0);
        assertEquals(3, corner.neighbors().size());
        assertFalse(corner.neighbors().contains(corner));

        Coordinate edge = new Coordinate(0, 5);
        assertEquals(5, edge.neighbors().size());

        Coordinate center = new Coordinate(5, 5);
        assertEquals(8, center.neighbors().size());
        assertFalse(center.neighbors().contains(center));

        assertEquals(2, corner.orthogonalNeighbors().size());
        assertEquals(3, edge.orthogonalNeighbors().size());
        assertEquals(4, center.orthogonalNeighbors().size());
    }

    @Test
    void testBoardCanPlace() {
        Board board = new Board();
        assertTrue(board.canPlace(ShipType.BATTLESHIP, new Coordinate(0, 0), true));
        assertFalse(board.canPlace(ShipType.BATTLESHIP, new Coordinate(7, 0), true));

        board.placeShip(new Ship(ShipType.BATTLESHIP), new Coordinate(0, 0), true);
        assertFalse(board.canPlace(ShipType.PATROL_BOAT, new Coordinate(0, 0), true));
        assertFalse(board.canPlace(ShipType.PATROL_BOAT, new Coordinate(4, 1), true));
        assertTrue(board.canPlace(ShipType.PATROL_BOAT, new Coordinate(5, 5), true));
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
        BotPlayer bot = new BotPlayer("Бот", BotDifficulty.NORMAL, new Random(42));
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
                new BotPlayer("Бот", BotDifficulty.NORMAL, new Random(1))
        );

        Optional<Coordinate> humanResult = players.get(0).makeMove();
        Optional<Coordinate> botResult = players.get(1).makeMove();

        assertEquals(Optional.of(expectedHumanMove), humanResult);
        assertTrue(botResult.isPresent());
        assertTrue(players.get(0).isInteractive());
        assertFalse(players.get(1).isInteractive());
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
    void testConsoleUiChoiceMenus() {
        String input = String.join("\n",
                "9", "",           // readBotDifficulty: неверный ввод -> повтор -> Enter (NORMAL)
                "2",               // readBotDifficulty: 2 (HARD)
                "abc", "2",        // readUseManualPlacement: неверный ввод -> повтор -> 2 (true)
                "",                // readUseManualPlacement: Enter (false)
                "maybe", "д",      // readPlayAgain: неверный ввод -> повтор -> "д" (true)
                "нет",             // readPlayAgain: "нет" (false)
                ""                 // readPlayAgain: Enter (false)
        ) + "\n";

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ConsoleUI ui = new ConsoleUI(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(output, true, StandardCharsets.UTF_8)
        );

        assertEquals(BotDifficulty.NORMAL, ui.readBotDifficulty());
        assertEquals(BotDifficulty.HARD, ui.readBotDifficulty());
        assertTrue(ui.readUseManualPlacement());
        assertFalse(ui.readUseManualPlacement());
        assertTrue(ui.readPlayAgain());
        assertFalse(ui.readPlayAgain());
        assertFalse(ui.readPlayAgain());
        assertFalse(ui.readPlayAgain()); // EOF -> значение по умолчанию (false)

        String text = output.toString(StandardCharsets.UTF_8);
        assertTrue(text.contains("Ошибка: введите 1 или 2."));
        assertTrue(text.contains("Введите y (да) или n (нет)."));
    }

    @Test
    void testBoardCellStateAndShowBoardsHidesEnemyShips() {
        Board playerBoard = new Board();
        playerBoard.placeShip(new Ship(ShipType.PATROL_BOAT), new Coordinate(0, 0), true); // A1 (строка 1)

        Board enemyBoard = new Board();
        enemyBoard.placeShip(new Ship(ShipType.PATROL_BOAT), new Coordinate(5, 5), true); // F6 (строка 6)
        enemyBoard.shoot(new Coordinate(1, 1)); // B2 (строка 2)

        assertEquals(CellState.SHIP, playerBoard.getCellState(new Coordinate(0, 0), false));
        assertEquals(CellState.EMPTY, enemyBoard.getCellState(new Coordinate(5, 5), true));
        assertEquals(CellState.MISS, enemyBoard.getCellState(new Coordinate(1, 1), true));

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ConsoleUI ui = new ConsoleUI(
                new ByteArrayInputStream(new byte[0]),
                new PrintStream(output, true, StandardCharsets.UTF_8)
        );
        ui.showBoards(playerBoard, enemyBoard);

        String plain = output.toString(StandardCharsets.UTF_8).replaceAll("\\u001B\\[[;\\d]*m", "");
        String[] lines = plain.split("\\R");

        String row1 = findBoardRow(lines, 1);
        String row2 = findBoardRow(lines, 2);
        String row6 = findBoardRow(lines, 6);

        String[] row1Halves = row1.split("\\s{5,}");
        String[] row2Halves = row2.split("\\s{5,}");
        String[] row6Halves = row6.split("\\s{5,}");

        assertEquals(2, row1Halves.length);
        assertTrue(row1Halves[0].contains("S"), "Свой корабль на A1 должен быть виден");
        assertFalse(row1Halves[1].contains("S"), "На поле врага в строке 1 не должно быть S");

        assertTrue(row2Halves[1].contains("*"), "Промах на B2 должен быть виден на поле врага");

        assertFalse(row6Halves[1].contains("S"), "Корабль врага на F6 должен быть скрыт");
        assertTrue(plain.contains("Осталось (ваши)"));
    }

    private String findBoardRow(String[] lines, int rowNumber) {
        String prefix = String.format("%2d  ", rowNumber);
        for (String line : lines) {
            if (line.startsWith(prefix)) {
                return line;
            }
        }
        fail("Не найдена строка поля #" + rowNumber);
        return "";
    }

    @Test
    void testPlacementErrorsUseFormattedCoordinates() {
        // J1 H -> выход за границы; A1 H -> ок; B2 -> касание возле A1; D5 -> ок
        String input = "J1 H\nA1 H\nB2\nD5\n";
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

        String text = output.toString(StandardCharsets.UTF_8);
        assertTrue(text.contains("A1–J10"), "Ошибка выхода за границы должна указывать A1–J10");
        assertTrue(text.contains("возле A1") || text.contains("возле B1"),
                "Ошибка касания должна показывать буквенную координату, получено:\n" + text);
        assertFalse(text.contains("(0, 0)"), "Внутренние координаты (0, 0) не должны попадать в вывод");
        assertFalse(text.contains("(10, 0)"), "Внутренние координаты (10, 0) не должны попадать в вывод");
    }

    @Test
    void testManualFleetPlacerWithStubInput() {
        Deque<Optional<IPlacementInput.PlacementChoice>> choices = new ArrayDeque<>(List.of(
                Optional.of(new IPlacementInput.PlacementChoice(new Coordinate(9, 0), true)), // OUT_OF_BOUNDS
                Optional.of(new IPlacementInput.PlacementChoice(new Coordinate(0, 0), true)), // OK
                Optional.empty() // auto для остатка
        ));
        List<InvalidPlacementException.Reason> errors = new ArrayList<>();

        IPlacementInput stubInput = new IPlacementInput() {
            @Override
            public void showPlacementBoard(Board board) {
            }

            @Override
            public Optional<PlacementChoice> readShipPlacement(ShipType type) {
                return choices.pollFirst();
            }

            @Override
            public void showPlacementError(InvalidPlacementException error) {
                errors.add(error.getReason());
            }
        };

        Board board = new Board();
        IFleetPlacer manual = new ManualFleetPlacer(
                List.of(ShipType.DESTROYER, ShipType.PATROL_BOAT),
                stubInput,
                new Random(7)
        );
        manual.placeFleet(board);

        assertEquals(List.of(InvalidPlacementException.Reason.OUT_OF_BOUNDS), errors);
        assertEquals(2, board.getShips().size());
        assertEquals(CellState.SHIP, board.getCellState(new Coordinate(0, 0), false));
        assertEquals(CellState.SHIP, board.getCellState(new Coordinate(1, 0), false));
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

        BotPlayer bot = new BotPlayer("Бот", BotDifficulty.NORMAL, new Random(7));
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
    void testGameShowsBoardsForInteractiveSecondPlayer() {
        Board botBoard = new Board();
        botBoard.placeShip(new Ship(ShipType.PATROL_BOAT), new Coordinate(5, 5), true);

        Board humanBoard = new Board();
        humanBoard.placeShip(new Ship(ShipType.PATROL_BOAT), new Coordinate(0, 0), true);

        Player bot = new BotPlayer("Бот", BotDifficulty.NORMAL, new Random(1));
        Deque<Coordinate> humanMoves = new ArrayDeque<>(List.of(new Coordinate(5, 5)));
        Player human = new HumanPlayer("Игрок", () -> Optional.ofNullable(humanMoves.pollFirst()));
        StubUI ui = new StubUI();

        Game game = new Game(bot, human, botBoard, humanBoard, ui);
        Optional<Player> winner = game.start();

        assertEquals(Optional.of(human), winner);
        assertSame(humanBoard, ui.lastPlayerBoardShown, "Левое поле должно принадлежать интерактивному игроку");
        assertSame(botBoard, ui.lastEnemyBoardShown);
    }

    @Test
    void testGameLoopAbortReturnsEmpty() {
        Board firstBoard = new Board();
        firstBoard.placeShip(new Ship(ShipType.PATROL_BOAT), new Coordinate(0, 0), true);

        Board secondBoard = new Board();
        secondBoard.placeShip(new Ship(ShipType.PATROL_BOAT), new Coordinate(5, 5), true);

        Player first = new HumanPlayer("Первый", Optional::empty);
        Player second = new BotPlayer("Бот", BotDifficulty.NORMAL, new Random(1));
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
        Board lastPlayerBoardShown;
        Board lastEnemyBoardShown;

        @Override
        public void showWelcome(String firstPlayerName, String secondPlayerName) {
        }

        @Override
        public void showBoards(Board playerBoard, Board enemyBoard) {
            this.lastPlayerBoardShown = playerBoard;
            this.lastEnemyBoardShown = enemyBoard;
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