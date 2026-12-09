package com.chess3d.engine;

import com.chess3d.model.Board3D;
import com.chess3d.model.GameStatus;
import com.chess3d.model.Move;
import com.chess3d.model.Piece;
import com.chess3d.model.PieceColor;
import com.chess3d.model.PieceType;
import com.chess3d.model.Position3D;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * Coordinates game state for 3D Chess: turn tracking, move execution,
 * undo history, captured piece tracking, status updates, and UI change listeners.
 */
public class GameEngine {

    /** Listener notified whenever the game state changes (move executed, undo, reset, custom setup). */
    public interface GameListener {
        void onGameStateChanged();
    }

    /** Immutable record of a completed move for the move log. */
    public static final class MoveRecord {
        private final int moveNumber;
        private final PieceColor color;
        private final Move move;
        private final String notation;

        public MoveRecord(int moveNumber, PieceColor color, Move move, String notation) {
            this.moveNumber = moveNumber;
            this.color = color;
            this.move = move;
            this.notation = notation;
        }

        public int getMoveNumber() { return moveNumber; }
        public PieceColor getColor() { return color; }
        public Move getMove() { return move; }
        public String getNotation() { return notation; }

        @Override
        public String toString() {
            String prefix = (color == PieceColor.WHITE) ? (moveNumber + ". ") : (moveNumber + "... ");
            return prefix + notation;
        }
    }

    private static final class Snapshot {
        final Board3D board;
        final PieceColor currentTurn;
        final GameStatus status;
        final Move lastMove;
        final List<Piece> capturedByWhite;
        final List<Piece> capturedByBlack;

        Snapshot(Board3D board, PieceColor currentTurn, GameStatus status, Move lastMove,
                 List<Piece> capturedByWhite, List<Piece> capturedByBlack) {
            this.board = board;
            this.currentTurn = currentTurn;
            this.status = status;
            this.lastMove = lastMove;
            this.capturedByWhite = capturedByWhite;
            this.capturedByBlack = capturedByBlack;
        }
    }

    private Board3D board;
    private final MoveValidator validator;
    private PieceColor currentTurn;
    private GameStatus status;
    private Move lastMove;
    private final List<MoveRecord> moveHistory;
    private final List<Piece> capturedByWhite;
    private final List<Piece> capturedByBlack;
    private final Deque<Snapshot> undoStack;
    private final List<GameListener> listeners;

    public GameEngine() {
        this.board = new Board3D();
        this.validator = new MoveValidator();
        this.moveHistory = new ArrayList<MoveRecord>();
        this.capturedByWhite = new ArrayList<Piece>();
        this.capturedByBlack = new ArrayList<Piece>();
        this.undoStack = new ArrayDeque<Snapshot>();
        this.listeners = new ArrayList<GameListener>();
        resetStandardGame();
    }

    /**
     * Resets the board to the standard Millennium 3D Chess starting layout.
     */
    public void resetStandardGame() {
        this.board = new Board3D();
        this.board.setupStandardGame();
        this.currentTurn = PieceColor.WHITE;
        this.lastMove = null;
        this.moveHistory.clear();
        this.capturedByWhite.clear();
        this.capturedByBlack.clear();
        this.undoStack.clear();
        this.status = validator.evaluateStatus(board, currentTurn);
        notifyListeners();
    }

    /**
     * Loads a custom board state (used by the interactive tutorial and automated tests).
     */
    public void loadCustomPosition(Board3D customBoard, PieceColor sideToMove) {
        this.board = customBoard.copy();
        this.currentTurn = sideToMove;
        this.lastMove = null;
        this.moveHistory.clear();
        this.capturedByWhite.clear();
        this.capturedByBlack.clear();
        this.undoStack.clear();
        this.status = validator.evaluateStatus(board, currentTurn);
        notifyListeners();
    }

    public Board3D getBoard() {
        return board;
    }

    public MoveValidator getValidator() {
        return validator;
    }

    public PieceColor getCurrentTurn() {
        return currentTurn;
    }

    public GameStatus getStatus() {
        return status;
    }

    public boolean isGameOver() {
        return status == GameStatus.CHECKMATE || status == GameStatus.STALEMATE;
    }

    public Move getLastMove() {
        return lastMove;
    }

    public List<MoveRecord> getMoveHistory() {
        return Collections.unmodifiableList(moveHistory);
    }

    public List<Piece> getCapturedByWhite() {
        return Collections.unmodifiableList(capturedByWhite);
    }

    public List<Piece> getCapturedByBlack() {
        return Collections.unmodifiableList(capturedByBlack);
    }

    /**
     * Returns all legal moves for the piece at {@code from}, provided it belongs to the active turn.
     */
    public List<Move> getLegalMovesForCurrentPlayer(Position3D from) {
        if (isGameOver()) {
            return Collections.emptyList();
        }
        Piece piece = board.getPiece(from);
        if (piece == null || piece.getColor() != currentTurn) {
            return Collections.emptyList();
        }
        return validator.getLegalMovesFrom(board, from);
    }

    /**
     * Finds all legal moves from {@code from} to {@code to}.
     * Normally returns 0 or 1 move; returns 4 moves when a pawn reaches its promotion rank.
     */
    public List<Move> findMatchingLegalMoves(Position3D from, Position3D to) {
        List<Move> matches = new ArrayList<Move>();
        for (Move move : getLegalMovesForCurrentPlayer(from)) {
            if (move.getTo().equals(to)) {
                matches.add(move);
            }
        }
        return matches;
    }

    /**
     * Validates and executes a move by coordinates (with optional promotion type).
     *
     * @return the executed {@link Move}, or {@code null} if the move is illegal
     */
    public Move tryMove(Position3D from, Position3D to, PieceType promotionChoice) {
        List<Move> matches = findMatchingLegalMoves(from, to);
        if (matches.isEmpty()) {
            return null;
        }
        Move selected = null;
        if (matches.size() == 1) {
            selected = matches.get(0);
        } else {
            PieceType wanted = (promotionChoice != null) ? promotionChoice : PieceType.QUEEN;
            for (Move m : matches) {
                if (m.getPromotionType() == wanted) {
                    selected = m;
                    break;
                }
            }
            if (selected == null) {
                selected = matches.get(0);
            }
        }
        executeValidatedMove(selected);
        return selected;
    }

    /**
     * Validates and executes a specific {@link Move} instance.
     */
    public boolean executeMove(Move candidate) {
        if (candidate == null || isGameOver()) {
            return false;
        }
        List<Move> legal = getLegalMovesForCurrentPlayer(candidate.getFrom());
        for (Move m : legal) {
            if (m.equals(candidate)) {
                executeValidatedMove(m);
                return true;
            }
        }
        return false;
    }

    private void executeValidatedMove(Move move) {
        // Save snapshot for Undo
        undoStack.push(new Snapshot(
                board.copy(),
                currentTurn,
                status,
                lastMove,
                new ArrayList<Piece>(capturedByWhite),
                new ArrayList<Piece>(capturedByBlack)
        ));

        PieceColor moverColor = currentTurn;
        if (move.isCapture()) {
            if (moverColor == PieceColor.WHITE) {
                capturedByWhite.add(move.getCapturedPiece().copy());
            } else {
                capturedByBlack.add(move.getCapturedPiece().copy());
            }
        }

        board.applyMove(move);
        lastMove = move;
        currentTurn = currentTurn.opposite();
        status = validator.evaluateStatus(board, currentTurn);

        boolean givesCheckmate = (status == GameStatus.CHECKMATE);
        boolean givesCheck = (status == GameStatus.CHECK);
        int fullMoveNumber = (moveHistory.size() / 2) + 1;
        String notation = move.toNotation(givesCheck, givesCheckmate);
        moveHistory.add(new MoveRecord(fullMoveNumber, moverColor, move, notation));

        notifyListeners();
    }

    /**
     * Reverts the most recent move, restoring board state, turn, captured pieces, and status.
     */
    public boolean undoLastMove() {
        if (undoStack.isEmpty()) {
            return false;
        }
        Snapshot prev = undoStack.pop();
        this.board = prev.board;
        this.currentTurn = prev.currentTurn;
        this.status = prev.status;
        this.lastMove = prev.lastMove;
        this.capturedByWhite.clear();
        this.capturedByWhite.addAll(prev.capturedByWhite);
        this.capturedByBlack.clear();
        this.capturedByBlack.addAll(prev.capturedByBlack);
        if (!moveHistory.isEmpty()) {
            moveHistory.remove(moveHistory.size() - 1);
        }
        notifyListeners();
        return true;
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    /**
     * Returns a concise human-readable status message for the HUD.
     */
    public String getStatusText() {
        switch (status) {
            case CHECKMATE:
                return "Checkmate! " + currentTurn.opposite().getDisplayName() + " wins!";
            case STALEMATE:
                return "Stalemate! The game is a draw.";
            case CHECK:
                return currentTurn.getDisplayName() + " is in CHECK!";
            case IN_PROGRESS:
            default:
                return currentTurn.getDisplayName() + " to move";
        }
    }

    public void addListener(GameListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(GameListener listener) {
        listeners.remove(listener);
    }

    private void notifyListeners() {
        for (GameListener listener : listeners) {
            listener.onGameStateChanged();
        }
    }
}
