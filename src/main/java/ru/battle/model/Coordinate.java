package ru.battle.model;

import java.util.ArrayList;
import java.util.List;

public record Coordinate(int x, int y) {
    public Coordinate {
        if (x < 0 || x >= Board.SIZE || y < 0 || y >= Board.SIZE) {
            throw new IllegalArgumentException(
                    "Координаты должны быть от 0 до " + (Board.SIZE - 1) + ", получено: (" + x + ", " + y + ")"
            );
        }
    }

    public List<Coordinate> neighbors() {
        List<Coordinate> result = new ArrayList<>(8);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) {
                    continue;
                }
                int nx = x + dx;
                int ny = y + dy;
                if (nx >= 0 && nx < Board.SIZE && ny >= 0 && ny < Board.SIZE) {
                    result.add(new Coordinate(nx, ny));
                }
            }
        }
        return List.copyOf(result);
    }
}