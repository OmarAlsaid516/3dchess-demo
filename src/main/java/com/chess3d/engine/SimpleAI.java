package com.chess3d.engine;

import com.chess3d.model.Board3D;
import com.chess3d.model.Move;
import com.chess3d.model.Piece;
import com.chess3d.model.PieceColor;
import com.chess3d.model.PieceType;
import com.chess3d.model.Position3D;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Lightweight 3D chess opponent using alpha-beta minimax search (depth 2) with
 * material evaluation, 3D center control, and checkmate detection.
 * Used when the player enables the optional "vs AI (Black)" mode.
 */
public class SimpleAI {

    private final MoveValidator validator = new MoveValidator();
    private final Random random = new Random();

    /**
     * Computes a strong, fast move for {@code aiColor} on the current board.
     */
    public Move chooseBestMove(Board3D board, PieceColor aiColor) {
        List<Move> legalMoves = validator.getAllLegalMoves(board, aiColor);
        if (legalMoves.isEmpty()) {
            return null;
        }

        // Order captures first to maximize alpha-beta cutoffs
        orderMoves(legalMoves);

        Move bestMove = legalMoves.get(0);
        int bestScore = Integer.MIN_VALUE;
        int alpha = Integer.MIN_VALUE + 1;
        int beta = Integer.MAX_VALUE;

        for (Move move : legalMoves) {
            Board3D next = board.copy();
            next.applyMove(move);

            // Immediate checkmate wins instantly
            if (validator.evaluateStatus(next, aiColor.opposite()) == com.chess3d.model.GameStatus.CHECKMATE) {
                return move;
            }

            int score = -negamax(next, 1, -beta, -alpha, aiColor.opposite());
            // Tiny random jitter among equal moves for variety
            score += random.nextInt(5);

            if (score > bestScore) {
                bestScore = score;
                bestMove = move;
            }
            if (score > alpha) {
                alpha = score;
            }
        }
        return bestMove;
    }

    private int negamax(Board3D board, int depth, int alpha, int beta, PieceColor side) {
        List<Move> moves = validator.getAllLegalMoves(board, side);
        if (moves.isEmpty()) {
            if (validator.isInCheck(board, side)) {
                return -50000 - depth;
            }
            return 0; // Stalemate
        }
        if (depth == 0) {
            return evaluate(board, side);
        }

        orderMoves(moves);
        int best = Integer.MIN_VALUE + 1;
        for (Move move : moves) {
            Board3D next = board.copy();
            next.applyMove(move);
            int score = -negamax(next, depth - 1, -beta, -alpha, side.opposite());
            if (score > best) {
                best = score;
            }
            if (score > alpha) {
                alpha = score;
            }
            if (alpha >= beta) {
                break;
            }
        }
        return best;
    }

    private void orderMoves(List<Move> moves) {
        Collections.sort(moves, new Comparator<Move>() {
            @Override
            public int compare(Move a, Move b) {
                int scoreA = a.isCapture() ? a.getCapturedPiece().getType().getMaterialValue() : 0;
                int scoreB = b.isCapture() ? b.getCapturedPiece().getType().getMaterialValue() : 0;
                return Integer.compare(scoreB, scoreA);
            }
        });
    }

    private int evaluate(Board3D board, PieceColor perspective) {
        int score = 0;
        for (int l = 0; l < Position3D.LEVELS; l++) {
            for (int r = 0; r < Position3D.ROWS; r++) {
                for (int c = 0; c < Position3D.COLS; c++) {
                    Piece p = board.getPiece(l, r, c);
                    if (p == null) {
                        continue;
                    }
                    int val = p.getType().getMaterialValue();

                    // Reward controlling the central Middle level (L2) and central 4x4 squares
                    if (l == 1) {
                        val += 15;
                    }
                    if (r >= 2 && r <= 5 && c >= 2 && c <= 5) {
                        val += 12;
                    }
                    // Reward pawn advancement across ranks and levels
                    if (p.getType() == PieceType.PAWN) {
                        int progress = (p.getColor() == PieceColor.WHITE) ? (r + l * 2) : ((7 - r) + (2 - l) * 2);
                        val += progress * 6;
                    }

                    score += (p.getColor() == perspective) ? val : -val;
                }
            }
        }
        return score;
    }
}
