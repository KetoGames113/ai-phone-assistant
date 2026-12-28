package com.keto.aiassist;
import android.app.*; import android.content.*; import android.os.Bundle; import android.provider.Settings;
import android.view.View; import android.widget.*; import org.json.*;

public class MainActivity extends Activity {
  EditText url, key, model; LinearLayout box;
  public void onCreate(Bundle b) {
    super.onCreate(b);
    SharedPreferences p = getSharedPreferences("s", 0);
    box = new LinearLayout(this); box.setOrientation(1); box.setPadding(40, 60, 40, 60);
    text("مساعدك الذكي الخاص 🤖\n١) اختر المزود وحط المفتاح والموديل (لازم يفهم الصور)\n٢) احفظ ثم فعّل خدمة الوصول\n٣) بتطلع لك فقاعة 🤖 فوق أي تطبيق");
    String[][] P = {{"OpenAI","https://api.openai.com/v1"},{"Gemini","https://generativelanguage.googleapis.com/v1beta/openai"},{"OpenRouter","https://openrouter.ai/api/v1"}};
    for (String[] x : P) button(x[0], v -> url.setText(x[1]));
    url = field("رابط API (متوافق مع OpenAI)", p.getString("url", P[0][1]), 1);
    key = field("مفتاح API", p.getString("key", ""), 129);
    model = field("اسم الموديل", p.getString("model", ""), 1);
    button("جلب قائمة الموديلات", v -> models());
    button("حفظ", v -> { save(); toast("تم الحفظ"); });
    button("تفعيل خدمة الوصول", v -> { save(); startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); });
    button("إذا الخدمة رمادية: معلومات التطبيق ← ⋮ ← السماح بالإعدادات المقيدة", v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + getPackageName()))));
    ScrollView s = new ScrollView(this); s.setFitsSystemWindows(true); s.addView(box); setContentView(s);
    requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 1);
  }
  void save() {
    getSharedPreferences("s", 0).edit().putString("url", url.getText().toString().trim().replaceAll("/+$", ""))
      .putString("key", key.getText().toString().trim()).putString("model", model.getText().toString().trim()).apply();
  }
  void models() {
    save(); String u = url.getText().toString().trim(), k = key.getText().toString().trim();
    new Thread(() -> {
      try {
        JSONArray a = new JSONObject(Api.call(u + "/models", k, null)).getJSONArray("data");
        String[] n = new String[a.length()];
        for (int i = 0; i < n.length; i++) n[i] = a.getJSONObject(i).getString("id").replace("models/", "");
        runOnUiThread(() -> new AlertDialog.Builder(this).setItems(n, (d, i) -> { model.setText(n[i]); save(); }).show());
      } catch (Exception e) { runOnUiThread(() -> toast(e.getMessage())); }
    }).start();
  }
  void toast(String s) { Toast.makeText(this, s, 1).show(); }
  void text(String s) { TextView t = new TextView(this); t.setText(s); t.setTextSize(17); box.addView(t); }
  EditText field(String hint, String val, int type) { EditText e = new EditText(this); e.setHint(hint); e.setInputType(type); e.setText(val); box.addView(e); return e; }
  void button(String s, View.OnClickListener l) { Button x = new Button(this); x.setText(s); x.setAllCaps(false); x.setOnClickListener(l); box.addView(x); }
}
