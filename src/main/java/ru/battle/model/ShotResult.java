package ru.battle.model;

public enum ShotResult {
    MISS(true, false),
    HIT(false, true),
    KILLED(false, true),
    ALREADY_SHOT(false, false);

    private final boolean passesTurn;
    private final boolean grantsExtraTurn;

    ShotResult(boolean passesTurn, boolean grantsExtraTurn) {
        this.passesTurn = passesTurn;
        this.grantsExtraTurn = grantsExtraTurn;
    }

    public boolean passesTurn() {
        return passesTurn;
    }

    public boolean grantsExtraTurn() {
        return grantsExtraTurn;
    }
}