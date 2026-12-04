package ru.battle.model;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Board {
    public static final int SIZE = 10;
    private static final Logger log = LoggerFactory.getLogger(Board.class);

    private final List<Ship> ships = new ArrayList<>();
    private final Map<Coordinate, Ship> occupiedCells = new HashMap<>();
    private final Set<Coordinate> shots = new HashSet<>();

    public void placeShip(Ship ship, List<Coordinate> coords) {
        if (ship == null || coords == null) {
            throw new IllegalArgumentException("Корабль и список координат не могут быть null");
        }
        if (ships.contains(ship) || ship.isPlaced()) {
            throw new IllegalArgumentException("Этот корабль уже размещён на поле");
        }
        if (coords.size() != ship.getSize()) {
            throw new IllegalArgumentException(
                    "Ожидалось координат: " + ship.getSize() + ", получено: " + coords.size()
            );
        }

        Set<Coordinate> uniqueCoords = new HashSet<>();
        for (Coordinate c : coords) {
            if (c == null || !uniqueCoords.add(c)) {
                throw new IllegalArgumentException("Координаты корабля содержат null или дубликаты");
            }
        }

        validateStraightLine(coords);
        validateNoOverlapOrAdjacency(coords);

        ship.assignCoordinates(coords);
        ships.add(ship);
        for (Coordinate c : coords) {
            occupiedCells.put(c, ship);
        }
        log.info("Размещён корабль {} (размер {}) на клетках {}",
                ship.getClass().getSimpleName(), ship.getSize(), coords);
    }

    public void placeShip(Ship ship, Coordinate start, boolean horizontal) {
        if (ship == null || start == null) {
            throw new IllegalArgumentException("Корабль и стартовая координата не могут быть null");
        }
        List<Coordinate> coords = new ArrayList<>();
        for (int i = 0; i < ship.getSize(); i++) {
            int x = horizontal ? start.getX() + i : start.getX();
            int y = horizontal ? start.getY() : start.getY() + i;
            coords.add(new Coordinate(x, y));
        }
        placeShip(ship, coords);
    }

    private void validateStraightLine(List<Coordinate> coords) {
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;

        for (Coordinate c : coords) {
            minX = Math.min(minX, c.getX());
            maxX = Math.max(maxX, c.getX());
            minY = Math.min(minY, c.getY());
            maxY = Math.max(maxY, c.getY());
        }

        boolean horizontalLine = (minY == maxY) && (maxX - minX == coords.size() - 1);
        boolean verticalLine = (minX == maxX) && (maxY - minY == coords.size() - 1);

        if (!horizontalLine && !verticalLine) {
            throw new IllegalArgumentException("Клетки корабля должны образовывать непрерывную прямую линию");
        }
    }

    private void validateNoOverlapOrAdjacency(List<Coordinate> coords) {
        for (Coordinate c : coords) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    int nx = c.getX() + dx;
                    int ny = c.getY() + dy;
                    if (nx >= 0 && nx < SIZE && ny >= 0 && ny < SIZE) {
                        Coordinate neighbor = new Coordinate(nx, ny);
                        if (occupiedCells.containsKey(neighbor)) {
                            throw new IllegalArgumentException(
                                    "Корабль пересекается или соприкасается с другим кораблём возле " + neighbor
                            );
                        }
                    }
                }
            }
        }
    }

    public ShotResult shoot(Coordinate target) {
        if (target == null) {
            throw new IllegalArgumentException("Координата выстрела не может быть null");
        }
        if (!shots.add(target)) {
            log.warn("Повторный выстрел по клетке {}", target);
            return ShotResult.ALREADY_SHOT;
        }

        Ship ship = occupiedCells.get(target);
        if (ship == null) {
            return ShotResult.MISS;
        }

        ship.registerHit(target);
        return ship.isSunk() ? ShotResult.KILLED : ShotResult.HIT;
    }

    public boolean isAllSunk() {
        return !ships.isEmpty() && ships.stream().allMatch(Ship::isSunk);
    }

    public List<Ship> getShips() {
        return Collections.unmodifiableList(ships);
    }
}