import matplotlib.pyplot as plt
import matplotlib.image as mpimg
import matplotlib.patches as patches
from matplotlib.backends.backend_pdf import PdfPages
from python.dictionaries.emotions import EMOTION_DICT
from python.dictionaries.emotions_categories import CATEGORY_DICT

def _time_to_seconds(time_str: str) -> int:
    if not time_str:
        return 0
    parts = time_str.split(":")
    if len(parts) == 2:
        return int(parts[0]) * 60 + int(parts[1])
    return 0

def process_session(gaze_data: list, emotion_data: list) -> dict:
    print("[*] Выполнение: process_session (расчет метрик)")

    metrics = {
        "total_gaze_points": len(gaze_data),
        "total_emotion_points": len(emotion_data),
        "aoi_hits": {},
        "max_pupil": {"size": 0.0, "time": None, "aoi_id": None},
        "avg_pupil_per_aoi": {},
        "dwell_time_per_aoi": {},
        "emotions_by_category": {},
        "predominant_category": None,
        "predominant_emotion_intensity": {"id": None, "value": 0},
        "predominant_emotion_duration": {"id": None, "duration": 0}
    }

    pupil_sizes_by_aoi = {}
    emotion_durations = {}
    category_durations = {}

    for i in range(len(gaze_data)):
        point = gaze_data[i]
        aoi = point["aoi_id"]
        pupil = point["pupil_size"]

        t_current = _time_to_seconds(point["exact_time"])
        if i < len(gaze_data) - 1:
            t_next = _time_to_seconds(gaze_data[i + 1]["exact_time"])
            duration = t_next - t_current
        else:
            duration = 1

        if pupil > metrics["max_pupil"]["size"]:
            metrics["max_pupil"] = {"size": pupil, "time": point["exact_time"], "aoi_id": aoi}

        if aoi is not None:
            metrics["aoi_hits"][aoi] = metrics["aoi_hits"].get(aoi, 0) + 1
            metrics["dwell_time_per_aoi"][aoi] = metrics["dwell_time_per_aoi"].get(aoi, 0) + duration
            
            if aoi not in pupil_sizes_by_aoi:
                pupil_sizes_by_aoi[aoi] = []
            pupil_sizes_by_aoi[aoi].append(pupil)

    for aoi, sizes in pupil_sizes_by_aoi.items():
        metrics["avg_pupil_per_aoi"][aoi] = round(sum(sizes) / len(sizes), 2)

    for i in range(len(emotion_data)):
        emo_event = emotion_data[i]
        e_id = emo_event["emotion_id"]
        intensity = emo_event["intensity"]
        
        cat_id = EMOTION_DICT[e_id]["category_id"]

        t_current = _time_to_seconds(emo_event["exact_time"])
        if i < len(emotion_data) - 1:
            t_next = _time_to_seconds(emotion_data[i + 1]["exact_time"])
            duration = t_next - t_current
        else:
            duration = 1

        if cat_id not in metrics["emotions_by_category"]:
            metrics["emotions_by_category"][cat_id] = {"count": 0, "total_intensity": 0, "emotions_inside": set()}
        
        metrics["emotions_by_category"][cat_id]["count"] += 1
        metrics["emotions_by_category"][cat_id]["total_intensity"] += intensity
        metrics["emotions_by_category"][cat_id]["emotions_inside"].add(e_id)
        
        category_durations[cat_id] = category_durations.get(cat_id, 0) + duration
        emotion_durations[e_id] = emotion_durations.get(e_id, 0) + duration

        if intensity > metrics["predominant_emotion_intensity"]["value"]:
            metrics["predominant_emotion_intensity"] = {"id": e_id, "value": intensity}

    if category_durations:
        top_cat_id = max(category_durations, key=category_durations.get)
        metrics["predominant_category"] = {"id": top_cat_id, "duration": category_durations[top_cat_id]}

    if emotion_durations:
        top_emo_id = max(emotion_durations, key=emotion_durations.get)
        metrics["predominant_emotion_duration"] = {"id": top_emo_id, "duration": emotion_durations[top_emo_id]}

    return metrics

def generate_heatmaps(gaze_data: list, emotion_data: list):
    print("[*] Выполнение: generate_heatmaps (построение графиков)")
    
    aoi_1_time, aoi_1_pupil = [], []
    aoi_2_time, aoi_2_pupil = [], []
    aoi_3_time, aoi_3_pupil = [], []
    
    for pt in gaze_data:
        t_sec = _time_to_seconds(pt["exact_time"])
        aoi = pt.get("aoi_id")

        if aoi == 1:
            aoi_1_time.append(t_sec)
            aoi_1_pupil.append(pt["pupil_size"])
        elif aoi == 2:
            aoi_2_time.append(t_sec)
            aoi_2_pupil.append(pt["pupil_size"])
        elif aoi == 3:
            aoi_3_time.append(t_sec)
            aoi_3_pupil.append(pt["pupil_size"])
            
    plt.figure(figsize=(12, 5))

    plt.plot(aoi_1_time, aoi_1_pupil, marker='o', markersize=3, linestyle='', 
             color='blue', alpha=0.6, label='Зона 1 (Спидометр)')
    plt.plot(aoi_2_time, aoi_2_pupil, marker='s', markersize=3, linestyle='', 
             color='red', alpha=0.6, label='Зона 2 (Зеркало)')
    plt.plot(aoi_3_time, aoi_3_pupil, marker='^', markersize=3, linestyle='', 
             color='green', alpha=0.6, label='Зона 3 (Дорога)')
    
    plt.title("Динамика ширины зрачка по зонам интереса (Scatter plot)", fontsize=14, pad=15)
    plt.xlabel("Время (сек)")
    plt.ylabel("Ширина зрачка (мм)")
    plt.legend()
    plt.grid(True, linestyle='--', alpha=0.7)
    plt.savefig("pupil_dynamics.png", bbox_inches='tight', dpi=300)
    plt.close()

    cat_times = {10: [], 20: [], 30: [], 40: []}
    cat_intensities = {10: [], 20: [], 30: [], 40: []}

    for emo in emotion_data:
        t_sec = _time_to_seconds(emo["exact_time"])
        cat_id = EMOTION_DICT[emo["emotion_id"]]["category_id"]
        cat_times[cat_id].append(t_sec)
        cat_intensities[cat_id].append(emo["intensity"])

    plt.figure(figsize=(12, 5))
    colors = {10: "green", 20: "blue", 30: "red", 40: "purple"}
    
    for cat_id in [10, 20, 30, 40]:
        if cat_times[cat_id]: 
            cat_name = CATEGORY_DICT[cat_id]["name"]
            plt.plot(cat_times[cat_id], cat_intensities[cat_id], 
                     marker='o', linestyle='-', color=colors.get(cat_id), label=cat_name)

    plt.title("Динамика интенсивности эмоций по категориям", fontsize=14, pad=15)
    plt.xlabel("Время (сек)")
    plt.ylabel("Интенсивность (0-1)")
    plt.ylim(-0.05, 1.1)
    plt.legend()
    plt.grid(True, linestyle='--', alpha=0.7)
    plt.savefig("emotion_categories.png", bbox_inches='tight', dpi=300)
    plt.close()
    
    print("    [+] Графики успешно сохранены.")

def export_to_pdf(metrics: dict, output_file="final_report.pdf"):
    """
    Шаг 7: Формирование красивого многостраничного PDF-отчета.
    """
    print(f"[*] Выполнение: export_to_pdf (сохранение отчета в {output_file})")
    
    with PdfPages(output_file) as pdf:
        fig_text = plt.figure(figsize=(8.27, 11.69))
        plt.axis('off')
        
        rect = patches.Rectangle((0, 0.87), 1, 0.13, transform=fig_text.transFigure, facecolor='#1b2b3a', zorder=-1)
        fig_text.patches.append(rect)
        
        plt.text(0.5, 0.94, "ИТОГОВЫЙ ОТЧЕТ", transform=fig_text.transFigure, 
                 fontsize=26, color='white', ha='center', weight='bold')
        plt.text(0.5, 0.905, "Юзабилити-тестирование VR: Анализ телеметрии", transform=fig_text.transFigure, 
                 fontsize=14, color='#a9cce3', ha='center')

        text_y = 0.80
        line_height = 0.025
        
        def add_line(text, bold=False, indent=0.0, color='black', size=12):
            nonlocal text_y
            weight = 'bold' if bold else 'normal'
            plt.text(0.1 + indent, text_y, text, transform=fig_text.transFigure, 
                     fontsize=size, weight=weight, color=color, va='top')
            text_y -= line_height

        add_line("1. ОБЩИЕ МЕТРИКИ", bold=True, color='#1b2b3a', size=14)
        text_y -= 0.005
        add_line(f"• Валидных точек взгляда: {metrics['total_gaze_points']}", indent=0.03)
        add_line(f"• Событий мимики: {metrics['total_emotion_points']}", indent=0.03)
        
        text_y -= 0.02
        add_line("2. АНАЛИЗ ВЗГЛЯДА (GAZE & AOI)", bold=True, color='#1b2b3a', size=14)
        text_y -= 0.005
        max_p = metrics["max_pupil"]
        add_line(f"• Максимальный зрачок: {max_p['size']} мм (Время: {max_p['time']}, Зона: {max_p['aoi_id']})", indent=0.03)
        add_line("• Средний зрачок по зонам:", indent=0.03)
        for aoi, avg in metrics["avg_pupil_per_aoi"].items():
            add_line(f"- Зона {aoi}: {avg} мм", indent=0.08)
            
        add_line("• Общее время фиксации взгляда:", indent=0.03)
        for aoi, time_sec in metrics["dwell_time_per_aoi"].items():
            add_line(f"- Зона {aoi}: {time_sec} сек.", indent=0.08)
            
        text_y -= 0.02
        add_line("3. АНАЛИЗ ЭМОЦИЙ", bold=True, color='#1b2b3a', size=14)
        text_y -= 0.005
        add_line("• Зафиксированные категории:", indent=0.03)
        for cat_id, data in metrics["emotions_by_category"].items():
            cat_name = CATEGORY_DICT[cat_id]["name"]
            add_line(f"- {cat_name}: {data['count']} фиксаций", indent=0.08)

        text_y -= 0.01
        pred_cat = metrics["predominant_category"]
        if pred_cat:
            cat_name = CATEGORY_DICT[pred_cat["id"]]["name"]
            add_line(f"• Преобладающая категория: {cat_name} ({pred_cat['duration']} сек.)", indent=0.03)

        pred_emo_int = metrics["predominant_emotion_intensity"]
        if pred_emo_int["id"]:
            emo_name = EMOTION_DICT[pred_emo_int["id"]]["name"]
            add_line(f"• Главная эмоция (интенсивность): {emo_name} (Интенсивность: {pred_emo_int['value']})", indent=0.03)

        pred_emo_dur = metrics["predominant_emotion_duration"]
        if pred_emo_dur["id"]:
            emo_name = EMOTION_DICT[pred_emo_dur["id"]]["name"]
            add_line(f"• Главная эмоция (длительность): {emo_name} ({pred_emo_dur['duration']} сек.)", indent=0.03)

        pdf.savefig(fig_text)
        plt.close()
        
        for img_name in ['pupil_dynamics.png', 'emotion_categories.png']:
            try:
                fig_img = plt.figure(figsize=(8.27, 11.69))
                ax = fig_img.add_axes([0.05, 0.35, 0.9, 0.3]) 
                ax.axis('off')
                img = mpimg.imread(img_name)
                ax.imshow(img)
                pdf.savefig(fig_img)
                plt.close()
            except FileNotFoundError:
                print(f"    [!] Ошибка: График {img_name} не найден и пропущен.")

    print("    [+] PDF-отчет успешно сформирован!")