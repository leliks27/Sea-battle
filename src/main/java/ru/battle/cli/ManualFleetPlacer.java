package ru.battle.cli;

import ru.battle.model.Board;
import ru.battle.model.IFleetPlacer;
import ru.battle.model.InvalidPlacementException;
import ru.battle.model.RandomFleetPlacer;
import ru.battle.model.Ship;
import ru.battle.model.ShipType;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

public class ManualFleetPlacer implements IFleetPlacer {
    private final List<ShipType> fleetTypes;
    private final IPlacementInput input;
    private final Random fallbackRandom;

    public ManualFleetPlacer(List<ShipType> fleetTypes, IPlacementInput input) {
        this(fleetTypes, input, new Random());
    }

    public ManualFleetPlacer(List<ShipType> fleetTypes, IPlacementInput input, Random fallbackRandom) {
        this.fleetTypes = List.copyOf(Objects.requireNonNull(fleetTypes, "Список кораблей не может быть null"));
        this.input = Objects.requireNonNull(input, "IPlacementInput не может быть null");
        this.fallbackRandom = Objects.requireNonNull(fallbackRandom, "Random не может быть null");
    }

    @Override
    public void placeFleet(Board board) {
        for (int i = 0; i < fleetTypes.size(); i++) {
            ShipType type = fleetTypes.get(i);
            input.showPlacementBoard(board);

            while (true) {
                Optional<IPlacementInput.PlacementChoice> choiceOpt = input.readShipPlacement(type);
                if (choiceOpt.isEmpty()) {
                    List<ShipType> remaining = fleetTypes.subList(i, fleetTypes.size());
                    new RandomFleetPlacer(remaining, fallbackRandom).placeFleet(board);
                    return;
                }

                IPlacementInput.PlacementChoice choice = choiceOpt.get();
                try {
                    board.placeShip(new Ship(type), choice.start(), choice.horizontal());
                    break;
                } catch (InvalidPlacementException e) {
                    input.showPlacementError(e);
                }
            }
        }
    }
}