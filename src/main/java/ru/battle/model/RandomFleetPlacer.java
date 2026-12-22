package ru.battle.model;

import java.util.List;
import java.util.Objects;
import java.util.Random;

public class RandomFleetPlacer implements IFleetPlacer {
    private static final int MAX_ATTEMPTS_PER_SHIP = 500;

    private final List<ShipType> fleetTypes;
    private final Random random;

    public RandomFleetPlacer(List<ShipType> fleetTypes) {
        this(fleetTypes, new Random());
    }

    public RandomFleetPlacer(List<ShipType> fleetTypes, Random random) {
        this.fleetTypes = List.copyOf(Objects.requireNonNull(fleetTypes, "Список кораблей не может быть null"));
        this.random = Objects.requireNonNull(random, "Random не может быть null");
    }

    @Override
    public void placeFleet(Board board) {
        for (ShipType type : fleetTypes) {
            boolean placed = false;
            for (int attempt = 0; attempt < MAX_ATTEMPTS_PER_SHIP && !placed; attempt++) {
                boolean horizontal = random.nextBoolean();
                int maxX = horizontal ? Board.SIZE - type.getSize() + 1 : Board.SIZE;
                int maxY = horizontal ? Board.SIZE : Board.SIZE - type.getSize() + 1;
                Coordinate start = new Coordinate(random.nextInt(maxX), random.nextInt(maxY));

                if (board.canPlace(type, start, horizontal)) {
                    board.placeShip(new Ship(type), start, horizontal);
                    placed = true;
                }
            }
            if (!placed) {
                throw new IllegalStateException("Не удалось случайно разместить корабль " + type);
            }
        }
    }
}