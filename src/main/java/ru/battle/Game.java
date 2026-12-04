package ru.battle;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.battle.cli.GameUI;
import ru.battle.model.Board;
import ru.battle.model.Coordinate;
import ru.battle.model.ShotResult;
import ru.battle.player.Player;

import java.util.Optional;

public class Game {
    private static final Logger log = LoggerFactory.getLogger(Game.class);

    private final Player human;
    private final Player bot;
    private final Board humanBoard;
    private final Board botBoard;
    private final GameUI ui;

    public Game(Player human, Player bot, Board humanBoard, Board botBoard, GameUI ui) {
        this.human = human;
        this.bot = bot;
        this.humanBoard = humanBoard;
        this.botBoard = botBoard;
        this.ui = ui;
    }

    public void start() {
        log.info("=== Старт партии: '{}' против '{}' ===", human.getName(), bot.getName());
        ui.showWelcome(human.getName(), bot.getName());

        boolean isHumanTurn = true;
        int turnNumber = 1;

        while (!humanBoard.isAllSunk() && !botBoard.isAllSunk()) {
            Player attacker = isHumanTurn ? human : bot;
            Board targetBoard = isHumanTurn ? botBoard : humanBoard;

            ui.showTurn(turnNumber, attacker.getName());
            Optional<Coordinate> moveOpt = attacker.makeMove();
            if (moveOpt.isEmpty()) {
                log.info("Партия прервана на ходе #{} игроком '{}'", turnNumber, attacker.getName());
                ui.showGameAborted();
                return;
            }

            Coordinate target = moveOpt.get();
            ShotResult result = targetBoard.shoot(target);
            ui.showShotResult(attacker.getName(), target, result);
            log.info("Ход #{}: '{}' -> {} = {}", turnNumber, attacker.getName(), target, result);

            if (result == ShotResult.MISS) {
                isHumanTurn = !isHumanTurn;
            } else if ((result == ShotResult.HIT || result == ShotResult.KILLED) && !targetBoard.isAllSunk()) {
                ui.showExtraTurn(attacker.getName());
            }

            turnNumber++;
        }

        String winner = botBoard.isAllSunk() ? human.getName() : bot.getName();
        ui.showWinner(winner);
        log.info("=== Партия завершена. Победитель: '{}' ===", winner);
    }
}