package com.khalil.kilimosmart.features.crop;

import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Objects;

@Service
public class CropServiceImpl implements CropService {

    private final CropRepository cropRepository;

    public CropServiceImpl(CropRepository cropRepository) {
        this.cropRepository = cropRepository;
    }

    @Override
    public List<Crop> getAllCrops() {
        return cropRepository.findAll();
    }

    @Override
    public Crop saveCrop(Crop crop) {
        return cropRepository.save(Objects.requireNonNull(crop, "Crop must not be null"));
    }
}
