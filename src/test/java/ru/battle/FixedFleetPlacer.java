package ru.battle;

import ru.battle.model.Board;
import ru.battle.model.Coordinate;
import ru.battle.model.IFleetPlacer;
import ru.battle.model.Ship;
import ru.battle.model.ShipType;

class FixedFleetPlacer implements IFleetPlacer {
    @Override
    public void placeFleet(Board board) {
        board.placeShip(new Ship(ShipType.BATTLESHIP), new Coordinate(0, 0), true);
        board.placeShip(new Ship(ShipType.PATROL_BOAT), new Coordinate(5, 5), true);
        board.placeShip(new Ship(ShipType.PATROL_BOAT), new Coordinate(8, 2), true);
    }
}