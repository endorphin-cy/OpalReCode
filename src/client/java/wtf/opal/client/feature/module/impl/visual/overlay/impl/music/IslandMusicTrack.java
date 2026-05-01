package wtf.opal.client.feature.module.impl.visual.overlay.impl.music;

import java.io.File;

public final class IslandMusicTrack {
    public final String id;
    public String source = "";
    public String sourceAppId = "";
    public String playerName = "";
    public String songMid = "";
    public String name = "";
    public String author = "";
    public String picUrl = "";
    public String albumName = "";
    public long durationMs;
    public Lyrics lyrics;
    public Lyrics translatedLyrics;
    public Lyrics romanizedLyrics;
    public File coverFile;

    public IslandMusicTrack(final String id) {
        this.id = id;
    }
}
