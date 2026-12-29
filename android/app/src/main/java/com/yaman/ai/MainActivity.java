
package com.yaman.ai;
import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private TextView chat;
    private EditText input, keyInput;
    private ScrollView scroll;
    private SharedPreferences prefs;
    private final StringBuilder history = new StringBuilder();

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("yaman", MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0B0F19"));
        root.setPadding(28, 36, 28, 28);

        TextView title = new TextView(this);
        title.setText("YAMAN AI");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Apna advance AI assistant");
        sub.setTextColor(Color.parseColor("#9AA4B2"));
        sub.setGravity(Gravity.CENTER);
        root.addView(sub);

        keyInput = new EditText(this);
        keyInput.setHint("Gemini API Key yahan likho (ek dafa)");
        keyInput.setHintTextColor(Color.GRAY);
        keyInput.setTextColor(Color.WHITE);
        keyInput.setText(prefs.getString("key", ""));
        root.addView(keyInput);

        scroll = new ScrollView(this);
        chat = new TextView(this);
        chat.setTextColor(Color.WHITE);
        chat.setTextSize(16);
        chat.setPadding(8, 16, 8, 16);
        chat.setText("Assalam o Alaikum! Main YAMAN AI hun. Kuch bhi pocho.\n");
        scroll.addView(chat);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout row = new LinearLayout(this);
        input = new EditText(this);
        input.setHint("Apna sawal likho...");
        input.setHintTextColor(Color.GRAY);
        input.setTextColor(Color.WHITE);
        row.addView(input, new LinearLayout.LayoutParams(0, -2, 1f));
        Button send = new Button(this);
        send.setText("Bhejo");
        row.addView(send);
        root.addView(row);
        setContentView(root);
        send.setOnClickListener(v -> sendMessage());
    }

    private void append(String who, String text) {
        runOnUiThread(() -> {
            chat.append("\n" + who + ": " + text + "\n");
            scroll.post(() -> scroll.fullScroll(ScrollView.FOCUS_DOWN));
        });
    }

    private void sendMessage() {
        String q = input.getText().toString().trim();
        String key = keyInput.getText().toString().trim();
        if (q.isEmpty()) return;
        if (key.isEmpty()) { append("YAMAN AI", "Pehle upar apni Gemini API key likho. Key free milti hai: aistudio.google.com"); return; }
        prefs.edit().putString("key", key).apply();
        input.setText("");
        append("Tum", q);
        append("YAMAN AI", "Soch raha hun...");
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                String answer = askGemini(key, q);
                append("YAMAN AI", answer);
            } catch (Exception e) {
                append("YAMAN AI", "Error: " + e.getMessage());
            }
        });
    }

    private String askGemini(String key, String q) throws Exception {
        String system = "Tum YAMAN AI ho, ek advance aur dostana AI assistant. Jawab usi zuban mein do jis mein sawal ho (Roman Urdu, Urdu ya English). Jawab saaf, mukammal aur madadgar ho.";
        JSONObject body = new JSONObject();
        JSONArray contents = new JSONArray();
        JSONObject part = new JSONObject().put("text", system + "\n\nSawal: " + q);
        contents.put(new JSONObject().put("parts", new JSONArray().put(part)));
        body.put("contents", contents);

        URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent");
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setRequestMethod("POST");
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("x-goog-api-key", key);
        c.setDoOutput(true);
        c.setConnectTimeout(30000); c.setReadTimeout(60000);
        try (OutputStream os = c.getOutputStream()) { os.write(body.toString().getBytes(StandardCharsets.UTF_8)); }
        int code = c.getResponseCode();
        InputStream is = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
        String resp = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        if (code < 200 || code >= 300) throw new Exception("API " + code + " - key check karo");
        JSONObject json = new JSONObject(resp);
        return json.getJSONArray("candidates").getJSONObject(0)
                   .getJSONObject("content").getJSONArray("parts")
                   .getJSONObject(0).getString("text");
    }
}
