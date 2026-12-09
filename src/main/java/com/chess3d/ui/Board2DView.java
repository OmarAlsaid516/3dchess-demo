package com.chess3d.ui;

import com.chess3d.model.Board3D;
import com.chess3d.model.Move;
import com.chess3d.model.Piece;
import com.chess3d.model.PieceColor;
import com.chess3d.model.Position3D;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.Set;

/**
 * Clean top-down 2D view displaying all three 8x8 chess levels (Bottom, Middle, Top)
 * either side-by-side or vertically stacked, synchronized live with the 3D view.
 */
public class Board2DView extends BorderPane {

    private final RenderState.SquareClickHandler clickHandler;
    private final StackPane[][][] cellPanes;
    private final Label[][][] pieceLabels;
    private final Circle[][][] moveDots;
    private final VBox[] boardCards;

    private final ScrollPane scrollPane;
    private boolean stackedLayout = false;
    private double tileSize = 42.0;
    private RenderState lastRenderState;

    private static final String[] LEVEL_TITLES = {
            "BOTTOM \u2022 L1 (White Home)",
            "MIDDLE \u2022 L2 (Central)",
            "TOP \u2022 L3 (Black Home)"
    };
    private static final String[] LEVEL_ACCENTS = { "#f59e0b", "#38bdf8", "#a78bfa" };
    private static final String[] LIGHT_TILE_HEX = { "#f3e5cf", "#dcebf7", "#e8def8" };
    private static final String[] DARK_TILE_HEX = { "#a98360", "#557c9e", "#7c67a6" };

    public Board2DView(RenderState.SquareClickHandler clickHandler) {
        this.clickHandler = clickHandler;
        this.cellPanes = new StackPane[Position3D.LEVELS][Position3D.ROWS][Position3D.COLS];
        this.pieceLabels = new Label[Position3D.LEVELS][Position3D.ROWS][Position3D.COLS];
        this.moveDots = new Circle[Position3D.LEVELS][Position3D.ROWS][Position3D.COLS];
        this.boardCards = new VBox[Position3D.LEVELS];

        setStyle("-fx-background-color: #0f172a;");

        for (int l = 0; l < Position3D.LEVELS; l++) {
            boardCards[l] = buildLevelBoardCard(l);
        }

        scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        scrollPane.setStyle("-fx-background: #0f172a; -fx-background-color: #0f172a; -fx-border-color: transparent;");

        setTop(buildTopBar());
        setCenter(scrollPane);
        rebuildLayoutContainer();
    }

    private HBox buildTopBar() {
        HBox bar = new HBox(12);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(8, 14, 8, 14));
        bar.setStyle("-fx-background-color: #1e293b; -fx-border-color: #334155; -fx-border-width: 0 0 1 0;");

        Label info = new Label("2D Top-Down View \u2014 All 3 Levels (Click any piece to see legal moves across L1, L2 & L3)");
        info.setStyle("-fx-text-fill: #cbd5e1; -fx-font-size: 12px; -fx-font-weight: bold;");

        Button layoutBtn = new Button("Switch to Stacked Layout");
        layoutBtn.setStyle(
                "-fx-background-color: #334155; -fx-text-fill: #f1f5f9; -fx-font-size: 11px;"
                        + "-fx-padding: 4 10 4 10; -fx-background-radius: 5; -fx-cursor: hand;");
        layoutBtn.setOnAction(e -> {
            setStackedLayout(!stackedLayout);
            layoutBtn.setText(stackedLayout ? "Switch to Side-by-Side" : "Switch to Stacked Layout");
        });

        bar.getChildren().addAll(info, layoutBtn);
        return bar;
    }

    /**
     * Switches between side-by-side layout (ideal for pure 2D view) and stacked layout
     * (ideal for Split View alongside the 3D board).
     */
    public void setStackedLayout(boolean stacked) {
        this.stackedLayout = stacked;
        this.tileSize = stacked ? 31.0 : 41.0;
        applyTileSizes();
        rebuildLayoutContainer();
        if (lastRenderState != null) {
            render(lastRenderState);
        }
    }

    private void rebuildLayoutContainer() {
        Pane container;
        if (stackedLayout) {
            VBox vbox = new VBox(14);
            vbox.setAlignment(Pos.TOP_CENTER);
            vbox.setPadding(new Insets(12));
            // Top L3 on top, Middle L2 in center, Bottom L1 on bottom — matches 3D stack intuition!
            vbox.getChildren().addAll(boardCards[2], boardCards[1], boardCards[0]);
            container = vbox;
        } else {
            HBox hbox = new HBox(18);
            hbox.setAlignment(Pos.CENTER);
            hbox.setPadding(new Insets(18));
            // Left to right: Bottom L1 -> Middle L2 -> Top L3
            hbox.getChildren().addAll(boardCards[0], boardCards[1], boardCards[2]);
            container = hbox;
        }
        container.setStyle("-fx-background-color: #0f172a;");
        scrollPane.setContent(container);
    }

    private VBox buildLevelBoardCard(int level) {
        VBox card = new VBox(6);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(10));
        card.setStyle(
                "-fx-background-color: #1e293b;"
                        + "-fx-background-radius: 10;"
                        + "-fx-border-color: " + LEVEL_ACCENTS[level] + ";"
                        + "-fx-border-width: 1.5;"
                        + "-fx-border-radius: 10;");

        Label header = new Label(LEVEL_TITLES[level]);
        header.setStyle("-fx-text-fill: " + LEVEL_ACCENTS[level] + "; -fx-font-size: 13px; -fx-font-weight: bold;");

        GridPane grid = new GridPane();
        grid.setAlignment(Pos.CENTER);

        // Rank 8 at top (gridRow=0), Rank 1 at bottom (gridRow=7) just like standard 2D chess
        for (int row = Position3D.ROWS - 1; row >= 0; row--) {
            int gridRow = (Position3D.ROWS - 1) - row;

            Label rankLabel = new Label(String.valueOf(row + 1));
            rankLabel.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px; -fx-font-weight: bold;");
            rankLabel.setMinWidth(16);
            rankLabel.setAlignment(Pos.CENTER);
            grid.add(rankLabel, 0, gridRow);

            for (int col = 0; col < Position3D.COLS; col++) {
                final Position3D pos = new Position3D(level, row, col);

                StackPane cell = new StackPane();
                cell.setPrefSize(tileSize, tileSize);
                cell.setMinSize(tileSize, tileSize);
                cell.setMaxSize(tileSize, tileSize);

                Circle dot = new Circle(tileSize * 0.16);
                dot.setVisible(false);
                dot.setMouseTransparent(true);

                Label pieceLbl = new Label("");
                pieceLbl.setFont(Font.font("Segoe UI Symbol", FontWeight.BOLD, tileSize * 0.66));
                pieceLbl.setMouseTransparent(true);

                cell.getChildren().addAll(dot, pieceLbl);
                cell.setOnMouseClicked(e -> {
                    if (clickHandler != null) {
                        clickHandler.onSquareClicked(pos);
                    }
                });

                cellPanes[level][row][col] = cell;
                pieceLabels[level][row][col] = pieceLbl;
                moveDots[level][row][col] = dot;

                grid.add(cell, col + 1, gridRow);
            }
        }

        // File labels a..h along the bottom
        for (int col = 0; col < Position3D.COLS; col++) {
            Label fileLabel = new Label(String.valueOf((char) ('a' + col)));
            fileLabel.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px; -fx-font-weight: bold;");
            fileLabel.setAlignment(Pos.CENTER);
            fileLabel.setMaxWidth(Double.MAX_VALUE);
            grid.add(fileLabel, col + 1, Position3D.ROWS);
        }

        card.getChildren().addAll(header, grid);
        return card;
    }

    private void applyTileSizes() {
        for (int l = 0; l < Position3D.LEVELS; l++) {
            for (int r = 0; r < Position3D.ROWS; r++) {
                for (int c = 0; c < Position3D.COLS; c++) {
                    StackPane cell = cellPanes[l][r][c];
                    cell.setPrefSize(tileSize, tileSize);
                    cell.setMinSize(tileSize, tileSize);
                    cell.setMaxSize(tileSize, tileSize);
                    pieceLabels[l][r][c].setFont(Font.font("Segoe UI Symbol", FontWeight.BOLD, tileSize * 0.66));
                    moveDots[l][r][c].setRadius(tileSize * 0.16);
                }
            }
        }
    }

    /**
     * Synchronizes all three 2D boards with the current {@link RenderState}.
     */
    public void render(RenderState state) {
        this.lastRenderState = state;
        Board3D board = state.getBoard();
        Position3D selected = state.getSelectedSquare();
        Set<Position3D> quietMoves = state.getLegalQuietMoves();
        Set<Position3D> captureMoves = state.getLegalCaptureMoves();
        Move lastMove = state.getLastMove();
        Position3D checkedKing = state.getCheckedKingSquare();
        Set<Position3D> hintSquares = state.getTutorialHintSquares();

        DropShadow whitePieceShadow = new DropShadow(3.0, Color.rgb(15, 23, 42, 0.92));
        DropShadow blackPieceShadow = new DropShadow(2.5, Color.rgb(255, 255, 255, 0.55));

        for (int l = 0; l < Position3D.LEVELS; l++) {
            for (int r = 0; r < Position3D.ROWS; r++) {
                for (int c = 0; c < Position3D.COLS; c++) {
                    Position3D pos = new Position3D(l, r, c);
                    StackPane cell = cellPanes[l][r][c];
                    Label pieceLbl = pieceLabels[l][r][c];
                    Circle dot = moveDots[l][r][c];

                    boolean isLight = ((r + c) % 2 == 1);
                    String bg = isLight ? LIGHT_TILE_HEX[l] : DARK_TILE_HEX[l];
                    String border = "transparent";
                    String borderWidth = "0";
                    dot.setVisible(false);

                    if (pos.equals(checkedKing)) {
                        bg = "#dc2626";
                        border = "#fef08a";
                        borderWidth = "2.5";
                    } else if (pos.equals(selected)) {
                        bg = "#eab308";
                        border = "#fef9c3";
                        borderWidth = "2.5";
                    } else if (captureMoves.contains(pos)) {
                        bg = "#ef4444";
                        border = "#fecaca";
                        borderWidth = "2.5";
                    } else if (quietMoves.contains(pos)) {
                        border = "#22c55e";
                        borderWidth = "2";
                        dot.setFill(Color.rgb(22, 163, 74, 0.90));
                        dot.setVisible(true);
                    } else if (hintSquares.contains(pos)) {
                        bg = "#a855f7";
                        border = "#f3e8ff";
                        borderWidth = "2.5";
                    } else if (lastMove != null && (pos.equals(lastMove.getFrom()) || pos.equals(lastMove.getTo()))) {
                        bg = "#38bdf8";
                    }

                    cell.setStyle(
                            "-fx-background-color: " + bg + ";"
                                    + "-fx-border-color: " + border + ";"
                                    + "-fx-border-width: " + borderWidth + ";"
                                    + "-fx-cursor: hand;");

                    Piece piece = board.getPiece(pos);
                    if (piece != null) {
                        pieceLbl.setText(piece.getSymbol());
                        if (piece.getColor() == PieceColor.WHITE) {
                            pieceLbl.setTextFill(Color.rgb(255, 253, 245));
                            pieceLbl.setEffect(whitePieceShadow);
                        } else {
                            pieceLbl.setTextFill(Color.rgb(18, 24, 38));
                            pieceLbl.setEffect(blackPieceShadow);
                        }
                    } else {
                        pieceLbl.setText("");
                        pieceLbl.setEffect(null);
                    }
                }
            }
        }
    }
}
