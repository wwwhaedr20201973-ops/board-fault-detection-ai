import os
import io
import base64
from functools import lru_cache

from fastapi import FastAPI, File, Header, HTTPException, UploadFile
from fastapi.middleware.cors import CORSMiddleware
from PIL import Image, UnidentifiedImageError

app = FastAPI(title="Board Inspector AI", version="0.2.0")
app.add_middleware(
    CORSMiddleware,
    allow_origins=os.getenv("CORS_ORIGINS", "*").split(","),
    allow_credentials=False,
    allow_methods=["GET", "POST"],
    allow_headers=["*"],
)

MAX_IMAGE_BYTES = int(os.getenv("MAX_IMAGE_MB", "12")) * 1024 * 1024
API_KEY = os.getenv("BOARD_API_KEY", "").strip()
MODEL_PATH = os.getenv("MODEL_PATH", "models/best.pt")


def verify_key(provided: str | None):
    if API_KEY and provided != API_KEY:
        raise HTTPException(status_code=401, detail="مفتاح الوصول غير صحيح")


@lru_cache(maxsize=1)
def load_model():
    if not os.path.isfile(MODEL_PATH):
        return None
    from ultralytics import YOLO
    return YOLO(MODEL_PATH)


@app.get("/health")
def health():
    return {
        "status": "ok",
        "service": "board-inspector-api",
        "model_loaded": os.path.isfile(MODEL_PATH),
    }


@app.post("/api/v1/inspect")
async def inspect_board(image: UploadFile = File(...), x_api_key: str | None = Header(default=None)):
    verify_key(x_api_key)
    if image.content_type not in {"image/jpeg", "image/png", "image/webp"}:
        raise HTTPException(status_code=415, detail="ارفع صورة JPG أو PNG أو WEBP فقط.")

    raw = await image.read(MAX_IMAGE_BYTES + 1)
    if len(raw) > MAX_IMAGE_BYTES:
        raise HTTPException(status_code=413, detail="حجم الصورة أكبر من الحد المسموح.")

    try:
        picture = Image.open(io.BytesIO(raw)).convert("RGB")
    except (UnidentifiedImageError, OSError):
        raise HTTPException(status_code=400, detail="تعذر قراءة الصورة.")

    model = load_model()
    if model is None:
        return {
            "status": "model_missing",
            "message": "الخادم متصل، لكن لم يتم تثبيت أوزان نموذج مدرّب بعد.",
            "detections": [],
            "model_loaded": False,
        }

    try:
        prediction = model.predict(picture, verbose=False)[0]
        detections = []
        if prediction.boxes is not None:
            for box in prediction.boxes:
                class_id = int(box.cls[0].item())
                confidence = float(box.conf[0].item())
                coords = [round(float(v), 1) for v in box.xyxy[0].tolist()]
                detections.append({
                    "class_id": class_id,
                    "label": prediction.names.get(class_id, str(class_id)),
                    "confidence": round(confidence, 4),
                    "box": coords,
                })
        annotated = prediction.plot()[:, :, ::-1]
        output = io.BytesIO()
        Image.fromarray(annotated).save(output, format="JPEG", quality=88)
        return {
            "status": "success",
            "message": "اكتمل التحليل البصري. النتائج مؤشرات مساعدة وليست تأكيداً للعطل.",
            "model_loaded": True,
            "detections": detections,
            "annotated_image": base64.b64encode(output.getvalue()).decode("ascii"),
        }
    except Exception as exc:
        raise HTTPException(status_code=500, detail=f"فشل التحليل: {type(exc).__name__}")
