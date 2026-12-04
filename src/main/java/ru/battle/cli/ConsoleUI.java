package ru.battle.cli;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.battle.model.Board;
import ru.battle.model.Coordinate;
import ru.battle.model.ShotResult;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.Optional;
import java.util.Scanner;

public class ConsoleUI implements GameUI {
    private static final Logger log = LoggerFactory.getLogger(ConsoleUI.class);

    private final Scanner scanner;
    private final PrintStream out;

    public ConsoleUI(InputStream in, PrintStream out) {
        this.scanner = new Scanner(in);
        this.out = out;
    }

    @Override
    public void showWelcome(String humanName, String botName) {
        out.println("=== МОРСКОЙ БОЙ ===");
        out.println("Игрок: " + humanName + " против " + botName);
        out.println("Введите \\help для справки или \\exit для выхода.");
    }

    @Override
    public void showHelp() {
        out.println("""
                --- СПРАВКА ---
                Формат выстрела: два числа X Y через пробел (от 0 до %d), например: 3 4
                Правила:
                  - При попадании или потоплении вы получаете дополнительный ход.
                  - При промахе ход переходит к противнику.
                  - Побеждает тот, кто первым потопит все корабли соперника.
                Команды:
                  \\help — показать эту справку
                  \\exit — завершить игру
                ---------------""".formatted(Board.SIZE - 1));
    }

    @Override
    public void showTurn(int turnNumber, String playerName) {
        out.println("\n--- Ход #" + turnNumber + ": " + playerName + " ---");
    }

    @Override
    public Optional<Coordinate> readMove() {
        while (true) {
            out.print("Ваш ход (X Y от 0 до " + (Board.SIZE - 1) + ", \\help или \\exit): ");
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

            String[] parts = line.split("\\s+");
            if (parts.length != 2) {
                out.println("Ошибка: введите ровно два числа через пробел (например: 2 5) или \\help.");
                log.warn("Некорректный формат ввода: '{}'", line);
                continue;
            }

            try {
                int x = Integer.parseInt(parts[0]);
                int y = Integer.parseInt(parts[1]);
                return Optional.of(new Coordinate(x, y));
            } catch (IllegalArgumentException e) {
                out.println("Ошибка: введите целые числа от 0 до " + (Board.SIZE - 1) + ".");
                log.warn("Некорректные координаты '{}': {}", line, e.getMessage());
            }
        }
    }

    @Override
    public void showShotResult(String attackerName, Coordinate target, ShotResult result) {
        String text = switch (result) {
            case MISS -> "Мимо!";
            case HIT -> "Ранил!";
            case KILLED -> "Убил!";
            case ALREADY_SHOT -> "В эту клетку уже стреляли! Попробуйте другую.";
        };
        out.println(attackerName + " стреляет в " + target + " -> " + text);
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
}