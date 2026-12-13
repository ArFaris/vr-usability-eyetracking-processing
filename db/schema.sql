CREATE TABLE respondent (
    id UUID PRIMARY KEY,
    age INTEGER NOT NULL CHECK (age BETWEEN 1 AND 120),
    gender TEXT NOT NULL,
    vision_correction TEXT NOT NULL
);

CREATE TABLE vr_application (
    id UUID PRIMARY KEY,
    name TEXT NOT NULL,
    version TEXT NOT NULL
);

CREATE TABLE test_session (
    id UUID PRIMARY KEY,
    respondent_id UUID NOT NULL REFERENCES respondent(id),
    application_id UUID NOT NULL REFERENCES vr_application(id),
    session_date TIMESTAMP NOT NULL
);