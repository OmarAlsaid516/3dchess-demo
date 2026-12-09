package com.chess3d.engine;

import com.chess3d.model.Board3D;
import com.chess3d.model.GameStatus;
import com.chess3d.model.Move;
import com.chess3d.model.Piece;
import com.chess3d.model.PieceColor;
import com.chess3d.model.PieceType;
import com.chess3d.model.Position3D;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates all 3D chess moves, detects attacks across all three board levels,
 * enforces king safety (pin & check resolution), and determines Check, Checkmate, and Stalemate.
 *
 * <h3>3D Movement Ruleset Summary (Millennium 3D Chess)</h3>
 * <ul>
 *   <li><b>Rook</b>: 6 orthogonal 3D rays — ranks, files, and straight vertical between levels.</li>
 *   <li><b>Bishop</b>: 20 diagonal 3D rays — 4 same-level diagonals, 8 cross-level planar diagonals,
 *       and 8 true 3D space diagonals.</li>
 *   <li><b>Queen</b>: All 26 3D ray directions (Rook + Bishop combined).</li>
 *   <li><b>King</b>: 1 square in any of the 26 3D directions, plus standard castling on home level.</li>
 *   <li><b>Knight</b>: L-shaped jump (2 along one axis, 1 along a second axis, 0 along the third)
 *       in any 3D coordinate plane; jumps over all intervening pieces.</li>
 *   <li><b>Pawn</b>: Advances 1 rank forward or 1 level toward enemy territory (2 ranks forward from
 *       starting square); captures diagonally on the same level or 1 level forward; supports en passant
 *       and promotion on the enemy's home back rank.</li>
 * </ul>
 */
public class MoveValidator {

    /** 6 orthogonal 3D unit vectors (Rook). */
    public static final int[][] ROOK_DIRECTIONS = {
            { 0,  1,  0}, { 0, -1,  0},
            { 0,  0,  1}, { 0,  0, -1},
            { 1,  0,  0}, {-1,  0,  0}
    };

    /** 20 diagonal 3D unit vectors (Bishop): 4 same-level + 8 cross-level planar + 8 true 3D space. */
    public static final int[][] BISHOP_DIRECTIONS = {
            // Same-level 2D diagonals (4)
            { 0,  1,  1}, { 0,  1, -1}, { 0, -1,  1}, { 0, -1, -1},
            // Cross-level rank diagonals (4)
            { 1,  1,  0}, { 1, -1,  0}, {-1,  1,  0}, {-1, -1,  0},
            // Cross-level file diagonals (4)
            { 1,  0,  1}, { 1,  0, -1}, {-1,  0,  1}, {-1,  0, -1},
            // True 3D space diagonals (8)
            { 1,  1,  1}, { 1,  1, -1}, { 1, -1,  1}, { 1, -1, -1},
            {-1,  1,  1}, {-1,  1, -1}, {-1, -1,  1}, {-1, -1, -1}
    };

    /** All 26 3D unit directions (Queen and King). */
    public static final int[][] ALL_26_DIRECTIONS = buildAll26Directions();

    /** All 24 3D Knight jump offsets: permutations of (+/-2, +/-1, 0). */
    public static final int[][] KNIGHT_OFFSETS = {
            // Same level (8)
            { 0,  2,  1}, { 0,  2, -1}, { 0, -2,  1}, { 0, -2, -1},
            { 0,  1,  2}, { 0,  1, -2}, { 0, -1,  2}, { 0, -1, -2},
            // 1 level jump + 2 squares along rank or file (8)
            { 1,  2,  0}, { 1, -2,  0}, {-1,  2,  0}, {-1, -2,  0},
            { 1,  0,  2}, { 1,  0, -2}, {-1,  0,  2}, {-1,  0, -2},
            // 2 level jump (Bottom <-> Top) + 1 square along rank or file (8)
            { 2,  1,  0}, { 2, -1,  0}, {-2,  1,  0}, {-2, -1,  0},
            { 2,  0,  1}, { 2,  0, -1}, {-2,  0,  1}, {-2,  0, -1}
    };

    private static final PieceType[] PROMOTION_CHOICES = {
            PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT
    };

    private static int[][] buildAll26Directions() {
        int[][] dirs = new int[26][3];
        int idx = 0;
        for (int dl = -1; dl <= 1; dl++) {
            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    if (dl == 0 && dr == 0 && dc == 0) {
                        continue;
                    }
                    dirs[idx][0] = dl;
                    dirs[idx][1] = dr;
                    dirs[idx][2] = dc;
                    idx++;
                }
            }
        }
        return dirs;
    }

    /**
     * Returns all strictly legal moves for the piece at {@code from}.
     * Filters out any move that leaves the mover's own King in check.
     */
    public List<Move> getLegalMovesFrom(Board3D board, Position3D from) {
        List<Move> legal = new ArrayList<Move>();
        Piece piece = board.getPiece(from);
        if (piece == null) {
            return legal;
        }

        List<Move> pseudoLegal = generatePseudoLegalMoves(board, from, piece);
        for (Move candidate : pseudoLegal) {
            Board3D sim = board.copy();
            sim.applyMove(candidate);
            if (!isInCheck(sim, piece.getColor())) {
                legal.add(candidate);
            }
        }
        return legal;
    }

    /**
     * Returns every legal move available to {@code color} across all three board levels.
     */
    public List<Move> getAllLegalMoves(Board3D board, PieceColor color) {
        List<Move> allMoves = new ArrayList<Move>();
        for (Position3D pos : board.getPiecePositions(color)) {
            allMoves.addAll(getLegalMovesFrom(board, pos));
        }
        return allMoves;
    }

    /**
     * Returns true if {@code color}'s King is currently attacked by any opposing piece in 3D.
     * If {@code color} has no King on the board (e.g., isolated tutorial drills), returns false.
     */
    public boolean isInCheck(Board3D board, PieceColor color) {
        Position3D kingPos = board.findKing(color);
        if (kingPos == null) {
            return false;
        }
        return isSquareAttacked(board, kingPos, color.opposite());
    }

    /**
     * Evaluates the overall status (IN_PROGRESS, CHECK, CHECKMATE, or STALEMATE)
     * for the side whose turn it is ({@code sideToMove}).
     */
    public GameStatus evaluateStatus(Board3D board, PieceColor sideToMove) {
        boolean inCheck = isInCheck(board, sideToMove);
        boolean hasAnyLegalMove = hasAnyLegalMove(board, sideToMove);

        if (!hasAnyLegalMove) {
            return inCheck ? GameStatus.CHECKMATE : GameStatus.STALEMATE;
        }
        return inCheck ? GameStatus.CHECK : GameStatus.IN_PROGRESS;
    }

    /**
     * Short-circuit check for whether {@code color} has at least one legal move.
     */
    public boolean hasAnyLegalMove(Board3D board, PieceColor color) {
        for (Position3D pos : board.getPiecePositions(color)) {
            if (!getLegalMovesFrom(board, pos).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Determines whether {@code target} is attacked by at least one piece of {@code attackerColor}.
     * Uses reverse ray/offset scanning for fast, recursion-free evaluation.
     */
    public boolean isSquareAttacked(Board3D board, Position3D target, PieceColor attackerColor) {
        // 1. Rook & Queen orthogonal 3D rays (6 directions)
        for (int[] dir : ROOK_DIRECTIONS) {
            if (rayHitsAttacker(board, target, dir, attackerColor, PieceType.ROOK, PieceType.QUEEN)) {
                return true;
            }
        }

        // 2. Bishop & Queen diagonal 3D rays (20 directions)
        for (int[] dir : BISHOP_DIRECTIONS) {
            if (rayHitsAttacker(board, target, dir, attackerColor, PieceType.BISHOP, PieceType.QUEEN)) {
                return true;
            }
        }

        // 3. Knight 3D L-jumps (24 offsets)
        for (int[] off : KNIGHT_OFFSETS) {
            Position3D p = target.offset(off[0], off[1], off[2]);
            if (p.isValid()) {
                Piece piece = board.getPiece(p);
                if (piece != null && piece.getColor() == attackerColor && piece.getType() == PieceType.KNIGHT) {
                    return true;
                }
            }
        }

        // 4. King adjacent 3D squares (26 directions)
        for (int[] dir : ALL_26_DIRECTIONS) {
            Position3D p = target.offset(dir[0], dir[1], dir[2]);
            if (p.isValid()) {
                Piece piece = board.getPiece(p);
                if (piece != null && piece.getColor() == attackerColor && piece.getType() == PieceType.KING) {
                    return true;
                }
            }
        }

        // 5. Pawn diagonal attacks (same level, vertical-file diagonal, and 3D space diagonal)
        int dir = attackerColor.getForwardDirection();
        int[][] pawnSourceOffsets = {
                {   0, -dir, -1}, {   0, -dir,  1},
                {-dir,    0, -1}, {-dir,    0,  1},
                {-dir, -dir, -1}, {-dir, -dir,  1}
        };
        for (int[] off : pawnSourceOffsets) {
            Position3D p = target.offset(off[0], off[1], off[2]);
            if (p.isValid()) {
                Piece piece = board.getPiece(p);
                if (piece != null && piece.getColor() == attackerColor && piece.getType() == PieceType.PAWN) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean rayHitsAttacker(Board3D board, Position3D origin, int[] dir,
                                    PieceColor attackerColor, PieceType primary, PieceType secondary) {
        int l = origin.getLevel() + dir[0];
        int r = origin.getRow() + dir[1];
        int c = origin.getCol() + dir[2];

        while (l >= 0 && l < Position3D.LEVELS
                && r >= 0 && r < Position3D.ROWS
                && c >= 0 && c < Position3D.COLS) {
            Piece piece = board.getPiece(l, r, c);
            if (piece != null) {
                return piece.getColor() == attackerColor
                        && (piece.getType() == primary || piece.getType() == secondary);
            }
            l += dir[0];
            r += dir[1];
            c += dir[2];
        }
        return false;
    }

    private List<Move> generatePseudoLegalMoves(Board3D board, Position3D from, Piece piece) {
        List<Move> moves = new ArrayList<Move>();
        switch (piece.getType()) {
            case ROOK:
                addSlidingMoves(board, from, piece, ROOK_DIRECTIONS, moves);
                break;
            case BISHOP:
                addSlidingMoves(board, from, piece, BISHOP_DIRECTIONS, moves);
                break;
            case QUEEN:
                addSlidingMoves(board, from, piece, ALL_26_DIRECTIONS, moves);
                break;
            case KNIGHT:
                addStepMoves(board, from, piece, KNIGHT_OFFSETS, moves);
                break;
            case KING:
                addStepMoves(board, from, piece, ALL_26_DIRECTIONS, moves);
                addCastlingMoves(board, from, piece, moves);
                break;
            case PAWN:
                addPawnMoves(board, from, piece, moves);
                break;
        }
        return moves;
    }

    private void addSlidingMoves(Board3D board, Position3D from, Piece piece,
                                 int[][] directions, List<Move> moves) {
        for (int[] dir : directions) {
            int l = from.getLevel() + dir[0];
            int r = from.getRow() + dir[1];
            int c = from.getCol() + dir[2];

            while (l >= 0 && l < Position3D.LEVELS
                    && r >= 0 && r < Position3D.ROWS
                    && c >= 0 && c < Position3D.COLS) {
                Position3D to = new Position3D(l, r, c);
                Piece target = board.getPiece(to);
                if (target == null) {
                    moves.add(new Move(from, to, piece, null));
                } else {
                    if (target.getColor() != piece.getColor()) {
                        moves.add(new Move(from, to, piece, target));
                    }
                    // Blocked by any piece (friendly or enemy)
                    break;
                }
                l += dir[0];
                r += dir[1];
                c += dir[2];
            }
        }
    }

    private void addStepMoves(Board3D board, Position3D from, Piece piece,
                              int[][] offsets, List<Move> moves) {
        for (int[] off : offsets) {
            Position3D to = from.offset(off[0], off[1], off[2]);
            if (!to.isValid()) {
                continue;
            }
            Piece target = board.getPiece(to);
            if (target == null) {
                moves.add(new Move(from, to, piece, null));
            } else if (target.getColor() != piece.getColor()) {
                moves.add(new Move(from, to, piece, target));
            }
        }
    }

    private void addCastlingMoves(Board3D board, Position3D from, Piece king, List<Move> moves) {
        PieceColor color = king.getColor();
        if (king.hasMoved()
                || from.getLevel() != color.getHomeLevel()
                || from.getRow() != color.getHomeBackRow()
                || from.getCol() != 4) {
            return;
        }
        if (isSquareAttacked(board, from, color.opposite())) {
            return;
        }

        int level = from.getLevel();
        int row = from.getRow();
        PieceColor enemy = color.opposite();

        // Kingside castling (cols 5, 6 empty; rook at col 7)
        Position3D ksRookPos = new Position3D(level, row, 7);
        Piece ksRook = board.getPiece(ksRookPos);
        if (ksRook != null && ksRook.getColor() == color
                && ksRook.getType() == PieceType.ROOK && !ksRook.hasMoved()) {
            Position3D fSq = new Position3D(level, row, 5);
            Position3D gSq = new Position3D(level, row, 6);
            if (board.isEmpty(fSq) && board.isEmpty(gSq)
                    && !isSquareAttacked(board, fSq, enemy)
                    && !isSquareAttacked(board, gSq, enemy)) {
                moves.add(new Move(from, gSq, king, null, null, true, false));
            }
        }

        // Queenside castling (cols 1, 2, 3 empty; rook at col 0)
        Position3D qsRookPos = new Position3D(level, row, 0);
        Piece qsRook = board.getPiece(qsRookPos);
        if (qsRook != null && qsRook.getColor() == color
                && qsRook.getType() == PieceType.ROOK && !qsRook.hasMoved()) {
            Position3D bSq = new Position3D(level, row, 1);
            Position3D cSq = new Position3D(level, row, 2);
            Position3D dSq = new Position3D(level, row, 3);
            if (board.isEmpty(bSq) && board.isEmpty(cSq) && board.isEmpty(dSq)
                    && !isSquareAttacked(board, dSq, enemy)
                    && !isSquareAttacked(board, cSq, enemy)) {
                moves.add(new Move(from, cSq, king, null, null, true, false));
            }
        }
    }

    private void addPawnMoves(Board3D board, Position3D from, Piece pawn, List<Move> moves) {
        PieceColor color = pawn.getColor();
        int dir = color.getForwardDirection();

        // 1. Forward 1 rank on same level
        Position3D forwardOne = from.offset(0, dir, 0);
        if (forwardOne.isValid() && board.isEmpty(forwardOne)) {
            addPawnMoveWithPromotionCheck(from, forwardOne, pawn, null, false, moves);

            // 2. Double-step forward from starting level & starting pawn rank
            if (from.getLevel() == color.getHomeLevel() && from.getRow() == color.getPawnStartRow()) {
                Position3D forwardTwo = from.offset(0, 2 * dir, 0);
                if (forwardTwo.isValid() && board.isEmpty(forwardTwo)) {
                    moves.add(new Move(from, forwardTwo, pawn, null));
                }
            }
        }

        // 3. Climb / descend 1 level vertically toward opponent's home level (non-capturing)
        Position3D levelStep = from.offset(dir, 0, 0);
        if (levelStep.isValid() && board.isEmpty(levelStep)) {
            addPawnMoveWithPromotionCheck(from, levelStep, pawn, null, false, moves);
        }

        // 4. Diagonal captures: same level, 1 level forward along file, and true 3D diagonal
        int[][] captureOffsets = {
                {  0, dir, -1}, {  0, dir,  1},
                {dir,   0, -1}, {dir,   0,  1},
                {dir, dir, -1}, {dir, dir,  1}
        };
        for (int[] off : captureOffsets) {
            Position3D to = from.offset(off[0], off[1], off[2]);
            if (!to.isValid()) {
                continue;
            }
            Piece target = board.getPiece(to);
            if (target != null && target.getColor() != color) {
                addPawnMoveWithPromotionCheck(from, to, pawn, target, false, moves);
            }
        }

        // 5. En passant capture on same level
        Position3D epTarget = board.getEnPassantTarget();
        if (epTarget != null && epTarget.getLevel() == from.getLevel()
                && epTarget.getRow() == from.getRow() + dir
                && Math.abs(epTarget.getCol() - from.getCol()) == 1) {
            Position3D capturedPawnPos = new Position3D(from.getLevel(), from.getRow(), epTarget.getCol());
            Piece epPawn = board.getPiece(capturedPawnPos);
            if (epPawn != null && epPawn.getColor() != color && epPawn.getType() == PieceType.PAWN) {
                moves.add(new Move(from, epTarget, pawn, epPawn, null, false, true));
            }
        }
    }

    private void addPawnMoveWithPromotionCheck(Position3D from, Position3D to, Piece pawn,
                                               Piece captured, boolean enPassant, List<Move> moves) {
        PieceColor color = pawn.getColor();
        boolean promotes = (to.getLevel() == color.getPromotionLevel()
                && to.getRow() == color.getPromotionRow());
        if (promotes) {
            for (PieceType promoType : PROMOTION_CHOICES) {
                moves.add(new Move(from, to, pawn, captured, promoType, false, enPassant));
            }
        } else {
            moves.add(new Move(from, to, pawn, captured, null, false, enPassant));
        }
    }
}
