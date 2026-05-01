package wtf.opal.client.feature.module.impl.visual.overlay.impl.music;

import com.sun.jna.Native;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.win32.StdCallLibrary;
import com.sun.jna.win32.W32APIOptions;

public final class QQMusicWindows {
    private static final String PLAYER_NAME = "QQMusic";
    private static final String WINDOW_CLASS = "QQMusic_Daemon_Wnd";
    private static final UnicodeUser32 USER32 = loadUser32();

    private QQMusicWindows() {
    }

    public static Snapshot readSnapshot() {
        if (USER32 == null) {
            return Snapshot.notFound();
        }

        final WinDef.HWND window = USER32.FindWindowW(WINDOW_CLASS, null);
        if (window == null) {
            return Snapshot.notFound();
        }

        final String windowTitle = getWindowTitle(window).trim();
        if (windowTitle.isBlank()) {
            return Snapshot.notFound();
        }

        final ParsedTitle parsed = parseTitle(windowTitle);
        return new Snapshot(
                PLAYER_NAME,
                parsed.title,
                parsed.artist,
                "",
                windowTitle,
                0L,
                0L,
                !parsed.title.isBlank() || !parsed.artist.isBlank()
        );
    }

    private static String getWindowTitle(final WinDef.HWND window) {
        final char[] buffer = new char[512];
        final int read = USER32.GetWindowTextW(window, buffer, buffer.length);
        return read <= 0 ? "" : new String(buffer, 0, read);
    }

    private static ParsedTitle parseTitle(final String raw) {
        final String normalized = raw == null ? "" : raw.trim();
        final String[] parts = normalized.split("\\s+-\\s+", 2);
        if (parts.length >= 2) {
            return new ParsedTitle(parts[0].trim(), parts[1].trim());
        }
        return new ParsedTitle(normalized, "");
    }

    private static UnicodeUser32 loadUser32() {
        try {
            return Native.load("user32", UnicodeUser32.class, W32APIOptions.UNICODE_OPTIONS);
        } catch (final Throwable ignored) {
            return null;
        }
    }

    public record Snapshot(
            String player,
            String title,
            String artist,
            String lyric,
            String windowTitle,
            long currentTimeMs,
            long totalTimeMs,
            boolean found
    ) {
        public static Snapshot notFound() {
            return new Snapshot("", "", "", "", "", 0L, 0L, false);
        }
    }

    private record ParsedTitle(String title, String artist) {
    }

    private interface UnicodeUser32 extends StdCallLibrary {
        WinDef.HWND FindWindowW(String lpClassName, String lpWindowName);

        int GetWindowTextW(WinDef.HWND hWnd, char[] lpString, int nMaxCount);
    }
}
