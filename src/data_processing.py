def validate_file(file_path: str) -> tuple:
    print(f"[*] Загрузка логов из: {file_path}")
    
    gaze_data = [
        {"id": 1, "exact_time": "00:01", "pupil_size": 3.2, "x": 200, "y": 250, "aoi_id": None},
        {"id": 2, "exact_time": "00:02", "pupil_size": 0.0, "x": 210, "y": 250, "aoi_id": None},
        {"id": 3, "exact_time": "00:03", "pupil_size": 3.4, "x": 1000, "y": 1000, "aoi_id": None}
    ]
    
    emotion_data = [
        {"id": 1, "exact_time": "00:01", "emotion_id": 3, "intensity": 0.8},
        {"id": 2, "exact_time": "00:03", "emotion_id": 1, "intensity": 0.5}
    ]
    
    return gaze_data, emotion_data

def filter_blinks(raw_data: list) -> list:
    print("[*] Фильтрация артефактов трекинга...")
    clean_data = []
    
    for point in raw_data:
        if point["pupil_size"] == 0 or point["x"] is None or point["y"] is None:
            continue
        clean_data.append(point)
        
    return clean_data

def assign_aoi(clean_data: list, aoi_dict: list) -> list:
    print("[*] Сопоставление координат с геометрией зон (AOI)...")
    
    for point in clean_data:
        point["aoi_id"] = None
        
        for aoi in aoi_dict:
            if (aoi["x_min"] <= point["x"] <= aoi["x_max"]) and (aoi["y_min"] <= point["y"] <= aoi["y_max"]):
                point["aoi_id"] = aoi["id"]
                break
                
    return clean_data

def process_session(processed_gaze: list, mapped_emotions: list) -> dict:
    print("[*] Выполнение: process_session")
    
    aoi_hits = {}
    for point in processed_gaze:
        if point["aoi_id"] is not None:
            aoi_hits[point["aoi_id"]] = aoi_hits.get(point["aoi_id"], 0) + 1
            
    total_intensity = 0.0
    if mapped_emotions:
        total_intensity = sum(event["intensity"] for event in mapped_emotions)
    avg_emotion = round(total_intensity / len(mapped_emotions), 2) if mapped_emotions else 0.0
    
    return {
        "total_valid_points": len(processed_gaze),
        "aoi_hits": aoi_hits,
        "avg_emotion_intensity": avg_emotion
    }
    