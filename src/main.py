from data_processing import (
    validate_file,
    filter_blinks,
    assign_aoi,
    process_session
)

def process_session_pipeline():
    current_aoi_dict = [
        {"id": 1, "name": "Спидометр", "x_min": 100, "x_max": 300, "y_min": 100, "y_max": 300},
        {"id": 2, "name": "Зеркало", "x_min": 500, "x_max": 700, "y_min": 800, "y_max": 900}
    ]
    
    raw_gaze, raw_emotions = validate_file("session_1042_telemetry.json")
    
    clean_gaze = filter_blinks(raw_gaze)
    processed_gaze = assign_aoi(clean_gaze, current_aoi_dict)
    session_metrics = process_session(processed_gaze, raw_emotions)
    
    print("\nИТОГОВЫЙ ОТЧЕТ СФОРМИРОВАН")
    print(f"Всего валидных точек: {session_metrics['total_valid_points']}")
    print(f"Попадания в зоны (ID зоны: количество): {session_metrics['aoi_hits']}")
    print(f"Средняя интенсивность эмоций: {session_metrics['avg_emotion_intensity']}")

if __name__ == "__main__":
    process_session_pipeline()