package ru.battle.player;

import ru.battle.model.Board;
import ru.battle.model.Coordinate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public enum BotDifficulty {
    NORMAL {
        @Override
        public List<Coordinate> buildSearchOrder(Random random) {
            List<Coordinate> cells = new ArrayList<>();
            for (int x = 0; x < Board.SIZE; x++) {
                for (int y = 0; y < Board.SIZE; y++) {
                    cells.add(new Coordinate(x, y));
                }
            }
            Collections.shuffle(cells, random);
            return cells;
        }
    },
    HARD {
        @Override
        public List<Coordinate> buildSearchOrder(Random random) {
            List<Coordinate> primary = new ArrayList<>();
            List<Coordinate> secondary = new ArrayList<>();
            for (int x = 0; x < Board.SIZE; x++) {
                for (int y = 0; y < Board.SIZE; y++) {
                    Coordinate c = new Coordinate(x, y);
                    if ((x + y) % 2 == 0) {
                        primary.add(c);
                    } else {
                        secondary.add(c);
                    }
                }
            }
            Collections.shuffle(primary, random);
            Collections.shuffle(secondary, random);

            List<Coordinate> result = new ArrayList<>(primary.size() + secondary.size());
            result.addAll(primary);
            result.addAll(secondary);
            return result;
        }
    };

    public abstract List<Coordinate> buildSearchOrder(Random random);
}