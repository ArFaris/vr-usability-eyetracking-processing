package domain.model;

import java.util.Objects;
import java.util.UUID;

public class Respondent {
    private final UUID id;
    private final int age;
    private final String gender;
    private final String visionCorrection;

    public Respondent(UUID id, int age, String gender, String visionCorrection) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        if (age <= 0 || age > 120) {
            throw new IllegalArgumentException("age must be in range 1..120");
        }
        this.age = age;
        if (!"F".equals(gender) && !"M".equals(gender)) {
            throw new IllegalArgumentException("gender must be F or M");
        }
        this.gender = gender;
        this.visionCorrection = Objects.requireNonNull(visionCorrection, "visionCorrection must not be null");
    }

    public UUID getId() {
        return id;
    }

    public int getAge() {
        return age;
    }

    public String getGender() {
        return gender;
    }

    public String getVisionCorrection() {
        return visionCorrection;
    }

    @Override
    public String toString() {
        return "Respondent{id=" + id + ", age=" + age + ", gender='" + gender
                + "', visionCorrection='" + visionCorrection + "'}";
    }
}
