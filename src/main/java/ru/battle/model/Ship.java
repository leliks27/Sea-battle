package ru.battle.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class Ship {
    private final ShipType type;
    private final List<Coordinate> coordinates = new ArrayList<>();
    private final Set<Coordinate> hits = new HashSet<>();

    public Ship(ShipType type) {
        this.type = Objects.requireNonNull(type, "Тип корабля не может быть null");
    }

    public ShipType getType() {
        return type;
    }

    public int getSize() {
        return type.getSize();
    }

    public boolean isPlaced() {
        return !coordinates.isEmpty();
    }

    void assignCoordinates(List<Coordinate> coords) {
        if (isPlaced()) {
            throw new IllegalStateException("Корабль уже размещён на поле");
        }
        this.coordinates.addAll(coords);
    }

    public List<Coordinate> getCoordinates() {
        return Collections.unmodifiableList(coordinates);
    }

    public boolean registerHit(Coordinate coord) {
        if (!coordinates.contains(coord)) {
            return false;
        }
        return hits.add(coord);
    }

    public boolean isSunk() {
        return isPlaced() && hits.size() == type.getSize();
    }
}