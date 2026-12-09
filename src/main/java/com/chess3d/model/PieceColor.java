package com.chess3d.model;

/**
 * Represents the two sides in 3D Chess.
 * White starts on Bottom (Level 0) and advances upward/forward (+1).
 * Black starts on Top (Level 2) and advances downward/forward (-1).
 */
public enum PieceColor {
    WHITE(1, 0, 1, 2, 7, "White"),
    BLACK(-1, 2, 6, 0, 0, "Black");

    private final int forwardDirection;
    private final int homeLevel;
    private final int pawnStartRow;
    private final int promotionLevel;
    private final int promotionRow;
    private final String displayName;

    PieceColor(int forwardDirection, int homeLevel, int pawnStartRow,
               int promotionLevel, int promotionRow, String displayName) {
        this.forwardDirection = forwardDirection;
        this.homeLevel = homeLevel;
        this.pawnStartRow = pawnStartRow;
        this.promotionLevel = promotionLevel;
        this.promotionRow = promotionRow;
        this.displayName = displayName;
    }

    public PieceColor opposite() {
        return this == WHITE ? BLACK : WHITE;
    }

    /** +1 for White (ranks 1->8, levels L1->L3), -1 for Black (ranks 8->1, levels L3->L1). */
    public int getForwardDirection() {
        return forwardDirection;
    }

    public int getHomeLevel() {
        return homeLevel;
    }

    public int getHomeBackRow() {
        return this == WHITE ? 0 : 7;
    }

    public int getPawnStartRow() {
        return pawnStartRow;
    }

    public int getPromotionLevel() {
        return promotionLevel;
    }

    public int getPromotionRow() {
        return promotionRow;
    }

    public String getDisplayName() {
        return displayName;
    }
}
