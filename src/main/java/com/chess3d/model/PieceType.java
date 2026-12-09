package com.chess3d.model;

/**
 * Chess piece types with standard algebraic letters, Unicode symbols,
 * material values (for UI/AI), and 3D movement summaries.
 */
public enum PieceType {
    KING("K", "\u2654", "\u265A", 10000, "King",
            "Moves 1 square in any 3D direction (up to 26 neighbors) plus castling on its home level."),
    QUEEN("Q", "\u2655", "\u265B", 900, "Queen",
            "Slides any distance along all 26 3D axes (combines 3D Rook and 3D Bishop)."),
    ROOK("R", "\u2656", "\u265C", 500, "Rook",
            "Slides orthogonally along ranks, files, or straight vertically between levels."),
    BISHOP("B", "\u2657", "\u265D", 350, "Bishop",
            "Slides along 2D diagonals on one level, planar diagonals across levels, or true 3D space diagonals."),
    KNIGHT("N", "\u2658", "\u265E", 320, "Knight",
            "Jumps in an L-shape (2 in one axis, 1 in another, 0 in the third) across any plane in 3D."),
    PAWN("", "\u2659", "\u265F", 100, "Pawn",
            "Moves 1 step forward or 1 level toward enemy territory (2 forward from start); captures diagonally on the same level or 1 level forward.");

    private final String notation;
    private final String whiteSymbol;
    private final String blackSymbol;
    private final int materialValue;
    private final String displayName;
    private final String movementSummary;

    PieceType(String notation, String whiteSymbol, String blackSymbol,
              int materialValue, String displayName, String movementSummary) {
        this.notation = notation;
        this.whiteSymbol = whiteSymbol;
        this.blackSymbol = blackSymbol;
        this.materialValue = materialValue;
        this.displayName = displayName;
        this.movementSummary = movementSummary;
    }

    public String getNotation() {
        return notation;
    }

    public String getSymbol(PieceColor color) {
        return color == PieceColor.WHITE ? whiteSymbol : blackSymbol;
    }

    public int getMaterialValue() {
        return materialValue;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getMovementSummary() {
        return movementSummary;
    }
}
