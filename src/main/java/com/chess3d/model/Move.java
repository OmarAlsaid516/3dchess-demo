package com.chess3d.model;

import java.util.Objects;

/**
 * Represents a validated or candidate move in 3D Chess, including special moves
 * (castling, en passant, and pawn promotion) and formatting in 3D algebraic notation.
 */
public final class Move {

    private final Position3D from;
    private final Position3D to;
    private final Piece movedPiece;
    private final Piece capturedPiece;
    private final PieceType promotionType;
    private final boolean castling;
    private final boolean enPassant;

    public Move(Position3D from, Position3D to, Piece movedPiece, Piece capturedPiece) {
        this(from, to, movedPiece, capturedPiece, null, false, false);
    }

    public Move(Position3D from, Position3D to, Piece movedPiece, Piece capturedPiece,
                PieceType promotionType, boolean castling, boolean enPassant) {
        this.from = from;
        this.to = to;
        this.movedPiece = movedPiece;
        this.capturedPiece = capturedPiece;
        this.promotionType = promotionType;
        this.castling = castling;
        this.enPassant = enPassant;
    }

    public Position3D getFrom() {
        return from;
    }

    public Position3D getTo() {
        return to;
    }

    public Piece getMovedPiece() {
        return movedPiece;
    }

    public Piece getCapturedPiece() {
        return capturedPiece;
    }

    public boolean isCapture() {
        return capturedPiece != null;
    }

    public PieceType getPromotionType() {
        return promotionType;
    }

    public boolean isPromotion() {
        return promotionType != null;
    }

    public boolean isCastling() {
        return castling;
    }

    public boolean isEnPassant() {
        return enPassant;
    }

    /**
     * Returns a copy of this move with the specified promotion piece type.
     */
    public Move withPromotion(PieceType newPromotionType) {
        return new Move(from, to, movedPiece, capturedPiece, newPromotionType, castling, enPassant);
    }

    /**
     * Formats the move in clear 3D chess notation, e.g., "R 1d4 -> 3d4" or "N 1e4 x 3e5".
     */
    public String toNotation(boolean givesCheck, boolean givesCheckmate) {
        StringBuilder sb = new StringBuilder();
        if (castling) {
            sb.append(to.getCol() > from.getCol() ? "O-O" : "O-O-O");
            sb.append(" (L").append(from.getLevel() + 1).append(")");
        } else {
            String piecePrefix = movedPiece.getType().getNotation();
            if (!piecePrefix.isEmpty()) {
                sb.append(piecePrefix).append(" ");
            }
            sb.append(from.toAlgebraic());
            sb.append(isCapture() ? " \u00D7 " : " \u2192 ");
            sb.append(to.toAlgebraic());
            if (enPassant) {
                sb.append(" e.p.");
            }
            if (promotionType != null) {
                sb.append("=").append(promotionType.getNotation());
            }
        }
        if (givesCheckmate) {
            sb.append("#");
        } else if (givesCheck) {
            sb.append("+");
        }
        return sb.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Move)) return false;
        Move move = (Move) o;
        return castling == move.castling
                && enPassant == move.enPassant
                && Objects.equals(from, move.from)
                && Objects.equals(to, move.to)
                && promotionType == move.promotionType;
    }

    @Override
    public int hashCode() {
        return Objects.hash(from, to, promotionType, castling, enPassant);
    }

    @Override
    public String toString() {
        return toNotation(false, false);
    }
}
