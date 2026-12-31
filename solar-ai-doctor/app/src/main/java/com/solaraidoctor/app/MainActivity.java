package com.solaraidoctor.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.Gravity;
import android.widget.*;
import androidx.core.content.FileProvider;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.io.File;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private static final int CAMERA_REQUEST = 41;
    private Uri photoUri;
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
        title.setTypeface(null, 1); page.addView(title, match());

        TextView subtitle = new TextView(this);
        subtitle.setText("مساعد فني لتشخيص منظومات الطاقة الشمسية");
        subtitle.setTextSize(16); subtitle.setTextColor(ink); subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0,10,0,20); page.addView(subtitle, match());

        page.addView(section("1  قراءة كود العطل بالكاميرا"));
        Button camera = button("📷  تصوير شاشة الإنفيرتر بدقة كاملة");
        page.addView(camera, match());
        camera.setOnClickListener(v -> captureFullResolution());

        page.addView(section("2  تحديد الجهاز"));
        brand = field("الشركة المصنّعة (مثلاً Growatt / Deye / Must)");
        model = field("موديل الإنفيرتر أو الجهاز");
        page.addView(brand, match()); page.addView(model, match());

        page.addView(section("3  مراجعة الكود"));
        code = field("راجع أو صحح كود العطل المقروء");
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
        result.setText("النتيجة ستظهر هنا. صوّر الشاشة بحيث تكون مستقيمة وواضحة.");
        result.setTextIsSelectable(true);
        result.setTextSize(15); result.setTextColor(ink); result.setPadding(14,16,14,16);
        result.setBackgroundColor(Color.WHITE); page.addView(result, match());

        TextView warning = new TextView(this);
        warning.setText("تنبيه سلامة: لا تفتح الإنفيرتر ولا تلمس أطراف DC أو البطارية قبل العزل والتحقق من انعدام الجهد. التشخيص بالصورة لا يغني عن القياسات.");
        warning.setTextSize(12); warning.setTextColor(Color.rgb(150,55,35)); warning.setPadding(8,16,8,0);
        page.addView(warning, match());

        ScrollView scroll = new ScrollView(this); scroll.addView(page); setContentView(scroll);
    }

    private void captureFullResolution() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (intent.resolveActivity(getPackageManager()) == null) {
            Toast.makeText(this, "لا توجد كاميرا متاحة", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            File dir = new File(getExternalFilesDir(null), "captures");
            if (!dir.exists() && !dir.mkdirs()) throw new Exception("تعذر إنشاء مجلد الصورة");
            File photo = new File(dir, "inverter_screen.jpg");
            if (photo.exists()) photo.delete();
            photoUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", photo);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
            intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(intent, CAMERA_REQUEST);
        } catch (Exception e) {
            result.setText("تعذر فتح الكاميرا: " + e.getMessage());
        }
    }

    @Override protected void onActivityResult(int request, int resultCode, Intent data) {
        super.onActivityResult(request, resultCode, data);
        if (request != CAMERA_REQUEST) return;
        if (resultCode != RESULT_OK || photoUri == null) {
            result.setText("لم تكتمل عملية التصوير. حاول مرة ثانية.");
            return;
        }
        result.setText("جارٍ تحليل الصورة الأصلية عالية الدقة...");
        try {
            InputImage image = InputImage.fromFilePath(this, photoUri);
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).process(image)
                .addOnSuccessListener(text -> {
                    String found = text.getText();
                    if (found == null || found.trim().isEmpty()) {
                        result.setText("ما انقرت أي كتابة. نظّف عدسة الكاميرا، قرّب الهاتف، ثبّت الصورة وقلّل انعكاس الضوء ثم أعد التصوير.");
                        return;
                    }
                    Set<String> candidates = extractCodes(found);
                    if (candidates.size() == 1) {
                        code.setText(candidates.iterator().next());
                        result.setText("تم العثور على احتمال واحد للكود. تأكد منه قبل التحليل:\n\n" + found);
                    } else if (candidates.size() > 1) {
                        StringBuilder list = new StringBuilder("وجدت أكثر من احتمال. اختَر الكود الصحيح واكتبه في خانة المراجعة:\n");
                        for (String candidate : candidates) list.append(" • ").append(candidate).append("\n");
                        result.setText(list + "\nالنص الكامل المقروء:\n" + found);
                    } else {
                        result.setText("تمت قراءة النص، لكن ما ظهر نمط كود واضح. انسخ الكود من النص أدناه واكتبه يدوياً:\n\n" + found);
                    }
                })
                .addOnFailureListener(e -> result.setText("فشلت قراءة الصورة: " + e.getLocalizedMessage() + "\nأعد التصوير بإضاءة أفضل."));
        } catch (Exception e) {
            result.setText("تعذر فتح الصورة الأصلية: " + e.getMessage());
        }
    }

    private Set<String> extractCodes(String text) {
        Set<String> found = new LinkedHashSet<>();
        String normalized = text.replace('–','-').replace('—','-').replace('Ｏ','0');
        Pattern p = Pattern.compile("(?i)(?<![A-Z0-9])(?:ERR(?:OR)?|FAULT|WARNING|F|E|W|P)[\\s:_-]*[0-9OIl]{1,4}[A-Z]?(?![A-Z0-9])");
        Matcher m = p.matcher(normalized);
        while (m.find()) {
            String value = m.group().replaceAll("\\s+", "").replace(':','-').toUpperCase();
            found.add(value);
        }
        return found;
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

    private void lookupCode() {
        String c = code.getText().toString().trim();
        String b = brand.getText().toString().trim();
        String m = model.getText().toString().trim();
        if (c.isEmpty()) { code.setError("أدخل كود العطل"); return; }
        if (b.isEmpty() || m.isEmpty()) {
            result.setText("تم استلام الكود: " + c + "\nأدخل الشركة والموديل حتى نفسّر الرمز بصورة صحيحة؛ لأن معناه يختلف بين الأجهزة.");
            return;
        }
        result.setText("بيانات الفحص:\nالشركة: " + b + "\nالموديل: " + m + "\nالكود: " + c +
            "\n\nلا توجد حالياً قاعدة بيانات موثقة لهذا الموديل ضمن النسخة التجريبية. لم يتم تخمين معنى الكود.");
    }
}