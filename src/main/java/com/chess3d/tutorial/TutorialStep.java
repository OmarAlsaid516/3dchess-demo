package com.chess3d.tutorial;

import com.chess3d.model.Board3D;
import com.chess3d.model.PieceColor;
import com.chess3d.model.Position3D;

import java.util.Collections;
import java.util.List;

/**
 * Immutable definition of a single step in the interactive 3D Chess tutorial.
 */
public class TutorialStep {

    /** Type of interactive completion goal for this tutorial lesson. */
    public enum GoalType {
        /** Player must rotate and zoom the 3D camera. */
        CAMERA_NAVIGATE,
        /** Player must toggle between 3D View and 2D View. */
        TOGGLE_VIEW,
        /** Player must move a piece to a specific target square. */
        REACH_TARGET_SQUARE,
        /** Player must deliver a legal 3D checkmate. */
        DELIVER_CHECKMATE
    }

    /** Factory interface that populates a Board3D for a given tutorial step. */
    public interface BoardSetup {
        void configure(Board3D board);
    }

    private final int index;
    private final String title;
    private final String explanation;
    private final String objective;
    private final String hintText;
    private final GoalType goalType;
    private final BoardSetup boardSetup;
    private final PieceColor startingTurn;
    private final Position3D focusPiece;
    private final Position3D targetSquare;
    private final List<Position3D> highlightSquares;

    public TutorialStep(int index,
                        String title,
                        String explanation,
                        String objective,
                        String hintText,
                        GoalType goalType,
                        BoardSetup boardSetup,
                        PieceColor startingTurn,
                        Position3D focusPiece,
                        Position3D targetSquare,
                        List<Position3D> highlightSquares) {
        this.index = index;
        this.title = title;
        this.explanation = explanation;
        this.objective = objective;
        this.hintText = hintText;
        this.goalType = goalType;
        this.boardSetup = boardSetup;
        this.startingTurn = startingTurn;
        this.focusPiece = focusPiece;
        this.targetSquare = targetSquare;
        this.highlightSquares = (highlightSquares == null)
                ? Collections.<Position3D>emptyList()
                : Collections.unmodifiableList(highlightSquares);
    }

    public int getIndex() { return index; }
    public String getTitle() { return title; }
    public String getExplanation() { return explanation; }
    public String getObjective() { return objective; }
    public String getHintText() { return hintText; }
    public GoalType getGoalType() { return goalType; }
    public PieceColor getStartingTurn() { return startingTurn; }
    public Position3D getFocusPiece() { return focusPiece; }
    public Position3D getTargetSquare() { return targetSquare; }
    public List<Position3D> getHighlightSquares() { return highlightSquares; }

    public Board3D createBoard() {
        Board3D board = new Board3D();
        boardSetup.configure(board);
        return board;
    }
}
