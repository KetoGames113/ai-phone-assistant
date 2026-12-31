package com.keto.aiassist;
import android.content.*; import java.util.*; import java.util.regex.*; import org.json.*;

/** يختار أرخص مزود متاح ويبدل المفتاح/المزود عند الفشل. */
final class Router {
  // الاسم، متغير المفاتيح، الرابط، أنماط الموديل المفضلة، موديلات احتياطية
  static final String[][] P = {
    {"Gemini","GEMINI_API_KEY","https://generativelanguage.googleapis.com/v1beta/openai","flash-lite-latest;flash-lite;flash","gemini-flash-lite-latest"},
    {"Groq","GROQ_API_KEY","https://api.groq.com/openai/v1","qwen3\\.8-27b;qwen.*27b","qwen/qwen3.8-27b"},
    {"Mistral","MISTRAL_API_KEY","https://api.mistral.ai/v1","mistral-small-latest","mistral-small-latest"},
    {"Cloudflare","CF_ACCOUNTS","https://api.cloudflare.com/client/v4/accounts/%s/ai/v1","","@cf/meta/llama-4-scout-17b-16e-instruct;@cf/meta/llama-3.2-11b-vision-instruct"},
    {"OpenRouter","OPENROUTER_API_KEY","https://openrouter.ai/api/v1","","openrouter/free"},
    {"HuggingFace","HF_TOKEN","https://router.huggingface.co/v1","Qwen.*VL;gemma-.*it","Qwen/Qwen2.5-VL-7B-Instruct"}};
  static final Map<String, Long> cool = new HashMap<>();
  static final Map<String, List<String>> cache = new HashMap<>();
  static volatile String last = "";

  static SharedPreferences prefs(Context c) { return c.getSharedPreferences("s", 0); }

  static int importKeys(Context c, String text) {
    Matcher m = Pattern.compile("([A-Z_]+(?:API_KEY|TOKEN|ACCOUNTS))[\\s=]+\"([^\"]+)\"").matcher(text);
    SharedPreferences.Editor e = prefs(c).edit(); int n = 0;
    while (m.find()) for (String[] p : P) if (p[1].equals(m.group(1))) { e.putString(p[1], m.group(2).replaceAll("\\s", "")); n += m.group(2).split(",").length; }
    e.apply(); cool.clear(); return n;
  }

  static List<String> models(String[] p, String base, String key) {
    List<String> out = cache.get(p[0]);
    if (out != null) return out;
    out = new ArrayList<>();
    if (!p[3].isEmpty()) try {
      JSONArray a = new JSONObject(Api.call(base + "/models", key, null)).getJSONArray("data");
      for (String re : p[3].split(";")) for (int i = 0; i < a.length() && out.size() < 3; i++) {
        String id = a.getJSONObject(i).getString("id").replace("models/", "");
        if (!out.contains(id) && !id.matches(".*(tts|image|audio|live|embed).*") && Pattern.compile(re).matcher(id).find()) out.add(id);
      }
    } catch (Exception ignored) {}
    for (String d : p[4].split(";")) if (!out.contains(d)) out.add(d);
    cache.put(p[0], out); return out;
  }

  static String ask(String[] p, String k, JSONArray msgs) throws Exception {
    String base = p[2], key = k;
    if (p[0].equals("Cloudflare")) { String[] s = k.split(":", 2); base = String.format(base, s[0]); key = s[1]; }
    Exception err = null;
    for (String model : models(p, base, key)) try {
      String res = Api.call(base + "/chat/completions", key, new JSONObject().put("model", model).put("messages", msgs).toString());
      String c = new JSONObject(res).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
      last = p[0] + " · " + model; return c;
    } catch (Exception e) {
      err = e; String s = String.valueOf(e.getMessage());
      if (!s.startsWith("HTTP 400") && !s.startsWith("HTTP 404")) throw e; // خطأ موديل فقط: جرب التالي
    }
    throw err;
  }

  static String chat(Context c, JSONArray msgs) throws Exception {
    SharedPreferences s = prefs(c);
    if (!s.getBoolean("auto", true)) {
      String res = Api.call(s.getString("url", "") + "/chat/completions", s.getString("key", ""), new JSONObject().put("model", s.getString("model", "")).put("messages", msgs).toString());
      last = s.getString("model", "");
      return new JSONObject(res).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
    }
    String why = "الصق مفاتيحك من التطبيق أولا";
    for (String[] p : P) for (String k : s.getString(p[1], "").split(",")) {
      if (k.isEmpty() || cool.getOrDefault(k, 0L) > System.currentTimeMillis()) continue;
      try { return ask(p, k, msgs); }
      catch (Exception e) {
        why = p[0] + ": " + e.getMessage();
        boolean bad = why.contains("HTTP 401") || why.contains("HTTP 403");
        cool.put(k, System.currentTimeMillis() + (bad ? 3600000 : 60000));
      }
    }
    throw new Exception(why);
  }

  static String check(Context c) {
    StringBuilder out = new StringBuilder();
    for (String[] p : P) { int i = 0; for (String k : prefs(c).getString(p[1], "").split(",")) {
      if (k.isEmpty()) continue; out.append(p[0]).append(" #").append(++i);
      try { ask(p, k, new JSONArray().put(new JSONObject().put("role", "user").put("content", "hi"))); out.append(" ✅ ").append(last); }
      catch (Exception e) { String m = String.valueOf(e.getMessage()); out.append(" ❌ ").append(m, 0, Math.min(80, m.length())); }
      out.append('\n');
    } }
    return out.length() == 0 ? "ما في مفاتيح محفوظة" : out.toString();
  }
}
