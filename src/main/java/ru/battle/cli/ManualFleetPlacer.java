package ru.battle.cli;

import ru.battle.model.Board;
import ru.battle.model.IFleetPlacer;
import ru.battle.model.RandomFleetPlacer;
import ru.battle.model.Ship;
import ru.battle.model.ShipType;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

public class ManualFleetPlacer implements IFleetPlacer {
    private final List<ShipType> fleetTypes;
    private final ConsoleUI ui;
    private final Random fallbackRandom;

    public ManualFleetPlacer(List<ShipType> fleetTypes, ConsoleUI ui) {
        this(fleetTypes, ui, new Random());
    }

    public ManualFleetPlacer(List<ShipType> fleetTypes, ConsoleUI ui, Random fallbackRandom) {
        this.fleetTypes = List.copyOf(Objects.requireNonNull(fleetTypes, "Список кораблей не может быть null"));
        this.ui = Objects.requireNonNull(ui, "ConsoleUI не может быть null");
        this.fallbackRandom = Objects.requireNonNull(fallbackRandom, "Random не может быть null");
    }

    @Override
    public void placeFleet(Board board) {
        for (int i = 0; i < fleetTypes.size(); i++) {
            ShipType type = fleetTypes.get(i);
            ui.showPlacementBoard(board);

            while (true) {
                Optional<ConsoleUI.PlacementChoice> choiceOpt = ui.readShipPlacement(type);
                if (choiceOpt.isEmpty()) {
                    List<ShipType> remaining = fleetTypes.subList(i, fleetTypes.size());
                    new RandomFleetPlacer(remaining, fallbackRandom).placeFleet(board);
                    return;
                }

                ConsoleUI.PlacementChoice choice = choiceOpt.get();
                try {
                    board.placeShip(new Ship(type), choice.start(), choice.horizontal());
                    break;
                } catch (IllegalArgumentException e) {
                    ui.showPlacementError(e.getMessage());
                }
            }
        }
    }
}