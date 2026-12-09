package com.chess3d.model;

/**
 * Represents a single chess piece on the 3D board.
 */
public class Piece {

    private final PieceType type;
    private final PieceColor color;
    private boolean hasMoved;

    public Piece(PieceType type, PieceColor color) {
        this(type, color, false);
    }

    public Piece(PieceType type, PieceColor color, boolean hasMoved) {
        this.type = type;
        this.color = color;
        this.hasMoved = hasMoved;
    }

    public PieceType getType() {
        return type;
    }

    public PieceColor getColor() {
        return color;
    }

    public boolean hasMoved() {
        return hasMoved;
    }

    public void setHasMoved(boolean hasMoved) {
        this.hasMoved = hasMoved;
    }

    public String getSymbol() {
        return type.getSymbol(color);
    }

    /**
     * Creates an independent copy of this piece for board simulation and undo snapshots.
     */
    public Piece copy() {
        return new Piece(type, color, hasMoved);
    }

    @Override
    public String toString() {
        return color.getDisplayName() + " " + type.getDisplayName();
    }
}
