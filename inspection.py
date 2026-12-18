from pathlib import Path

import numpy as np

MODEL_PATH = Path(__file__).parent / "models" / "best.pt"


def inspect_board(image):
    """
    Run object detection on a PCB image.

    Place trained Ultralytics YOLO weights at models/best.pt.
    The model's class names should describe the defect classes used during training.
    """
    if not MODEL_PATH.is_file():
        return {
            "status": "model_missing",
            "message": (
                "لم يتم العثور على نموذج ذكاء اصطناعي مدرّب. "
                "أضف ملف الأوزان إلى models/best.pt بعد تدريب النموذج على صور بوردات موسومة."
            ),
        }

    try:
        from ultralytics import YOLO

        model = YOLO(str(MODEL_PATH))
        image_array = np.asarray(image)
        predictions = model.predict(image_array, verbose=False)

        if not predictions:
            return {
                "status": "success",
                "annotated_image": image,
                "detections": [],
            }

        prediction = predictions[0]
        annotated = prediction.plot()
        annotated_rgb = annotated[:, :, ::-1].copy()

        detections = []
        if prediction.boxes is not None:
            names = prediction.names
            for box in prediction.boxes:
                class_id = int(box.cls[0].item())
                confidence = float(box.conf[0].item())
                xyxy = [round(float(value), 1) for value in box.xyxy[0].tolist()]
                detections.append(
                    {
                        "العيب/الفئة": names.get(class_id, str(class_id)),
                        "نسبة الثقة": round(confidence * 100, 1),
                        "الإحداثيات (x1,y1,x2,y2)": str(xyxy),
                    }
                )

        return {
            "status": "success",
            "annotated_image": annotated_rgb,
            "detections": detections,
        }
    except Exception as exc:
        return {
            "status": "error",
            "message": f"تعذر تشغيل نموذج الكشف: {exc}",
        }
