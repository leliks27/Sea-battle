package ru.battle;

import ru.battle.cli.ConsoleUI;
import ru.battle.cli.ManualFleetPlacer;
import ru.battle.model.Board;
import ru.battle.model.IFleetPlacer;
import ru.battle.model.RandomFleetPlacer;
import ru.battle.model.ShipType;
import ru.battle.player.BotDifficulty;
import ru.battle.player.BotPlayer;
import ru.battle.player.HumanPlayer;
import ru.battle.player.Player;

import java.util.List;
import java.util.Optional;

public class Main {
    public static void main(String[] args) {
        ConsoleUI ui = new ConsoleUI(System.in, System.out);
        List<ShipType> fleet = ShipType.classicFleet();

        int humanWins = 0;
        int botWins = 0;

        do {
            BotDifficulty difficulty = ui.readBotDifficulty();
            boolean manualPlacement = ui.readUseManualPlacement();

            IFleetPlacer humanPlacer = manualPlacement
                    ? new ManualFleetPlacer(fleet, ui)
                    : new RandomFleetPlacer(fleet);
            IFleetPlacer botPlacer = new RandomFleetPlacer(fleet);

            Board humanBoard = new Board();
            humanPlacer.placeFleet(humanBoard);

            Board botBoard = new Board();
            botPlacer.placeFleet(botBoard);

            Player human = new HumanPlayer("Игрок", ui::readMove);
            Player bot = new BotPlayer("Бот", difficulty);

            Game game = new Game(human, bot, humanBoard, botBoard, ui);
            Optional<Player> winner = game.start();
            if (winner.isEmpty()) {
                break;
            }
            if (winner.get() == human) {
                humanWins++;
            } else {
                botWins++;
            }
            ui.showSessionScore(human.getName(), humanWins, bot.getName(), botWins);
        } while (ui.readPlayAgain());
    }
}