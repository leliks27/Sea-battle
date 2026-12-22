package ru.battle.cli;

import ru.battle.model.Board;
import ru.battle.model.Coordinate;
import ru.battle.model.InvalidPlacementException;
import ru.battle.model.ShipType;

import java.util.Optional;

public interface IPlacementInput {
    record PlacementChoice(Coordinate start, boolean horizontal) {
    }

    void showPlacementBoard(Board board);

    Optional<PlacementChoice> readShipPlacement(ShipType type);

    void showPlacementError(InvalidPlacementException error);
}