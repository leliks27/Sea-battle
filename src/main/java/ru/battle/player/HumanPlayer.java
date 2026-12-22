package ru.battle.player;

import ru.battle.model.Coordinate;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

public class HumanPlayer implements Player {
    private final String name;
    private final Supplier<Optional<Coordinate>> moveSupplier;

    public HumanPlayer(String name, Supplier<Optional<Coordinate>> moveSupplier) {
        this.name = Objects.requireNonNull(name, "Имя игрока не может быть null");
        this.moveSupplier = Objects.requireNonNull(moveSupplier, "Источник ходов не может быть null");
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Optional<Coordinate> makeMove() {
        return moveSupplier.get();
    }

    @Override
    public boolean isInteractive() {
        return true;
    }
}