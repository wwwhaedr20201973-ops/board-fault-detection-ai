from pathlib import Path

import streamlit as st
from PIL import Image

from inspection import inspect_board, MODEL_PATH

st.set_page_config(
    page_title="فاحص البوردات الإلكترونية",
    page_icon="🔬",
    layout="wide",
)

st.title("🔬 فحص البوردات الإلكترونية")
st.write("التقط صورة للبورد أو ارفع صورة واضحة لبدء الفحص البصري.")

with st.sidebar:
    st.header("إعدادات الفحص")
    st.caption("سيتم استخدام نموذج YOLO إذا كان موجوداً في models/best.pt.")
    st.code(str(MODEL_PATH), language="text")
    st.info("هذه نسخة تأسيسية. يلزم نموذج مدرّب وبيانات موسومة حتى يصبح اكتشاف الأعطال بالذكاء الاصطناعي فعلياً.")

camera_image = st.camera_input("التقط صورة للبورد بالكاميرا")
uploaded_image = st.file_uploader(
    "أو ارفع صورة من الجهاز",
    type=["jpg", "jpeg", "png", "webp"],
)

selected_file = camera_image if camera_image is not None else uploaded_image

if selected_file is not None:
    image = Image.open(selected_file).convert("RGB")
    st.subheader("الصورة المحددة")
    st.image(image, caption="صورة البورد", use_container_width=True)

    if st.button("ابدأ الفحص", type="primary", use_container_width=True):
        with st.spinner("جارٍ تحليل الصورة..."):
            result = inspect_board(image)

        if result["status"] == "model_missing":
            st.warning(result["message"])
        elif result["status"] == "success":
            st.success("اكتمل تشغيل النموذج.")
            st.image(result["annotated_image"], caption="نتائج الكشف", use_container_width=True)
            if result["detections"]:
                st.subheader("العناصر المكتشفة")
                st.dataframe(result["detections"], use_container_width=True)
            else:
                st.info("لم يسجل النموذج أي كشف في هذه الصورة. هذا لا يثبت خلو البورد من الأعطال.")
        else:
            st.error(result["message"])

st.divider()
st.caption("ملاحظة: الفحص بالصورة لا يكشف الأعطال الكهربائية غير الظاهرة، ولا يغني عن القياس والفحص الفني.")
