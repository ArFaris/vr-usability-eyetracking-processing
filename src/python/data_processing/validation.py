import json
from python.dictionaries.emotions import EMOTION_DICT

def validate_file(file_path: str) -> tuple:
    print(f"[*] Загрузка логов из: {file_path}")

    try:
        with open(file_path, "r", encoding="utf-8") as file:
            data = json.load(file)
    except FileNotFoundError:
        print(f"[-] Ошибка: Файл {file_path} не найден.")
        return [], []
    except json.JSONDecodeError as e:
        print(f"[-] Ошибка парсинга JSON: {e}")
        return [], []
    else:
        gaze_data_raw = data.get("gaze_data")
        emotion_data_raw = data.get("emotion_data")

        if gaze_data_raw is None or emotion_data_raw is None:
            print("[-] Ошибка: Отсутствуют ключевые массивы gaze_data или emotion_data.")
            return [], []
    
        gaze_data = []
        emotion_data = []

        for point in gaze_data_raw:
            if (isinstance(point, dict) and 
                point.get("id") is not None and 
                point.get("exact_time") and 
                "pupil_size" in point and 
                "point_x" in point and 
                "point_y" in point and
                "aoi_id" in point):

                gaze_data.append(point)
            else:
                print("    [!] Пропущена точка gaze: нарушена структура (не хватает ключей).")
            
        for emotion in emotion_data_raw:
            if (isinstance(emotion, dict) and 
                emotion.get("id") is not None and 
                emotion.get("exact_time") and 
                emotion.get("intensity") is not None and
                emotion.get("emotion_id") in EMOTION_DICT):

                emotion_data.append(emotion)
            else:
                print(f"    [!] Пропущена точка emotion (ID: {emotion.get('id')}): не хватает обязательных атрибутов.")    

        print(f"    [+] Успешно загружено и провалидировано: {len(gaze_data)} точек взгляда, {len(emotion_data)} событий эмоций.")
        return gaze_data, emotion_data