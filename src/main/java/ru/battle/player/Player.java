package ru.battle.player;

import ru.battle.model.Coordinate;
import ru.battle.model.ShotResult;

import java.util.Optional;

public interface Player {
    String getName();

    Optional<Coordinate> makeMove();

    default void onShotResult(Coordinate target, ShotResult result) {
    }

    default boolean isInteractive() {
        return false;
    }
}