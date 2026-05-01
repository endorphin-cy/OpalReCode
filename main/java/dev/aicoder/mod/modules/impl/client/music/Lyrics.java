package dev.aicoder.mod.modules.impl.client.music;

import java.util.ArrayList;
import java.util.List;

public class Lyrics {
    private final List<Line> lines = new ArrayList<>();

    public void addLine(Line line) {
        lines.add(line);
    }

    public List<Line> getLines() {
        return lines;
    }

    public static class Line {
        public final List<Word> words = new ArrayList<>();
        public int type;
        public long time;
        public long duration;
        public String timeTick;
        public String translation;
        public String romanized;

        public void addWord(Word word) {
            words.add(word);
        }

        public String getContent() {
            StringBuilder builder = new StringBuilder();
            for (Word word : words) {
                builder.append(word.content);
            }
            return builder.toString();
        }
    }

    public static class Word {
        public final String content;
        public final long time;
        public final long duration;

        public Word(String content, long time, long duration) {
            this.content = content;
            this.time = time;
            this.duration = duration;
        }
    }
}
