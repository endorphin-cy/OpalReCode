package wtf.opal.client.feature.module.impl.visual.overlay.impl.music;

import java.util.ArrayList;
import java.util.List;

public final class Lyrics {
    private final List<Line> lines = new ArrayList<>();

    public void addLine(final Line line) {
        this.lines.add(line);
    }

    public List<Line> getLines() {
        return this.lines;
    }

    public static final class Line {
        public final List<Word> words = new ArrayList<>();
        public int type;
        public long time;
        public long duration;
        public String timeTick;
        public String translation;
        public String romanized;

        public void addWord(final Word word) {
            this.words.add(word);
        }

        public String getContent() {
            final StringBuilder builder = new StringBuilder();
            for (final Word word : this.words) {
                builder.append(word.content);
            }
            return builder.toString();
        }
    }

    public static final class Word {
        public final String content;
        public final long time;
        public final long duration;

        public Word(final String content, final long time, final long duration) {
            this.content = content;
            this.time = time;
            this.duration = duration;
        }
    }
}
