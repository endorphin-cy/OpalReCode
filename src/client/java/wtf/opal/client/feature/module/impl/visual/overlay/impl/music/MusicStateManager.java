package wtf.opal.client.feature.module.impl.visual.overlay.impl.music;

import wtf.opal.client.feature.module.impl.visual.overlay.impl.dynamicisland.MusicIslandToast;

import java.io.File;
import java.util.List;

public final class MusicStateManager {
    private static final MusicStateManager INSTANCE = new MusicStateManager();
    private static final long POLL_DELAY_MS = 500L;

    public static MusicStateManager getInstance() {
        return INSTANCE;
    }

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

    private MusicStateManager() {
        this.startWorker();
    }

    private void startWorker() {
        if (this.workerRunning) {
            return;
        }
        this.workerRunning = true;
        this.status = "Waiting for player";
        final Thread worker = new Thread(() -> {
            while (this.workerRunning) {
                try {
                    final SupportedSnapshot supported = readSupportedSnapshot();
                    if (supported == null || !supported.snapshot().found()) {
                        final boolean wasConnected = this.connected;
                        this.clearPlaybackState("No supported player");
                        if (wasConnected) {
                            MusicIslandToast.getInstance().hide();
                        }
                        sleepCurrentPoll();
                        continue;
                    }

                    final boolean previousConnected = this.connected;
                    final boolean previousPlaying = this.playing;
                    final SmtcMediaBridge.Snapshot snapshot = supported.snapshot();
                    final String incomingKey = buildTrackKey(snapshot);

                    this.connected = true;
                    this.activeSource = supported.source();
                    this.activePlayerName = supported.playerName();
                    this.durationMs = Math.max(0L, snapshot.totalTimeMs());
                    this.positionMs = resolvePosition(snapshot);
                    this.positionUpdatedAtMs = System.currentTimeMillis();
                    this.timelineReliable = snapshot.totalTimeMs() > 0L;
                    this.playing = resolvePlayingState(incomingKey, snapshot);
                    this.status = this.playing ? "Playing" : "Paused";

                    if (!incomingKey.equalsIgnoreCase(this.activeTrackKey)) {
                        this.loading = true;
                        final IslandMusicTrack fetchedTrack = resolveTrack(snapshot, supported.source(), supported.playerName());
                        if (fetchedTrack != null) {
                            this.track = fetchedTrack;
                            this.activeTrackKey = incomingKey;
                            this.trackLoadedAtMs = System.currentTimeMillis();
                            MusicIslandToast.getInstance().show(composeTrackMessage(fetchedTrack), true, 1600L);
                        }
                    }
                    if ((supported.source().equalsIgnoreCase("netease") && !previousConnected)
                            || (!previousConnected && this.playing)
                            || previousPlaying != this.playing) {
                        MusicIslandToast.getInstance().show(this.playing ? "Music On" : "Music Off", this.playing, 1200L);
                    }
                    this.loading = false;
                    sleepCurrentPoll();
                } catch (final Exception ignored) {
                    this.connected = false;
                    this.loading = false;
                    this.status = "Music sync failed";
                    sleepCurrentPoll();
                }
            }
            this.workerRunning = false;
        }, "Opal-Music-Bridge");
        worker.setDaemon(true);
        worker.start();
    }

    private IslandMusicTrack resolveTrack(final SmtcMediaBridge.Snapshot snapshot, final String source, final String playerName) {
        try {
            final IslandMusicTrack resolved = IslandMusicApi.loadTrack(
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
        } catch (final Exception ignored) {
        }
        final IslandMusicTrack fallback = new IslandMusicTrack(buildTrackKey(snapshot));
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
        final SmtcMediaBridge.Snapshot smtc = SmtcMediaBridge.readSnapshot();
        final QQMusicWindows.Snapshot qq = QQMusicWindows.readSnapshot();
        final NetEaseCloudMusicWindows.Snapshot netease = NetEaseCloudMusicWindows.readSnapshot();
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
        if (smtc.found()) {
            return new SupportedSnapshot("sm tc", "Player", smtc);
        }
        return null;
    }

    private SmtcMediaBridge.Snapshot mergeSnapshot(final SmtcMediaBridge.Snapshot smtc, final String title, final String artist, final String rawInfo) {
        final boolean found = title != null && !title.isBlank();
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

    private boolean matchesTrack(final SmtcMediaBridge.Snapshot snapshot, final String title, final String artist) {
        if (snapshot == null || !snapshot.found()) {
            return false;
        }
        final String snapshotKey = normalize(snapshot.title()) + "|" + normalize(snapshot.artist());
        final String otherKey = normalize(title) + "|" + normalize(artist);
        return !snapshotKey.equals("|") && snapshotKey.equals(otherKey);
    }

    private void applySnapshotMetadata(final IslandMusicTrack target, final SmtcMediaBridge.Snapshot snapshot, final String source, final String playerName) {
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
        target.playerName = playerName == null || playerName.isBlank() ? this.activePlayerName : playerName;
    }

    private long resolvePosition(final SmtcMediaBridge.Snapshot snapshot) {
        if (snapshot.currentTimeMs() > 0L) {
            return snapshot.currentTimeMs();
        }
        return 0L;
    }

    private String buildTrackKey(final SmtcMediaBridge.Snapshot snapshot) {
        return ((snapshot.title() == null ? "" : snapshot.title()) + "|"
                + (snapshot.artist() == null ? "" : snapshot.artist()) + "|"
                + snapshot.totalTimeMs()).trim();
    }

    private void clearPlaybackState(final String nextStatus) {
        this.connected = false;
        this.playing = false;
        this.loading = false;
        this.track = null;
        this.durationMs = 0L;
        this.positionMs = 0L;
        this.positionUpdatedAtMs = 0L;
        this.timelineReliable = false;
        this.trackLoadedAtMs = 0L;
        this.activeTrackKey = "";
        this.activeSource = "";
        this.activePlayerName = "";
        this.lastSnapshotPositionMs = 0L;
        this.lastSnapshotDurationMs = 0L;
        this.lastSnapshotAtMs = 0L;
        this.lastSnapshotTrackKey = "";
        this.stagnantSnapshotCount = 0;
        this.status = nextStatus == null || nextStatus.isBlank() ? "Player unavailable" : nextStatus;
    }

    private void sleepCurrentPoll() {
        try {
            Thread.sleep(POLL_DELAY_MS);
        } catch (final InterruptedException ignored) {
        }
    }

    public IslandMusicTrack getTrack() {
        return this.track;
    }

    public boolean isLoading() {
        return this.loading;
    }

    public String getStatus() {
        return this.status;
    }

    public boolean isConnected() {
        return this.connected;
    }

    public boolean isPlaying() {
        return this.playing;
    }

    public boolean shouldShowLyricLine() {
        return this.connected;
    }

    public boolean isNetEaseSource() {
        return "netease".equalsIgnoreCase(this.activeSource);
    }

    public String getCurrentPlayerName() {
        final IslandMusicTrack currentTrack = this.track;
        if (currentTrack != null && currentTrack.playerName != null && !currentTrack.playerName.isBlank()) {
            return currentTrack.playerName;
        }
        return this.activePlayerName == null || this.activePlayerName.isBlank() ? "Player" : this.activePlayerName;
    }

    public Lyrics.Line getCurrentLine() {
        final IslandMusicTrack currentTrack = this.track;
        return findTimedLine(currentTrack != null ? currentTrack.lyrics : null, getCurrentTimeMs());
    }

    public Lyrics.Line getSecondaryLine() {
        final IslandMusicTrack currentTrack = this.track;
        if (currentTrack == null) {
            return null;
        }
        return findTimedLine(currentTrack.translatedLyrics, getCurrentTimeMs());
    }

    public String getCurrentLyricText() {
        if (!shouldShowLyricLine()) {
            return "";
        }
        final Lyrics.Line line = getCurrentLine();
        if (line != null) {
            final String content = line.getContent();
            if (content != null && !content.isBlank()) {
                return content;
            }
        }
        return this.loading ? "Loading lyrics..." : "Lyrics unavailable";
    }

    public String getSecondaryLyricText() {
        if (!shouldShowLyricLine()) {
            return "";
        }
        final Lyrics.Line translated = getSecondaryLine();
        if (translated != null) {
            final String content = translated.getContent();
            if (content != null && !content.isBlank()) {
                return content;
            }
        }

        final Lyrics.Line next = getNextLine();
        if (next != null) {
            final String content = next.getContent();
            if (content != null && !content.isBlank()) {
                return content;
            }
        }
        return "";
    }

    public String getMetaText() {
        final IslandMusicTrack currentTrack = this.track;
        final String artist = currentTrack != null && currentTrack.author != null && !currentTrack.author.isBlank()
                ? currentTrack.author
                : "Waiting for artist";
        final String player = getCurrentPlayerName();
        return artist + "  ·  " + player;
    }

    public float getProgress() {
        if (this.durationMs <= 0L) {
            return 0.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, (float) this.positionMs / (float) this.durationMs));
    }

    public long getCurrentTimeMs() {
        return Math.max(0L, getEffectivePositionMs());
    }

    private long getEffectivePositionMs() {
        long current = Math.max(0L, this.positionMs);
        if (this.timelineReliable) {
            if (this.playing && this.positionUpdatedAtMs > 0L) {
                final long drift = System.currentTimeMillis() - this.positionUpdatedAtMs;
                current += Math.max(0L, drift);
            }
            return clampDuration(current);
        }
        return current > 0L ? clampDuration(current) : 0L;
    }

    private long clampDuration(final long value) {
        if (this.durationMs > 0L) {
            return Math.min(value, this.durationMs);
        }
        final IslandMusicTrack currentTrack = this.track;
        if (currentTrack != null && currentTrack.durationMs > 0L) {
            return Math.min(value, currentTrack.durationMs);
        }
        return value;
    }

    private Lyrics.Line findTimedLine(final Lyrics lyrics, final long timeMs) {
        if (isSimpleLrc(lyrics)) {
            return findLrcLine(lyrics, timeMs);
        }
        return findLine(lyrics, timeMs);
    }

    private Lyrics.Line getNextLine() {
        final IslandMusicTrack currentTrack = this.track;
        final Lyrics lyrics = currentTrack != null ? currentTrack.lyrics : null;
        if (lyrics == null || lyrics.getLines().isEmpty()) {
            return null;
        }
        final long timeMs = getCurrentTimeMs();
        for (final Lyrics.Line line : lyrics.getLines()) {
            if (line != null && line.time > timeMs) {
                return line;
            }
        }
        return null;
    }

    private Lyrics.Line findLine(final Lyrics lyrics, final long timeMs) {
        if (lyrics == null) {
            return null;
        }
        final List<Lyrics.Line> lines = lyrics.getLines();
        Lyrics.Line current = null;
        for (int i = 0; i < lines.size(); i++) {
            final Lyrics.Line line = lines.get(i);
            final long nextTime = i + 1 < lines.size() ? lines.get(i + 1).time : Long.MAX_VALUE;
            final long duration = line.duration > 0L ? line.duration : Math.max(0L, nextTime - line.time);
            final long end = duration > 0L ? line.time + duration : nextTime;
            if (timeMs >= line.time && timeMs < end) {
                return line;
            }
            if (timeMs >= line.time) {
                current = line;
            }
        }
        return current;
    }

    private Lyrics.Line findLrcLine(final Lyrics lyrics, final long timeMs) {
        if (lyrics == null || lyrics.getLines().isEmpty()) {
            return null;
        }
        final List<Lyrics.Line> lines = lyrics.getLines();
        final long coarseMs = (timeMs / 1000L) * 1000L;
        final long probeMs = coarseMs + 850L;
        Lyrics.Line current = lines.get(0);
        for (int i = 0; i < lines.size(); i++) {
            final Lyrics.Line line = lines.get(i);
            if (line.time <= probeMs) {
                current = line;
                continue;
            }
            if (i > 0) {
                final Lyrics.Line previous = lines.get(i - 1);
                final long midpoint = previous.time + Math.max(350L, (line.time - previous.time) / 2L);
                if (coarseMs < midpoint) {
                    return previous;
                }
            }
            return current;
        }
        return current;
    }

    private boolean isSimpleLrc(final Lyrics lyrics) {
        if (lyrics == null || lyrics.getLines().isEmpty()) {
            return false;
        }
        for (final Lyrics.Line line : lyrics.getLines()) {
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
        return new File(net.minecraft.client.MinecraftClient.getInstance().runDirectory, "Endorphins/qqmusic");
    }

    public static File getCoverDir() {
        final File file = new File(getMusicRoot(), "cover");
        if (!file.exists()) {
            file.mkdirs();
        }
        return file;
    }

    private boolean resolvePlayingState(final String trackKey, final SmtcMediaBridge.Snapshot snapshot) {
        final long now = System.currentTimeMillis();
        final long current = Math.max(0L, snapshot.currentTimeMs());
        final long total = Math.max(0L, snapshot.totalTimeMs());
        final boolean sameTrack = trackKey.equalsIgnoreCase(this.lastSnapshotTrackKey);
        final boolean sameTimeline = sameTrack && total == this.lastSnapshotDurationMs;
        final boolean resolved;

        if (!sameTimeline || this.lastSnapshotAtMs <= 0L) {
            this.stagnantSnapshotCount = 0;
            resolved = current > 0L || total > 0L;
        } else {
            final long elapsed = now - this.lastSnapshotAtMs;
            final long delta = current - this.lastSnapshotPositionMs;
            if (delta > 250L && elapsed > 150L) {
                this.stagnantSnapshotCount = 0;
                resolved = true;
            } else if (Math.abs(delta) <= 120L) {
                this.stagnantSnapshotCount++;
                resolved = this.stagnantSnapshotCount < 4 && (this.playing || current > 0L || total > 0L);
            } else {
                this.stagnantSnapshotCount = 0;
                resolved = this.playing;
            }
        }

        this.lastSnapshotTrackKey = trackKey;
        this.lastSnapshotPositionMs = current;
        this.lastSnapshotDurationMs = total;
        this.lastSnapshotAtMs = now;
        return resolved;
    }

    private String composeTrackMessage(final IslandMusicTrack track) {
        if (track == null || track.name == null || track.name.isBlank()) {
            return "Music Updated";
        }
        return track.name;
    }

    private String normalize(final String text) {
        return text == null ? "" : text.trim().toLowerCase().replace(" ", "");
    }

    private record SupportedSnapshot(String source, String playerName, SmtcMediaBridge.Snapshot snapshot) {
    }
}
