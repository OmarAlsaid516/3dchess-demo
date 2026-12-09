package com.chess3d.tutorial;

import com.chess3d.engine.GameEngine;
import com.chess3d.model.Board3D;
import com.chess3d.model.GameStatus;
import com.chess3d.model.Move;
import com.chess3d.model.Piece;
import com.chess3d.model.PieceColor;
import com.chess3d.model.PieceType;
import com.chess3d.model.Position3D;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Manages the interactive, step-by-step 3D Chess tutorial tailored for players
 * who already know standard 2D chess.
 *
 * <p>Covers:
 * <ol>
 *   <li>Navigating the 3D camera (orbit &amp; zoom) on the 3-level stacked board</li>
 *   <li>Toggling between 3D View and 2D Top-Down View mid-game</li>
 *   <li>Vertical Rook movement between levels</li>
 *   <li>3D Bishop diagonals (planar &amp; true space diagonals)</li>
 *   <li>3D Knight jumps across levels over obstacles</li>
 *   <li>Interactive 3D Checkmate-in-1 puzzle</li>
 * </ol>
 */
public class TutorialManager {

    /** Listener notified whenever tutorial state, step, or feedback changes. */
    public interface TutorialListener {
        void onTutorialUpdated();
    }

    private final GameEngine engine;
    private final List<TutorialStep> steps;
    private final List<TutorialListener> listeners;

    private boolean active;
    private int currentStepIndex;
    private boolean currentStepCompleted;
    private boolean hintVisible;
    private String feedbackMessage;

    // Sub-goals tracked during Step 1 (Camera) and Step 2 (View Toggle)
    private boolean hasRotatedCamera;
    private boolean hasZoomedCamera;
    private boolean hasOpened2DView;
    private boolean hasReturnedTo3DView;

    public TutorialManager(GameEngine engine) {
        this.engine = engine;
        this.steps = Collections.unmodifiableList(buildSteps());
        this.listeners = new ArrayList<TutorialListener>();
        this.active = false;
        this.currentStepIndex = 0;
        this.feedbackMessage = "";
    }

    private List<TutorialStep> buildSteps() {
        List<TutorialStep> list = new ArrayList<TutorialStep>();

        // STEP 1: Welcome & 3D Camera Navigation
        list.add(new TutorialStep(
                0,
                "1. Welcome & 3D Camera Navigation",
                "Welcome to Millennium 3D Chess! Instead of one 8\u00D78 board, play spans three stacked levels:\n"
                        + "\u2022 Bottom (L1): White's home army (ranks 1\u20132)\n"
                        + "\u2022 Middle (L2): Open 3D battleground\n"
                        + "\u2022 Top (L3): Black's home army (ranks 7\u20138)\n\n"
                        + "Squares use 3D notation like 1e4 (Level 1, e4) or 3e8 (Level 3, e8).",
                "Drag on the 3D board to ORBIT the camera, and scroll your mouse wheel to ZOOM.",
                "Hold and drag anywhere on the 3D viewport to spin the boards, then scroll the wheel up or down.",
                TutorialStep.GoalType.CAMERA_NAVIGATE,
                new TutorialStep.BoardSetup() {
                    @Override
                    public void configure(Board3D board) {
                        board.setupStandardGame();
                    }
                },
                PieceColor.WHITE,
                null,
                null,
                null
        ));

        // STEP 2: Toggling Between 3D and 2D Views
        list.add(new TutorialStep(
                1,
                "2. Switching Between 3D & 2D Views",
                "3D perspective gives you spatial intuition, while 2D View lays all three levels out "
                        + "side-by-side from directly overhead \u2014 ideal for spotting hidden vertical pins "
                        + "and multi-level forks.\n\n"
                        + "You can switch between 3D, 2D, and Split View at ANY point mid-game without losing progress.",
                "Click '2D View' in the top bar to inspect all three boards flat, then switch back to '3D View'.",
                "Look at the top toolbar: click the '2D View' toggle button, then click '3D View' (or 'Split View').",
                TutorialStep.GoalType.TOGGLE_VIEW,
                new TutorialStep.BoardSetup() {
                    @Override
                    public void configure(Board3D board) {
                        board.setupStandardGame();
                    }
                },
                PieceColor.WHITE,
                null,
                null,
                null
        ));

        // STEP 3: The Vertical Rook
        list.add(new TutorialStep(
                2,
                "3. The Vertical Rook",
                "In 2D chess, a Rook slides along ranks and files (4 directions). "
                        + "In 3D chess, it gains a third orthogonal axis: straight UP and DOWN through levels!\n\n"
                        + "From Bottom 1d4, your White Rook can rise to Middle 2d4 or punch all the way up to Top 3d4 "
                        + "\u2014 unless a piece on 2d4 blocks its vertical column.",
                "Select your White Rook on Bottom 1d4 and capture the Black Pawn directly above it on Top 3d4.",
                "Click the White Rook on 1d4 (Bottom). Notice the green/red highlights climbing straight up to 2d4 and 3d4. Click 3d4!",
                TutorialStep.GoalType.REACH_TARGET_SQUARE,
                new TutorialStep.BoardSetup() {
                    @Override
                    public void configure(Board3D board) {
                        board.clear();
                        board.setPiece(Position3D.fromAlgebraic("1d4"), new Piece(PieceType.ROOK, PieceColor.WHITE, true));
                        board.setPiece(Position3D.fromAlgebraic("3d4"), new Piece(PieceType.PAWN, PieceColor.BLACK, true));
                        // Add a flanking blocker on 2e4 just to give 3D depth reference
                        board.setPiece(Position3D.fromAlgebraic("2e4"), new Piece(PieceType.PAWN, PieceColor.WHITE, true));
                    }
                },
                PieceColor.WHITE,
                Position3D.fromAlgebraic("1d4"),
                Position3D.fromAlgebraic("3d4"),
                Arrays.asList(
                        Position3D.fromAlgebraic("1d4"),
                        Position3D.fromAlgebraic("2d4"),
                        Position3D.fromAlgebraic("3d4")
                )
        ));

        // STEP 4: 3D Bishop Diagonals
        list.add(new TutorialStep(
                3,
                "4. 3D Bishop Diagonals",
                "A 3D Bishop keeps its classic 2D diagonals and adds two powerful cross-level diagonals:\n"
                        + "\u2022 Planar diagonals: +1 level & +1 rank (or +1 file) per step\n"
                        + "\u2022 True 3D space diagonals: +1 level, +1 rank, AND +1 file per step!\n\n"
                        + "From Bottom 1c1, stepping (+1, +1, +1) passes through Middle 2d2 and strikes Top 3e3.",
                "Select your White Bishop on Bottom 1c1 and capture the Black Rook on Top 3e3 via the 3D space diagonal.",
                "Click the White Bishop at 1c1. Follow the glowing diagonal through 2d2 up to the Black Rook at 3e3 and capture it!",
                TutorialStep.GoalType.REACH_TARGET_SQUARE,
                new TutorialStep.BoardSetup() {
                    @Override
                    public void configure(Board3D board) {
                        board.clear();
                        board.setPiece(Position3D.fromAlgebraic("1c1"), new Piece(PieceType.BISHOP, PieceColor.WHITE, true));
                        board.setPiece(Position3D.fromAlgebraic("3e3"), new Piece(PieceType.ROOK, PieceColor.BLACK, true));
                        board.setPiece(Position3D.fromAlgebraic("2c2"), new Piece(PieceType.PAWN, PieceColor.WHITE, true));
                    }
                },
                PieceColor.WHITE,
                Position3D.fromAlgebraic("1c1"),
                Position3D.fromAlgebraic("3e3"),
                Arrays.asList(
                        Position3D.fromAlgebraic("1c1"),
                        Position3D.fromAlgebraic("2d2"),
                        Position3D.fromAlgebraic("3e3")
                )
        ));

        // STEP 5: 3D Knight Jumps
        list.add(new TutorialStep(
                4,
                "5. 3D Knight Jumps",
                "Just like in 2D chess, a Knight leaps in an L-shape (2 in one axis, 1 in another, 0 in the third) "
                        + "and jumps cleanly OVER all blocking pieces!\n\n"
                        + "In 3D, those axes include levels! A Knight on Bottom 1e4 can leap:\n"
                        + "\u2022 +1 level & 2 squares horizontally (e.g., 2e6 or 2g4)\n"
                        + "\u2022 +2 levels (Bottom straight to Top!) & 1 square horizontally (e.g., 3e5 or 3f4).",
                "Leap with your boxed-in White Knight from Bottom 1e4 straight to Top 3e5 to capture the Black Queen!",
                "Click the White Knight at 1e4. Even though friendly pawns surround it on L1 and L2, it leaps (+2 levels, +1 rank) directly to 3e5!",
                TutorialStep.GoalType.REACH_TARGET_SQUARE,
                new TutorialStep.BoardSetup() {
                    @Override
                    public void configure(Board3D board) {
                        board.clear();
                        board.setPiece(Position3D.fromAlgebraic("1e4"), new Piece(PieceType.KNIGHT, PieceColor.WHITE, true));
                        // Surround Knight with friendly pawns to illustrate 3D jumping over obstacles
                        board.setPiece(Position3D.fromAlgebraic("1e5"), new Piece(PieceType.PAWN, PieceColor.WHITE, true));
                        board.setPiece(Position3D.fromAlgebraic("2e4"), new Piece(PieceType.PAWN, PieceColor.WHITE, true));
                        board.setPiece(Position3D.fromAlgebraic("2e5"), new Piece(PieceType.PAWN, PieceColor.WHITE, true));
                        board.setPiece(Position3D.fromAlgebraic("3e5"), new Piece(PieceType.QUEEN, PieceColor.BLACK, true));
                    }
                },
                PieceColor.WHITE,
                Position3D.fromAlgebraic("1e4"),
                Position3D.fromAlgebraic("3e5"),
                Arrays.asList(
                        Position3D.fromAlgebraic("1e4"),
                        Position3D.fromAlgebraic("3e5")
                )
        ));

        // STEP 6: Interactive 3D Checkmate Puzzle (Mate in 1)
        list.add(new TutorialStep(
                5,
                "6. Puzzle: Deliver a 3D Checkmate!",
                "Time to combine everything! Black's King on Top 3e8 is hemmed behind its own pawns (3d7, 3e7, 3f7). "
                        + "In 3D chess, a King can normally escape DOWN to Middle Level (L2) \u2014 "
                        + "but your Queen on 2h8 and Rook on 2b7 already seal off every Middle escape square!\n\n"
                        + "Watch out: moving your Queen up from 2h8 would let the King drop down to 2e8! "
                        + "Find the single 3D move that delivers instant CHECKMATE.",
                "Deliver Checkmate in 1 move! (Hint: use the vertical dimension!)",
                "Keep your Middle Queen (2h8) and Rook (2b7) guarding Level 2! Launch your Bottom Rook from 1a8 straight UP to Top 3a8 for a 3D Back-Rank Checkmate!",
                TutorialStep.GoalType.DELIVER_CHECKMATE,
                new TutorialStep.BoardSetup() {
                    @Override
                    public void configure(Board3D board) {
                        configureCheckmatePuzzle(board);
                    }
                },
                PieceColor.WHITE,
                Position3D.fromAlgebraic("1a8"),
                Position3D.fromAlgebraic("3a8"),
                Arrays.asList(
                        Position3D.fromAlgebraic("1a8"),
                        Position3D.fromAlgebraic("3a8"),
                        Position3D.fromAlgebraic("3e8")
                )
        ));

        return list;
    }

    /**
     * Populates the verified Mate-in-1 3D Chess puzzle position.
     * Unique solution: White Rook 1a8 -> 3a8#.
     */
    public static void configureCheckmatePuzzle(Board3D board) {
        board.clear();
        // Black King & back-rank pawn wall on Top (Level 2)
        board.setPiece(Position3D.fromAlgebraic("3e8"), new Piece(PieceType.KING, PieceColor.BLACK, true));
        board.setPiece(Position3D.fromAlgebraic("3d7"), new Piece(PieceType.PAWN, PieceColor.BLACK, true));
        board.setPiece(Position3D.fromAlgebraic("3e7"), new Piece(PieceType.PAWN, PieceColor.BLACK, true));
        board.setPiece(Position3D.fromAlgebraic("3f7"), new Piece(PieceType.PAWN, PieceColor.BLACK, true));

        // White Middle-level lockdown forces (sealing 2d8, 2e8, 2f8 and 2d7, 2e7, 2f7)
        board.setPiece(Position3D.fromAlgebraic("2h8"), new Piece(PieceType.QUEEN, PieceColor.WHITE, true));
        board.setPiece(Position3D.fromAlgebraic("2b7"), new Piece(PieceType.ROOK, PieceColor.WHITE, true));

        // White Bottom-level mating Rook & safe White King
        board.setPiece(Position3D.fromAlgebraic("1a8"), new Piece(PieceType.ROOK, PieceColor.WHITE, true));
        board.setPiece(Position3D.fromAlgebraic("1e1"), new Piece(PieceType.KING, PieceColor.WHITE, true));
    }

    public void startTutorial() {
        this.active = true;
        loadStep(0);
    }

    public void exitTutorial(boolean resetStandardGame) {
        this.active = false;
        this.hintVisible = false;
        this.feedbackMessage = "";
        if (resetStandardGame) {
            engine.resetStandardGame();
        }
        notifyListeners();
    }

    public void loadStep(int index) {
        if (index < 0 || index >= steps.size()) {
            return;
        }
        this.currentStepIndex = index;
        this.currentStepCompleted = false;
        this.hintVisible = false;
        this.hasRotatedCamera = false;
        this.hasZoomedCamera = false;
        this.hasOpened2DView = false;
        this.hasReturnedTo3DView = false;
        this.feedbackMessage = "";

        TutorialStep step = steps.get(index);
        engine.loadCustomPosition(step.createBoard(), step.getStartingTurn());
        notifyListeners();
    }

    public void resetCurrentStep() {
        if (active) {
            loadStep(currentStepIndex);
        }
    }

    public void nextStep() {
        if (!active) {
            return;
        }
        if (currentStepIndex + 1 < steps.size()) {
            loadStep(currentStepIndex + 1);
        } else {
            exitTutorial(true);
        }
    }

    public void previousStep() {
        if (active && currentStepIndex > 0) {
            loadStep(currentStepIndex - 1);
        }
    }

    public void toggleHint() {
        if (active) {
            this.hintVisible = !this.hintVisible;
            notifyListeners();
        }
    }

    /** Called by the 3D viewport when the user drags to rotate the camera. */
    public void onCameraRotated() {
        if (!active || currentStepCompleted) return;
        TutorialStep step = getCurrentStep();
        if (step.getGoalType() == TutorialStep.GoalType.CAMERA_NAVIGATE && !hasRotatedCamera) {
            hasRotatedCamera = true;
            checkCameraStepCompletion();
            notifyListeners();
        }
    }

    /** Called by the 3D viewport when the user zooms the camera. */
    public void onCameraZoomed() {
        if (!active || currentStepCompleted) return;
        TutorialStep step = getCurrentStep();
        if (step.getGoalType() == TutorialStep.GoalType.CAMERA_NAVIGATE && !hasZoomedCamera) {
            hasZoomedCamera = true;
            checkCameraStepCompletion();
            notifyListeners();
        }
    }

    private void checkCameraStepCompletion() {
        if (hasRotatedCamera && hasZoomedCamera) {
            currentStepCompleted = true;
            feedbackMessage = "Awesome! You've mastered orbiting and zooming in 3D. Click 'Next Step' to continue.";
        } else if (hasRotatedCamera) {
            feedbackMessage = "Great rotation! Now scroll your mouse wheel to zoom in or out.";
        } else if (hasZoomedCamera) {
            feedbackMessage = "Nice zoom! Now click and drag on the 3D board to orbit the camera.";
        }
    }

    /** Called by the UI when the user switches between 3D, 2D, and Split view modes. */
    public void onViewModeChanged(String modeName) {
        if (!active || currentStepCompleted) return;
        TutorialStep step = getCurrentStep();
        if (step.getGoalType() != TutorialStep.GoalType.TOGGLE_VIEW) {
            return;
        }
        if ("2D".equalsIgnoreCase(modeName) || "SPLIT".equalsIgnoreCase(modeName)) {
            hasOpened2DView = true;
            feedbackMessage = "Nice! Notice how all three levels (Bottom, Middle, Top) appear cleanly top-down. Now switch back to '3D View'!";
            notifyListeners();
        } else if ("3D".equalsIgnoreCase(modeName) && hasOpened2DView) {
            hasReturnedTo3DView = true;
            currentStepCompleted = true;
            feedbackMessage = "Perfect! You can toggle 3D, 2D, and Split views anytime mid-game. Click 'Next Step' to try vertical Rook moves!";
            notifyListeners();
        }
    }

    /**
     * Called immediately after a move is executed in {@link GameEngine} while the tutorial is active.
     * Evaluates whether the move satisfies the current lesson's goal; if not, provides constructive feedback.
     */
    public void onMoveExecuted(Move move) {
        if (!active || currentStepCompleted || move == null) {
            return;
        }
        TutorialStep step = getCurrentStep();

        if (step.getGoalType() == TutorialStep.GoalType.REACH_TARGET_SQUARE) {
            if (move.getTo().equals(step.getTargetSquare())) {
                currentStepCompleted = true;
                feedbackMessage = "Excellent move (" + move.toNotation(false, false)
                        + ")! You nailed that 3D maneuver. Click 'Next Step' to continue.";
            } else {
                // Undo incorrect drill move so player can immediately try again
                engine.undoLastMove();
                feedbackMessage = "That move (" + move.toNotation(false, false)
                        + ") is legal, but try reaching " + step.getTargetSquare().toAlgebraic()
                        + "! Click 'Show Hint' if you want to highlight the path.";
            }
            notifyListeners();
        } else if (step.getGoalType() == TutorialStep.GoalType.DELIVER_CHECKMATE) {
            if (engine.getStatus() == GameStatus.CHECKMATE) {
                currentStepCompleted = true;
                feedbackMessage = "CHECKMATE IN 3D! (" + move.toNotation(false, true)
                        + ") Black's King has zero escapes across Top and Middle levels! "
                        + "Click 'Finish Tutorial' to start a full match!";
            } else {
                String why = (engine.getStatus() == GameStatus.CHECK)
                        ? "That gives Check, but Black's King can still escape or capture! Try again."
                        : "That's not checkmate yet! Remember: keep Level 2 sealed and strike Top rank 8 vertically.";
                engine.undoLastMove();
                feedbackMessage = why;
            }
            notifyListeners();
        }
    }

    public boolean isActive() { return active; }
    public int getCurrentStepIndex() { return currentStepIndex; }
    public int getTotalSteps() { return steps.size(); }
    public TutorialStep getCurrentStep() { return steps.get(currentStepIndex); }
    public boolean isCurrentStepCompleted() { return currentStepCompleted; }
    public boolean isHintVisible() { return hintVisible; }
    public String getFeedbackMessage() { return feedbackMessage; }
    public boolean isLastStep() { return currentStepIndex == steps.size() - 1; }

    public boolean hasRotatedCamera() { return hasRotatedCamera; }
    public boolean hasZoomedCamera() { return hasZoomedCamera; }
    public boolean hasOpened2DView() { return hasOpened2DView; }
    public boolean hasReturnedTo3DView() { return hasReturnedTo3DView; }

    /**
     * Returns squares that should be visually pulsed/highlighted as tutorial hints.
     */
    public List<Position3D> getActiveHintSquares() {
        if (!active || !hintVisible) {
            return Collections.emptyList();
        }
        return getCurrentStep().getHighlightSquares();
    }

    public void addListener(TutorialListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    private void notifyListeners() {
        for (TutorialListener listener : listeners) {
            listener.onTutorialUpdated();
        }
    }
}
