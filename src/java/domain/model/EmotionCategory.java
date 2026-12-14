package domain.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class EmotionCategory {
    private final int id;
    private final String name;
    private final List<Emotion> emotions;

    public EmotionCategory(int id, String name) {
        this.id = id;
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.emotions = new ArrayList<>();
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<Emotion> getEmotions() {
        return Collections.unmodifiableList(emotions);
    }

    public void addEmotion(Emotion emotion) {
        Objects.requireNonNull(emotion, "emotion must not be null");
        if (!emotions.contains(emotion)) {
            emotions.add(emotion);
        }
    }

    @Override
    public String toString() {
        return name;
    }
}
