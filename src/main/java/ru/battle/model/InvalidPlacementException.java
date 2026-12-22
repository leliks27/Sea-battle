package ru.battle.model;

import java.util.Optional;

public class InvalidPlacementException extends IllegalArgumentException {
    public enum Reason {
        OUT_OF_BOUNDS,
        OVERLAP_OR_ADJACENT,
        INVALID_SHAPE
    }

    private final Reason reason;
    private final Coordinate conflictCoordinate;

    public InvalidPlacementException(Reason reason, Coordinate conflictCoordinate, String message) {
        super(message);
        this.reason = reason;
        this.conflictCoordinate = conflictCoordinate;
    }

    public Reason getReason() {
        return reason;
    }

    public Optional<Coordinate> getConflictCoordinate() {
        return Optional.ofNullable(conflictCoordinate);
    }
}