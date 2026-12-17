package ru.battle.model;

import java.util.List;

public enum ShipType {
    BATTLESHIP(4),
    CRUISER(3),
    DESTROYER(2),
    PATROL_BOAT(1);

    private final int size;

    ShipType(int size) {
        this.size = size;
    }

    public int getSize() {
        return size;
    }

    public static List<ShipType> classicFleet() {
        return List.of(
                BATTLESHIP,
                CRUISER, CRUISER,
                DESTROYER, DESTROYER, DESTROYER,
                PATROL_BOAT, PATROL_BOAT, PATROL_BOAT, PATROL_BOAT
        );
    }
}