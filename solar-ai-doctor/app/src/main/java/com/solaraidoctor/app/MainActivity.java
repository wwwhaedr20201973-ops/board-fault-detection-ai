package com.solaraidoctor.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private static final int CAMERA_REQUEST = 41;
    private TextView result;
    private EditText brand, model, code;
    private final int ink = Color.rgb(20, 37, 52);
    private final int teal = Color.rgb(0, 121, 107);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(ink);
        getWindow().setNavigationBarColor(ink);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(22, 26, 22, 22);
        page.setBackgroundColor(Color.rgb(245,248,250));

        TextView title = new TextView(this);
        title.setText("☀ Solar AI Doctor");
        title.setTextSize(26); title.setTextColor(ink); title.setGravity(Gravity.CENTER);
        title.setTypeface(null, 1);
        page.addView(title, match());

        TextView subtitle = new TextView(this);
        subtitle.setText("مساعد فني لتشخيص منظومات الطاقة الشمسية");
        subtitle.setTextSize(16); subtitle.setTextColor(ink); subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0,10,0,20); page.addView(subtitle, match());

        page.addView(section("1  قراءة كود العطل بالكاميرا"));
        Button camera = button("📷  تصوير شاشة الإنفيرتر وقراءة النص");
        page.addView(camera, match());
        camera.setOnClickListener(v -> {
            Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            if (i.resolveActivity(getPackageManager()) != null) startActivityForResult(i, CAMERA_REQUEST);
            else Toast.makeText(this, "لا توجد كاميرا متاحة", Toast.LENGTH_LONG).show();
        });

        page.addView(section("2  تحديد الجهاز"));
        brand = field("الشركة المصنّعة (مثلاً Growatt / Deye / Must)");
        model = field("موديل الإنفيرتر أو الجهاز");
        page.addView(brand, match()); page.addView(model, match());

        page.addView(section("3  البحث عن معنى الكود"));
        code = field("أدخل كود العطل كما يظهر على الشاشة");
        page.addView(code, match());
        Button lookup = button("🔎  تحليل الكود");
        page.addView(lookup, match());
        lookup.setOnClickListener(v -> lookupCode());

        page.addView(section("أقسام الفحص"));
        TextView areas = new TextView(this);
        areas.setText("• الإنفيرترات وأنظمة الهجين\n• البطاريات وBMS\n• الألواح الشمسية وسلاسل DC\n• منظمات الشحن MPPT / PWM\n• التوصيلات والحمايات\n• البوردات الإلكترونية");
        areas.setTextSize(15); areas.setTextColor(ink); areas.setPadding(14,8,8,8);
        page.addView(areas, match());

        result = new TextView(this);
        result.setText("النتيجة ستظهر هنا. هذه نسخة تجريبية أولية.");
        result.setTextSize(15); result.setTextColor(ink); result.setPadding(14,16,14,16);
        result.setBackgroundColor(Color.WHITE); page.addView(result, match());

        TextView warning = new TextView(this);
        warning.setText("تنبيه سلامة: لا تفتح الإنفيرتر ولا تلمس أطراف DC أو البطارية قبل العزل والتحقق من انعدام الجهد. التشخيص بالصورة لا يغني عن القياسات.");
        warning.setTextSize(12); warning.setTextColor(Color.rgb(150,55,35)); warning.setPadding(8,16,8,0);
        page.addView(warning, match());

        ScrollView scroll = new ScrollView(this); scroll.addView(page); setContentView(scroll);
    }

    private LinearLayout.LayoutParams match() { return new LinearLayout.LayoutParams(-1, -2); }
    private TextView section(String s) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(17); t.setTextColor(teal);
        t.setTypeface(null,1); t.setPadding(0,18,0,8); return t;
    }
    private EditText field(String hint) {
        EditText e = new EditText(this); e.setSingleLine(true); e.setTextSize(14); e.setHint(hint);
        e.setPadding(12,8,12,8); e.setBackgroundColor(Color.WHITE); return e;
    }
    private Button button(String text) {
        Button b = new Button(this); b.setText(text); b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(teal)); return b;
    }

    @Override protected void onActivityResult(int request, int resultCode, Intent data) {
        super.onActivityResult(request, resultCode, data);
        if (request == CAMERA_REQUEST && resultCode == RESULT_OK && data != null && data.getExtras() != null) {
            Object photo = data.getExtras().get("data");
            if (photo instanceof Bitmap) {
                result.setText("جارٍ قراءة النص من الصورة...");
                InputImage image = InputImage.fromBitmap((Bitmap) photo, 0);
                TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).process(image)
                    .addOnSuccessListener(text -> {
                        String found = text.getText();
                        Matcher m = Pattern.compile("(?i)\\b(?:F|E|W|Err|Fault)[-_ ]?\\d{1,4}[A-Z]?\\b").matcher(found);
                        if (m.find()) code.setText(m.group());
                        result.setText(found.isEmpty() ? "لم يتم التعرف على نص واضح. قرّب الكاميرا من الشاشة وحاول مجدداً." :
                            "النص المقروء من الشاشة:\n" + found + "\n\nراجع الكود والموديل قبل اعتماد أي تشخيص.");
                    })
                    .addOnFailureListener(e -> result.setText("تعذرت قراءة الصورة. حاول بصورة أوضح."));
            }
        }
    }

    private void lookupCode() {
        String c = code.getText().toString().trim();
        String b = brand.getText().toString().trim();
        String m = model.getText().toString().trim();
        if (c.isEmpty()) { code.setError("أدخل كود العطل"); return; }
        if (b.isEmpty() || m.isEmpty()) {
            result.setText("تم استلام الكود: " + c + "\nحتى نفسّر الكود بشكل صحيح، أدخل الشركة والموديل؛ لأن معنى الرمز قد يختلف بين الأجهزة.");
            return;
        }
        result.setText("بيانات الفحص:\nالشركة: " + b + "\nالموديل: " + m + "\nالكود: " + c +
            "\n\nلا توجد حالياً قاعدة بيانات موثقة لهذا الموديل ضمن النسخة التجريبية. لم يتم تخمين معنى الكود. ستضاف قاعدة الأكواد وأدلة الشركات في مرحلة التطوير التالية.");
    }
}
