package ru.battle.cli;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.battle.model.Board;
import ru.battle.model.CellState;
import ru.battle.model.Coordinate;
import ru.battle.model.InvalidPlacementException;
import ru.battle.model.ShipType;
import ru.battle.model.ShotResult;
import ru.battle.player.BotDifficulty;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;
import java.util.function.Function;

public class ConsoleUI implements GameUI, IPlacementInput {
    private static final Logger log = LoggerFactory.getLogger(ConsoleUI.class);

    private static final String RESET = "\u001B[0m";
    private static final String BLUE = "\u001B[34m";
    private static final String GREEN = "\u001B[32m";
    private static final String RED = "\u001B[31m";
    private static final String GRAY = "\u001B[90m";

    private final Scanner scanner;
    private final PrintStream out;

    public ConsoleUI(InputStream in, PrintStream out) {
        this.scanner = new Scanner(in);
        this.out = out;
    }

    @Override
    public void showWelcome(String firstPlayerName, String secondPlayerName) {
        out.println("\n=== МОРСКОЙ БОЙ ===");
        out.println("Игрок: " + firstPlayerName + " против " + secondPlayerName);
        out.println("Введите \\help для справки или \\exit для выхода.");
    }

    private void showHelp() {
        out.println("""
                --- СПРАВКА ---
                Формат выстрела: буква столбца (A-J) и номер строки (1-10), например: D5 или D 5.
                Обозначения на поле:
                  S — ваш корабль   X — попадание   * — промах / ореол   ~ — вода
                Правила:
                  - Флот: 1 Линкор [4], 2 Крейсера [3], 3 Эсминца [2], 4 Катера [1].
                  - При попадании или потоплении вы получаете дополнительный ход.
                  - Вокруг потопленного корабля автоматически отмечаются промахи.
                  - Побеждает тот, кто первым потопит все корабли соперника.
                Команды:
                  \\help — показать эту справку
                  \\exit — завершить игру
                ---------------""");
    }

    @Override
    public void showBoards(Board playerBoard, Board enemyBoard) {
        out.println("\n       ВАШЕ ПОЛЕ                      ПОЛЕ ПРОТИВНИКА");
        String header = buildColumnHeader();
        out.println(header + "      " + header);

        for (int y = 0; y < Board.SIZE; y++) {
            out.println(formatBoardRow(playerBoard, y, false) + "      " + formatBoardRow(enemyBoard, y, true));
        }
        out.println("Обозначения: " + GREEN + "S" + RESET + " — корабль, "
                + RED + "X" + RESET + " — попадание, "
                + GRAY + "*" + RESET + " — промах, "
                + BLUE + "~" + RESET + " — вода");
        out.println("Осталось (ваши): " + formatRemainingShips(playerBoard));
        out.println("Осталось (враг): " + formatRemainingShips(enemyBoard));
    }

    @Override
    public void showPlacementBoard(Board board) {
        out.println("\n       РАССТАНОВКА ФЛОТА");
        out.println(buildColumnHeader());
        for (int y = 0; y < Board.SIZE; y++) {
            out.println(formatBoardRow(board, y, false));
        }
    }

    private String formatBoardRow(Board board, int y, boolean hideShips) {
        StringBuilder row = new StringBuilder();
        row.append(String.format("%2d  ", y + 1));
        for (int x = 0; x < Board.SIZE; x++) {
            row.append(coloredSymbol(board.getCellState(new Coordinate(x, y), hideShips))).append(' ');
        }
        return row.toString();
    }

    private String buildColumnHeader() {
        StringBuilder header = new StringBuilder("    ");
        for (int x = 0; x < Board.SIZE; x++) {
            header.append((char) ('A' + x)).append(' ');
        }
        return header.toString();
    }

    private String coloredSymbol(CellState state) {
        return switch (state) {
            case EMPTY -> BLUE + "~" + RESET;
            case SHIP -> GREEN + "S" + RESET;
            case HIT -> RED + "X" + RESET;
            case MISS -> GRAY + "*" + RESET;
        };
    }

    @Override
    public void showTurn(int turnNumber, String playerName) {
        out.println("\n--- Ход #" + turnNumber + ": " + playerName + " ---");
    }

    @Override
    public Optional<Coordinate> readMove() {
        while (true) {
            out.print("Ваш ход (например A1, \\help или \\exit): ");
            if (!scanner.hasNextLine()) {
                log.info("Получен конец ввода (EOF), игра завершается");
                out.println("\nПоток ввода закрыт. Завершение игры.");
                return Optional.empty();
            }

            String line = scanner.nextLine().trim();
            if (line.equalsIgnoreCase("\\help")) {
                log.info("Пользователь запросил справку (\\help)");
                showHelp();
                continue;
            }
            if (line.equalsIgnoreCase("\\exit")) {
                log.info("Пользователь ввёл команду выхода (\\exit)");
                return Optional.empty();
            }

            try {
                return Optional.of(parseCoordinate(line));
            } catch (IllegalArgumentException e) {
                out.println("Ошибка: введите координату от A1 до J10 (например: D5) или \\help.");
                log.warn("Некорректный ввод координаты '{}': {}", line, e.getMessage());
            }
        }
    }

    public BotDifficulty readBotDifficulty() {
        out.println("\nВыберите сложность бота:");
        out.println("  1 — Обычный (случайный поиск)");
        out.println("  2 — Сложный (поиск в шахматном порядке)");
        return readChoice(
                "Ваш выбор (1 или 2, Enter — обычный): ",
                "Ошибка: введите 1 или 2.",
                BotDifficulty.NORMAL,
                line -> switch (line) {
                    case "", "1" -> Optional.of(BotDifficulty.NORMAL);
                    case "2" -> Optional.of(BotDifficulty.HARD);
                    default -> Optional.empty();
                }
        );
    }

    public boolean readUseManualPlacement() {
        out.println("\nКак расставить ваш флот?");
        out.println("  1 — Случайно (быстро)");
        out.println("  2 — Вручную");
        return readChoice(
                "Ваш выбор (1 или 2, Enter — случайно): ",
                "Ошибка: введите 1 или 2.",
                false,
                line -> switch (line) {
                    case "", "1" -> Optional.of(false);
                    case "2" -> Optional.of(true);
                    default -> Optional.empty();
                }
        );
    }

    @Override
    public Optional<PlacementChoice> readShipPlacement(ShipType type) {
        String prompt = type.getSize() == 1
                ? "Поставьте " + shipTypeName(type) + " [1] (например A1, или auto для случайной расстановки): "
                : "Поставьте " + shipTypeName(type) + " [" + type.getSize()
                + "] (H/Г — горизонтально, V/В — вертикально; например A1 H, или auto): ";

        while (true) {
            out.print(prompt);
            if (!scanner.hasNextLine()) {
                return Optional.empty();
            }

            String line = scanner.nextLine().trim();
            if (line.equalsIgnoreCase("auto")) {
                return Optional.empty();
            }

            try {
                if (type.getSize() == 1) {
                    return Optional.of(new PlacementChoice(parseCoordinate(line), true));
                }

                String[] tokens = line.split("\\s+");
                if (tokens.length < 2) {
                    out.println("Ошибка: укажите координату и направление H/Г (горизонтально) или V/В (вертикально), например: B3 H.");
                    continue;
                }

                String dirToken = tokens[tokens.length - 1].toUpperCase();
                boolean horizontal;
                if (dirToken.equals("H") || dirToken.equals("Г")) {
                    horizontal = true;
                } else if (dirToken.equals("V") || dirToken.equals("В")) {
                    horizontal = false;
                } else {
                    out.println("Ошибка: направление должно быть H/Г (горизонтально) или V/В (вертикально).");
                    continue;
                }

                String coordPart = line.substring(0, line.length() - tokens[tokens.length - 1].length()).trim();
                Coordinate start = parseCoordinate(coordPart);
                return Optional.of(new PlacementChoice(start, horizontal));
            } catch (IllegalArgumentException e) {
                out.println("Ошибка: некорректные координаты. Используйте формат от A1 до J10.");
            }
        }
    }

    @Override
    public void showPlacementError(InvalidPlacementException error) {
        String reason = switch (error.getReason()) {
            case OUT_OF_BOUNDS -> "корабль выходит за границы поля (A1–J10).";
            case OVERLAP_OR_ADJACENT -> error.getConflictCoordinate()
                    .map(c -> "корабль пересекается или соприкасается с другим кораблём возле " + formatCoordinate(c) + ".")
                    .orElse("корабль пересекается или соприкасается с другим кораблём.");
            case INVALID_SHAPE -> "клетки корабля должны образовывать непрерывную прямую линию.";
        };
        out.println("Нельзя поставить корабль сюда: " + reason);
    }

    public boolean readPlayAgain() {
        return readChoice(
                "\nСыграть ещё раз? (y/n): ",
                "Введите y (да) или n (нет).",
                false,
                line -> switch (line.toLowerCase()) {
                    case "y", "yes", "д", "да" -> Optional.of(true);
                    case "n", "no", "н", "нет", "" -> Optional.of(false);
                    default -> Optional.empty();
                }
        );
    }

    private <T> T readChoice(String prompt, String errorMessage, T defaultOnEof, Function<String, Optional<T>> parser) {
        while (true) {
            out.print(prompt);
            if (!scanner.hasNextLine()) {
                return defaultOnEof;
            }
            Optional<T> parsed = parser.apply(scanner.nextLine().trim());
            if (parsed.isPresent()) {
                return parsed.get();
            }
            out.println(errorMessage);
        }
    }

    public void showSessionScore(String humanName, int humanWins, String botName, int botWins) {
        out.println("Счёт сессии: " + humanName + " " + humanWins + " : " + botWins + " " + botName);
    }

    @Override
    public void showShotResult(String attackerName, Coordinate target, ShotResult result, Optional<ShipType> sunkShipType) {
        String text = switch (result) {
            case MISS -> "Мимо!";
            case HIT -> "Ранил!";
            case KILLED -> sunkShipType
                    .map(type -> "Убил! Потоплен " + shipTypeName(type) + " [" + type.getSize() + "]!")
                    .orElse("Убил!");
            case ALREADY_SHOT -> "В эту клетку уже стреляли! Попробуйте другую.";
        };
        out.println(attackerName + " стреляет в " + formatCoordinate(target) + " -> " + text);
    }

    @Override
    public void showExtraTurn(String playerName) {
        out.println("Попадание! " + playerName + " ходит ещё раз.");
    }

    @Override
    public void showWinner(String winnerName) {
        out.println("\n==================================");
        out.println("ИГРА ОКОНЧЕНА! Победитель: " + winnerName);
        out.println("==================================");
    }

    @Override
    public void showGameAborted() {
        out.println("\nИгра завершена досрочно.");
    }

    private Coordinate parseCoordinate(String input) {
        String cleaned = input.trim().toUpperCase().replaceAll("\\s+", "");
        if (cleaned.length() < 2 || cleaned.length() > 3) {
            throw new IllegalArgumentException("Неверный формат координаты: " + input);
        }
        char colChar = cleaned.charAt(0);
        int x = colChar - 'A';
        if (x < 0 || x >= Board.SIZE) {
            throw new IllegalArgumentException("Столбец должен быть от A до J");
        }
        int row = Integer.parseInt(cleaned.substring(1));
        int y = row - 1;
        return new Coordinate(x, y);
    }

    private String formatCoordinate(Coordinate coord) {
        char col = (char) ('A' + coord.x());
        return "" + col + (coord.y() + 1);
    }

    private String formatRemainingShips(Board board) {
        Map<ShipType, Integer> counts = board.getRemainingShipsByType();
        StringBuilder sb = new StringBuilder("всего ")
                .append(board.getRemainingShips())
                .append(" (");
        ShipType[] types = ShipType.values();
        for (int i = 0; i < types.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            ShipType type = types[i];
            sb.append(shipTypeName(type))
                    .append(" [").append(type.getSize()).append("]: ")
                    .append(counts.getOrDefault(type, 0));
        }
        sb.append(')');
        return sb.toString();
    }

    private String shipTypeName(ShipType type) {
        return switch (type) {
            case BATTLESHIP -> "Линкор";
            case CRUISER -> "Крейсер";
            case DESTROYER -> "Эсминец";
            case PATROL_BOAT -> "Катер";
        };
    }
}