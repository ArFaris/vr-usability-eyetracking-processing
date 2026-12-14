package domain.model;

import java.util.Objects;

public class Emotion {
    private final int id;
    private final String name;
    private final EmotionCategory category;

    public Emotion(int id, String name, EmotionCategory category) {
        this.id = id;
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.category = Objects.requireNonNull(category, "category must not be null");
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public EmotionCategory getCategory() {
        return category;
    }

    @Override
    public String toString() {
        return name;
    }
}
