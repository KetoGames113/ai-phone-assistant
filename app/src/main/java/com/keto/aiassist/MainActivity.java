package com.keto.aiassist;
import android.app.*; import android.content.*; import android.os.Bundle; import android.provider.Settings;
import android.graphics.drawable.GradientDrawable; import android.view.View; import android.widget.*;

public class MainActivity extends Activity {
  LinearLayout root, box; EditText keys, url, key, model;
  public void onCreate(Bundle b) {
    super.onCreate(b);
    SharedPreferences p = Router.prefs(this);
    root = new LinearLayout(this); root.setOrientation(1); root.setPadding(36, 48, 36, 48);
    card("🤖 مساعدك الذكي");
    button("تفعيل خدمة الوصول", v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    button("الخدمة رمادية؟ معلومات التطبيق ← ⋮ ← السماح بالإعدادات المقيدة", v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + getPackageName()))));
    card("🔑 المفاتيح");
    keys = field("الصق أسطر setenv هنا (تحفظ على الجوال فقط)", "", 0x20001); keys.setMinLines(3); keys.setMaxLines(6);
    button("استيراد المفاتيح", v -> { toast("تم استيراد " + Router.importKeys(this, keys.getText().toString()) + " مفتاح"); keys.setText(""); });
    button("🩺 فحص المفاتيح", v -> { toast("جاري الفحص…"); new Thread(() -> { String r = Router.check(this); runOnUiThread(() -> new AlertDialog.Builder(this).setMessage(r).show()); }).start(); });
    card("⚙️ الموديل");
    Switch auto = new Switch(this); auto.setText("اختيار تلقائي (الأوفر أولا)"); auto.setTextColor(-1); auto.setChecked(p.getBoolean("auto", true)); box.addView(auto);
    url = field("رابط API يدوي", p.getString("url", ""), 1);
    key = field("مفتاح يدوي", p.getString("key", ""), 129);
    model = field("موديل يدوي", p.getString("model", ""), 1);
    button("حفظ", v -> { p.edit().putBoolean("auto", auto.isChecked()).putString("url", url.getText().toString().trim().replaceAll("/+$", ""))
      .putString("key", key.getText().toString().trim()).putString("model", model.getText().toString().trim()).apply(); toast("تم الحفظ"); });
    ScrollView s = new ScrollView(this); s.setBackgroundColor(0xFF12111C); s.setFitsSystemWindows(true); s.addView(root); setContentView(s);
    requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 1);
  }
  GradientDrawable bg(int c) { GradientDrawable g = new GradientDrawable(); g.setColor(c); g.setCornerRadius(36); return g; }
  void card(String title) {
    box = new LinearLayout(this); box.setOrientation(1); box.setPadding(36, 28, 36, 28); box.setBackground(bg(0xFF201F2E));
    TextView t = new TextView(this); t.setText(title); t.setTextSize(20); t.setTextColor(-1); box.addView(t);
    LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, -2); l.bottomMargin = 28; root.addView(box, l);
  }
  void toast(String s) { Toast.makeText(this, s, 1).show(); }
  EditText field(String hint, String val, int type) { EditText e = new EditText(this); e.setHint(hint); e.setInputType(type); e.setText(val); e.setTextColor(-1); e.setHintTextColor(0xFF8884A8); box.addView(e); return e; }
  void button(String s, View.OnClickListener l) {
    Button x = new Button(this); x.setText(s); x.setAllCaps(false); x.setTextColor(-1); x.setBackground(bg(0xFF5B4BDB)); x.setOnClickListener(l);
    LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(-1, -2); q.topMargin = 16; box.addView(x, q);
  }
}
