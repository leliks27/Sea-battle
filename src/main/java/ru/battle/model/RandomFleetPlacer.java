package ru.battle.model;

import java.util.List;
import java.util.Objects;
import java.util.Random;

public class RandomFleetPlacer implements IFleetPlacer {
    private static final int MAX_PLACEMENT_ATTEMPTS = 500;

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
            Ship ship = new Ship(type);
            boolean placed = false;

            for (int attempt = 0; attempt < MAX_PLACEMENT_ATTEMPTS; attempt++) {
                boolean horizontal = random.nextBoolean();
                int maxX = horizontal ? Board.SIZE - ship.getSize() : Board.SIZE - 1;
                int maxY = horizontal ? Board.SIZE - 1 : Board.SIZE - ship.getSize();
                int x = random.nextInt(maxX + 1);
                int y = random.nextInt(maxY + 1);

                try {
                    board.placeShip(ship, new Coordinate(x, y), horizontal);
                    placed = true;
                    break;
                } catch (IllegalArgumentException ignored) {
                    // Позиция занята или рядом другой корабль — пробуем другую
                }
            }

            if (!placed) {
                throw new IllegalStateException("Не удалось случайно разместить корабль " + type);
            }
        }
    }
}