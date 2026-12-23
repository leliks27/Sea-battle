package ru.battle;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.battle.cli.GameUI;
import ru.battle.model.Board;
import ru.battle.model.Coordinate;
import ru.battle.model.ShipType;
import ru.battle.model.ShotResult;
import ru.battle.player.Player;

import java.util.Optional;

public class Game {
    private static final Logger log = LoggerFactory.getLogger(Game.class);

    private record Participant(Player player, Board board) {
    }

    private final Participant first;
    private final Participant second;
    private final GameUI ui;

    public Game(Player firstPlayer, Player secondPlayer, Board firstBoard, Board secondBoard, GameUI ui) {
        this.first = new Participant(firstPlayer, firstBoard);
        this.second = new Participant(secondPlayer, secondBoard);
        this.ui = ui;
    }

    public Optional<Player> start() {
        log.info("=== Старт партии: '{}' против '{}' ===", first.player().getName(), second.player().getName());
        ui.showWelcome(first.player().getName(), second.player().getName());

        Participant current = first;
        Participant opponent = second;
        int turnNumber = 1;

        while (!first.board().isAllSunk() && !second.board().isAllSunk()) {
            if (current.player().isInteractive()) {
                ui.showBoards(current.board(), opponent.board());
            }

            ui.showTurn(turnNumber, current.player().getName());
            Optional<Coordinate> moveOpt = current.player().makeMove();
            if (moveOpt.isEmpty()) {
                log.info("Партия прервана на ходе #{} игроком '{}'", turnNumber, current.player().getName());
                ui.showGameAborted();
                return Optional.empty();
            }

            Coordinate target = moveOpt.get();
            ShotResult result = opponent.board().shoot(target);
            current.player().onShotResult(target, result);

            Optional<ShipType> sunkShipType = result == ShotResult.KILLED
                    ? opponent.board().getShipTypeAt(target)
                    : Optional.empty();
            ui.showShotResult(current.player().getName(), target, result, sunkShipType);
            log.info("Ход #{}: '{}' -> {} = {}", turnNumber, current.player().getName(), target, result);

            if (result.passesTurn()) {
                Participant previous = current;
                current = opponent;
                opponent = previous;
            } else if (result.grantsExtraTurn() && !opponent.board().isAllSunk()) {
                ui.showExtraTurn(current.player().getName());
            }

            turnNumber++;
        }

        showFinalBoards();

        Player winner = second.board().isAllSunk() ? first.player() : second.player();
        ui.showWinner(winner.getName());
        log.info("=== Партия завершена. Победитель: '{}' ===", winner.getName());
        return Optional.of(winner);
    }

    private void showFinalBoards() {
        Participant viewer = selectFinalViewer();
        Participant other = (viewer == first) ? second : first;
        ui.showBoards(viewer.board(), other.board());
    }

    private Participant selectFinalViewer() {
        if (first.player().isInteractive()) {
            return first;
        }
        if (second.player().isInteractive()) {
            return second;
        }
        return first;
    }
}