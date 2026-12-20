BEGIN READ ONLY;
SELECT s.id,s.session_date,a.name,a.version,r.age,
       (SELECT count(*) FROM gaze_point g WHERE g.session_id=s.id) AS points,
       (SELECT count(*) FROM facial_expression_event f WHERE f.session_id=s.id) AS events
FROM test_session s JOIN respondent r ON r.id=s.respondent_id
JOIN vr_application a ON a.id=s.application_id ORDER BY s.session_date,s.id;

SELECT count(*) AS total,count(*) FILTER (WHERE pupil_size=0) AS blinks,
       count(aoi_id) AS assigned,count(*)-count(aoi_id) AS outside_or_pending
FROM gaze_point WHERE session_id='00000000-0000-4000-8000-000000001042';

SELECT g.exact_time,g.point_x,g.point_y,g.pupil_size,a.name
FROM gaze_point g LEFT JOIN area_of_interest a ON a.id=g.aoi_id
WHERE g.session_id='00000000-0000-4000-8000-000000001042' ORDER BY g.exact_time,g.id;

SELECT a.name, count(*) AS samples,round(avg(g.pupil_size)::numeric,2) AS mean_mm,
       round(count(*)/10.0,2) AS dwell_seconds
FROM gaze_point g JOIN area_of_interest a ON a.id=g.aoi_id
WHERE g.session_id='00000000-0000-4000-8000-000000001042' AND g.pupil_size>0
GROUP BY a.id,a.name ORDER BY samples DESC;

WITH events AS (
 SELECT f.*,lead(exact_time) OVER(ORDER BY exact_time,id) AS next_time
 FROM facial_expression_event f WHERE session_id='00000000-0000-4000-8000-000000001042')
SELECT f.exact_time,c.name AS category,e.name AS emotion,f.intensity,
 greatest(1,floor(extract(epoch FROM next_time))-floor(extract(epoch FROM exact_time))) AS seconds
FROM events f JOIN emotion e ON e.id=f.emotion_id JOIN emotion_category c ON c.id=e.category_id
ORDER BY f.exact_time,f.id;

SELECT g.id,g.session_id,g.aoi_id FROM gaze_point g
JOIN test_session s ON s.id=g.session_id JOIN area_of_interest a ON a.id=g.aoi_id
WHERE s.application_id<>a.application_id OR g.point_x NOT BETWEEN a.x_min AND a.x_max
 OR g.point_y NOT BETWEEN a.y_min AND a.y_max;

SELECT g.id,g.aoi_id AS actual,z.id AS expected FROM gaze_point g
JOIN test_session s ON s.id=g.session_id
LEFT JOIN LATERAL (
 SELECT a.id FROM area_of_interest a WHERE a.application_id=s.application_id
 AND g.point_x BETWEEN a.x_min AND a.x_max AND g.point_y BETWEEN a.y_min AND a.y_max
 ORDER BY a.x_min,a.y_min,a.x_max,a.y_max,a.name,a.id LIMIT 1
) z ON true
WHERE s.id='00000000-0000-4000-8000-000000001042' AND g.pupil_size>0
 AND g.aoi_id IS DISTINCT FROM z.id;
COMMIT;
