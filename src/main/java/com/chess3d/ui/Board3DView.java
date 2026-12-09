package com.chess3d.ui;

import com.chess3d.model.Board3D;
import com.chess3d.model.Move;
import com.chess3d.model.Piece;
import com.chess3d.model.Position3D;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.AmbientLight;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.PerspectiveCamera;
import javafx.scene.PointLight;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.Cylinder;
import javafx.scene.shape.Sphere;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;

import java.util.Set;

/**
 * Interactive JavaFX 3D viewport rendering the three stacked 8x8 chess boards
 * with semi-transparent glass layers, sculpted 3D chess pieces, full orbit/zoom camera,
 * level spacing &amp; opacity controls, and multi-level legal-move highlights.
 */
public class Board3DView extends BorderPane {

    /** Callback notified when the player orbits or zooms the 3D camera (used by TutorialManager). */
    public interface CameraInteractionListener {
        void onCameraRotated();
        void onCameraZoomed();
    }

    private static final double TILE_SIZE = 54.0;
    private static final double TILE_THICKNESS = 5.5;
    private static final double BOARD_SPAN = Position3D.COLS * TILE_SIZE;
    private static final double DEFAULT_YAW = -32.0;
    private static final double DEFAULT_PITCH = -28.0;
    private static final double DEFAULT_ZOOM = -1120.0;

    private final PieceMeshFactory pieceFactory;
    private final RenderState.SquareClickHandler clickHandler;
    private CameraInteractionListener cameraListener;

    // 3D Scene Graph Layers (opaque pieces & markers added BEFORE translucent tiles for clean alpha blending)
    private final Group worldRoot;
    private final Group structureGroup;
    private final Group[] levelPieceGroups;
    private final Group[] levelMarkerGroups;
    private final Group[] levelTileGroups;
    private final Group[] levelFrameGroups;
    private final Box[][][] tileBoxes;
    private final Cylinder[] cornerPillars;

    // Camera Rig
    private final Rotate cameraYaw;
    private final Rotate cameraPitch;
    private final Translate cameraDistance;

    // Interactive settings
    private double levelSpacing = 155.0;
    private double boardOpacity = 0.56;
    private final boolean[] levelVisible = { true, true, true };
    private RenderState lastRenderState;

    // Drag tracking to cleanly separate camera orbit drags from tile/piece clicks
    private double dragAnchorX;
    private double dragAnchorY;
    private boolean wasDragged;

    // Shared highlight materials
    private final PhongMaterial selectedMat;
    private final PhongMaterial quietMoveTileMat;
    private final PhongMaterial captureTileMat;
    private final PhongMaterial lastMoveTileMat;
    private final PhongMaterial checkTileMat;
    private final PhongMaterial hintTileMat;

    private final PhongMaterial quietOrbMat;
    private final PhongMaterial captureRingMat;
    private final PhongMaterial selectedRingMat;
    private final PhongMaterial hintBeaconMat;

    public Board3DView(RenderState.SquareClickHandler clickHandler) {
        this.clickHandler = clickHandler;
        this.pieceFactory = new PieceMeshFactory();
        this.worldRoot = new Group();
        this.structureGroup = new Group();
        this.levelPieceGroups = new Group[Position3D.LEVELS];
        this.levelMarkerGroups = new Group[Position3D.LEVELS];
        this.levelTileGroups = new Group[Position3D.LEVELS];
        this.levelFrameGroups = new Group[Position3D.LEVELS];
        this.tileBoxes = new Box[Position3D.LEVELS][Position3D.ROWS][Position3D.COLS];
        this.cornerPillars = new Cylinder[4];

        // Initialize highlight materials
        selectedMat = makeMaterial(Color.rgb(250, 204, 21, 0.86), Color.rgb(255, 240, 150));
        quietMoveTileMat = makeMaterial(Color.rgb(34, 197, 94, 0.72), Color.rgb(160, 255, 195));
        captureTileMat = makeMaterial(Color.rgb(239, 68, 68, 0.82), Color.rgb(255, 170, 170));
        lastMoveTileMat = makeMaterial(Color.rgb(56, 189, 248, 0.68), Color.rgb(186, 230, 253));
        checkTileMat = makeMaterial(Color.rgb(220, 38, 38, 0.90), Color.rgb(255, 130, 130));
        hintTileMat = makeMaterial(Color.rgb(168, 85, 247, 0.82), Color.rgb(233, 213, 255));

        quietOrbMat = makeMaterial(Color.rgb(52, 211, 153), Color.rgb(209, 250, 229));
        captureRingMat = makeMaterial(Color.rgb(248, 113, 113), Color.rgb(254, 202, 202));
        selectedRingMat = makeMaterial(Color.rgb(251, 191, 36), Color.rgb(254, 243, 199));
        hintBeaconMat = makeMaterial(Color.rgb(192, 132, 252), Color.rgb(243, 232, 255));

        // Camera rig
        cameraYaw = new Rotate(DEFAULT_YAW, Rotate.Y_AXIS);
        cameraPitch = new Rotate(DEFAULT_PITCH, Rotate.X_AXIS);
        cameraDistance = new Translate(0, 0, DEFAULT_ZOOM);

        build3DWorld();
        SubScene subScene = buildSubScene();
        Pane viewportContainer = wrapSubScene(subScene);

        setCenter(viewportContainer);
        setBottom(buildControlsBar());
    }

    public void setCameraInteractionListener(CameraInteractionListener listener) {
        this.cameraListener = listener;
    }

    private PhongMaterial makeMaterial(Color diffuse, Color specular) {
        PhongMaterial mat = new PhongMaterial(diffuse);
        mat.setSpecularColor(specular);
        mat.setSpecularPower(28.0);
        return mat;
    }

    private void build3DWorld() {
        // Lighting setup: warm key light, cool fill light, and soft ambient light
        AmbientLight ambient = new AmbientLight(Color.rgb(140, 148, 168));

        PointLight keyLight = new PointLight(Color.rgb(255, 250, 240));
        keyLight.setTranslateX(-460);
        keyLight.setTranslateY(-680);
        keyLight.setTranslateZ(-520);

        PointLight fillLight = new PointLight(Color.rgb(165, 195, 255));
        fillLight.setTranslateX(520);
        fillLight.setTranslateY(-240);
        fillLight.setTranslateZ(520);

        PointLight underLight = new PointLight(Color.rgb(120, 130, 160));
        underLight.setTranslateX(0);
        underLight.setTranslateY(560);
        underLight.setTranslateZ(-300);

        worldRoot.getChildren().addAll(ambient, keyLight, fillLight, underLight);

        // Corner vertical support pillars connecting Bottom -> Middle -> Top
        PhongMaterial pillarMat = makeMaterial(Color.rgb(100, 116, 139, 0.72), Color.rgb(203, 213, 225));
        double halfEdge = BOARD_SPAN / 2.0 + 10.0;
        double[][] corners = {
                {-halfEdge, -halfEdge}, {halfEdge, -halfEdge},
                {-halfEdge,  halfEdge}, {halfEdge,  halfEdge}
        };
        for (int i = 0; i < 4; i++) {
            Cylinder pillar = new Cylinder(4.0, levelSpacing * 2.0 + 16.0);
            pillar.setMaterial(pillarMat);
            pillar.setTranslateX(corners[i][0]);
            pillar.setTranslateZ(corners[i][1]);
            pillar.setMouseTransparent(true);
            cornerPillars[i] = pillar;
            structureGroup.getChildren().add(pillar);
        }

        // Level frame borders (color-coded per level: Bottom=Bronze/Amber, Middle=Sapphire, Top=Amethyst)
        Color[] frameColors = {
                Color.rgb(217, 119, 6),   // Bottom L1
                Color.rgb(14, 165, 233),  // Middle L2
                Color.rgb(139, 92, 246)   // Top L3
        };

        for (int l = 0; l < Position3D.LEVELS; l++) {
            levelPieceGroups[l] = new Group();
            levelMarkerGroups[l] = new Group();
            levelTileGroups[l] = new Group();
            levelFrameGroups[l] = buildBoardFrame(frameColors[l]);
        }

        // Build all 3 x 8 x 8 tiles
        for (int l = 0; l < Position3D.LEVELS; l++) {
            for (int r = 0; r < Position3D.ROWS; r++) {
                for (int c = 0; c < Position3D.COLS; c++) {
                    final Position3D pos = new Position3D(l, r, c);
                    Box tile = new Box(TILE_SIZE - 1.8, TILE_THICKNESS, TILE_SIZE - 1.8);
                    tile.setTranslateX(colToX(c));
                    tile.setTranslateZ(rowToZ(r));
                    tile.setUserData(pos);
                    tile.setOnMouseClicked(new EventHandler<MouseEvent>() {
                        @Override
                        public void handle(MouseEvent event) {
                            if (!wasDragged && clickHandler != null) {
                                clickHandler.onSquareClicked(pos);
                                event.consume();
                            }
                        }
                    });
                    tileBoxes[l][r][c] = tile;
                    levelTileGroups[l].getChildren().add(tile);
                }
            }
        }

        // Add opaque layers FIRST, translucent board tile layers LAST so pieces below
        // remain crisply visible right through upper semi-transparent glass boards!
        worldRoot.getChildren().add(structureGroup);
        for (int l = 0; l < Position3D.LEVELS; l++) {
            worldRoot.getChildren().add(levelFrameGroups[l]);
            worldRoot.getChildren().add(levelPieceGroups[l]);
            worldRoot.getChildren().add(levelMarkerGroups[l]);
        }
        for (int l = 0; l < Position3D.LEVELS; l++) {
            worldRoot.getChildren().add(levelTileGroups[l]);
        }

        applyLevelVerticalPositions();
    }

    private Group buildBoardFrame(Color accentColor) {
        Group frame = new Group();
        PhongMaterial mat = makeMaterial(accentColor, Color.WHITE);
        double outer = BOARD_SPAN + 24.0;
        double barThickness = 8.0;
        double barHeight = 8.5;
        double edgeOffset = BOARD_SPAN / 2.0 + 8.0;

        Box frontBar = new Box(outer, barHeight, barThickness);
        frontBar.setMaterial(mat);
        frontBar.setTranslateZ(-edgeOffset);

        Box backBar = new Box(outer, barHeight, barThickness);
        backBar.setMaterial(mat);
        backBar.setTranslateZ(edgeOffset);

        Box leftBar = new Box(barThickness, barHeight, BOARD_SPAN + 8.0);
        leftBar.setMaterial(mat);
        leftBar.setTranslateX(-edgeOffset);

        Box rightBar = new Box(barThickness, barHeight, BOARD_SPAN + 8.0);
        rightBar.setMaterial(mat);
        rightBar.setTranslateX(edgeOffset);

        frame.getChildren().addAll(frontBar, backBar, leftBar, rightBar);
        frame.setMouseTransparent(true);
        return frame;
    }

    private SubScene buildSubScene() {
        PerspectiveCamera camera = new PerspectiveCamera(true);
        camera.setNearClip(10.0);
        camera.setFarClip(5000.0);
        camera.setFieldOfView(38.0);

        Group cameraPivot = new Group(camera);
        camera.getTransforms().add(cameraDistance);
        cameraPivot.getTransforms().addAll(cameraYaw, cameraPitch);
        worldRoot.getChildren().add(cameraPivot);

        SubScene subScene = new SubScene(worldRoot, 820, 620, true, SceneAntialiasing.BALANCED);
        subScene.setFill(Color.rgb(15, 23, 42));
        subScene.setCamera(camera);

        // Mouse drag to orbit camera; click threshold prevents orbit drags from triggering moves
        subScene.setOnMousePressed(new EventHandler<MouseEvent>() {
            @Override
            public void handle(MouseEvent e) {
                dragAnchorX = e.getSceneX();
                dragAnchorY = e.getSceneY();
                wasDragged = false;
            }
        });

        subScene.setOnMouseDragged(new EventHandler<MouseEvent>() {
            @Override
            public void handle(MouseEvent e) {
                double dx = e.getSceneX() - dragAnchorX;
                double dy = e.getSceneY() - dragAnchorY;
                if (!wasDragged && (Math.abs(dx) > 4.0 || Math.abs(dy) > 4.0)) {
                    wasDragged = true;
                }
                if (wasDragged) {
                    cameraYaw.setAngle(cameraYaw.getAngle() + dx * 0.42);
                    double nextPitch = cameraPitch.getAngle() - dy * 0.34;
                    cameraPitch.setAngle(clamp(nextPitch, -84.0, 32.0));
                    dragAnchorX = e.getSceneX();
                    dragAnchorY = e.getSceneY();
                    if (cameraListener != null) {
                        cameraListener.onCameraRotated();
                    }
                }
            }
        });

        // Mouse wheel zoom
        subScene.setOnScroll(new EventHandler<ScrollEvent>() {
            @Override
            public void handle(ScrollEvent e) {
                double delta = e.getDeltaY() * 1.4;
                double nextZ = clamp(cameraDistance.getZ() + delta, -2000.0, -480.0);
                cameraDistance.setZ(nextZ);
                if (cameraListener != null) {
                    cameraListener.onCameraZoomed();
                }
            }
        });

        return subScene;
    }

    private Pane wrapSubScene(SubScene subScene) {
        Pane holder = new Pane(subScene);
        holder.setMinSize(220, 220);
        subScene.widthProperty().bind(holder.widthProperty());
        subScene.heightProperty().bind(holder.heightProperty());

        // Floating legend badge in top-left corner of the 3D viewport
        Label levelLegend = new Label(
                "  L3 TOP (Purple)   |   L2 MIDDLE (Cyan)   |   L1 BOTTOM (Amber)   \u2022   Drag: Orbit   \u2022   Scroll: Zoom  ");
        levelLegend.setStyle(
                "-fx-background-color: rgba(15, 23, 42, 0.78);"
                        + "-fx-text-fill: #cbd5e1;"
                        + "-fx-font-size: 11px;"
                        + "-fx-background-radius: 6;"
                        + "-fx-border-color: rgba(148, 163, 184, 0.25);"
                        + "-fx-border-radius: 6;"
                        + "-fx-padding: 5 8 5 8;");
        levelLegend.setMouseTransparent(true);

        StackPane overlay = new StackPane(holder, levelLegend);
        StackPane.setAlignment(levelLegend, Pos.TOP_LEFT);
        StackPane.setMargin(levelLegend, new Insets(10, 0, 0, 10));
        overlay.setMinSize(220, 220);
        return overlay;
    }

    private HBox buildControlsBar() {
        HBox bar = new HBox(10);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(7, 12, 7, 12));
        bar.setStyle("-fx-background-color: #1e293b; -fx-border-color: #334155; -fx-border-width: 1 0 0 0;");

        Label camLabel = styledSmallLabel("Camera:");
        Button isoBtn = makePresetButton("Isometric", DEFAULT_YAW, DEFAULT_PITCH, DEFAULT_ZOOM);
        Button frontBtn = makePresetButton("Front", 0.0, -24.0, -1100.0);
        Button sideBtn = makePresetButton("Side", -90.0, -18.0, -1120.0);
        Button topBtn = makePresetButton("Top", 0.0, -78.0, -1180.0);

        Label spacingLabel = styledSmallLabel("Spacing:");
        Slider spacingSlider = new Slider(95, 250, levelSpacing);
        spacingSlider.setPrefWidth(95);
        spacingSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            levelSpacing = newVal.doubleValue();
            applyLevelVerticalPositions();
        });

        Label opacityLabel = styledSmallLabel("Glass:");
        Slider opacitySlider = new Slider(0.22, 0.92, boardOpacity);
        opacitySlider.setPrefWidth(85);
        opacitySlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            boardOpacity = newVal.doubleValue();
            if (lastRenderState != null) {
                render(lastRenderState);
            }
        });

        Label levelsLabel = styledSmallLabel("Show:");
        CheckBox l1Box = makeLevelCheckbox("L1", 0, "#f59e0b");
        CheckBox l2Box = makeLevelCheckbox("L2", 1, "#38bdf8");
        CheckBox l3Box = makeLevelCheckbox("L3", 2, "#a78bfa");

        bar.getChildren().addAll(
                camLabel, isoBtn, frontBtn, sideBtn, topBtn,
                spacingLabel, spacingSlider,
                opacityLabel, opacitySlider,
                levelsLabel, l1Box, l2Box, l3Box
        );
        return bar;
    }

    private Label styledSmallLabel(String text) {
        Label lbl = new Label(text);
        lbl.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px; -fx-font-weight: bold;");
        return lbl;
    }

    private Button makePresetButton(String label, final double yaw, final double pitch, final double zoom) {
        Button btn = new Button(label);
        btn.setStyle(
                "-fx-background-color: #334155; -fx-text-fill: #e2e8f0; -fx-font-size: 11px;"
                        + "-fx-padding: 3 9 3 9; -fx-background-radius: 5; -fx-cursor: hand;");
        btn.setOnAction(e -> {
            setCameraAngles(yaw, pitch, zoom);
            if (cameraListener != null) {
                cameraListener.onCameraRotated();
            }
        });
        return btn;
    }

    private CheckBox makeLevelCheckbox(String label, final int levelIndex, String accentHex) {
        CheckBox cb = new CheckBox(label);
        cb.setSelected(true);
        cb.setStyle("-fx-text-fill: " + accentHex + "; -fx-font-size: 11px; -fx-font-weight: bold;");
        cb.selectedProperty().addListener((obs, oldVal, newVal) -> {
            levelVisible[levelIndex] = newVal.booleanValue();
            updateLevelVisibility();
        });
        return cb;
    }

    public void setCameraAngles(double yaw, double pitch, double zoom) {
        cameraYaw.setAngle(yaw);
        cameraPitch.setAngle(pitch);
        cameraDistance.setZ(zoom);
    }

    public void resetCamera() {
        setCameraAngles(DEFAULT_YAW, DEFAULT_PITCH, DEFAULT_ZOOM);
    }

    private void applyLevelVerticalPositions() {
        for (int l = 0; l < Position3D.LEVELS; l++) {
            double y = levelToY(l);
            levelTileGroups[l].setTranslateY(y);
            levelFrameGroups[l].setTranslateY(y);
            levelPieceGroups[l].setTranslateY(y - TILE_THICKNESS / 2.0);
            levelMarkerGroups[l].setTranslateY(y - TILE_THICKNESS / 2.0);
        }
        double pillarHeight = levelSpacing * 2.0 + 18.0;
        for (Cylinder pillar : cornerPillars) {
            pillar.setHeight(pillarHeight);
        }
    }

    private void updateLevelVisibility() {
        for (int l = 0; l < Position3D.LEVELS; l++) {
            boolean vis = levelVisible[l];
            levelTileGroups[l].setVisible(vis);
            levelFrameGroups[l].setVisible(vis);
            levelPieceGroups[l].setVisible(vis);
            levelMarkerGroups[l].setVisible(vis);
        }
    }

    /**
     * Synchronizes all 3D board tiles, pieces, and visual highlight markers with {@code state}.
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

        // Build per-level translucent light/dark tile materials using current boardOpacity
        PhongMaterial[] lightMats = {
                makeMaterial(Color.rgb(241, 224, 198, boardOpacity), Color.rgb(255, 248, 236)), // Bottom warm
                makeMaterial(Color.rgb(214, 232, 248, boardOpacity), Color.rgb(240, 249, 255)), // Middle cool
                makeMaterial(Color.rgb(230, 220, 248, boardOpacity), Color.rgb(245, 240, 255))  // Top royal
        };
        PhongMaterial[] darkMats = {
                makeMaterial(Color.rgb(120, 92, 68, boardOpacity), Color.rgb(180, 148, 120)),
                makeMaterial(Color.rgb(58, 92, 126, boardOpacity), Color.rgb(130, 175, 215)),
                makeMaterial(Color.rgb(92, 72, 134, boardOpacity), Color.rgb(168, 145, 215))
        };

        for (int l = 0; l < Position3D.LEVELS; l++) {
            levelPieceGroups[l].getChildren().clear();
            levelMarkerGroups[l].getChildren().clear();

            for (int r = 0; r < Position3D.ROWS; r++) {
                for (int c = 0; c < Position3D.COLS; c++) {
                    final Position3D pos = new Position3D(l, r, c);
                    Box tile = tileBoxes[l][r][c];
                    boolean isLight = ((r + c) % 2 == 1);

                    // Priority order for tile highlighting
                    if (pos.equals(checkedKing)) {
                        tile.setMaterial(checkTileMat);
                    } else if (pos.equals(selected)) {
                        tile.setMaterial(selectedMat);
                        addRingMarker(l, r, c, selectedRingMat, 21.0, 4.0);
                    } else if (captureMoves.contains(pos)) {
                        tile.setMaterial(captureTileMat);
                        addRingMarker(l, r, c, captureRingMat, 22.0, 5.0);
                    } else if (quietMoves.contains(pos)) {
                        tile.setMaterial(quietMoveTileMat);
                        addQuietMoveOrb(l, r, c);
                    } else if (hintSquares.contains(pos)) {
                        tile.setMaterial(hintTileMat);
                        addHintBeacon(l, r, c);
                    } else if (lastMove != null && (pos.equals(lastMove.getFrom()) || pos.equals(lastMove.getTo()))) {
                        tile.setMaterial(lastMoveTileMat);
                    } else {
                        tile.setMaterial(isLight ? lightMats[l] : darkMats[l]);
                    }

                    // Render 3D piece if present on this square
                    Piece piece = board.getPiece(pos);
                    if (piece != null) {
                        Group pieceNode = pieceFactory.createPieceNode(piece);
                        pieceNode.setTranslateX(colToX(c));
                        pieceNode.setTranslateZ(rowToZ(r));
                        pieceNode.setUserData(pos);
                        // Slight visual lift for the currently selected piece
                        if (pos.equals(selected)) {
                            pieceNode.setTranslateY(-9.0);
                        }
                        attachClickHandler(pieceNode, pos);
                        levelPieceGroups[l].getChildren().add(pieceNode);
                    }
                }
            }
        }
    }

    private void attachClickHandler(Node node, final Position3D pos) {
        node.setOnMouseClicked(new EventHandler<MouseEvent>() {
            @Override
            public void handle(MouseEvent event) {
                if (!wasDragged && clickHandler != null) {
                    clickHandler.onSquareClicked(pos);
                    event.consume();
                }
            }
        });
    }

    private void addQuietMoveOrb(int level, int row, int col) {
        final Position3D pos = new Position3D(level, row, col);
        Sphere orb = new Sphere(8.5);
        orb.setMaterial(quietOrbMat);
        orb.setTranslateX(colToX(col));
        orb.setTranslateY(-10.0);
        orb.setTranslateZ(rowToZ(row));
        attachClickHandler(orb, pos);
        levelMarkerGroups[level].getChildren().add(orb);
    }

    private void addRingMarker(int level, int row, int col, PhongMaterial mat, double radius, double height) {
        Cylinder pad = new Cylinder(radius, height);
        pad.setMaterial(mat);
        pad.setTranslateX(colToX(col));
        pad.setTranslateY(-height / 2.0);
        pad.setTranslateZ(rowToZ(row));
        pad.setMouseTransparent(true);
        levelMarkerGroups[level].getChildren().add(pad);
    }

    private void addHintBeacon(int level, int row, int col) {
        Cylinder beacon = new Cylinder(19.0, 4.5);
        beacon.setMaterial(hintBeaconMat);
        beacon.setTranslateX(colToX(col));
        beacon.setTranslateY(-2.5);
        beacon.setTranslateZ(rowToZ(row));
        beacon.setMouseTransparent(true);
        levelMarkerGroups[level].getChildren().add(beacon);
    }

    private double levelToY(int level) {
        // Level 0 (Bottom) = +levelSpacing, Level 1 (Middle) = 0, Level 2 (Top) = -levelSpacing
        return (1 - level) * levelSpacing;
    }

    private double colToX(int col) {
        return (col - 3.5) * TILE_SIZE;
    }

    private double rowToZ(int row) {
        return (row - 3.5) * TILE_SIZE;
    }

    private static double clamp(double val, double min, double max) {
        return Math.max(min, Math.min(max, val));
    }
}
