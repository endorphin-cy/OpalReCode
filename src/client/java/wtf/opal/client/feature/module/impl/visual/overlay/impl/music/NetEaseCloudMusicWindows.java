package wtf.opal.client.feature.module.impl.visual.overlay.impl.music;

import com.sun.jna.Native;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.platform.win32.WinUser;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.win32.StdCallLibrary;
import com.sun.jna.win32.W32APIOptions;

public final class NetEaseCloudMusicWindows {
    private static final String PLAYER_NAME = "NetEase Music";
    private static final UnicodeUser32 USER32 = loadUser32();

    private NetEaseCloudMusicWindows() {
    }

    public static Snapshot readSnapshot() {
        if (USER32 == null) {
            return Snapshot.notFound();
        }

        final WindowMatch match = findCloudMusicWindow();
        if (match == null || match.title().isBlank()) {
            return Snapshot.notFound();
        }

        final ParsedTitle parsed = parseTitle(match.title());
        return new Snapshot(
                PLAYER_NAME,
                parsed.title(),
                parsed.artist(),
                match.title(),
                0L,
                0L,
                !parsed.title().isBlank() || !parsed.artist().isBlank()
        );
    }

    private static WindowMatch findCloudMusicWindow() {
        final WindowMatch[] result = new WindowMatch[1];
        USER32.EnumWindows((hwnd, pointer) -> {
            if (result[0] != null || hwnd == null || !USER32.IsWindowVisible(hwnd)) {
                return true;
            }

            final String title = getWindowTitle(hwnd).trim();
            if (title.isBlank() || isIgnorableTitle(title)) {
                return true;
            }

            final IntByReference pidRef = new IntByReference();
            USER32.GetWindowThreadProcessId(hwnd, pidRef);
            final long pid = Integer.toUnsignedLong(pidRef.getValue());
            if (pid <= 0L) {
                return true;
            }

            final String command = ProcessHandle.of(pid)
                    .flatMap(handle -> handle.info().command())
                    .orElse("")
                    .toLowerCase();
            if (!command.contains("cloudmusic")) {
                return true;
            }

            result[0] = new WindowMatch(title, pid);
            return false;
        }, null);
        return result[0];
    }

    private static String getWindowTitle(final WinDef.HWND window) {
        final char[] buffer = new char[512];
        final int read = USER32.GetWindowTextW(window, buffer, buffer.length);
        return read <= 0 ? "" : new String(buffer, 0, read);
    }

    private static boolean isIgnorableTitle(final String title) {
        final String normalized = title.trim();
        return normalized.equalsIgnoreCase("网易云音乐") || normalized.equalsIgnoreCase("cloudmusic");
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
            String windowTitle,
            long currentTimeMs,
            long totalTimeMs,
            boolean found
    ) {
        public static Snapshot notFound() {
            return new Snapshot("", "", "", "", 0L, 0L, false);
        }
    }

    private record ParsedTitle(String title, String artist) {
    }

    private record WindowMatch(String title, long pid) {
    }

    private interface UnicodeUser32 extends StdCallLibrary {
        boolean EnumWindows(WinUser.WNDENUMPROC lpEnumFunc, WinDef.LPARAM data);

        boolean IsWindowVisible(WinDef.HWND hWnd);

        int GetWindowTextW(WinDef.HWND hWnd, char[] lpString, int nMaxCount);

        int GetWindowThreadProcessId(WinDef.HWND hWnd, IntByReference lpdwProcessId);
    }
}
