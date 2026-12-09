package com.chess3d.model;

import java.util.Objects;

/**
 * Immutable 3D coordinate on the Millennium 3D Chess board.
 * <ul>
 *   <li>{@code level}: 0 = Bottom (L1), 1 = Middle (L2), 2 = Top (L3)</li>
 *   <li>{@code row}: 0..7 corresponding to chess ranks 1..8 (White starts on ranks 1-2)</li>
 *   <li>{@code col}: 0..7 corresponding to chess files a..h</li>
 * </ul>
 */
public final class Position3D {

    public static final int LEVELS = 3;
    public static final int ROWS = 8;
    public static final int COLS = 8;

    private final int level;
    private final int row;
    private final int col;

    public Position3D(int level, int row, int col) {
        this.level = level;
        this.row = row;
        this.col = col;
    }

    public int getLevel() {
        return level;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    /**
     * Checks whether this coordinate falls within the 3x8x8 board bounds.
     */
    public boolean isValid() {
        return level >= 0 && level < LEVELS
                && row >= 0 && row < ROWS
                && col >= 0 && col < COLS;
    }

    /**
     * Returns a new Position3D shifted by (dLevel, dRow, dCol).
     */
    public Position3D offset(int dLevel, int dRow, int dCol) {
        return new Position3D(level + dLevel, row + dRow, col + dCol);
    }

    /**
     * Returns standard 3D algebraic square notation such as "1e4", "2d5", or "3a8".
     * Level 1 = Bottom, Level 2 = Middle, Level 3 = Top.
     */
    public String toAlgebraic() {
        char file = (char) ('a' + col);
        int rank = row + 1;
        return (level + 1) + "" + file + rank;
    }

    /**
     * Parses 3D algebraic square notation such as "1e4" or "3h8".
     */
    public static Position3D fromAlgebraic(String notation) {
        if (notation == null || notation.length() != 3) {
            throw new IllegalArgumentException("Invalid 3D square notation: " + notation);
        }
        int lvl = Character.getNumericValue(notation.charAt(0)) - 1;
        int c = Character.toLowerCase(notation.charAt(1)) - 'a';
        int r = Character.getNumericValue(notation.charAt(2)) - 1;
        Position3D pos = new Position3D(lvl, r, c);
        if (!pos.isValid()) {
            throw new IllegalArgumentException("Out-of-bounds 3D square: " + notation);
        }
        return pos;
    }

    /**
     * Human-readable name for a board level (0=Bottom, 1=Middle, 2=Top).
     */
    public static String levelName(int level) {
        switch (level) {
            case 0: return "Bottom (L1)";
            case 1: return "Middle (L2)";
            case 2: return "Top (L3)";
            default: return "Level " + (level + 1);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Position3D)) return false;
        Position3D that = (Position3D) o;
        return level == that.level && row == that.row && col == that.col;
    }

    @Override
    public int hashCode() {
        return Objects.hash(level, row, col);
    }

    @Override
    public String toString() {
        return toAlgebraic();
    }
}
