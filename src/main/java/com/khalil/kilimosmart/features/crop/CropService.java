package com.khalil.kilimosmart.features.crop;

import java.util.List;

public interface CropService {
    List<Crop> getAllCrops();
    Crop saveCrop(Crop crop);
}
