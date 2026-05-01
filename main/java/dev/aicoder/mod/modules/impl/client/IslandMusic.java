package dev.aicoder.mod.modules.impl.client;

import dev.aicoder.Endorphins;
import dev.aicoder.mod.modules.Module;
import dev.aicoder.mod.modules.impl.client.music.IslandMusicApi;
import dev.aicoder.mod.modules.impl.client.music.IslandMusicTrack;
import dev.aicoder.mod.modules.impl.client.music.Lyrics;
import dev.aicoder.mod.modules.impl.client.music.QQMusicWindows;
import dev.aicoder.mod.modules.impl.client.music.NetEaseCloudMusicWindows;
import dev.aicoder.mod.modules.impl.client.music.SmtcMediaBridge;
import dev.aicoder.mod.modules.settings.impl.BooleanSetting;
import dev.aicoder.mod.modules.settings.impl.SliderSetting;
import net.minecraft.client.MinecraftClient;

import java.io.File;
import java.util.List;

public class IslandMusic extends Module {
    public static IslandMusic INSTANCE;

    public final BooleanSetting showTranslated = this.add(new BooleanSetting("ShowTranslated", true));
    public final SliderSetting lyricOffset = this.add(new SliderSetting("LyricOffset", 0, -2000, 2000).setSuffix("ms"));
    public final SliderSetting pollDelay = this.add(new SliderSetting("PollDelay", 500, 200, 3000).setSuffix("ms"));

    private volatile IslandMusicTrack track;
    private volatile boolean loading;
    private volatile String status = "Idle";
    private volatile boolean connected;
    private volatile boolean playing;
    private volatile long durationMs;
    private volatile long positionMs;
    private volatile long positionUpdatedAtMs;
    private volatile boolean timelineReliable;
    private volatile boolean workerRunning;
    private volatile long trackLoadedAtMs;
    private volatile String activeTrackKey = "";
    private volatile String activeSource = "";
    private volatile String activePlayerName = "";
    private volatile long lastSnapshotPositionMs;
    private volatile long lastSnapshotDurationMs;
    private volatile long lastSnapshotAtMs;
    private volatile String lastSnapshotTrackKey = "";
    private volatile int stagnantSnapshotCount;

    public IslandMusic() {
        super("IslandMusic", Module.Category.Client);
        setChinese("Island Music");
        INSTANCE = this;
    }

    @Override
    public void onEnable() {
        startWorker();
    }

    @Override
    public void onDisable() {
        workerRunning = false;
        connected = false;
        playing = false;
        loading = false;
        track = null;
        durationMs = 0L;
        positionMs = 0L;
        positionUpdatedAtMs = 0L;
        timelineReliable = false;
        trackLoadedAtMs = 0L;
        activeTrackKey = "";
        activeSource = "";
        activePlayerName = "";
        lastSnapshotPositionMs = 0L;
        lastSnapshotDurationMs = 0L;
        lastSnapshotAtMs = 0L;
        lastSnapshotTrackKey = "";
        stagnantSnapshotCount = 0;
        status = "Disabled";
    }

    private void startWorker() {
        if (workerRunning) {
            return;
        }
        workerRunning = true;
        status = "Waiting for player";
        runAsync(() -> {
            while (workerRunning && isOn()) {
                try {
                    SupportedSnapshot supported = readSupportedSnapshot();
                    if (supported == null || !supported.snapshot().found()) {
                        boolean wasConnected = connected;
                        clearPlaybackState("No supported player");
                        if (wasConnected) {
                            DynamicIsland.startMusicAnimation("Music Off", false);
                        }
                        sleepCurrentPoll();
                        continue;
                    }

                    boolean previousConnected = connected;
                    boolean previousPlaying = playing;
                    String previousTrackKey = activeTrackKey;
                    SmtcMediaBridge.Snapshot snapshot = supported.snapshot();
                    String incomingKey = buildTrackKey(snapshot);

                    connected = true;
                    activeSource = supported.source();
                    activePlayerName = supported.playerName();
                    durationMs = Math.max(0L, snapshot.totalTimeMs());
                    positionMs = resolvePosition(snapshot);
                    positionUpdatedAtMs = System.currentTimeMillis();
                    timelineReliable = snapshot.totalTimeMs() > 0L;
                    playing = resolvePlayingState(incomingKey, snapshot);
                    status = playing ? "Playing" : "Paused";

                    if (!incomingKey.equalsIgnoreCase(activeTrackKey)) {
                        loading = true;
                        IslandMusicTrack fetchedTrack = resolveTrack(snapshot, supported.source(), supported.playerName());
                        if (fetchedTrack != null) {
                            track = fetchedTrack;
                            activeTrackKey = incomingKey;
                            trackLoadedAtMs = System.currentTimeMillis();
                            DynamicIsland.startMusicAnimation(composeTrackMessage(fetchedTrack), true);
                        }
                    }
                    if ((supported.source().equalsIgnoreCase("netease") && !previousConnected)
                            || (!previousConnected && playing)
                            || previousPlaying != playing) {
                        DynamicIsland.startMusicAnimation(playing ? "Music On" : "Music Off", playing);
                    }
                    loading = false;
                    sleepCurrentPoll();
                } catch (Exception ignored) {
                    connected = false;
                    loading = false;
                    status = "Music sync failed";
                    sleepCurrentPoll();
                }
            }
            workerRunning = false;
        });
    }

    private IslandMusicTrack resolveTrack(SmtcMediaBridge.Snapshot snapshot, String source, String playerName) {
        try {
            IslandMusicTrack resolved = IslandMusicApi.loadTrack(
                    source,
                    "",
                    snapshot.title(),
                    snapshot.artist(),
                    snapshot.totalTimeMs()
            );
            if (resolved != null) {
                applySnapshotMetadata(resolved, snapshot, source, playerName);
                return resolved;
            }
        } catch (Exception ignored) {
        }
        IslandMusicTrack fallback = new IslandMusicTrack(buildTrackKey(snapshot));
        fallback.name = snapshot.title();
        fallback.author = snapshot.artist();
        fallback.albumName = snapshot.album();
        fallback.durationMs = Math.max(0L, snapshot.totalTimeMs());
        fallback.playerName = playerName;
        fallback.source = source;
        fallback.sourceAppId = "";
        fallback.coverFile = SmtcMediaBridge.decodeCover(buildTrackKey(snapshot), snapshot.coverBase64());
        return fallback;
    }

    private SupportedSnapshot readSupportedSnapshot() {
        SmtcMediaBridge.Snapshot smtc = SmtcMediaBridge.readSnapshot();
        QQMusicWindows.Snapshot qq = QQMusicWindows.readSnapshot();
        NetEaseCloudMusicWindows.Snapshot netease = NetEaseCloudMusicWindows.readSnapshot();
        if (qq.found() && !netease.found()) {
            return new SupportedSnapshot("qqmusic", qq.player(), mergeSnapshot(smtc, qq.title(), qq.artist(), qq.windowTitle()));
        }
        if (netease.found()) {
            if (!qq.found()) {
                return new SupportedSnapshot("netease", netease.player(), mergeSnapshot(smtc, netease.title(), netease.artist(), netease.windowTitle()));
            }
            if (matchesTrack(smtc, netease.title(), netease.artist())) {
                return new SupportedSnapshot("netease", netease.player(), mergeSnapshot(smtc, netease.title(), netease.artist(), netease.windowTitle()));
            }
            if (matchesTrack(smtc, qq.title(), qq.artist())) {
                return new SupportedSnapshot("qqmusic", qq.player(), mergeSnapshot(smtc, qq.title(), qq.artist(), qq.windowTitle()));
            }
            return new SupportedSnapshot("qqmusic", qq.player(), mergeSnapshot(smtc, qq.title(), qq.artist(), qq.windowTitle()));
        }
        return null;
    }

    private SmtcMediaBridge.Snapshot mergeSnapshot(SmtcMediaBridge.Snapshot smtc, String title, String artist, String rawInfo) {
        boolean found = title != null && !title.isBlank();
        return new SmtcMediaBridge.Snapshot(
                found,
                title == null ? "" : title,
                artist == null ? "" : artist,
                "",
                smtc.found() ? smtc.currentTimeMs() : 0L,
                smtc.found() ? smtc.totalTimeMs() : 0L,
                smtc.found() && smtc.playing(),
                smtc.found() ? smtc.coverBase64() : "",
                rawInfo == null ? "" : rawInfo,
                found ? "" : "No supported player"
        );
    }

    private boolean matchesTrack(SmtcMediaBridge.Snapshot snapshot, String title, String artist) {
        if (snapshot == null || !snapshot.found()) {
            return false;
        }
        String snapshotKey = normalize(snapshot.title()) + "|" + normalize(snapshot.artist());
        String otherKey = normalize(title) + "|" + normalize(artist);
        return !snapshotKey.equals("|") && snapshotKey.equals(otherKey);
    }

    private void applySnapshotMetadata(IslandMusicTrack target, SmtcMediaBridge.Snapshot snapshot, String source, String playerName) {
        if (target == null) {
            return;
        }
        target.source = source == null ? "" : source;
        if (target.name == null || target.name.isBlank()) {
            target.name = snapshot.title();
        }
        if (target.author == null || target.author.isBlank()) {
            target.author = snapshot.artist();
        }
        if (target.albumName == null || target.albumName.isBlank()) {
            target.albumName = snapshot.album();
        }
        if (target.durationMs <= 0L) {
            target.durationMs = Math.max(0L, snapshot.totalTimeMs());
        }
        if (target.coverFile == null || !target.coverFile.exists()) {
            target.coverFile = SmtcMediaBridge.decodeCover(buildTrackKey(snapshot), snapshot.coverBase64());
        }
        target.playerName = playerName == null || playerName.isBlank() ? activePlayerName : playerName;
    }

    private long resolvePosition(SmtcMediaBridge.Snapshot snapshot) {
        if (snapshot.currentTimeMs() > 0L) {
            return snapshot.currentTimeMs();
        }
        return 0L;
    }

    private String buildTrackKey(SmtcMediaBridge.Snapshot snapshot) {
        return ((snapshot.title() == null ? "" : snapshot.title()) + "|"
                + (snapshot.artist() == null ? "" : snapshot.artist()) + "|"
                + snapshot.totalTimeMs()).trim();
    }

    private void clearPlaybackState(String nextStatus) {
        connected = false;
        playing = false;
        loading = false;
        track = null;
        durationMs = 0L;
        positionMs = 0L;
        positionUpdatedAtMs = 0L;
        timelineReliable = false;
        trackLoadedAtMs = 0L;
        activeTrackKey = "";
        activeSource = "";
        activePlayerName = "";
        lastSnapshotPositionMs = 0L;
        lastSnapshotDurationMs = 0L;
        lastSnapshotAtMs = 0L;
        lastSnapshotTrackKey = "";
        stagnantSnapshotCount = 0;
        status = nextStatus == null || nextStatus.isBlank() ? "Player unavailable" : nextStatus;
    }

    private void runAsync(Runnable task) {
        if (Endorphins.THREAD != null) {
            Endorphins.THREAD.execute(task);
            return;
        }
        Thread thread = new Thread(task, "Endorphins-IslandMusic");
        thread.setDaemon(true);
        thread.start();
    }

    private void sleepCurrentPoll() {
        try {
            Thread.sleep(pollDelay.getValueInt());
        } catch (InterruptedException ignored) {
        }
    }

    public IslandMusicTrack getTrack() {
        return track;
    }

    public boolean isLoading() {
        return loading;
    }

    public String getStatus() {
        return status;
    }

    public boolean isConnected() {
        return connected;
    }

    public boolean isPlaying() {
        return playing;
    }

    public boolean shouldShowLyricLine() {
        return connected && !"netease".equalsIgnoreCase(activeSource);
    }

    public boolean isNetEaseSource() {
        return "netease".equalsIgnoreCase(activeSource);
    }

    public String getCurrentPlayerName() {
        IslandMusicTrack currentTrack = track;
        if (currentTrack != null && currentTrack.playerName != null && !currentTrack.playerName.isBlank()) {
            return currentTrack.playerName;
        }
        return activePlayerName == null || activePlayerName.isBlank() ? "Player" : activePlayerName;
    }

    public Lyrics.Line getCurrentLine() {
        IslandMusicTrack currentTrack = track;
        return findTimedLine(currentTrack != null ? currentTrack.lyrics : null, getCurrentTimeMs());
    }

    public Lyrics.Line getSecondaryLine() {
        IslandMusicTrack currentTrack = track;
        if (!showTranslated.getValue() || currentTrack == null) {
            return null;
        }
        return findTimedLine(currentTrack.translatedLyrics, getCurrentTimeMs());
    }

    public String getCurrentLyricText() {
        if (!shouldShowLyricLine()) {
            return "";
        }
        Lyrics.Line line = getCurrentLine();
        if (line != null) {
            String content = line.getContent();
            if (content != null && !content.isBlank()) {
                return content;
            }
        }
        return loading ? "Loading lyrics..." : "Lyrics unavailable";
    }

    public String getSecondaryLyricText() {
        if (!shouldShowLyricLine()) {
            return "";
        }
        Lyrics.Line translated = getSecondaryLine();
        if (translated != null) {
            String content = translated.getContent();
            if (content != null && !content.isBlank()) {
                return content;
            }
        }

        Lyrics.Line next = getNextLine();
        if (next != null) {
            String content = next.getContent();
            if (content != null && !content.isBlank()) {
                return content;
            }
        }
        return "";
    }

    public String getMetaText() {
        IslandMusicTrack currentTrack = track;
        String artist = currentTrack != null && currentTrack.author != null && !currentTrack.author.isBlank()
                ? currentTrack.author
                : "Waiting for artist";
        String player = getCurrentPlayerName();
        return artist + "  |  " + player;
    }

    public float getProgress() {
        if (durationMs <= 0L) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, (float) positionMs / (float) durationMs));
    }

    public long getCurrentTimeMs() {
        return Math.max(0L, getEffectivePositionMs() + lyricOffset.getValueInt());
    }

    private long getEffectivePositionMs() {
        long current = Math.max(0L, positionMs);
        if (timelineReliable) {
            if (playing && positionUpdatedAtMs > 0L) {
                long drift = System.currentTimeMillis() - positionUpdatedAtMs;
                current += Math.max(0L, drift);
            }
            return clampDuration(current);
        }
        return current > 0L ? clampDuration(current) : 0L;
    }

    private long clampDuration(long value) {
        if (durationMs > 0L) {
            return Math.min(value, durationMs);
        }
        IslandMusicTrack currentTrack = track;
        if (currentTrack != null && currentTrack.durationMs > 0L) {
            return Math.min(value, currentTrack.durationMs);
        }
        return value;
    }

    private Lyrics.Line findTimedLine(Lyrics lyrics, long timeMs) {
        if (isSimpleLrc(lyrics)) {
            return findLrcLine(lyrics, timeMs);
        }
        return findLine(lyrics, timeMs);
    }

    private Lyrics.Line getNextLine() {
        IslandMusicTrack currentTrack = track;
        Lyrics lyrics = currentTrack != null ? currentTrack.lyrics : null;
        if (lyrics == null || lyrics.getLines().isEmpty()) {
            return null;
        }
        long timeMs = getCurrentTimeMs();
        for (Lyrics.Line line : lyrics.getLines()) {
            if (line != null && line.time > timeMs) {
                return line;
            }
        }
        return null;
    }

    private Lyrics.Line findLine(Lyrics lyrics, long timeMs) {
        if (lyrics == null) {
            return null;
        }
        List<Lyrics.Line> lines = lyrics.getLines();
        Lyrics.Line current = null;
        for (int i = 0; i < lines.size(); i++) {
            Lyrics.Line line = lines.get(i);
            long nextTime = i + 1 < lines.size() ? lines.get(i + 1).time : Long.MAX_VALUE;
            long duration = line.duration > 0L ? line.duration : Math.max(0L, nextTime - line.time);
            long end = duration > 0L ? line.time + duration : nextTime;
            if (timeMs >= line.time && timeMs < end) {
                return line;
            }
            if (timeMs >= line.time) {
                current = line;
            }
        }
        return current;
    }

    private Lyrics.Line findLrcLine(Lyrics lyrics, long timeMs) {
        if (lyrics == null || lyrics.getLines().isEmpty()) {
            return null;
        }
        List<Lyrics.Line> lines = lyrics.getLines();
        long coarseMs = (timeMs / 1000L) * 1000L;
        long probeMs = coarseMs + 850L;
        Lyrics.Line current = lines.get(0);
        for (int i = 0; i < lines.size(); i++) {
            Lyrics.Line line = lines.get(i);
            if (line.time <= probeMs) {
                current = line;
                continue;
            }
            if (i > 0) {
                Lyrics.Line previous = lines.get(i - 1);
                long midpoint = previous.time + Math.max(350L, (line.time - previous.time) / 2L);
                if (coarseMs < midpoint) {
                    return previous;
                }
            }
            return current;
        }
        return current;
    }

    private boolean isSimpleLrc(Lyrics lyrics) {
        if (lyrics == null || lyrics.getLines().isEmpty()) {
            return false;
        }
        for (Lyrics.Line line : lyrics.getLines()) {
            if (line == null) {
                continue;
            }
            if (line.words.size() > 1) {
                return false;
            }
            if (line.duration > 0L && line.duration < Long.MAX_VALUE && line.duration < 250L) {
                return false;
            }
        }
        return true;
    }

    public static File getMusicRoot() {
        return new File(MinecraftClient.getInstance().runDirectory, "Endorphins/qqmusic");
    }

    public static File getCoverDir() {
        File file = new File(getMusicRoot(), "cover");
        if (!file.exists()) {
            file.mkdirs();
        }
        return file;
    }

    private boolean resolvePlayingState(String trackKey, SmtcMediaBridge.Snapshot snapshot) {
        long now = System.currentTimeMillis();
        long current = Math.max(0L, snapshot.currentTimeMs());
        long total = Math.max(0L, snapshot.totalTimeMs());
        boolean sameTrack = trackKey.equalsIgnoreCase(lastSnapshotTrackKey);
        boolean sameTimeline = sameTrack && total == lastSnapshotDurationMs;
        boolean resolved;

        if (!sameTimeline || lastSnapshotAtMs <= 0L) {
            stagnantSnapshotCount = 0;
            resolved = current > 0L || total > 0L;
        } else {
            long elapsed = now - lastSnapshotAtMs;
            long delta = current - lastSnapshotPositionMs;
            if (delta > 250L && elapsed > 150L) {
                stagnantSnapshotCount = 0;
                resolved = true;
            } else if (Math.abs(delta) <= 120L) {
                stagnantSnapshotCount++;
                resolved = stagnantSnapshotCount < 4 && (playing || current > 0L || total > 0L);
            } else {
                stagnantSnapshotCount = 0;
                resolved = playing;
            }
        }

        lastSnapshotTrackKey = trackKey;
        lastSnapshotPositionMs = current;
        lastSnapshotDurationMs = total;
        lastSnapshotAtMs = now;
        return resolved;
    }

    private String composeTrackMessage(IslandMusicTrack track) {
        if (track == null || track.name == null || track.name.isBlank()) {
            return "Music Updated";
        }
        return track.name;
    }

    private String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase().replace(" ", "");
    }

    private record SupportedSnapshot(String source, String playerName, SmtcMediaBridge.Snapshot snapshot) {
    }
}
