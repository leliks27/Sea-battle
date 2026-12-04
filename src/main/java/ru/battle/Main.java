package ru.battle;

import ru.battle.cli.ConsoleUI;
import ru.battle.model.Battleship;
import ru.battle.model.Board;
import ru.battle.model.Coordinate;
import ru.battle.model.PatrolBoat;
import ru.battle.player.BotPlayer;
import ru.battle.player.HumanPlayer;
import ru.battle.player.Player;

public class Main {
    public static void main(String[] args) {
        ConsoleUI ui = new ConsoleUI(System.in, System.out);

        Board humanBoard = new Board();
        humanBoard.placeShip(new Battleship(), new Coordinate(0, 0), true);
        humanBoard.placeShip(new PatrolBoat(), new Coordinate(5, 5), true);
        humanBoard.placeShip(new PatrolBoat(), new Coordinate(8, 2), true);

        Board botBoard = new Board();
        botBoard.placeShip(new Battleship(), new Coordinate(1, 2), false);
        botBoard.placeShip(new PatrolBoat(), new Coordinate(6, 0), true);
        botBoard.placeShip(new PatrolBoat(), new Coordinate(9, 9), true);

        Player human = new HumanPlayer("Игрок", ui::readMove);
        Player bot = new BotPlayer("Бот");

        Game game = new Game(human, bot, humanBoard, botBoard, ui);
        game.start();
    }
}