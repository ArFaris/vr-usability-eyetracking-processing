def assign_aoi(clean_data: list, aoi_dict: list) -> list:
    print("[*] Сопоставление координат с геометрией зон (AOI)...")
    
    for point in clean_data:
        point["aoi_id"] = None
        
        for aoi in aoi_dict:
            if (aoi["x_min"] <= point["point_x"] <= aoi["x_max"]) and (aoi["y_min"] <= point["point_y"] <= aoi["y_max"]):
                point["aoi_id"] = aoi["id"]
                break
                
    return clean_data