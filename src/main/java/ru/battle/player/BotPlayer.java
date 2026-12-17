package ru.battle.player;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.battle.model.Board;
import ru.battle.model.Coordinate;
import ru.battle.model.ShotResult;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

public class BotPlayer implements Player {
    private static final Logger log = LoggerFactory.getLogger(BotPlayer.class);

    private final String name;
    private final Deque<Coordinate> searchQueue = new ArrayDeque<>();
    private final Set<Coordinate> excludedCells = new HashSet<>();
    private final Deque<Coordinate> targetQueue = new ArrayDeque<>();
    private final List<Coordinate> currentShipHits = new ArrayList<>();

    public BotPlayer(String name) {
        this(name, BotDifficulty.NORMAL, new Random());
    }

    public BotPlayer(String name, Random random) {
        this(name, BotDifficulty.NORMAL, random);
    }

    public BotPlayer(String name, BotDifficulty difficulty) {
        this(name, difficulty, new Random());
    }

    public BotPlayer(String name, BotDifficulty difficulty, Random random) {
        this.name = Objects.requireNonNull(name, "Имя бота не может быть null");
        Objects.requireNonNull(difficulty, "Сложность бота не может быть null");
        Objects.requireNonNull(random, "Random не может быть null");
        this.searchQueue.addAll(difficulty.buildSearchOrder(random));
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Optional<Coordinate> makeMove() {
        while (!targetQueue.isEmpty()) {
            Coordinate next = targetQueue.pollFirst();
            if (excludedCells.add(next)) {
                log.info("Бот '{}' добивает цель {}", name, next);
                return Optional.of(next);
            }
        }

        while (!searchQueue.isEmpty()) {
            Coordinate next = searchQueue.pollFirst();
            if (excludedCells.add(next)) {
                log.info("Бот '{}' выбрал клетку {}", name, next);
                return Optional.of(next);
            }
        }

        log.warn("У бота '{}' закончились доступные клетки для выстрела", name);
        return Optional.empty();
    }

    @Override
    public void onShotResult(Coordinate target, ShotResult result) {
        if (target == null || result == null) {
            return;
        }
        excludedCells.add(target);

        if (result == ShotResult.HIT) {
            currentShipHits.add(target);
            rebuildTargetQueue();
        } else if (result == ShotResult.KILLED) {
            currentShipHits.add(target);
            markHaloAsExcluded(currentShipHits);
            currentShipHits.clear();
            targetQueue.clear();
        }
    }

    private void rebuildTargetQueue() {
        targetQueue.clear();
        if (currentShipHits.size() == 1) {
            Coordinate first = currentShipHits.get(0);
            enqueueIfAvailable(first.x() - 1, first.y());
            enqueueIfAvailable(first.x() + 1, first.y());
            enqueueIfAvailable(first.x(), first.y() - 1);
            enqueueIfAvailable(first.x(), first.y() + 1);
            return;
        }

        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        for (Coordinate c : currentShipHits) {
            minX = Math.min(minX, c.x());
            maxX = Math.max(maxX, c.x());
            minY = Math.min(minY, c.y());
            maxY = Math.max(maxY, c.y());
        }

        if (minY == maxY) {
            enqueueIfAvailable(minX - 1, minY);
            enqueueIfAvailable(maxX + 1, minY);
        } else if (minX == maxX) {
            enqueueIfAvailable(minX, minY - 1);
            enqueueIfAvailable(minX, maxY + 1);
        }
    }

    private void enqueueIfAvailable(int x, int y) {
        if (x < 0 || x >= Board.SIZE || y < 0 || y >= Board.SIZE) {
            return;
        }
        Coordinate candidate = new Coordinate(x, y);
        if (!excludedCells.contains(candidate) && !targetQueue.contains(candidate)) {
            targetQueue.addLast(candidate);
        }
    }

    private void markHaloAsExcluded(List<Coordinate> shipCells) {
        for (Coordinate c : shipCells) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    int nx = c.x() + dx;
                    int ny = c.y() + dy;
                    if (nx >= 0 && nx < Board.SIZE && ny >= 0 && ny < Board.SIZE) {
                        excludedCells.add(new Coordinate(nx, ny));
                    }
                }
            }
        }
    }
}