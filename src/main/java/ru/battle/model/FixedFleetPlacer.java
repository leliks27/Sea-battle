package ru.battle.model;

public class FixedFleetPlacer implements IFleetPlacer {
    @Override
    public void placeFleet(Board board) {
        board.placeShip(new Ship(ShipType.BATTLESHIP), new Coordinate(0, 0), true);
        board.placeShip(new Ship(ShipType.PATROL_BOAT), new Coordinate(5, 5), true);
        board.placeShip(new Ship(ShipType.PATROL_BOAT), new Coordinate(8, 2), true);
    }
}