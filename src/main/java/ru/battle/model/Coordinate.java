package ru.battle.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record Coordinate(int x, int y) {
    public Coordinate {
        if (x < 0 || x >= Board.SIZE || y < 0 || y >= Board.SIZE) {
            throw new IllegalArgumentException(
                    "Координаты должны быть от 0 до " + (Board.SIZE - 1) + ", получено: (" + x + ", " + y + ")"
            );
        }
    }

    public Optional<Coordinate> shifted(int dx, int dy) {
        int nx = x + dx;
        int ny = y + dy;
        if (nx < 0 || nx >= Board.SIZE || ny < 0 || ny >= Board.SIZE) {
            return Optional.empty();
        }
        return Optional.of(new Coordinate(nx, ny));
    }

    public List<Coordinate> neighbors() {
        List<Coordinate> result = new ArrayList<>(8);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) {
                    continue;
                }
                shifted(dx, dy).ifPresent(result::add);
            }
        }
        return List.copyOf(result);
    }

    public List<Coordinate> orthogonalNeighbors() {
        List<Coordinate> result = new ArrayList<>(4);
        shifted(-1, 0).ifPresent(result::add);
        shifted(1, 0).ifPresent(result::add);
        shifted(0, -1).ifPresent(result::add);
        shifted(0, 1).ifPresent(result::add);
        return List.copyOf(result);
    }
}