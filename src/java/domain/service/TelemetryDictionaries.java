package domain.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import domain.model.AreaOfInterest;
import domain.model.Emotion;
import domain.model.EmotionCategory;

public class TelemetryDictionaries {
    private final Map<Integer, EmotionCategory> categories;
    private final Map<Integer, Emotion> emotions;
    private final List<AreaOfInterest> defaultAois;

    public TelemetryDictionaries() {
        this.categories = new LinkedHashMap<>();
        this.emotions = new LinkedHashMap<>();
        this.defaultAois = new ArrayList<>();
        initCategories();
        initEmotions();
        initDefaultAois();
    }

    private void initCategories() {
        categories.put(10, new EmotionCategory(10, "Joy (Радость)"));
        categories.put(20, new EmotionCategory(20, "Sadness (Печаль)"));
        categories.put(30, new EmotionCategory(30, "Anger (Гнев)"));
        categories.put(40, new EmotionCategory(40, "Fear (Страх)"));
    }

    private void registerEmotion(int id, String name, int categoryId) {
        EmotionCategory category = categories.get(categoryId);
        Emotion emotion = new Emotion(id, name, category);
        emotions.put(id, emotion);
        category.addEmotion(emotion);
    }

    private void initEmotions() {
        // Категория 10: Joy (Радость)
        registerEmotion(1, "Serenity (Безмятежность / Довольство)", 10);
        registerEmotion(2, "Amusement (Веселье / Воодушевление)", 10);
        registerEmotion(3, "Ecstasy (Восторг / Эйфория / Экстаз)", 10);
        registerEmotion(4, "Joy (Радость)", 10);
        registerEmotion(5, "Interest (Интерес)", 10);

        // Категория 20: Sadness (Печаль)
        registerEmotion(6, "Pensiveness (Грусть / Задумчивость)", 20);
        registerEmotion(7, "Sadness (Печаль / Тоска)", 20);
        registerEmotion(8, "Grief (Горе / Скорбь)", 20);
        registerEmotion(9, "Despondency (Уныние / Подавленность)", 20);
        registerEmotion(10, "Despair (Отчаяние)", 20);

        // Категория 30: Anger (Гнев)
        registerEmotion(11, "Annoyance (Раздражение / Досада / Недовольство)", 30);
        registerEmotion(12, "Resentment (Злость / Возмущение)", 30);
        registerEmotion(13, "Rage (Ярость / Бешенство / Ненависть)", 30);
        registerEmotion(14, "Anger (Гнев)", 30);
        registerEmotion(15, "Frustration (Фрустрация)", 30);

        // Категория 40: Fear (Страх)
        registerEmotion(16, "Anxiety (Тревога / Опасение)", 40);
        registerEmotion(17, "Fear (Страх / Испуг / Боязнь)", 40);
        registerEmotion(18, "Terror (Ужас / Паника)", 40);
        registerEmotion(19, "Caution (Настороженность)", 40);
        registerEmotion(20, "Stupor (Оцепенение)", 40);
    }

    private void initDefaultAois() {
        defaultAois.add(new AreaOfInterest(1, "Спидометр", 100, 300, 100, 300));
        defaultAois.add(new AreaOfInterest(2, "Зеркало заднего вида", 500, 700, 800, 950));
        defaultAois.add(new AreaOfInterest(3, "Лобовое стекло (Дорога)", 300, 900, 100, 600));
    }

    public Map<Integer, EmotionCategory> getCategories() {
        return Collections.unmodifiableMap(categories);
    }

    public Map<Integer, Emotion> getEmotions() {
        return Collections.unmodifiableMap(emotions);
    }

    public List<AreaOfInterest> getDefaultAois() {
        return Collections.unmodifiableList(defaultAois);
    }

    public Emotion getEmotionById(int emotionId) {
        return emotions.get(emotionId);
    }

    public EmotionCategory getCategoryById(int categoryId) {
        return categories.get(categoryId);
    }
}
