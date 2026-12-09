package com.chess3d.ui;

import com.chess3d.model.Board3D;
import com.chess3d.model.Move;
import com.chess3d.model.Position3D;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Immutable visual state snapshot shared by both {@link Board3DView} and {@link Board2DView}
 * so that 3D, 2D, and Split views stay 100% synchronized at every moment mid-game.
 */
public final class RenderState {

    /** Callback invoked whenever the player clicks a square or piece on either the 3D or 2D board. */
    public interface SquareClickHandler {
        void onSquareClicked(Position3D position);
    }

    private final Board3D board;
    private final Position3D selectedSquare;
    private final Set<Position3D> legalQuietMoves;
    private final Set<Position3D> legalCaptureMoves;
    private final Move lastMove;
    private final Position3D checkedKingSquare;
    private final Set<Position3D> tutorialHintSquares;
    private final Position3D tutorialTargetSquare;

    public RenderState(Board3D board,
                       Position3D selectedSquare,
                       Set<Position3D> legalQuietMoves,
                       Set<Position3D> legalCaptureMoves,
                       Move lastMove,
                       Position3D checkedKingSquare,
                       Set<Position3D> tutorialHintSquares,
                       Position3D tutorialTargetSquare) {
        this.board = board;
        this.selectedSquare = selectedSquare;
        this.legalQuietMoves = Collections.unmodifiableSet(new HashSet<Position3D>(legalQuietMoves));
        this.legalCaptureMoves = Collections.unmodifiableSet(new HashSet<Position3D>(legalCaptureMoves));
        this.lastMove = lastMove;
        this.checkedKingSquare = checkedKingSquare;
        this.tutorialHintSquares = Collections.unmodifiableSet(new HashSet<Position3D>(tutorialHintSquares));
        this.tutorialTargetSquare = tutorialTargetSquare;
    }

    public Board3D getBoard() { return board; }
    public Position3D getSelectedSquare() { return selectedSquare; }
    public Set<Position3D> getLegalQuietMoves() { return legalQuietMoves; }
    public Set<Position3D> getLegalCaptureMoves() { return legalCaptureMoves; }
    public Move getLastMove() { return lastMove; }
    public Position3D getCheckedKingSquare() { return checkedKingSquare; }
    public Set<Position3D> getTutorialHintSquares() { return tutorialHintSquares; }
    public Position3D getTutorialTargetSquare() { return tutorialTargetSquare; }
}
