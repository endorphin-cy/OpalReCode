package wtf.opal;

/**
 * This project uses Loom split environment source sets.
 *
 * The main source-set may be empty for client-only modules; however, Fabric's dev launcher
 * emits warnings (and some environments behave poorly) when {@code build/classes/java/main}
 * does not exist. Keeping a tiny class here ensures the directory is generated.
 */
public final class MainDummy {
    private MainDummy() {
    }
}

