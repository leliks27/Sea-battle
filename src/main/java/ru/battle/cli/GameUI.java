package ru.battle.cli;

import ru.battle.model.Coordinate;
import ru.battle.model.ShotResult;

import java.util.Optional;

public interface GameUI {
    void showWelcome(String humanName, String botName);

    void showHelp();

    void showTurn(int turnNumber, String playerName);

    Optional<Coordinate> readMove();

    void showShotResult(String attackerName, Coordinate target, ShotResult result);

    void showExtraTurn(String playerName);

    void showWinner(String winnerName);

    void showGameAborted();
}