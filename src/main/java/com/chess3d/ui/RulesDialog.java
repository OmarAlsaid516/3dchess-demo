package com.chess3d.ui;

import com.chess3d.model.PieceColor;
import com.chess3d.model.PieceType;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * Clean quick-reference modal summarizing Millennium 3D Chess board structure,
 * 3D coordinate notation, and every piece's 3D movement rules for 2D chess players.
 */
public final class RulesDialog {

    private RulesDialog() {
    }

    public static void show(Window owner) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.setTitle("Millennium 3D Chess \u2014 Rules Reference");

        VBox content = new VBox(12);
        content.setPadding(new Insets(18));
        content.setStyle("-fx-background-color: #0f172a;");

        Label title = new Label("Millennium 3D Chess Rules (For 2D Chess Players)");
        title.setStyle("-fx-text-fill: #f8fafc; -fx-font-size: 18px; -fx-font-weight: bold;");

        Label intro = new Label(
                "The game is played across THREE stacked 8\u00D78 boards:\n"
                        + "  \u2022 Bottom (L1): White's home army starts on ranks 1\u20132.\n"
                        + "  \u2022 Middle (L2): Starts empty \u2014 an open 3D tactical battleground.\n"
                        + "  \u2022 Top (L3): Black's home army starts on ranks 7\u20138.\n\n"
                        + "3D Coordinate Notation: <Level><File><Rank> \u2014 e.g., 1e4 (Bottom e4), 2d5 (Middle d5), 3a8 (Top a8).");
        intro.setWrapText(true);
        intro.setStyle("-fx-text-fill: #cbd5e1; -fx-font-size: 13px; -fx-background-color: #1e293b;"
                + "-fx-padding: 12; -fx-background-radius: 8;");

        VBox pieceCards = new VBox(8);
        for (PieceType type : PieceType.values()) {
            HBox row = new HBox(12);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(9, 12, 9, 12));
            row.setStyle("-fx-background-color: #1e293b; -fx-background-radius: 8;"
                    + "-fx-border-color: #334155; -fx-border-radius: 8;");

            Label sym = new Label(type.getSymbol(PieceColor.WHITE));
            sym.setStyle("-fx-text-fill: #f8fafc; -fx-font-size: 24px;");
            sym.setMinWidth(32);
            sym.setAlignment(Pos.CENTER);

            VBox textCol = new VBox(2);
            Label name = new Label(type.getDisplayName());
            name.setStyle("-fx-text-fill: #fbbf24; -fx-font-size: 13px; -fx-font-weight: bold;");

            Label desc = new Label(type.getMovementSummary());
            desc.setWrapText(true);
            desc.setStyle("-fx-text-fill: #e2e8f0; -fx-font-size: 12px;");

            textCol.getChildren().addAll(name, desc);
            row.getChildren().addAll(sym, textCol);
            pieceCards.getChildren().add(row);
        }

        Label specialRules = new Label(
                "Special Rules:\n"
                        + "  \u2022 Check & Checkmate: A King can be attacked from ANY level. Checkmate requires blocking/guarding "
                        + "all escape squares across the King's current level AND adjacent levels.\n"
                        + "  \u2022 Castling: Standard kingside/queenside castling on your home level (L1 for White, L3 for Black).\n"
                        + "  \u2022 En Passant: Supported on the same level immediately after a pawn's 2-square advance.\n"
                        + "  \u2022 Promotion: White pawns promote upon reaching Top rank 8 (3a8\u20133h8); Black pawns promote on Bottom rank 1 (1a1\u20131h1).");
        specialRules.setWrapText(true);
        specialRules.setStyle("-fx-text-fill: #cbd5e1; -fx-font-size: 12px; -fx-background-color: #1e293b;"
                + "-fx-padding: 12; -fx-background-radius: 8;");

        Button closeBtn = new Button("Got It \u2014 Back to Board");
        closeBtn.setStyle(
                "-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold;"
                        + "-fx-padding: 8 20 8 20; -fx-background-radius: 6; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> stage.close());

        HBox footer = new HBox(closeBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);

        content.getChildren().addAll(title, intro, pieceCards, specialRules, footer);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #0f172a; -fx-background-color: #0f172a;");

        Scene scene = new Scene(scroll, 640, 640);
        stage.setScene(scene);
        stage.showAndWait();
    }
}
