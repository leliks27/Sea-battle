package ru.battle.model;

public record Coordinate(int x, int y) {
    public Coordinate {
        if (x < 0 || x >= Board.SIZE || y < 0 || y >= Board.SIZE) {
            throw new IllegalArgumentException(
                    "Координаты должны быть от 0 до " + (Board.SIZE - 1) + ", получено: (" + x + ", " + y + ")"
            );
        }
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ")";
    }
}