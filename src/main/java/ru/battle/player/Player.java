package ru.battle.player;

import ru.battle.model.Coordinate;

import java.util.Optional;

public interface Player {
    String getName();

    Optional<Coordinate> makeMove();
}