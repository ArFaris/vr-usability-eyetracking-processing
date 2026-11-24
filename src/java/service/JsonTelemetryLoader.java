package service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import model.AreaOfInterest;
import model.Emotion;
import model.FacialExpressionEvent;
import model.GazePoint;
import model.Respondent;
import model.TelemetryRecord;
import model.TestSession;
import model.VRApplication;

public class JsonTelemetryLoader {
    private final TelemetryDictionaries dictionaries;

    public JsonTelemetryLoader(TelemetryDictionaries dictionaries) {
        this.dictionaries = Objects.requireNonNull(dictionaries, "dictionaries must not be null");
    }

    @SuppressWarnings("unchecked")
    public TestSession loadSession(Path jsonPath, Respondent respondent, VRApplication application) throws IOException {
        String content = new String(Files.readAllBytes(jsonPath), StandardCharsets.UTF_8);
        Object parsed = new SimpleJsonParser(content).parseValue();
        if (!(parsed instanceof Map)) {
            throw new IllegalArgumentException("Критическая ошибка валидации: корень JSON должен быть объектом.");
        }

        Map<String, Object> root = (Map<String, Object>) parsed;
        Object rawGazeObj = root.get("gaze_data");
        Object rawEmoObj = root.get("emotion_data");

        if (!(rawGazeObj instanceof List) || !(rawEmoObj instanceof List)) {
            throw new IllegalArgumentException(
                    "Критическая ошибка валидации: отсутствуют массивы gaze_data или emotion_data.");
        }

        TestSession session = new TestSession(UUID.randomUUID(), respondent, application, LocalDateTime.now());

        List<Object> rawGazeList = (List<Object>) rawGazeObj;
        for (Object item : rawGazeList) {
            GazePoint point = parseGazePoint(item, application);
            if (validateRecord(point)) {
                session.addGazePoint(point);
            }
        }

        List<Object> rawEmotionList = (List<Object>) rawEmoObj;
        for (Object item : rawEmotionList) {
            FacialExpressionEvent event = parseEmotionEvent(item);
            if (validateRecord(event)) {
                session.addFacialEvent(event);
            }
        }

        if (session.getGazePoints().isEmpty() || session.getFacialEvents().isEmpty()) {
            throw new IllegalArgumentException("Критическая ошибка валидации: валидные данные отсутствуют.");
        }

        return session;
    }

    private boolean validateRecord(TelemetryRecord record) {
        return record != null && record.isValid();
    }

    @SuppressWarnings("unchecked")
    private GazePoint parseGazePoint(Object item, VRApplication application) {
        if (!(item instanceof Map)) {
            return null;
        }
        Map<String, Object> map = (Map<String, Object>) item;
        if (!map.containsKey("id") || !map.containsKey("exact_time") || !map.containsKey("pupil_size")
                || !map.containsKey("point_x") || !map.containsKey("point_y") || !map.containsKey("aoi_id")) {
            return null;
        }
        if (!(map.get("id") instanceof Number) || !(map.get("exact_time") instanceof String)
                || !(map.get("pupil_size") instanceof Number)
                || !(map.get("point_x") instanceof Number)
                || !(map.get("point_y") instanceof Number)) {
            return null;
        }

        int id = ((Number) map.get("id")).intValue();
        String exactTime = (String) map.get("exact_time");
        double pupilSize = ((Number) map.get("pupil_size")).doubleValue();
        int pointX = ((Number) map.get("point_x")).intValue();
        int pointY = ((Number) map.get("point_y")).intValue();

        AreaOfInterest existingAoi = null;
        Object rawAoiId = map.get("aoi_id");
        if (rawAoiId instanceof Number) {
            existingAoi = application.findAoiById(((Number) rawAoiId).intValue()).orElse(null);
        }

        return new GazePoint(id, exactTime, pointX, pointY, pupilSize, existingAoi);
    }

    @SuppressWarnings("unchecked")
    private FacialExpressionEvent parseEmotionEvent(Object item) {
        if (!(item instanceof Map)) {
            return null;
        }
        Map<String, Object> map = (Map<String, Object>) item;
        if (!map.containsKey("id") || !map.containsKey("exact_time")
                || !map.containsKey("emotion_id") || !map.containsKey("intensity")) {
            return null;
        }
        if (!(map.get("id") instanceof Number) || !(map.get("exact_time") instanceof String)
                || !(map.get("emotion_id") instanceof Number) || !(map.get("intensity") instanceof Number)) {
            return null;
        }

        int id = ((Number) map.get("id")).intValue();
        String exactTime = (String) map.get("exact_time");
        int emotionId = ((Number) map.get("emotion_id")).intValue();
        double intensity = ((Number) map.get("intensity")).doubleValue();

        Emotion emotion = dictionaries.getEmotionById(emotionId);
        return new FacialExpressionEvent(id, exactTime, emotion, intensity);
    }

    /**
     * Легковесный рекурсивный JSON-парсер без сторонних библиотек.
     */
    private static class SimpleJsonParser {
        private final String src;
        private int pos;

        SimpleJsonParser(String src) {
            this.src = src;
            this.pos = 0;
        }

        Object parseValue() {
            skipWhitespace();
            if (pos >= src.length()) {
                throw new IllegalArgumentException("Неожиданный конец JSON");
            }
            char ch = src.charAt(pos);
            if (ch == '{') {
                return parseObject();
            } else if (ch == '[') {
                return parseArray();
            } else if (ch == '"') {
                return parseString();
            } else if (ch == 't' || ch == 'f') {
                return parseBoolean();
            } else if (ch == 'n') {
                return parseNull();
            } else if (ch == '-' || (ch >= '0' && ch <= '9')) {
                return parseNumber();
            }
            throw new IllegalArgumentException("Неожиданный символ в JSON на позиции " + pos + ": '" + ch + "'");
        }

        private Map<String, Object> parseObject() {
            Map<String, Object> map = new LinkedHashMap<>();
            pos++; // skip '{'
            skipWhitespace();
            if (peek('}')) {
                pos++;
                return map;
            }
            while (true) {
                skipWhitespace();
                String key = parseString();
                skipWhitespace();
                expect(':');
                Object value = parseValue();
                map.put(key, value);
                skipWhitespace();
                if (peek(',')) {
                    pos++;
                } else if (peek('}')) {
                    pos++;
                    return map;
                } else {
                    throw new IllegalArgumentException("Ожидалась ',' или '}' на позиции " + pos);
                }
            }
        }

        private List<Object> parseArray() {
            List<Object> list = new ArrayList<>();
            pos++; // skip '['
            skipWhitespace();
            if (peek(']')) {
                pos++;
                return list;
            }
            while (true) {
                list.add(parseValue());
                skipWhitespace();
                if (peek(',')) {
                    pos++;
                } else if (peek(']')) {
                    pos++;
                    return list;
                } else {
                    throw new IllegalArgumentException("Ожидалась ',' или ']' на позиции " + pos);
                }
            }
        }

        private String parseString() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (pos < src.length()) {
                char ch = src.charAt(pos++);
                if (ch == '"') {
                    return sb.toString();
                }
                if (ch == '\\') {
                    if (pos >= src.length()) {
                        throw new IllegalArgumentException("Незавершённая escape-последовательность в JSON");
                    }
                    char esc = src.charAt(pos++);
                    switch (esc) {
                        case '"': sb.append('"'); break;
                        case '\\': sb.append('\\'); break;
                        case '/': sb.append('/'); break;
                        case 'b': sb.append('\b'); break;
                        case 'f': sb.append('\f'); break;
                        case 'n': sb.append('\n'); break;
                        case 'r': sb.append('\r'); break;
                        case 't': sb.append('\t'); break;
                        case 'u':
                            String hex = src.substring(pos, pos + 4);
                            sb.append((char) Integer.parseInt(hex, 16));
                            pos += 4;
                            break;
                        default:
                            sb.append(esc);
                    }
                } else {
                    sb.append(ch);
                }
            }
            throw new IllegalArgumentException("Незакрытая строка в JSON");
        }

        private Number parseNumber() {
            int start = pos;
            if (src.charAt(pos) == '-') {
                pos++;
            }
            while (pos < src.length() && Character.isDigit(src.charAt(pos))) {
                pos++;
            }
            boolean isDecimal = false;
            if (pos < src.length() && src.charAt(pos) == '.') {
                isDecimal = true;
                pos++;
                while (pos < src.length() && Character.isDigit(src.charAt(pos))) {
                    pos++;
                }
            }
            if (pos < src.length() && (src.charAt(pos) == 'e' || src.charAt(pos) == 'E')) {
                isDecimal = true;
                pos++;
                if (pos < src.length() && (src.charAt(pos) == '+' || src.charAt(pos) == '-')) {
                    pos++;
                }
                while (pos < src.length() && Character.isDigit(src.charAt(pos))) {
                    pos++;
                }
            }
            String token = src.substring(start, pos);
            return isDecimal ? Double.parseDouble(token) : Integer.parseInt(token);
        }

        private Boolean parseBoolean() {
            if (src.startsWith("true", pos)) {
                pos += 4;
                return Boolean.TRUE;
            }
            if (src.startsWith("false", pos)) {
                pos += 5;
                return Boolean.FALSE;
            }
            throw new IllegalArgumentException("Некорректное булево значение на позиции " + pos);
        }

        private Object parseNull() {
            if (src.startsWith("null", pos)) {
                pos += 4;
                return null;
            }
            throw new IllegalArgumentException("Некорректное значение null на позиции " + pos);
        }

        private void skipWhitespace() {
            while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) {
                pos++;
            }
        }

        private boolean peek(char expected) {
            return pos < src.length() && src.charAt(pos) == expected;
        }

        private void expect(char expected) {
            if (pos >= src.length() || src.charAt(pos) != expected) {
                throw new IllegalArgumentException("Ожидался символ '" + expected + "' на позиции " + pos);
            }
            pos++;
        }
    }
}
