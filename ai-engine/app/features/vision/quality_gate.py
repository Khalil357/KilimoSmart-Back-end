import base64
import io
from dataclasses import dataclass
from typing import Optional
import numpy as np
from PIL import Image


@dataclass
class ImageQualityReport:
    valid: bool
    width: int
    height: int
    brightness: float
    sharpness: float
    green_ratio: float
    yellow_ratio: float
    brown_dark_ratio: float
    warning_sw: Optional[str] = None
    warning_en: Optional[str] = None


def decode_data_url_image(image_data_url: str) -> Optional[Image.Image]:
    if not image_data_url or not image_data_url.strip():
        return None
    raw_b64 = image_data_url.split("base64,", 1)[1] if "base64," in image_data_url else image_data_url
    try:
        img_bytes = base64.b64decode(raw_b64.strip())
        return Image.open(io.BytesIO(img_bytes)).convert("RGB")
    except Exception:
        return None


def assess_image_quality(img: Image.Image) -> ImageQualityReport:
    resized = img.resize((224, 224))
    rgb = np.asarray(resized, dtype=np.float32)

    # Luminance & simple discrete Laplacian variance for blur detection
    gray = 0.299 * rgb[:, :, 0] + 0.587 * rgb[:, :, 1] + 0.114 * rgb[:, :, 2]
    brightness = float(np.mean(gray))
    laplacian = (
        -4.0 * gray[1:-1, 1:-1]
        + gray[:-2, 1:-1]
        + gray[2:, 1:-1]
        + gray[1:-1, :-2]
        + gray[1:-1, 2:]
    )
    sharpness = float(np.var(laplacian))

    # Color channel vegetation & symptom ratios (useful for chlorosis / blight cues)
    r, g, b = rgb[:, :, 0], rgb[:, :, 1], rgb[:, :, 2]
    total_px = float(r.size)
    green_mask = (g > r * 1.08) & (g > b * 1.08) & (g > 45)
    yellow_mask = (r > 130) & (g > 115) & (b < 95) & (np.abs(r - g) < 55)
    brown_dark_mask = (r > 55) & (r < 155) & (g > 35) & (g < 120) & (b < 85) & (r > g)

    green_ratio = float(np.sum(green_mask)) / total_px
    yellow_ratio = float(np.sum(yellow_mask)) / total_px
    brown_dark_ratio = float(np.sum(brown_dark_mask)) / total_px

    warning_sw = None
    warning_en = None
    valid = True

    if brightness < 32.0:
        valid = False
        warning_sw = "Picha ina giza sana. Piga picha tena mahali penye mwanga wa kutosha wa jua."
        warning_en = "Photo is too dark. Retake a clear close-up in good natural daylight."
    elif brightness > 240.0:
        valid = False
        warning_sw = "Picha ina mwanga mkali kupita kiasi. Funika kivuli kidogo kisha piga tena."
        warning_en = "Photo is overexposed. Shade the leaf slightly and retake."
    elif sharpness < 18.0:
        valid = False
        warning_sw = "Picha imefifia (blur). Shikilia simu vizuri na sogeza karibu na jani."
        warning_en = "Photo is blurry. Hold the camera steady and focus closely on the affected leaf."

    return ImageQualityReport(
        valid=valid,
        width=img.width,
        height=img.height,
        brightness=round(brightness, 1),
        sharpness=round(sharpness, 1),
        green_ratio=round(green_ratio, 3),
        yellow_ratio=round(yellow_ratio, 3),
        brown_dark_ratio=round(brown_dark_ratio, 3),
        warning_sw=warning_sw,
        warning_en=warning_en,
    )
