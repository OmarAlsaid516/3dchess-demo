package com.chess3d.ui;

import com.chess3d.engine.GameEngine;
import com.chess3d.engine.SimpleAI;
import com.chess3d.model.GameStatus;
import com.chess3d.model.Move;
import com.chess3d.model.Piece;
import com.chess3d.model.PieceColor;
import com.chess3d.model.PieceType;
import com.chess3d.model.Position3D;
import com.chess3d.tutorial.TutorialManager;
import com.chess3d.tutorial.TutorialStep;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Separator;
import javafx.scene.control.SplitPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Main JavaFX Application for Millennium 3D Chess.
 * Integrates the rotatable 3D perspective board, instant top-down 2D board toggle,
 * Split View, Interactive Tutorial Mode, move history, captured pieces, and optional AI opponent.
 */
public class Chess3DApp extends Application {

    private enum ViewMode {
        VIEW_3D, VIEW_2D, VIEW_SPLIT
    }

    private Stage primaryStage;
    private GameEngine engine;
    private TutorialManager tutorialManager;
    private SimpleAI ai;

    private Board3DView board3DView;
    private Board2DView board2DView;
    private StackPane viewportHost;

    // Selection state shared across views
    private Position3D selectedSquare;
    private final Set<Position3D> legalQuietMoves = new HashSet<Position3D>();
    private final Set<Position3D> legalCaptureMoves = new HashSet<Position3D>();

    // View & opponent state
    private ViewMode currentViewMode = ViewMode.VIEW_3D;
    private boolean vsAI = false;
    private boolean aiThinking = false;

    // Toolbar & sidebar controls
    private ToggleButton btn3D;
    private ToggleButton btn2D;
    private ToggleButton btnSplit;
    private Button tutorialToggleBtn;
    private Button undoBtn;
    private ComboBox<String> opponentCombo;

    private Label statusBanner;
    private Label subStatusLabel;
    private Label capturedByWhiteLabel;
    private Label capturedByBlackLabel;
    private ListView<String> moveHistoryList;

    // Interactive tutorial sidebar card
    private VBox tutorialCard;
    private Label tutStepBadge;
    private ProgressBar tutProgress;
    private Label tutTitleLabel;
    private Label tutExplanationLabel;
    private Label tutObjectiveLabel;
    private Label tutChecklistLabel;
    private Label tutFeedbackLabel;
    private Label tutHintLabel;
    private Button tutHintBtn;
    private Button tutPrevBtn;
    private Button tutNextBtn;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        this.engine = new GameEngine();
        this.tutorialManager = new TutorialManager(engine);
        this.ai = new SimpleAI();

        RenderState.SquareClickHandler clickHandler = new RenderState.SquareClickHandler() {
            @Override
            public void onSquareClicked(Position3D pos) {
                handleSquareClick(pos);
            }
        };

        this.board3DView = new Board3DView(clickHandler);
        this.board2DView = new Board2DView(clickHandler);

        board3DView.setCameraInteractionListener(new Board3DView.CameraInteractionListener() {
            @Override
            public void onCameraRotated() {
                tutorialManager.onCameraRotated();
            }

            @Override
            public void onCameraZoomed() {
                tutorialManager.onCameraZoomed();
            }
        });

        engine.addListener(new GameEngine.GameListener() {
            @Override
            public void onGameStateChanged() {
                refreshAllUI();
            }
        });

        tutorialManager.addListener(new TutorialManager.TutorialListener() {
            @Override
            public void onTutorialUpdated() {
                clearSelection();
                refreshAllUI();
            }
        });

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #0f172a;");

        root.setTop(buildTopToolbar());
        viewportHost = new StackPane();
        viewportHost.setMinSize(320, 320);
        root.setCenter(viewportHost);
        root.setRight(buildSidebar());

        applyViewMode(ViewMode.VIEW_3D, false);
        refreshAllUI();

        Scene scene = new Scene(root, 1340, 820);
        stage.setTitle("Millennium 3D Chess \u2014 Interactive 3D / 2D JavaFX Edition");
        stage.setMinWidth(1020);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.show();
    }

    private HBox buildTopToolbar() {
        HBox toolbar = new HBox(10);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(10, 14, 10, 14));
        toolbar.setStyle("-fx-background-color: #1e293b; -fx-border-color: #334155; -fx-border-width: 0 0 1 0;");

        Label brand = new Label("\u265A MILLENNIUM 3D CHESS");
        brand.setStyle("-fx-text-fill: #f8fafc; -fx-font-size: 16px; -fx-font-weight: bold; -fx-padding: 0 8 0 0;");

        // View mode toggle group: 3D View | 2D View | Split View
        ToggleGroup viewGroup = new ToggleGroup();
        btn3D = createViewToggle("3D View", viewGroup, true);
        btn2D = createViewToggle("2D View", viewGroup, false);
        btnSplit = createViewToggle("Split 3D + 2D", viewGroup, false);

        btn3D.setOnAction(e -> applyViewMode(ViewMode.VIEW_3D, true));
        btn2D.setOnAction(e -> applyViewMode(ViewMode.VIEW_2D, true));
        btnSplit.setOnAction(e -> applyViewMode(ViewMode.VIEW_SPLIT, true));

        HBox viewBox = new HBox(3, btn3D, btn2D, btnSplit);
        viewBox.setAlignment(Pos.CENTER_LEFT);
        viewBox.setStyle("-fx-background-color: #0f172a; -fx-padding: 3; -fx-background-radius: 7;");

        // Interactive Tutorial button
        tutorialToggleBtn = new Button("\u2605 Interactive Tutorial");
        tutorialToggleBtn.setStyle(
                "-fx-background-color: #10b981; -fx-text-fill: #052e16; -fx-font-weight: bold; -fx-font-size: 12px;"
                        + "-fx-padding: 6 12 6 12; -fx-background-radius: 6; -fx-cursor: hand;");
        tutorialToggleBtn.setOnAction(e -> {
            if (tutorialManager.isActive()) {
                tutorialManager.exitTutorial(true);
            } else {
                applyViewMode(ViewMode.VIEW_3D, false);
                board3DView.resetCamera();
                tutorialManager.startTutorial();
            }
        });

        Button rulesBtn = createToolbarButton("3D Rules", "#334155", "#e2e8f0");
        rulesBtn.setOnAction(e -> RulesDialog.show(primaryStage));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        opponentCombo = new ComboBox<String>();
        opponentCombo.getItems().addAll("2 Players (Local)", "vs AI (Black)");
        opponentCombo.getSelectionModel().selectFirst();
        opponentCombo.setStyle("-fx-background-color: #334155; -fx-font-size: 12px;");
        opponentCombo.setOnAction(e -> {
            vsAI = opponentCombo.getSelectionModel().getSelectedIndex() == 1;
            maybeTriggerAIMove();
        });

        undoBtn = createToolbarButton("Undo", "#334155", "#e2e8f0");
        undoBtn.setOnAction(e -> {
            if (aiThinking) return;
            clearSelection();
            engine.undoLastMove();
            // When playing vs AI, undo both Black's reply and White's move so it's White's turn again
            if (vsAI && !tutorialManager.isActive() && engine.getCurrentTurn() == PieceColor.BLACK && engine.canUndo()) {
                engine.undoLastMove();
            }
        });

        Button newGameBtn = createToolbarButton("New Game", "#2563eb", "#ffffff");
        newGameBtn.setOnAction(e -> {
            if (aiThinking) return;
            clearSelection();
            if (tutorialManager.isActive()) {
                tutorialManager.exitTutorial(true);
            } else {
                engine.resetStandardGame();
            }
        });

        toolbar.getChildren().addAll(
                brand, viewBox, tutorialToggleBtn, rulesBtn, spacer, opponentCombo, undoBtn, newGameBtn
        );
        return toolbar;
    }

    private ToggleButton createViewToggle(String text, ToggleGroup group, boolean selected) {
        ToggleButton tb = new ToggleButton(text);
        tb.setToggleGroup(group);
        tb.setSelected(selected);
        tb.setStyle(viewToggleStyle(selected));
        tb.selectedProperty().addListener((obs, oldVal, isNowSelected) -> {
            tb.setStyle(viewToggleStyle(isNowSelected));
        });
        return tb;
    }

    private String viewToggleStyle(boolean selected) {
        if (selected) {
            return "-fx-background-color: #3b82f6; -fx-text-fill: white; -fx-font-weight: bold;"
                    + "-fx-font-size: 12px; -fx-padding: 5 11 5 11; -fx-background-radius: 5; -fx-cursor: hand;";
        }
        return "-fx-background-color: transparent; -fx-text-fill: #94a3b8; -fx-font-weight: bold;"
                + "-fx-font-size: 12px; -fx-padding: 5 11 5 11; -fx-background-radius: 5; -fx-cursor: hand;";
    }

    private Button createToolbarButton(String text, String bgHex, String fgHex) {
        Button btn = new Button(text);
        btn.setStyle(
                "-fx-background-color: " + bgHex + "; -fx-text-fill: " + fgHex + "; -fx-font-weight: bold;"
                        + "-fx-font-size: 12px; -fx-padding: 6 12 6 12; -fx-background-radius: 6; -fx-cursor: hand;");
        return btn;
    }

    private VBox buildSidebar() {
        VBox sidebar = new VBox(12);
        sidebar.setPrefWidth(325);
        sidebar.setMinWidth(300);
        sidebar.setPadding(new Insets(12));
        sidebar.setStyle("-fx-background-color: #162033; -fx-border-color: #334155; -fx-border-width: 0 0 0 1;");

        // 1. Status & Turn Banner
        VBox statusBox = new VBox(4);
        statusBox.setPadding(new Insets(10, 12, 10, 12));
        statusBox.setStyle("-fx-background-color: #1e293b; -fx-background-radius: 8;"
                + "-fx-border-color: #334155; -fx-border-radius: 8;");

        statusBanner = new Label("White to move");
        statusBanner.setStyle("-fx-text-fill: #f8fafc; -fx-font-size: 15px; -fx-font-weight: bold;");
        statusBanner.setWrapText(true);

        subStatusLabel = new Label("Click a White piece on Bottom (L1) to begin.");
        subStatusLabel.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");
        subStatusLabel.setWrapText(true);

        statusBox.getChildren().addAll(statusBanner, subStatusLabel);

        // 2. Interactive Tutorial Card (only visible when tutorial is active)
        tutorialCard = buildTutorialCard();
        tutorialCard.setVisible(false);
        tutorialCard.setManaged(false);

        // 3. Captured Pieces Card
        VBox capturedBox = new VBox(6);
        capturedBox.setPadding(new Insets(9, 11, 9, 11));
        capturedBox.setStyle("-fx-background-color: #1e293b; -fx-background-radius: 8;");

        Label capHeader = new Label("CAPTURED PIECES");
        capHeader.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px; -fx-font-weight: bold;");

        capturedByWhiteLabel = new Label("White captured: \u2014");
        capturedByWhiteLabel.setWrapText(true);
        capturedByWhiteLabel.setStyle("-fx-text-fill: #e2e8f0; -fx-font-size: 13px;");

        capturedByBlackLabel = new Label("Black captured: \u2014");
        capturedByBlackLabel.setWrapText(true);
        capturedByBlackLabel.setStyle("-fx-text-fill: #cbd5e1; -fx-font-size: 13px;");

        capturedBox.getChildren().addAll(capHeader, capturedByWhiteLabel, capturedByBlackLabel);

        // 4. 3D Move History
        Label historyHeader = new Label("3D MOVE HISTORY");
        historyHeader.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px; -fx-font-weight: bold;");

        moveHistoryList = new ListView<String>();
        moveHistoryList.setStyle(
                "-fx-control-inner-background: #0f172a; -fx-background-color: #0f172a;"
                        + "-fx-text-fill: #e2e8f0; -fx-font-family: 'Consolas', monospace; -fx-font-size: 12px;");
        VBox.setVgrow(moveHistoryList, Priority.ALWAYS);

        // 5. Color Legend Footer
        Label legend = new Label(
                "Highlights:  \u25CF Gold = Selected   \u25CF Green = Legal Move\n"
                        + "\u25CF Red = Capture / Check   \u25CF Cyan = Last Move");
        legend.setStyle("-fx-text-fill: #64748b; -fx-font-size: 11px;");

        sidebar.getChildren().addAll(statusBox, tutorialCard, capturedBox, historyHeader, moveHistoryList, legend);
        return sidebar;
    }

    private VBox buildTutorialCard() {
        VBox card = new VBox(8);
        card.setPadding(new Insets(12));
        card.setStyle(
                "-fx-background-color: #172554;"
                        + "-fx-background-radius: 10;"
                        + "-fx-border-color: #38bdf8;"
                        + "-fx-border-width: 1.5;"
                        + "-fx-border-radius: 10;");

        HBox headerRow = new HBox(8);
        headerRow.setAlignment(Pos.CENTER_LEFT);
        tutStepBadge = new Label("TUTORIAL \u2022 STEP 1 / 6");
        tutStepBadge.setStyle("-fx-text-fill: #38bdf8; -fx-font-size: 11px; -fx-font-weight: bold;");

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Button exitTutBtn = new Button("Exit");
        exitTutBtn.setStyle(
                "-fx-background-color: #1e293b; -fx-text-fill: #94a3b8; -fx-font-size: 10px;"
                        + "-fx-padding: 2 8 2 8; -fx-background-radius: 4; -fx-cursor: hand;");
        exitTutBtn.setOnAction(e -> tutorialManager.exitTutorial(true));
        headerRow.getChildren().addAll(tutStepBadge, sp, exitTutBtn);

        tutProgress = new ProgressBar(0.16);
        tutProgress.setMaxWidth(Double.MAX_VALUE);
        tutProgress.setPrefHeight(7);

        tutTitleLabel = new Label();
        tutTitleLabel.setWrapText(true);
        tutTitleLabel.setStyle("-fx-text-fill: #f8fafc; -fx-font-size: 14px; -fx-font-weight: bold;");

        tutExplanationLabel = new Label();
        tutExplanationLabel.setWrapText(true);
        tutExplanationLabel.setStyle("-fx-text-fill: #dbeafe; -fx-font-size: 12px;");

        tutObjectiveLabel = new Label();
        tutObjectiveLabel.setWrapText(true);
        tutObjectiveLabel.setStyle(
                "-fx-background-color: rgba(15, 23, 42, 0.55); -fx-text-fill: #fde047;"
                        + "-fx-font-size: 12px; -fx-font-weight: bold; -fx-padding: 7; -fx-background-radius: 6;");

        tutChecklistLabel = new Label();
        tutChecklistLabel.setWrapText(true);
        tutChecklistLabel.setStyle("-fx-text-fill: #93c5fd; -fx-font-size: 11px;");

        tutFeedbackLabel = new Label();
        tutFeedbackLabel.setWrapText(true);
        tutFeedbackLabel.setStyle(
                "-fx-background-color: rgba(16, 185, 129, 0.18); -fx-text-fill: #6ee7b7;"
                        + "-fx-font-size: 12px; -fx-font-weight: bold; -fx-padding: 7; -fx-background-radius: 6;");

        tutHintLabel = new Label();
        tutHintLabel.setWrapText(true);
        tutHintLabel.setStyle(
                "-fx-background-color: rgba(168, 85, 247, 0.22); -fx-text-fill: #e9d5ff;"
                        + "-fx-font-size: 11px; -fx-padding: 7; -fx-background-radius: 6;");

        tutHintBtn = new Button("Show Hint");
        tutHintBtn.setStyle(
                "-fx-background-color: #7c3aed; -fx-text-fill: white; -fx-font-size: 11px;"
                        + "-fx-font-weight: bold; -fx-padding: 5 10 5 10; -fx-background-radius: 5; -fx-cursor: hand;");
        tutHintBtn.setOnAction(e -> tutorialManager.toggleHint());

        Button resetStepBtn = new Button("Reset Step");
        resetStepBtn.setStyle(
                "-fx-background-color: #334155; -fx-text-fill: #e2e8f0; -fx-font-size: 11px;"
                        + "-fx-padding: 5 10 5 10; -fx-background-radius: 5; -fx-cursor: hand;");
        resetStepBtn.setOnAction(e -> tutorialManager.resetCurrentStep());

        HBox helperRow = new HBox(8, tutHintBtn, resetStepBtn);

        tutPrevBtn = new Button("\u2190 Prev");
        tutPrevBtn.setStyle(
                "-fx-background-color: #334155; -fx-text-fill: #e2e8f0; -fx-font-size: 12px;"
                        + "-fx-padding: 6 12 6 12; -fx-background-radius: 6; -fx-cursor: hand;");
        tutPrevBtn.setOnAction(e -> tutorialManager.previousStep());

        tutNextBtn = new Button("Next Step \u2192");
        tutNextBtn.setStyle(
                "-fx-background-color: #10b981; -fx-text-fill: #052e16; -fx-font-size: 12px; -fx-font-weight: bold;"
                        + "-fx-padding: 6 14 6 14; -fx-background-radius: 6; -fx-cursor: hand;");
        tutNextBtn.setOnAction(e -> tutorialManager.nextStep());

        Region navSpacer = new Region();
        HBox.setHgrow(navSpacer, Priority.ALWAYS);
        HBox navRow = new HBox(8, tutPrevBtn, navSpacer, tutNextBtn);

        card.getChildren().addAll(
                headerRow, tutProgress, tutTitleLabel, tutExplanationLabel,
                tutObjectiveLabel, tutChecklistLabel, tutFeedbackLabel, tutHintLabel,
                new Separator(), helperRow, navRow
        );
        return card;
    }

    private void applyViewMode(ViewMode mode, boolean notifyTutorial) {
        this.currentViewMode = mode;
        viewportHost.getChildren().clear();

        if (mode == ViewMode.VIEW_3D) {
            btn3D.setSelected(true);
            viewportHost.getChildren().add(board3DView);
            if (notifyTutorial) {
                tutorialManager.onViewModeChanged("3D");
            }
        } else if (mode == ViewMode.VIEW_2D) {
            btn2D.setSelected(true);
            board2DView.setStackedLayout(false);
            viewportHost.getChildren().add(board2DView);
            if (notifyTutorial) {
                tutorialManager.onViewModeChanged("2D");
            }
        } else {
            btnSplit.setSelected(true);
            board2DView.setStackedLayout(true);
            SplitPane split = new SplitPane(board3DView, board2DView);
            split.setOrientation(Orientation.HORIZONTAL);
            split.setDividerPositions(0.62);
            split.setStyle("-fx-background-color: #0f172a;");
            viewportHost.getChildren().add(split);
            if (notifyTutorial) {
                tutorialManager.onViewModeChanged("SPLIT");
            }
        }
    }

    private void handleSquareClick(Position3D clicked) {
        if (clicked == null || aiThinking) {
            return;
        }
        // In tutorial camera/view-toggle steps, board moves aren't required
        if (tutorialManager.isActive()) {
            TutorialStep.GoalType goal = tutorialManager.getCurrentStep().getGoalType();
            if (goal == TutorialStep.GoalType.CAMERA_NAVIGATE || goal == TutorialStep.GoalType.TOGGLE_VIEW) {
                return;
            }
        }
        if (engine.isGameOver()) {
            return;
        }

        // Case 1: Clicking a legal destination for the currently selected piece
        if (selectedSquare != null
                && (legalQuietMoves.contains(clicked) || legalCaptureMoves.contains(clicked))) {
            List<Move> matching = engine.findMatchingLegalMoves(selectedSquare, clicked);
            PieceType promoChoice = null;
            if (matching.size() > 1) {
                promoChoice = askPromotionPiece();
                if (promoChoice == null) {
                    return; // Player cancelled promotion dialog
                }
            }
            Move executed = engine.tryMove(selectedSquare, clicked, promoChoice);
            clearSelection();
            if (executed != null) {
                if (tutorialManager.isActive()) {
                    tutorialManager.onMoveExecuted(executed);
                } else {
                    maybeTriggerAIMove();
                }
            }
            return;
        }

        // Case 2: Clicking one of the current player's pieces selects it (or deselects if same)
        Piece clickedPiece = engine.getBoard().getPiece(clicked);
        if (clickedPiece != null && clickedPiece.getColor() == engine.getCurrentTurn()) {
            if (clicked.equals(selectedSquare)) {
                clearSelection();
            } else {
                selectSquare(clicked);
            }
            refreshBoardsOnly();
            return;
        }

        // Case 3: Clicking anywhere else clears selection
        clearSelection();
        refreshBoardsOnly();
    }

    private void selectSquare(Position3D pos) {
        selectedSquare = pos;
        legalQuietMoves.clear();
        legalCaptureMoves.clear();

        List<Move> moves = engine.getLegalMovesForCurrentPlayer(pos);
        for (Move move : moves) {
            if (move.isCapture()) {
                legalCaptureMoves.add(move.getTo());
            } else {
                legalQuietMoves.add(move.getTo());
            }
        }
    }

    private void clearSelection() {
        selectedSquare = null;
        legalQuietMoves.clear();
        legalCaptureMoves.clear();
    }

    private PieceType askPromotionPiece() {
        List<PieceType> options = Arrays.asList(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT);
        ChoiceDialog<PieceType> dialog = new ChoiceDialog<PieceType>(PieceType.QUEEN, options);
        dialog.setTitle("Pawn Promotion");
        dialog.setHeaderText("Your pawn reached the enemy's home back rank!");
        dialog.setContentText("Promote to:");
        if (primaryStage != null) {
            dialog.initOwner(primaryStage);
        }
        Optional<PieceType> result = dialog.showAndWait();
        return result.isPresent() ? result.get() : null;
    }

    private void maybeTriggerAIMove() {
        if (!vsAI || tutorialManager.isActive() || engine.isGameOver()
                || engine.getCurrentTurn() != PieceColor.BLACK || aiThinking) {
            return;
        }
        aiThinking = true;
        subStatusLabel.setText("AI (Black) is calculating 3D tactics...");

        final com.chess3d.model.Board3D snapshot = engine.getBoard().copy();
        Thread aiThread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(240);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
                final Move aiMove = ai.chooseBestMove(snapshot, PieceColor.BLACK);
                Platform.runLater(new Runnable() {
                    @Override
                    public void run() {
                        aiThinking = false;
                        if (vsAI && !tutorialManager.isActive()
                                && engine.getCurrentTurn() == PieceColor.BLACK
                                && aiMove != null) {
                            engine.executeMove(aiMove);
                        } else {
                            refreshAllUI();
                        }
                    }
                });
            }
        }, "chess3d-ai-worker");
        aiThread.setDaemon(true);
        aiThread.start();
    }

    private void refreshAllUI() {
        refreshBoardsOnly();
        refreshSidebar();
    }

    private void refreshBoardsOnly() {
        Position3D checkedKing = null;
        if (engine.getStatus() == GameStatus.CHECK || engine.getStatus() == GameStatus.CHECKMATE) {
            checkedKing = engine.getBoard().findKing(engine.getCurrentTurn());
        }

        Set<Position3D> hintSquares = new HashSet<Position3D>(tutorialManager.getActiveHintSquares());
        Position3D targetSquare = tutorialManager.isActive() ? tutorialManager.getCurrentStep().getTargetSquare() : null;

        RenderState state = new RenderState(
                engine.getBoard(),
                selectedSquare,
                legalQuietMoves,
                legalCaptureMoves,
                engine.getLastMove(),
                checkedKing,
                hintSquares,
                targetSquare
        );

        board3DView.render(state);
        board2DView.render(state);
    }

    private void refreshSidebar() {
        // Status banner styling
        statusBanner.setText(engine.getStatusText());
        switch (engine.getStatus()) {
            case CHECKMATE:
                statusBanner.setStyle("-fx-text-fill: #4ade80; -fx-font-size: 16px; -fx-font-weight: bold;");
                subStatusLabel.setText("Game over! Click 'New Game' or 'Undo' to play again.");
                break;
            case STALEMATE:
                statusBanner.setStyle("-fx-text-fill: #facc15; -fx-font-size: 15px; -fx-font-weight: bold;");
                subStatusLabel.setText("No legal moves remain and King is not in check.");
                break;
            case CHECK:
                statusBanner.setStyle("-fx-text-fill: #f87171; -fx-font-size: 16px; -fx-font-weight: bold;");
                subStatusLabel.setText("King is under attack! Move King, block, or capture the attacker.");
                break;
            default:
                statusBanner.setStyle("-fx-text-fill: #f8fafc; -fx-font-size: 15px; -fx-font-weight: bold;");
                if (!aiThinking) {
                    subStatusLabel.setText(tutorialManager.isActive()
                            ? "Tutorial Mode active \u2014 follow the guided step below."
                            : "Select a " + engine.getCurrentTurn().getDisplayName()
                            + " piece to highlight all 3D legal moves.");
                }
                break;
        }

        undoBtn.setDisable(!engine.canUndo() || tutorialManager.isActive());
        opponentCombo.setDisable(tutorialManager.isActive());

        // Captured pieces
        capturedByWhiteLabel.setText("White captured: " + formatPieceList(engine.getCapturedByWhite()));
        capturedByBlackLabel.setText("Black captured: " + formatPieceList(engine.getCapturedByBlack()));

        // Move history
        moveHistoryList.getItems().clear();
        for (GameEngine.MoveRecord record : engine.getMoveHistory()) {
            moveHistoryList.getItems().add(record.toString());
        }
        if (!moveHistoryList.getItems().isEmpty()) {
            moveHistoryList.scrollTo(moveHistoryList.getItems().size() - 1);
        }

        // Tutorial card update
        boolean tutActive = tutorialManager.isActive();
        tutorialCard.setVisible(tutActive);
        tutorialCard.setManaged(tutActive);
        tutorialToggleBtn.setText(tutActive ? "Exit Tutorial" : "\u2605 Interactive Tutorial");

        if (tutActive) {
            TutorialStep step = tutorialManager.getCurrentStep();
            int stepNum = tutorialManager.getCurrentStepIndex() + 1;
            int total = tutorialManager.getTotalSteps();
            tutStepBadge.setText("TUTORIAL \u2022 STEP " + stepNum + " / " + total);
            tutProgress.setProgress((double) stepNum / total);
            tutTitleLabel.setText(step.getTitle());
            tutExplanationLabel.setText(step.getExplanation());
            tutObjectiveLabel.setText("GOAL: " + step.getObjective());

            // Live checklist for Steps 1 & 2
            if (step.getGoalType() == TutorialStep.GoalType.CAMERA_NAVIGATE) {
                tutChecklistLabel.setText(
                        (tutorialManager.hasRotatedCamera() ? "\u2714 " : "\u25CB ") + "Drag to rotate 3D camera\n"
                                + (tutorialManager.hasZoomedCamera() ? "\u2714 " : "\u25CB ") + "Scroll wheel to zoom");
                tutChecklistLabel.setVisible(true);
                tutChecklistLabel.setManaged(true);
            } else if (step.getGoalType() == TutorialStep.GoalType.TOGGLE_VIEW) {
                tutChecklistLabel.setText(
                        (tutorialManager.hasOpened2DView() ? "\u2714 " : "\u25CB ") + "Switch to 2D View (or Split View)\n"
                                + (tutorialManager.hasReturnedTo3DView() ? "\u2714 " : "\u25CB ") + "Switch back to 3D View");
                tutChecklistLabel.setVisible(true);
                tutChecklistLabel.setManaged(true);
            } else {
                tutChecklistLabel.setVisible(false);
                tutChecklistLabel.setManaged(false);
            }

            String feedback = tutorialManager.getFeedbackMessage();
            boolean hasFeedback = feedback != null && !feedback.isEmpty();
            tutFeedbackLabel.setText(hasFeedback ? feedback : "");
            tutFeedbackLabel.setVisible(hasFeedback);
            tutFeedbackLabel.setManaged(hasFeedback);
            if (tutorialManager.isCurrentStepCompleted()) {
                tutFeedbackLabel.setStyle(
                        "-fx-background-color: rgba(16, 185, 129, 0.24); -fx-text-fill: #6ee7b7;"
                                + "-fx-font-size: 12px; -fx-font-weight: bold; -fx-padding: 7; -fx-background-radius: 6;");
            } else {
                tutFeedbackLabel.setStyle(
                        "-fx-background-color: rgba(245, 158, 11, 0.20); -fx-text-fill: #fde68a;"
                                + "-fx-font-size: 12px; -fx-font-weight: bold; -fx-padding: 7; -fx-background-radius: 6;");
            }

            boolean showHint = tutorialManager.isHintVisible();
            tutHintLabel.setText("HINT: " + step.getHintText());
            tutHintLabel.setVisible(showHint);
            tutHintLabel.setManaged(showHint);
            tutHintBtn.setText(showHint ? "Hide Hint" : "Show Hint");

            tutPrevBtn.setDisable(tutorialManager.getCurrentStepIndex() == 0);
            tutNextBtn.setText(tutorialManager.isLastStep() ? "Finish & Play \u2714" : "Next Step \u2192");
        }
    }

    private String formatPieceList(List<Piece> pieces) {
        if (pieces.isEmpty()) {
            return "\u2014";
        }
        StringBuilder sb = new StringBuilder();
        for (Piece p : pieces) {
            sb.append(p.getSymbol()).append(" ");
        }
        return sb.toString().trim();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
