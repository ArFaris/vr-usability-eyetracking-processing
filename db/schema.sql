begin;

create table respondent (
	id uuid primary key default gen_random_uuid(),
	age int not null check (age between 1 and 120),
	gender varchar(1) not null check (gender in ('F', 'M')),
	vision_correction text not null
);

create table vr_application (
	id uuid primary key default gen_random_uuid(),
	name text not null,
	version varchar(30) not null,
	unique (name, version)
);

create table test_session (
	id uuid primary key default gen_random_uuid(),
	respondent_id uuid not null,
	application_id uuid not null,
	session_date timestamp not null default localtimestamp,
	
	constraint fk_test_session_respondent
		foreign key (respondent_id)
		references respondent (id)
		on delete restrict,
	constraint fk_test_session_application
		foreign key (application_id)
		references vr_application (id)
		on delete restrict
);

create table area_of_interest (
	id uuid primary key default gen_random_uuid(),
	name text not null,
	x_min int not null,
	x_max int not null,
	y_min int not null,
	y_max int not null,
	application_id uuid not null,
	check (x_min <= x_max),
	check (y_min <= y_max),
	unique (application_id, name),
	
	constraint fk_aoi_application
		foreign key (application_id)
		references vr_application (id)
		on delete restrict
);

create table gaze_point (
	id uuid primary key default gen_random_uuid(),
	point_x int not null,
	point_y int not null,
	pupil_size float not null check (pupil_size >= 0 and pupil_size < 'Infinity'::float),
	session_id uuid not null,
	aoi_id uuid,
	exact_time interval not null
    	check (exact_time >= interval '0 seconds'),

	constraint fk_gaze_point_session_id
		foreign key (session_id)
		references test_session (id)
		on delete cascade,
	constraint fk_gaze_point_aoi
		foreign key (aoi_id)
		references area_of_interest (id)
		on delete restrict 
);

create table emotion_category (
	id integer generated always as identity primary key,
	name text not null unique
);

create table emotion (
	id integer generated always as identity primary key,
	name text not null unique,
	category_id integer not null,

	constraint fk_emotion_category
		foreign key (category_id)
		references emotion_category (id)
		on delete restrict
);

create table facial_expression_event (
	id uuid primary key default gen_random_uuid(),
	emotion_id integer not null,
	intensity float not null check (intensity between 0 and 1),
	session_id uuid not null,
	exact_time interval not null
    	check (exact_time >= interval '0 seconds'),

	constraint fk_facial_event_session
		foreign key (session_id)
		references test_session (id)
		on delete cascade,
	constraint fk_facial_event_emotion
		foreign key (emotion_id)
		references emotion (id)
		on delete restrict
);

create index idx_respondent_age on respondent (age);
create index idx_facial_expression_event on facial_expression_event (emotion_id, intensity);
create index idx_gaze_point_pupil on gaze_point (pupil_size);
create index idx_facial_event_session_time on facial_expression_event (session_id, exact_time);
create index idx_gaze_point_session_time on gaze_point (session_id, exact_time);
create index idx_test_session_app on test_session (application_id);
create index idx_test_session_respondent on test_session (respondent_id);
create index idx_emotion_category on emotion (category_id);
create index idx_gaze_point_aoi on gaze_point (aoi_id);

commit;