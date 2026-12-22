package ru.battle.model;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class Board {
    public static final int SIZE = 10;
    private static final Logger log = LoggerFactory.getLogger(Board.class);

    private final List<Ship> ships = new ArrayList<>();
    private final Map<Coordinate, Ship> occupiedCells = new HashMap<>();
    private final Set<Coordinate> shots = new HashSet<>();
    private int remainingShips = 0;

    public boolean canPlace(ShipType type, Coordinate start, boolean horizontal) {
        if (type == null || start == null) {
            return false;
        }
        List<Coordinate> coords = tryBuildCoordinates(type.getSize(), start, horizontal);
        return coords != null && findConflict(coords).isEmpty();
    }

    public void placeShip(Ship ship, List<Coordinate> coords) {
        if (ship == null || coords == null) {
            throw new IllegalArgumentException("Корабль и список координат не могут быть null");
        }
        if (ship.isPlaced()) {
            throw new IllegalArgumentException("Этот корабль уже размещён на поле");
        }
        if (coords.size() != ship.getSize()) {
            throw new InvalidPlacementException(
                    InvalidPlacementException.Reason.INVALID_SHAPE,
                    null,
                    "Ожидалось координат: " + ship.getSize() + ", получено: " + coords.size()
            );
        }

        Set<Coordinate> uniqueCoords = new HashSet<>();
        for (Coordinate c : coords) {
            if (c == null || !uniqueCoords.add(c)) {
                throw new InvalidPlacementException(
                        InvalidPlacementException.Reason.INVALID_SHAPE,
                        null,
                        "Координаты корабля содержат null или дубликаты"
                );
            }
        }

        validateStraightLine(coords);
        validateNoOverlapOrAdjacency(coords);

        ship.assignCoordinates(coords);
        ships.add(ship);
        remainingShips++;
        for (Coordinate c : coords) {
            occupiedCells.put(c, ship);
        }
        log.info("Размещён корабль {} (размер {}) на клетках {}",
                ship.getType(), ship.getSize(), coords);
    }

    public void placeShip(Ship ship, Coordinate start, boolean horizontal) {
        if (ship == null || start == null) {
            throw new IllegalArgumentException("Корабль и стартовая координата не могут быть null");
        }
        List<Coordinate> coords = tryBuildCoordinates(ship.getSize(), start, horizontal);
        if (coords == null) {
            throw new InvalidPlacementException(
                    InvalidPlacementException.Reason.OUT_OF_BOUNDS,
                    start,
                    "Корабль выходит за границы поля от " + start
            );
        }
        placeShip(ship, coords);
    }

    private List<Coordinate> tryBuildCoordinates(int size, Coordinate start, boolean horizontal) {
        List<Coordinate> coords = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            int x = horizontal ? start.x() + i : start.x();
            int y = horizontal ? start.y() : start.y() + i;
            if (x < 0 || x >= SIZE || y < 0 || y >= SIZE) {
                return null;
            }
            coords.add(new Coordinate(x, y));
        }
        return coords;
    }

    public CellState getCellState(Coordinate coord, boolean hideShips) {
        if (coord == null) {
            throw new IllegalArgumentException("Координата не может быть null");
        }
        if (shots.contains(coord)) {
            return occupiedCells.containsKey(coord) ? CellState.HIT : CellState.MISS;
        }
        if (!hideShips && occupiedCells.containsKey(coord)) {
            return CellState.SHIP;
        }
        return CellState.EMPTY;
    }

    private void validateStraightLine(List<Coordinate> coords) {
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;

        for (Coordinate c : coords) {
            minX = Math.min(minX, c.x());
            maxX = Math.max(maxX, c.x());
            minY = Math.min(minY, c.y());
            maxY = Math.max(maxY, c.y());
        }

        boolean horizontalLine = (minY == maxY) && (maxX - minX == coords.size() - 1);
        boolean verticalLine = (minX == maxX) && (maxY - minY == coords.size() - 1);

        if (!horizontalLine && !verticalLine) {
            throw new InvalidPlacementException(
                    InvalidPlacementException.Reason.INVALID_SHAPE,
                    null,
                    "Клетки корабля должны образовывать непрерывную прямую линию"
            );
        }
    }

    private void validateNoOverlapOrAdjacency(List<Coordinate> coords) {
        Optional<Coordinate> conflict = findConflict(coords);
        if (conflict.isPresent()) {
            throw new InvalidPlacementException(
                    InvalidPlacementException.Reason.OVERLAP_OR_ADJACENT,
                    conflict.get(),
                    "Корабль пересекается или соприкасается с другим кораблём возле " + conflict.get()
            );
        }
    }

    private Optional<Coordinate> findConflict(List<Coordinate> coords) {
        for (Coordinate c : coords) {
            if (occupiedCells.containsKey(c)) {
                return Optional.of(c);
            }
            for (Coordinate neighbor : c.neighbors()) {
                if (occupiedCells.containsKey(neighbor)) {
                    return Optional.of(neighbor);
                }
            }
        }
        return Optional.empty();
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

        if (ship.registerHit(target) && ship.isSunk()) {
            remainingShips--;
            markHaloAsMissed(ship);
            return ShotResult.KILLED;
        }
        return ShotResult.HIT;
    }

    private void markHaloAsMissed(Ship ship) {
        for (Coordinate c : ship.getCoordinates()) {
            for (Coordinate neighbor : c.neighbors()) {
                if (!occupiedCells.containsKey(neighbor)) {
                    shots.add(neighbor);
                }
            }
        }
    }

    public Optional<ShipType> getShipTypeAt(Coordinate coord) {
        Ship ship = occupiedCells.get(coord);
        return ship == null ? Optional.empty() : Optional.of(ship.getType());
    }

    public boolean isAllSunk() {
        return !ships.isEmpty() && remainingShips == 0;
    }

    public int getRemainingShips() {
        return remainingShips;
    }

    public Map<ShipType, Integer> getRemainingShipsByType() {
        Map<ShipType, Integer> counts = new EnumMap<>(ShipType.class);
        for (Ship ship : ships) {
            if (!ship.isSunk()) {
                counts.merge(ship.getType(), 1, Integer::sum);
            }
        }
        return counts;
    }

    public List<Ship> getShips() {
        return Collections.unmodifiableList(ships);
    }
}