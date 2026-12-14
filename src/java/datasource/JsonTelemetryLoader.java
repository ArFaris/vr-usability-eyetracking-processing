package datasource;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import domain.model.AreaOfInterest;
import domain.model.Emotion;
import domain.model.FacialExpressionEvent;
import domain.model.GazePoint;
import domain.model.Respondent;
import domain.model.TelemetryRecord;
import domain.model.TestSession;
import domain.model.VRApplication;
import domain.service.TelemetryDictionaries;

public class JsonTelemetryLoader {
    private final TelemetryDictionaries dictionaries;
    private final Gson gson;

    public JsonTelemetryLoader(TelemetryDictionaries dictionaries) {
        this.dictionaries = Objects.requireNonNull(dictionaries, "dictionaries must not be null");
        this.gson = new Gson();
    }

    public TestSession loadSession(Path jsonPath, Respondent respondent, VRApplication application) throws IOException {
        RawTelemetryPayload payload;
        try (Reader reader = Files.newBufferedReader(jsonPath, StandardCharsets.UTF_8)) {
            payload = gson.fromJson(reader, RawTelemetryPayload.class);
        } catch (JsonParseException ex) {
            throw new IllegalArgumentException("Ошибка синтаксиса JSON: " + ex.getMessage(), ex);
        }

        if (payload == null || payload.gazeData == null) {
            throw new IllegalArgumentException(
                    "Критическая ошибка валидации: отсутствует массив gaze_data.");
        }

        TestSession session = new TestSession(UUID.randomUUID(), respondent, application, LocalDateTime.now());

        for (RawGazePoint raw : payload.gazeData) {
            GazePoint point = toGazePoint(raw, application);
            if (validateRecord(point)) {
                session.addGazePoint(point);
            }
        }

        if (payload.emotionData != null) {
            for (RawEmotionEvent raw : payload.emotionData) {
                FacialExpressionEvent event = toEmotionEvent(raw);
                if (validateRecord(event)) {
                    session.addFacialEvent(event);
                }
            }
        }

        if (session.getGazePoints().isEmpty()) {
            throw new IllegalArgumentException("Критическая ошибка валидации: валидные точки взгляда отсутствуют.");
        }

        return session;
    }

    private boolean validateRecord(TelemetryRecord record) {
        return record != null && record.isValid();
    }

    private GazePoint toGazePoint(RawGazePoint raw, VRApplication application) {
        if (raw == null || raw.id == null || raw.exactTime == null
                || raw.pupilSize == null || raw.pointX == null || raw.pointY == null) {
            return null;
        }
        AreaOfInterest existingAoi = (raw.aoiId != null)
                ? application.findAoiById(raw.aoiId).orElse(null)
                : null;
        return new GazePoint(raw.id, raw.exactTime, raw.pointX, raw.pointY, raw.pupilSize, existingAoi);
    }

    private FacialExpressionEvent toEmotionEvent(RawEmotionEvent raw) {
        if (raw == null || raw.id == null || raw.exactTime == null
                || raw.emotionId == null || raw.intensity == null) {
            return null;
        }
        Emotion emotion = dictionaries.getEmotionById(raw.emotionId);
        return new FacialExpressionEvent(raw.id, raw.exactTime, emotion, raw.intensity);
    }

    private static class RawTelemetryPayload {
        @SerializedName("gaze_data")
        List<RawGazePoint> gazeData;

        @SerializedName("emotion_data")
        List<RawEmotionEvent> emotionData;
    }

    private static class RawGazePoint {
        Integer id;
        @SerializedName("exact_time")
        String exactTime;
        @SerializedName("pupil_size")
        Double pupilSize;
        @SerializedName("point_x")
        Integer pointX;
        @SerializedName("point_y")
        Integer pointY;
        @SerializedName("aoi_id")
        Integer aoiId;
    }

    private static class RawEmotionEvent {
        Integer id;
        @SerializedName("exact_time")
        String exactTime;
        @SerializedName("emotion_id")
        Integer emotionId;
        Double intensity;
    }
}