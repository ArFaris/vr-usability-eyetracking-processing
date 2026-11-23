def filter_blinks(raw_data: list) -> list:
    print("[*] Фильтрация артефактов трекинга...")
    clean_data = []
    
    for point in raw_data:
        if point["pupil_size"] == 0 or point["point_x"] is None or point["point_y"] is None:
            continue
        clean_data.append(point)
        
    return clean_data