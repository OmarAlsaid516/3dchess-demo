package com.chess3d;

import com.chess3d.ui.Chess3DApp;

/**
 * Non-Application entry point for launching Millennium 3D Chess cleanly across
 * both modern modular JDKs (Java 17/21+ with OpenJFX) and Java 8 JREs.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        Chess3DApp.main(args);
    }
}
