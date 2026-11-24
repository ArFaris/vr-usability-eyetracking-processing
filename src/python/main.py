import sys
from python.data_processing.validation import validate_file
from python.data_processing.filtering import filter_blinks
from python.data_processing.synchronization import assign_aoi
from python.data_processing.metrics import process_session, generate_heatmaps, export_to_pdf
from python.dictionaries.aoi_dict import AOI_DICT

def process_session_pipeline():
    raw_gaze, raw_emotions = validate_file("src/session_1042_telemetry.json")

    if not raw_gaze and not raw_emotions:
        print("\n[CRITICAL] Критическая ошибка валидации: Данные отсутствуют.")
        print("Конвейер остановлен. Итоговый отчет не сформирован.")
        sys.exit(1)

    clean_gaze = filter_blinks(raw_gaze)
    processed_gaze = assign_aoi(clean_gaze, AOI_DICT)
    session_metrics = process_session(processed_gaze, raw_emotions)
    generate_heatmaps(processed_gaze, raw_emotions)
    export_to_pdf(session_metrics, "final_report.pdf")

if __name__ == "__main__":
    process_session_pipeline()