package com.chess3d.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents the 3-level stacked 8x8 chess board (Millennium 3D Chess layout).
 * <ul>
 *   <li>Level 0 (Bottom / L1): White's home board (ranks 1-2)</li>
 *   <li>Level 1 (Middle / L2): Open central 3D battleground</li>
 *   <li>Level 2 (Top / L3): Black's home board (ranks 7-8)</li>
 * </ul>
 */
public class Board3D {

    private final Piece[][][] grid;
    private Position3D enPassantTarget;

    public Board3D() {
        this.grid = new Piece[Position3D.LEVELS][Position3D.ROWS][Position3D.COLS];
        this.enPassantTarget = null;
    }

    /**
     * Clears every square across all three levels.
     */
    public void clear() {
        for (int l = 0; l < Position3D.LEVELS; l++) {
            for (int r = 0; r < Position3D.ROWS; r++) {
                for (int c = 0; c < Position3D.COLS; c++) {
                    grid[l][r][c] = null;
                }
            }
        }
        enPassantTarget = null;
    }

    /**
     * Initializes the standard Millennium 3D Chess starting position:
     * White on Bottom (Level 0, ranks 1-2), Middle (Level 1) empty,
     * Black on Top (Level 2, ranks 7-8).
     */
    public void setupStandardGame() {
        clear();
        PieceType[] backRank = {
                PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
                PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK
        };

        // White army on Bottom level (Level 0)
        for (int col = 0; col < Position3D.COLS; col++) {
            setPiece(new Position3D(0, 0, col), new Piece(backRank[col], PieceColor.WHITE));
            setPiece(new Position3D(0, 1, col), new Piece(PieceType.PAWN, PieceColor.WHITE));
        }

        // Black army on Top level (Level 2)
        for (int col = 0; col < Position3D.COLS; col++) {
            setPiece(new Position3D(2, 7, col), new Piece(backRank[col], PieceColor.BLACK));
            setPiece(new Position3D(2, 6, col), new Piece(PieceType.PAWN, PieceColor.BLACK));
        }
    }

    public Piece getPiece(Position3D pos) {
        if (pos == null || !pos.isValid()) {
            return null;
        }
        return grid[pos.getLevel()][pos.getRow()][pos.getCol()];
    }

    public Piece getPiece(int level, int row, int col) {
        if (level < 0 || level >= Position3D.LEVELS
                || row < 0 || row >= Position3D.ROWS
                || col < 0 || col >= Position3D.COLS) {
            return null;
        }
        return grid[level][row][col];
    }

    public void setPiece(Position3D pos, Piece piece) {
        if (pos == null || !pos.isValid()) {
            throw new IllegalArgumentException("Invalid board position: " + pos);
        }
        grid[pos.getLevel()][pos.getRow()][pos.getCol()] = piece;
    }

    public boolean isEmpty(Position3D pos) {
        return getPiece(pos) == null;
    }

    public Position3D getEnPassantTarget() {
        return enPassantTarget;
    }

    public void setEnPassantTarget(Position3D enPassantTarget) {
        this.enPassantTarget = enPassantTarget;
    }

    /**
     * Finds the current position of the specified color's King, or null if absent.
     */
    public Position3D findKing(PieceColor color) {
        for (int l = 0; l < Position3D.LEVELS; l++) {
            for (int r = 0; r < Position3D.ROWS; r++) {
                for (int c = 0; c < Position3D.COLS; c++) {
                    Piece p = grid[l][r][c];
                    if (p != null && p.getColor() == color && p.getType() == PieceType.KING) {
                        return new Position3D(l, r, c);
                    }
                }
            }
        }
        return null;
    }

    /**
     * Returns all positions currently occupied by pieces of the given color.
     */
    public List<Position3D> getPiecePositions(PieceColor color) {
        List<Position3D> positions = new ArrayList<Position3D>();
        for (int l = 0; l < Position3D.LEVELS; l++) {
            for (int r = 0; r < Position3D.ROWS; r++) {
                for (int c = 0; c < Position3D.COLS; c++) {
                    Piece p = grid[l][r][c];
                    if (p != null && p.getColor() == color) {
                        positions.add(new Position3D(l, r, c));
                    }
                }
            }
        }
        return positions;
    }

    /**
     * Applies a move directly onto this board (updating castling rooks, en passant,
     * pawn promotion, and the en passant target square).
     */
    public void applyMove(Move move) {
        Position3D from = move.getFrom();
        Position3D to = move.getTo();
        Piece moving = getPiece(from);
        if (moving == null) {
            throw new IllegalStateException("No piece at source square: " + from);
        }

        // Remove piece from origin
        setPiece(from, null);

        // Handle en passant capture (captured pawn is on from.row, to.col, from.level)
        if (move.isEnPassant()) {
            Position3D capturedPawnPos = new Position3D(from.getLevel(), from.getRow(), to.getCol());
            setPiece(capturedPawnPos, null);
        }

        // Handle castling rook movement on the home level
        if (move.isCastling()) {
            int rookFromCol = (to.getCol() > from.getCol()) ? 7 : 0;
            int rookToCol = (to.getCol() > from.getCol()) ? 5 : 3;
            Position3D rookFrom = new Position3D(from.getLevel(), from.getRow(), rookFromCol);
            Position3D rookTo = new Position3D(from.getLevel(), from.getRow(), rookToCol);
            Piece rook = getPiece(rookFrom);
            if (rook != null) {
                setPiece(rookFrom, null);
                rook.setHasMoved(true);
                setPiece(rookTo, rook);
            }
        }

        // Place moved (or promoted) piece onto target square
        Piece placedPiece;
        if (move.isPromotion()) {
            placedPiece = new Piece(move.getPromotionType(), moving.getColor(), true);
        } else {
            moving.setHasMoved(true);
            placedPiece = moving;
        }
        setPiece(to, placedPiece);

        // Track en passant target square if a pawn just made a 2-square horizontal advance
        if (moving.getType() == PieceType.PAWN
                && from.getLevel() == to.getLevel()
                && Math.abs(to.getRow() - from.getRow()) == 2) {
            int midRow = (from.getRow() + to.getRow()) / 2;
            enPassantTarget = new Position3D(from.getLevel(), midRow, from.getCol());
        } else {
            enPassantTarget = null;
        }
    }

    /**
     * Creates a deep copy of the entire 3D board state for move simulation and undo history.
     */
    public Board3D copy() {
        Board3D clone = new Board3D();
        for (int l = 0; l < Position3D.LEVELS; l++) {
            for (int r = 0; r < Position3D.ROWS; r++) {
                for (int c = 0; c < Position3D.COLS; c++) {
                    if (grid[l][r][c] != null) {
                        clone.grid[l][r][c] = grid[l][r][c].copy();
                    }
                }
            }
        }
        clone.enPassantTarget = this.enPassantTarget;
        return clone;
    }
}
