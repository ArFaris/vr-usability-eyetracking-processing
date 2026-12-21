begin;

insert into emotion_category (name) values
    ('Joy (Радость)'), ('Sadness (Печаль)'),
    ('Anger (Гнев)'), ('Fear (Страх)');

insert into emotion (name, category_id)
select e.name, c.id
from (values
    ('Serenity (Безмятежность / Довольство)', 'Joy (Радость)'),
    ('Amusement (Веселье / Воодушевление)', 'Joy (Радость)'),
    ('Ecstasy (Восторг / Эйфория / Экстаз)', 'Joy (Радость)'),
    ('Joy (Радость)', 'Joy (Радость)'),
    ('Interest (Интерес)', 'Joy (Радость)'),
    ('Pensiveness (Грусть / Задумчивость)', 'Sadness (Печаль)'),
    ('Sadness (Печаль / Тоска)', 'Sadness (Печаль)'),
    ('Grief (Горе / Скорбь)', 'Sadness (Печаль)'),
    ('Despondency (Уныние / Подавленность)', 'Sadness (Печаль)'),
    ('Despair (Отчаяние)', 'Sadness (Печаль)'),
    ('Annoyance (Раздражение / Досада / Недовольство)', 'Anger (Гнев)'),
    ('Resentment (Злость / Возмущение)', 'Anger (Гнев)'),
    ('Rage (Ярость / Бешенство / Ненависть)', 'Anger (Гнев)'),
    ('Anger (Гнев)', 'Anger (Гнев)'),
    ('Frustration (Фрустрация)', 'Anger (Гнев)'),
    ('Anxiety (Тревога / Опасение)', 'Fear (Страх)'),
    ('Fear (Страх / Испуг / Боязнь)', 'Fear (Страх)'),
    ('Terror (Ужас / Паника)', 'Fear (Страх)'),
    ('Caution (Настороженность)', 'Fear (Страх)'),
    ('Stupor (Оцепенение)', 'Fear (Страх)')
) as e(name, category_name)
join emotion_category c on c.name = e.category_name;

insert into vr_application (name, version)
values ('VR Racing Simulator', '1.0');

insert into area_of_interest (name, x_min, x_max, y_min, y_max, application_id)
select a.name, a.x_min, a.x_max, a.y_min, a.y_max, app.id
from (values
    ('Спидометр', 100, 300, 100, 300),
    ('Зеркало заднего вида', 500, 700, 800, 950),
    ('Лобовое стекло (Дорога)', 300, 900, 100, 600)
) as a(name, x_min, x_max, y_min, y_max)
cross join vr_application app
where app.name = 'VR Racing Simulator' and app.version = '1.0';

insert into respondent (age, gender, vision_correction) values
    (20, 'M', 'None'), (22, 'F', 'Glasses'), (25, 'M', 'Contact lenses');

insert into test_session (respondent_id, application_id)
select r.id, a.id from respondent r cross join vr_application a
where a.name = 'VR Racing Simulator' and a.version = '1.0';

insert into gaze_point (point_x, point_y, pupil_size, session_id, exact_time)
select floor(random() * 1000)::integer,
       floor(random() * 1000)::integer,
       case when random() < 0.02 then 0 else 2 + random() * 5 end,
       s.id, g.n * interval '100 milliseconds'
from test_session s cross join generate_series(0, 5999) as g(n);

with dictionary as (
    select array_agg(id order by id) as ids from emotion
)
insert into facial_expression_event (emotion_id, intensity, session_id, exact_time)
select d.ids[1 + floor(random() * cardinality(d.ids))::integer],
       random(), s.id, g.n * interval '3 seconds'
from test_session s
cross join generate_series(0, 179) as g(n)
cross join dictionary d;

INSERT INTO test_session(id,respondent_id,application_id,session_date)
SELECT '00000000-0000-4000-8000-000000001042',r.id,a.id,timestamp '2026-01-01 12:00'
FROM respondent r CROSS JOIN vr_application a
WHERE r.age=22 AND a.name='VR Racing Simulator' AND a.version='1.0';

INSERT INTO gaze_point(session_id,point_x,point_y,pupil_size,exact_time)
SELECT '00000000-0000-4000-8000-000000001042',x,y,p,ms*interval '1 millisecond'
FROM (VALUES (150,150,0,0),(300,200,3,100),(150,150,4,200),
             (600,300,5,300),(999,999,3,400)) AS g(x,y,p,ms);
INSERT INTO facial_expression_event(session_id,emotion_id,intensity,exact_time)
SELECT '00000000-0000-4000-8000-000000001042',e.id,v.intensity,v.t*interval '1 second'
FROM (VALUES ('Joy (Радость)',0.5,1),('Anxiety (Тревога / Опасение)',0.9,3))
 AS v(name,intensity,t) JOIN emotion e ON e.name=v.name;
COMMIT;
