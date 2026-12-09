package com.chess3d;

import com.chess3d.engine.GameEngine;
import com.chess3d.engine.MoveValidator;
import com.chess3d.engine.SimpleAI;
import com.chess3d.model.Board3D;
import com.chess3d.model.GameStatus;
import com.chess3d.model.Move;
import com.chess3d.model.Piece;
import com.chess3d.model.PieceColor;
import com.chess3d.model.PieceType;
import com.chess3d.model.Position3D;
import com.chess3d.tutorial.TutorialManager;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Self-contained automated verification suite for the 3D Chess model, rules engine,
 * check/checkmate/stalemate validation, special moves, AI, and interactive tutorial puzzle.
 */
public class Chess3DTestSuite {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        runTest("Standard Millennium 3D Board Setup", new Runnable() {
            @Override public void run() { testStandardSetup(); }
        });
        runTest("Vertical Rook Movement & Blocking", new Runnable() {
            @Override public void run() { testVerticalRook(); }
        });
        runTest("3D Bishop Planar & True Space Diagonals", new Runnable() {
            @Override public void run() { test3DBishop(); }
        });
        runTest("3D Knight Jumps Across 1 & 2 Levels Over Obstacles", new Runnable() {
            @Override public void run() { test3DKnight(); }
        });
        runTest("3D Pawn Climb, Capture, En Passant & Promotion", new Runnable() {
            @Override public void run() { test3DPawnRules(); }
        });
        runTest("Castling Blocked by Vertical 3D Attack", new Runnable() {
            @Override public void run() { testCastlingWith3DAttack(); }
        });
        runTest("Vertical Pin & King Safety Filtering", new Runnable() {
            @Override public void run() { testVerticalPin(); }
        });
        runTest("3D Stalemate Detection", new Runnable() {
            @Override public void run() { test3DStalemate(); }
        });
        runTest("GameEngine Turn Tracking, Capture & Undo", new Runnable() {
            @Override public void run() { testEngineUndoAndHistory(); }
        });
        runTest("Tutorial Steps 1-5 & Unique Mate-in-1 3D Checkmate Puzzle", new Runnable() {
            @Override public void run() { testTutorialFlowAndCheckmatePuzzle(); }
        });
        runTest("SimpleAI Legal Move Generation", new Runnable() {
            @Override public void run() { testSimpleAI(); }
        });

        System.out.println("\n========================================");
        System.out.println("Tests Passed: " + passed + " | Failed: " + failed);
        System.out.println("========================================");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testStandardSetup() {
        Board3D board = new Board3D();
        board.setupStandardGame();

        assertEquals(16, board.getPiecePositions(PieceColor.WHITE).size(), "White should have 16 pieces");
        assertEquals(16, board.getPiecePositions(PieceColor.BLACK).size(), "Black should have 16 pieces");
        assertEquals(Position3D.fromAlgebraic("1e1"), board.findKing(PieceColor.WHITE), "White King on 1e1");
        assertEquals(Position3D.fromAlgebraic("3e8"), board.findKing(PieceColor.BLACK), "Black King on 3e8");

        // Middle level (L2) starts completely empty
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                assertTrue(board.getPiece(1, r, c) == null, "Middle level should start empty");
            }
        }
    }

    private static void testVerticalRook() {
        Board3D board = new Board3D();
        MoveValidator validator = new MoveValidator();

        Position3D rookPos = Position3D.fromAlgebraic("1d4");
        board.setPiece(rookPos, new Piece(PieceType.ROOK, PieceColor.WHITE, true));
        board.setPiece(Position3D.fromAlgebraic("3d4"), new Piece(PieceType.PAWN, PieceColor.BLACK, true));

        Set<Position3D> targets = destinationsOf(validator.getLegalMovesFrom(board, rookPos));
        assertTrue(targets.contains(Position3D.fromAlgebraic("2d4")), "Rook can move vertically to 2d4");
        assertTrue(targets.contains(Position3D.fromAlgebraic("3d4")), "Rook can capture vertically on 3d4");

        // Place a blocker on 2d4 -> Rook can no longer reach 3d4
        board.setPiece(Position3D.fromAlgebraic("2d4"), new Piece(PieceType.PAWN, PieceColor.WHITE, true));
        Set<Position3D> blockedTargets = destinationsOf(validator.getLegalMovesFrom(board, rookPos));
        assertTrue(!blockedTargets.contains(Position3D.fromAlgebraic("2d4")), "Friendly pawn blocks 2d4");
        assertTrue(!blockedTargets.contains(Position3D.fromAlgebraic("3d4")), "Blocker on 2d4 prevents reaching 3d4");
    }

    private static void test3DBishop() {
        Board3D board = new Board3D();
        MoveValidator validator = new MoveValidator();

        Position3D bishopPos = Position3D.fromAlgebraic("1c1");
        board.setPiece(bishopPos, new Piece(PieceType.BISHOP, PieceColor.WHITE, true));
        board.setPiece(Position3D.fromAlgebraic("3e3"), new Piece(PieceType.ROOK, PieceColor.BLACK, true));

        Set<Position3D> targets = destinationsOf(validator.getLegalMovesFrom(board, bishopPos));
        // True 3D space diagonal: (+1,+1,+1) -> 2d2 -> 3e3
        assertTrue(targets.contains(Position3D.fromAlgebraic("2d2")), "Bishop steps along 3D space diagonal to 2d2");
        assertTrue(targets.contains(Position3D.fromAlgebraic("3e3")), "Bishop captures along 3D space diagonal on 3e3");
        // Planar cross-level diagonals: (+1,+1,0) -> 2c2 -> 3c3 and (+1,0,+1) -> 2d1 -> 3e1
        assertTrue(targets.contains(Position3D.fromAlgebraic("3c3")), "Bishop moves on vertical-rank diagonal to 3c3");
        assertTrue(targets.contains(Position3D.fromAlgebraic("3e1")), "Bishop moves on vertical-file diagonal to 3e1");
        // Should NOT move straight vertically like a Rook
        assertTrue(!targets.contains(Position3D.fromAlgebraic("2c1")), "Bishop cannot move straight vertically");
    }

    private static void test3DKnight() {
        Board3D board = new Board3D();
        MoveValidator validator = new MoveValidator();

        Position3D knightPos = Position3D.fromAlgebraic("1e4");
        board.setPiece(knightPos, new Piece(PieceType.KNIGHT, PieceColor.WHITE, true));
        // Box the knight in with friendly pawns
        board.setPiece(Position3D.fromAlgebraic("1e5"), new Piece(PieceType.PAWN, PieceColor.WHITE, true));
        board.setPiece(Position3D.fromAlgebraic("2e4"), new Piece(PieceType.PAWN, PieceColor.WHITE, true));
        board.setPiece(Position3D.fromAlgebraic("2e5"), new Piece(PieceType.PAWN, PieceColor.WHITE, true));
        board.setPiece(Position3D.fromAlgebraic("3e5"), new Piece(PieceType.QUEEN, PieceColor.BLACK, true));

        Set<Position3D> targets = destinationsOf(validator.getLegalMovesFrom(board, knightPos));
        assertTrue(targets.contains(Position3D.fromAlgebraic("3e5")), "Knight jumps (+2L, +1R, 0C) to 3e5");
        assertTrue(targets.contains(Position3D.fromAlgebraic("3f4")), "Knight jumps (+2L, 0R, +1C) to 3f4");
        assertTrue(targets.contains(Position3D.fromAlgebraic("2e6")), "Knight jumps (+1L, +2R, 0C) to 2e6");
        assertTrue(targets.contains(Position3D.fromAlgebraic("2g4")), "Knight jumps (+1L, 0R, +2C) to 2g4");
        assertTrue(targets.contains(Position3D.fromAlgebraic("1f6")), "Knight keeps standard 2D jumps like 1f6");
    }

    private static void test3DPawnRules() {
        GameEngine engine = new GameEngine();
        Board3D board = new Board3D();

        // White pawn on 1e2 can advance to 1e3, double-step to 1e4, climb vertically to 2e2, and capture 3D diagonally on 2d3
        board.setPiece(Position3D.fromAlgebraic("1e1"), new Piece(PieceType.KING, PieceColor.WHITE, true));
        board.setPiece(Position3D.fromAlgebraic("3e8"), new Piece(PieceType.KING, PieceColor.BLACK, true));
        board.setPiece(Position3D.fromAlgebraic("1e2"), new Piece(PieceType.PAWN, PieceColor.WHITE, false));
        board.setPiece(Position3D.fromAlgebraic("2d3"), new Piece(PieceType.PAWN, PieceColor.BLACK, true));
        engine.loadCustomPosition(board, PieceColor.WHITE);

        Set<Position3D> moves = destinationsOf(engine.getLegalMovesForCurrentPlayer(Position3D.fromAlgebraic("1e2")));
        assertTrue(moves.contains(Position3D.fromAlgebraic("1e3")), "Pawn 1-step forward");
        assertTrue(moves.contains(Position3D.fromAlgebraic("1e4")), "Pawn 2-step forward from start");
        assertTrue(moves.contains(Position3D.fromAlgebraic("2e2")), "Pawn vertical climb L1->L2");
        assertTrue(moves.contains(Position3D.fromAlgebraic("2d3")), "Pawn 3D diagonal capture");

        // Test En Passant on Level 1
        Board3D epBoard = new Board3D();
        epBoard.setPiece(Position3D.fromAlgebraic("1a1"), new Piece(PieceType.KING, PieceColor.WHITE, true));
        epBoard.setPiece(Position3D.fromAlgebraic("3h8"), new Piece(PieceType.KING, PieceColor.BLACK, true));
        epBoard.setPiece(Position3D.fromAlgebraic("1d4"), new Piece(PieceType.PAWN, PieceColor.BLACK, true));
        epBoard.setPiece(Position3D.fromAlgebraic("1e2"), new Piece(PieceType.PAWN, PieceColor.WHITE, false));
        engine.loadCustomPosition(epBoard, PieceColor.WHITE);

        Move dbl = engine.tryMove(Position3D.fromAlgebraic("1e2"), Position3D.fromAlgebraic("1e4"), null);
        assertTrue(dbl != null, "White pawn double-step succeeds");
        Move ep = engine.tryMove(Position3D.fromAlgebraic("1d4"), Position3D.fromAlgebraic("1e3"), null);
        assertTrue(ep != null && ep.isEnPassant(), "Black captures en passant on 1e3");
        assertTrue(engine.getBoard().isEmpty(Position3D.fromAlgebraic("1e4")), "Captured pawn removed by en passant");

        // Test Promotion on Top rank 8 (3a8)
        Board3D promoBoard = new Board3D();
        promoBoard.setPiece(Position3D.fromAlgebraic("1e1"), new Piece(PieceType.KING, PieceColor.WHITE, true));
        promoBoard.setPiece(Position3D.fromAlgebraic("3h8"), new Piece(PieceType.KING, PieceColor.BLACK, true));
        promoBoard.setPiece(Position3D.fromAlgebraic("2a8"), new Piece(PieceType.PAWN, PieceColor.WHITE, true));
        engine.loadCustomPosition(promoBoard, PieceColor.WHITE);

        List<Move> promoOptions = engine.findMatchingLegalMoves(
                Position3D.fromAlgebraic("2a8"), Position3D.fromAlgebraic("3a8"));
        assertEquals(4, promoOptions.size(), "Vertical promotion onto 3a8 offers 4 promotion pieces");
        Move promoted = engine.tryMove(Position3D.fromAlgebraic("2a8"), Position3D.fromAlgebraic("3a8"), PieceType.QUEEN);
        assertTrue(promoted != null && promoted.isPromotion(), "Pawn promotes vertically on 3a8");
        assertEquals(PieceType.QUEEN, engine.getBoard().getPiece(Position3D.fromAlgebraic("3a8")).getType(),
                "Promoted piece is a Queen");
    }

    private static void testCastlingWith3DAttack() {
        Board3D board = new Board3D();
        MoveValidator validator = new MoveValidator();

        board.setPiece(Position3D.fromAlgebraic("1e1"), new Piece(PieceType.KING, PieceColor.WHITE, false));
        board.setPiece(Position3D.fromAlgebraic("1h1"), new Piece(PieceType.ROOK, PieceColor.WHITE, false));
        board.setPiece(Position3D.fromAlgebraic("3e8"), new Piece(PieceType.KING, PieceColor.BLACK, false));

        Set<Position3D> freeCastle = destinationsOf(validator.getLegalMovesFrom(board, Position3D.fromAlgebraic("1e1")));
        assertTrue(freeCastle.contains(Position3D.fromAlgebraic("1g1")), "White can castle kingside when clear");

        // Black Rook directly above 1f1 on Top 3f1 attacks transit square 1f1 vertically!
        board.setPiece(Position3D.fromAlgebraic("3f1"), new Piece(PieceType.ROOK, PieceColor.BLACK, true));
        Set<Position3D> blockedCastle = destinationsOf(validator.getLegalMovesFrom(board, Position3D.fromAlgebraic("1e1")));
        assertTrue(!blockedCastle.contains(Position3D.fromAlgebraic("1g1")),
                "Vertical attack from 3f1 on 1f1 prevents kingside castling");
    }

    private static void testVerticalPin() {
        Board3D board = new Board3D();
        MoveValidator validator = new MoveValidator();

        board.setPiece(Position3D.fromAlgebraic("1e1"), new Piece(PieceType.KING, PieceColor.WHITE, true));
        board.setPiece(Position3D.fromAlgebraic("2e1"), new Piece(PieceType.ROOK, PieceColor.WHITE, true));
        board.setPiece(Position3D.fromAlgebraic("3e1"), new Piece(PieceType.ROOK, PieceColor.BLACK, true));
        board.setPiece(Position3D.fromAlgebraic("3h8"), new Piece(PieceType.KING, PieceColor.BLACK, true));

        // White Rook on 2e1 is vertically pinned between Black Rook on 3e1 and White King on 1e1!
        Set<Position3D> rookMoves = destinationsOf(validator.getLegalMovesFrom(board, Position3D.fromAlgebraic("2e1")));
        assertEquals(1, rookMoves.size(), "Vertically pinned Rook can only capture the pinning Rook on 3e1");
        assertTrue(rookMoves.contains(Position3D.fromAlgebraic("3e1")), "Pinned Rook can capture on 3e1");
    }

    private static void test3DStalemate() {
        Board3D board = new Board3D();
        MoveValidator validator = new MoveValidator();

        // Corner Black King at 3h8 with no legal moves and NOT in check
        board.setPiece(Position3D.fromAlgebraic("3h8"), new Piece(PieceType.KING, PieceColor.BLACK, true));
        board.setPiece(Position3D.fromAlgebraic("3f7"), new Piece(PieceType.QUEEN, PieceColor.WHITE, true)); // covers 3g8,3g7,3h7,2g7,2g8?
        board.setPiece(Position3D.fromAlgebraic("2f7"), new Piece(PieceType.QUEEN, PieceColor.WHITE, true)); // covers 2g7,2h7,2g8,2h8?
        board.setPiece(Position3D.fromAlgebraic("1a1"), new Piece(PieceType.KING, PieceColor.WHITE, true));

        // Wait: 2f7 Queen -> 3h8 is (+1, +1, +2) NOT a ray; 3f7 Queen -> 3h8 is (0, +1, +2) NOT a ray!
        // Let's verify 3h8 is NOT in check, and every neighbor (3g8,3g7,3h7,2g8,2h8,2g7,2h7) IS covered!
        // 3f7 covers: 3g7, 3h7, 3g8 (2D diag), 2g7 (3D diag), 2g8 (Wait: 3f7->2g8 is (-1,+1,+1) YES!).
        // 2f7 covers: 2g7, 2h7, 2g8 (2D diag), and add 2a8 Rook to cover 2h8!
        board.setPiece(Position3D.fromAlgebraic("2a8"), new Piece(PieceType.ROOK, PieceColor.WHITE, true));

        assertTrue(!validator.isInCheck(board, PieceColor.BLACK), "Black King on 3h8 is not in check");
        assertEquals(GameStatus.STALEMATE, validator.evaluateStatus(board, PieceColor.BLACK),
                "Position should evaluate to STALEMATE");
    }

    private static void testEngineUndoAndHistory() {
        GameEngine engine = new GameEngine();
        Move m1 = engine.tryMove(Position3D.fromAlgebraic("1e2"), Position3D.fromAlgebraic("1e4"), null);
        assertTrue(m1 != null, "Opening White move succeeds");
        assertEquals(PieceColor.BLACK, engine.getCurrentTurn(), "Turn switches to Black");
        assertEquals(1, engine.getMoveHistory().size(), "Move history has 1 entry");

        assertTrue(engine.undoLastMove(), "Undo succeeds");
        assertEquals(PieceColor.WHITE, engine.getCurrentTurn(), "Turn reverts to White");
        assertEquals(0, engine.getMoveHistory().size(), "Move history cleared on undo");
        assertTrue(engine.getBoard().getPiece(Position3D.fromAlgebraic("1e2")) != null, "Pawn returned to 1e2");
        assertTrue(engine.getBoard().isEmpty(Position3D.fromAlgebraic("1e4")), "1e4 is empty again");
    }

    private static void testTutorialFlowAndCheckmatePuzzle() {
        GameEngine engine = new GameEngine();
        TutorialManager tm = new TutorialManager(engine);
        tm.startTutorial();

        // Step 1: Camera rotation & zoom
        assertEquals(0, tm.getCurrentStepIndex(), "Starts at Step 1");
        tm.onCameraRotated();
        assertTrue(!tm.isCurrentStepCompleted(), "Step 1 needs both rotate and zoom");
        tm.onCameraZoomed();
        assertTrue(tm.isCurrentStepCompleted(), "Step 1 completes after rotate + zoom");

        // Step 2: View toggle
        tm.nextStep();
        tm.onViewModeChanged("2D");
        assertTrue(!tm.isCurrentStepCompleted(), "Step 2 asks player to return to 3D");
        tm.onViewModeChanged("3D");
        assertTrue(tm.isCurrentStepCompleted(), "Step 2 completes after returning to 3D");

        // Step 3: Vertical Rook
        tm.nextStep();
        Move rookMove = engine.tryMove(Position3D.fromAlgebraic("1d4"), Position3D.fromAlgebraic("3d4"), null);
        assertTrue(rookMove != null, "Vertical Rook capture 1d4 x 3d4 is legal");
        tm.onMoveExecuted(rookMove);
        assertTrue(tm.isCurrentStepCompleted(), "Step 3 completes on vertical Rook capture");

        // Step 4: 3D Bishop
        tm.nextStep();
        Move bishopMove = engine.tryMove(Position3D.fromAlgebraic("1c1"), Position3D.fromAlgebraic("3e3"), null);
        assertTrue(bishopMove != null, "3D Bishop space diagonal 1c1 x 3e3 is legal");
        tm.onMoveExecuted(bishopMove);
        assertTrue(tm.isCurrentStepCompleted(), "Step 4 completes on 3D Bishop capture");

        // Step 5: 3D Knight
        tm.nextStep();
        Move knightMove = engine.tryMove(Position3D.fromAlgebraic("1e4"), Position3D.fromAlgebraic("3e5"), null);
        assertTrue(knightMove != null, "3D Knight jump 1e4 x 3e5 is legal");
        tm.onMoveExecuted(knightMove);
        assertTrue(tm.isCurrentStepCompleted(), "Step 5 completes on 3D Knight capture");

        // Step 6: Interactive 3D Checkmate Puzzle (verify uniqueness & exact checkmate!)
        tm.nextStep();
        assertEquals(GameStatus.IN_PROGRESS, engine.getStatus(), "Puzzle starts IN_PROGRESS (not already checkmate)");

        // Verify decoy 2h8 -> 3h8 is NOT checkmate (Black King escapes to 2e8!)
        Board3D decoy1 = engine.getBoard().copy();
        decoy1.applyMove(new Move(Position3D.fromAlgebraic("2h8"), Position3D.fromAlgebraic("3h8"),
                decoy1.getPiece(Position3D.fromAlgebraic("2h8")), null));
        assertEquals(GameStatus.CHECK, engine.getValidator().evaluateStatus(decoy1, PieceColor.BLACK),
                "Decoy 2h8->3h8 only gives CHECK because Black King escapes to 2e8");

        // Verify ALL legal moves in the puzzle to confirm 1a8 -> 3a8 is the UNIQUE checkmate-in-1
        List<Move> allWhiteMoves = engine.getValidator().getAllLegalMoves(engine.getBoard(), PieceColor.WHITE);
        int matingMoveCount = 0;
        Move matingMove = null;
        for (Move candidate : allWhiteMoves) {
            Board3D sim = engine.getBoard().copy();
            sim.applyMove(candidate);
            if (engine.getValidator().evaluateStatus(sim, PieceColor.BLACK) == GameStatus.CHECKMATE) {
                matingMoveCount++;
                matingMove = candidate;
            }
        }
        assertEquals(1, matingMoveCount, "Puzzle has a UNIQUE Mate-in-1 solution");
        assertEquals(Position3D.fromAlgebraic("1a8"), matingMove.getFrom(), "Mating move starts at 1a8");
        assertEquals(Position3D.fromAlgebraic("3a8"), matingMove.getTo(), "Mating move lands on 3a8");

        // Execute the solution inside TutorialManager
        Move sol = engine.tryMove(Position3D.fromAlgebraic("1a8"), Position3D.fromAlgebraic("3a8"), null);
        assertTrue(sol != null, "Solution move 1a8->3a8 executes");
        assertEquals(GameStatus.CHECKMATE, engine.getStatus(), "Solution delivers CHECKMATE");
        tm.onMoveExecuted(sol);
        assertTrue(tm.isCurrentStepCompleted(), "Step 6 completes on 3D Checkmate!");
    }

    private static void testSimpleAI() {
        GameEngine engine = new GameEngine();
        SimpleAI ai = new SimpleAI();
        engine.tryMove(Position3D.fromAlgebraic("1e2"), Position3D.fromAlgebraic("1e4"), null);
        Move aiMove = ai.chooseBestMove(engine.getBoard(), PieceColor.BLACK);
        assertTrue(aiMove != null, "AI returns a non-null legal reply");
        assertTrue(engine.executeMove(aiMove), "AI reply is strictly legal");
    }

    private static Set<Position3D> destinationsOf(List<Move> moves) {
        Set<Position3D> set = new HashSet<Position3D>();
        for (Move m : moves) {
            set.add(m.getTo());
        }
        return set;
    }

    private static void runTest(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("[FAIL] " + name + " -> " + t.getMessage());
            t.printStackTrace(System.out);
        }
    }

    private static void assertTrue(boolean condition, String msg) {
        if (!condition) {
            throw new AssertionError(msg);
        }
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(msg + " | expected=" + expected + ", actual=" + actual);
        }
    }
}
