package ru.battle.cli;

import ru.battle.model.Board;
import ru.battle.model.Coordinate;
import ru.battle.model.ShipType;
import ru.battle.model.ShotResult;

import java.util.Optional;

public interface GameUI {
    void showWelcome(String firstPlayerName, String secondPlayerName);

    void showBoards(Board playerBoard, Board enemyBoard);

    void showTurn(int turnNumber, String playerName);

    Optional<Coordinate> readMove();

    void showShotResult(String attackerName, Coordinate target, ShotResult result, Optional<ShipType> sunkShipType);

    void showExtraTurn(String playerName);

    void showWinner(String winnerName);

    void showGameAborted();
}