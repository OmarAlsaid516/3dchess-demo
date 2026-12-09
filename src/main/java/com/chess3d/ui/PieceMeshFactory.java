package com.chess3d.ui;

import com.chess3d.model.Piece;
import com.chess3d.model.PieceColor;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Box;
import javafx.scene.shape.Cylinder;
import javafx.scene.shape.Sphere;
import javafx.scene.transform.Rotate;

/**
 * Procedurally builds stylized Staunton-inspired 3D chess pieces using standard JavaFX 3D
 * primitives (zero external 3D asset files required).
 *
 * <p>Each piece sits with its base at {@code y = 0} and rises upward along {@code -Y}
 * (matching JavaFX's right/down/forward 3D coordinate system).
 */
public final class PieceMeshFactory {

    private final PhongMaterial whiteBodyMat;
    private final PhongMaterial whiteAccentMat;
    private final PhongMaterial blackBodyMat;
    private final PhongMaterial blackAccentMat;

    public PieceMeshFactory() {
        whiteBodyMat = new PhongMaterial(Color.rgb(245, 240, 226));
        whiteBodyMat.setSpecularColor(Color.rgb(255, 255, 245));
        whiteBodyMat.setSpecularPower(36.0);

        whiteAccentMat = new PhongMaterial(Color.rgb(220, 178, 88));
        whiteAccentMat.setSpecularColor(Color.rgb(255, 236, 175));
        whiteAccentMat.setSpecularPower(48.0);

        blackBodyMat = new PhongMaterial(Color.rgb(44, 52, 68));
        blackBodyMat.setSpecularColor(Color.rgb(165, 185, 215));
        blackBodyMat.setSpecularPower(40.0);

        blackAccentMat = new PhongMaterial(Color.rgb(148, 170, 205));
        blackAccentMat.setSpecularColor(Color.rgb(220, 235, 255));
        blackAccentMat.setSpecularPower(50.0);
    }

    /**
     * Constructs a 3D {@link Group} representing the given chess piece.
     */
    public Group createPieceNode(Piece piece) {
        PhongMaterial body = (piece.getColor() == PieceColor.WHITE) ? whiteBodyMat : blackBodyMat;
        PhongMaterial accent = (piece.getColor() == PieceColor.WHITE) ? whiteAccentMat : blackAccentMat;

        Group group;
        switch (piece.getType()) {
            case PAWN:
                group = buildPawn(body, accent);
                break;
            case ROOK:
                group = buildRook(body, accent);
                break;
            case KNIGHT:
                group = buildKnight(body, accent, piece.getColor());
                break;
            case BISHOP:
                group = buildBishop(body, accent);
                break;
            case QUEEN:
                group = buildQueen(body, accent);
                break;
            case KING:
                group = buildKing(body, accent);
                break;
            default:
                group = buildPawn(body, accent);
                break;
        }
        return group;
    }

    private void addPlinth(Group g, double radius, PhongMaterial body, PhongMaterial accent) {
        Cylinder base = new Cylinder(radius, 5.5);
        base.setMaterial(body);
        base.setTranslateY(-2.75);

        Cylinder trim = new Cylinder(radius * 0.88, 2.5);
        trim.setMaterial(accent);
        trim.setTranslateY(-6.5);

        g.getChildren().addAll(base, trim);
    }

    private Group buildPawn(PhongMaterial body, PhongMaterial accent) {
        Group g = new Group();
        addPlinth(g, 13.0, body, accent);

        Cylinder stem = new Cylinder(7.2, 16.0);
        stem.setMaterial(body);
        stem.setTranslateY(-15.5);

        Cylinder collar = new Cylinder(9.2, 2.6);
        collar.setMaterial(accent);
        collar.setTranslateY(-24.2);

        Sphere head = new Sphere(8.4);
        head.setMaterial(body);
        head.setTranslateY(-32.0);

        g.getChildren().addAll(stem, collar, head);
        return g;
    }

    private Group buildRook(PhongMaterial body, PhongMaterial accent) {
        Group g = new Group();
        addPlinth(g, 15.0, body, accent);

        Cylinder tower = new Cylinder(10.2, 24.0);
        tower.setMaterial(body);
        tower.setTranslateY(-19.5);

        Cylinder collar = new Cylinder(12.2, 3.0);
        collar.setMaterial(accent);
        collar.setTranslateY(-32.5);

        Cylinder turret = new Cylinder(12.8, 7.0);
        turret.setMaterial(body);
        turret.setTranslateY(-37.0);

        g.getChildren().addAll(tower, collar, turret);

        // Four crenellation battlements on the turret rim
        double offset = 7.6;
        double[][] coords = {{offset, offset}, {offset, -offset}, {-offset, offset}, {-offset, -offset}};
        for (double[] xy : coords) {
            Box merlon = new Box(6.4, 6.2, 6.4);
            merlon.setMaterial(body);
            merlon.setTranslateX(xy[0]);
            merlon.setTranslateY(-43.0);
            merlon.setTranslateZ(xy[1]);
            g.getChildren().add(merlon);
        }
        return g;
    }

    private Group buildKnight(PhongMaterial body, PhongMaterial accent, PieceColor color) {
        Group g = new Group();
        addPlinth(g, 15.0, body, accent);

        // Base column
        Cylinder lower = new Cylinder(9.8, 12.0);
        lower.setMaterial(body);
        lower.setTranslateY(-13.5);

        // Sculpted horse neck & head inside a sub-group so Black faces -Z and White faces +Z
        Group headGroup = new Group();

        Box neck = new Box(11.5, 22.0, 12.5);
        neck.setMaterial(body);
        neck.setTranslateY(-26.5);
        neck.setTranslateZ(-1.5);
        neck.getTransforms().add(new Rotate(16, Rotate.X_AXIS));

        Box mane = new Box(4.5, 20.0, 5.5);
        mane.setMaterial(accent);
        mane.setTranslateY(-28.0);
        mane.setTranslateZ(-7.8);
        mane.getTransforms().add(new Rotate(16, Rotate.X_AXIS));

        Box snout = new Box(10.0, 9.5, 17.0);
        snout.setMaterial(body);
        snout.setTranslateY(-36.5);
        snout.setTranslateZ(6.0);
        snout.getTransforms().add(new Rotate(-18, Rotate.X_AXIS));

        Box earLeft = new Box(3.2, 7.5, 3.6);
        earLeft.setMaterial(accent);
        earLeft.setTranslateX(-3.6);
        earLeft.setTranslateY(-43.2);
        earLeft.setTranslateZ(-1.0);

        Box earRight = new Box(3.2, 7.5, 3.6);
        earRight.setMaterial(accent);
        earRight.setTranslateX(3.6);
        earRight.setTranslateY(-43.2);
        earRight.setTranslateZ(-1.0);

        headGroup.getChildren().addAll(neck, mane, snout, earLeft, earRight);
        if (color == PieceColor.BLACK) {
            headGroup.getTransforms().add(new Rotate(180, Rotate.Y_AXIS));
        }

        g.getChildren().addAll(lower, headGroup);
        return g;
    }

    private Group buildBishop(PhongMaterial body, PhongMaterial accent) {
        Group g = new Group();
        addPlinth(g, 14.5, body, accent);

        Cylinder stem = new Cylinder(8.2, 24.0);
        stem.setMaterial(body);
        stem.setTranslateY(-19.5);

        Cylinder collar = new Cylinder(11.4, 3.0);
        collar.setMaterial(accent);
        collar.setTranslateY(-32.5);

        // Elongated mitre
        Sphere mitre = new Sphere(9.2);
        mitre.setMaterial(body);
        mitre.setScaleX(0.95);
        mitre.setScaleY(1.45);
        mitre.setScaleZ(0.95);
        mitre.setTranslateY(-43.5);

        Sphere finial = new Sphere(3.5);
        finial.setMaterial(accent);
        finial.setTranslateY(-57.5);

        g.getChildren().addAll(stem, collar, mitre, finial);
        return g;
    }

    private Group buildQueen(PhongMaterial body, PhongMaterial accent) {
        Group g = new Group();
        addPlinth(g, 16.5, body, accent);

        Cylinder stem = new Cylinder(9.2, 28.0);
        stem.setMaterial(body);
        stem.setTranslateY(-21.5);

        Cylinder collar = new Cylinder(12.6, 3.2);
        collar.setMaterial(accent);
        collar.setTranslateY(-36.5);

        Cylinder crownBase = new Cylinder(13.2, 7.0);
        crownBase.setMaterial(body);
        crownBase.setTranslateY(-41.5);

        Sphere dome = new Sphere(8.8);
        dome.setMaterial(body);
        dome.setTranslateY(-47.0);

        Sphere topPearl = new Sphere(4.2);
        topPearl.setMaterial(accent);
        topPearl.setTranslateY(-57.5);

        g.getChildren().addAll(stem, collar, crownBase, dome, topPearl);

        // 6 decorative crown points around the coronet
        for (int i = 0; i < 6; i++) {
            double angle = Math.toRadians(i * 60.0);
            Sphere point = new Sphere(2.6);
            point.setMaterial(accent);
            point.setTranslateX(Math.cos(angle) * 11.2);
            point.setTranslateY(-47.5);
            point.setTranslateZ(Math.sin(angle) * 11.2);
            g.getChildren().add(point);
        }
        return g;
    }

    private Group buildKing(PhongMaterial body, PhongMaterial accent) {
        Group g = new Group();
        addPlinth(g, 17.5, body, accent);

        Cylinder stem = new Cylinder(10.0, 31.0);
        stem.setMaterial(body);
        stem.setTranslateY(-23.0);

        Cylinder collar = new Cylinder(13.6, 3.5);
        collar.setMaterial(accent);
        collar.setTranslateY(-39.5);

        Cylinder crown = new Cylinder(13.2, 9.0);
        crown.setMaterial(body);
        crown.setTranslateY(-45.5);

        Cylinder crownTrim = new Cylinder(14.0, 2.4);
        crownTrim.setMaterial(accent);
        crownTrim.setTranslateY(-50.8);

        // Regal 3D cross finial
        Box crossVertical = new Box(4.2, 14.5, 4.2);
        crossVertical.setMaterial(accent);
        crossVertical.setTranslateY(-59.0);

        Box crossHorizontal = new Box(12.0, 3.8, 4.2);
        crossHorizontal.setMaterial(accent);
        crossHorizontal.setTranslateY(-61.0);

        g.getChildren().addAll(stem, collar, crown, crownTrim, crossVertical, crossHorizontal);
        return g;
    }
}
