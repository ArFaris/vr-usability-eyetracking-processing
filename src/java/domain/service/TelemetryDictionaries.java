package domain.service;

import domain.model.Emotion;
import domain.model.EmotionCategory;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** In-memory dictionary of domain objects loaded by the caller from the database. */
public class TelemetryDictionaries {
    private final Map<Integer, EmotionCategory> categories = new LinkedHashMap<>();
    private final Map<Integer, Emotion> emotions = new LinkedHashMap<>();

    public TelemetryDictionaries(List<EmotionCategory> categoryList, List<Emotion> emotionList) {
        Objects.requireNonNull(categoryList, "categoryList");
        Objects.requireNonNull(emotionList, "emotionList");

        for (EmotionCategory category : categoryList) {
            categories.put(category.getId(), new EmotionCategory(category.getId(), category.getName()));
        }
        for (Emotion emotion : emotionList) {
            EmotionCategory category = categories.get(emotion.getCategory().getId());
            if (category == null) {
                throw new IllegalArgumentException("Unknown emotion category: "
                        + emotion.getCategory().getId());
            }
            Emotion mapped = new Emotion(emotion.getId(), emotion.getName(), category);
            emotions.put(mapped.getId(), mapped);
            category.addEmotion(mapped);
        }
    }

    public Map<Integer, EmotionCategory> getCategories() {
        return Collections.unmodifiableMap(categories);
    }

    public Map<Integer, Emotion> getEmotions() {
        return Collections.unmodifiableMap(emotions);
    }

    public Emotion getEmotionById(int id) {
        return emotions.get(id);
    }

    public EmotionCategory getCategoryById(int id) {
        return categories.get(id);
    }
}
