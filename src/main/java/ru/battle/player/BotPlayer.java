package ru.battle.player;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.battle.model.Board;
import ru.battle.model.Coordinate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

public class BotPlayer implements Player {
    private static final Logger log = LoggerFactory.getLogger(BotPlayer.class);

    private final String name;
    private final List<Coordinate> availableTargets = new ArrayList<>();

    public BotPlayer(String name) {
        this(name, new Random());
    }

    public BotPlayer(String name, Random random) {
        this.name = Objects.requireNonNull(name, "Имя бота не может быть null");
        for (int x = 0; x < Board.SIZE; x++) {
            for (int y = 0; y < Board.SIZE; y++) {
                availableTargets.add(new Coordinate(x, y));
            }
        }
        Collections.shuffle(availableTargets, random);
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Optional<Coordinate> makeMove() {
        if (availableTargets.isEmpty()) {
            log.warn("У бота '{}' закончились доступные клетки для выстрела", name);
            return Optional.empty();
        }
        Coordinate move = availableTargets.remove(availableTargets.size() - 1);
        log.info("Бот '{}' выбрал клетку {}", name, move);
        return Optional.of(move);
    }
}