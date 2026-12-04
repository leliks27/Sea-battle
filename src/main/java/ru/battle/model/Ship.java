package ru.battle.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public abstract class Ship {
    private final int size;
    private final List<Coordinate> coordinates = new ArrayList<>();
    private final Set<Coordinate> hits = new HashSet<>();

    protected Ship(int size) {
        if (size <= 0) {
            throw new IllegalArgumentException("Размер корабля должен быть положительным");
        }
        this.size = size;
    }

    public int getSize() {
        return size;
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
        return isPlaced() && hits.size() == size;
    }
}