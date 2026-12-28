package com.keto.aiassist;
import java.io.*; import java.net.*; import java.util.Scanner;
final class Api {
  static String call(String url, String key, String body) throws IOException {
    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
    c.setConnectTimeout(20000); c.setReadTimeout(90000);
    if (!key.isEmpty()) c.setRequestProperty("Authorization", "Bearer " + key);
    if (body != null) {
      c.setDoOutput(true); c.setRequestProperty("Content-Type", "application/json");
      try (OutputStream o = c.getOutputStream()) { o.write(body.getBytes("UTF-8")); }
    }
    int code = c.getResponseCode();
    InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
    String s = "";
    if (in != null) try (Scanner sc = new Scanner(in, "UTF-8")) { if (sc.useDelimiter("\\A").hasNext()) s = sc.next(); }
    if (code >= 400) throw new IOException("HTTP " + code + ": " + s.substring(0, Math.min(s.length(), 200)));
    return s;
  }
}
