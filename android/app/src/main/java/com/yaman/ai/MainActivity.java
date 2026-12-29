package com.yaman.ai;
import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Base64;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private LinearLayout chatBox;
    private EditText input, keyInput;
    private ScrollView scroll;
    private SharedPreferences prefs;
    private boolean imageMode = false;
    private Button chatBtn, imgBtn;

    private GradientDrawable round(int color, int r) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(r); return d;
    }

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("yaman", MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{Color.parseColor("#0B0620"), Color.parseColor("#071A2E"), Color.parseColor("#1A0B2E")});
        root.setBackground(bg);
        root.setPadding(30, 40, 30, 26);

        TextView avatar = new TextView(this);
        avatar.setText("🤖");
        avatar.setTextSize(52);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(round(Color.parseColor("#FFD166"), 200));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(190,190);
        alp.gravity = Gravity.CENTER_HORIZONTAL;
        alp.setMargins(0,10,0,14);
        root.addView(avatar, alp);
        android.view.animation.TranslateAnimation bounce =
            new android.view.animation.TranslateAnimation(0,0,0,-16);
        bounce.setDuration(700);
        bounce.setRepeatMode(android.view.animation.Animation.REVERSE);
        bounce.setRepeatCount(android.view.animation.Animation.INFINITE);
        avatar.startAnimation(bounce);

        TextView title = new TextView(this);
        title.setText("✦  YAMAN AI  ✦");
        title.setTextColor(Color.parseColor("#FFD166"));
        title.setTextSize(34); title.setGravity(Gravity.CENTER);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("⚡ Advance AI  •  Chat  •  Image Creation ⚡");
        sub.setTextColor(Color.parseColor("#8E9BB5"));
        sub.setGravity(Gravity.CENTER); sub.setPadding(0,4,0,18);
        root.addView(sub);

        keyInput = new EditText(this);
        keyInput.setHint("Gemini API Key (ek dafa likho)");
        keyInput.setHintTextColor(Color.GRAY);
        keyInput.setTextColor(Color.WHITE);
        keyInput.setText(prefs.getString("key",""));
        keyInput.setBackground(round(Color.parseColor("#131B2E"), 28));
        keyInput.setPadding(28,18,28,18);
        root.addView(keyInput);
        Button keyBtn = new Button(this);
        keyBtn.setText("🔑 API Key save hai — badalne ke liye dabao");
        keyBtn.setTextColor(Color.parseColor("#8E9BB5"));
        keyBtn.setBackgroundColor(Color.TRANSPARENT);
        root.addView(keyBtn);
        if (!keyInput.getText().toString().trim().isEmpty()) keyInput.setVisibility(View.GONE);
        else keyBtn.setVisibility(View.GONE);
        keyBtn.setOnClickListener(v -> { keyInput.setVisibility(View.VISIBLE); keyBtn.setVisibility(View.GONE); });

        LinearLayout modes = new LinearLayout(this);
        modes.setPadding(0,20,0,10);
        chatBtn = new Button(this); chatBtn.setText("💬 Chat");
        imgBtn = new Button(this); imgBtn.setText("🎨 Image Banao");
        modes.addView(chatBtn, new LinearLayout.LayoutParams(0,-2,1f));
        modes.addView(imgBtn, new LinearLayout.LayoutParams(0,-2,1f));
        root.addView(modes);
        chatBtn.setOnClickListener(v -> setMode(false));
        imgBtn.setOnClickListener(v -> setMode(true));

        scroll = new ScrollView(this);
        chatBox = new LinearLayout(this);
        chatBox.setOrientation(LinearLayout.VERTICAL);
        chatBox.setPadding(4,10,4,10);
        scroll.addView(chatBox);
        root.addView(scroll, new LinearLayout.LayoutParams(-1,0,1f));

        input = new EditText(this);
        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        LinearLayout chips = new LinearLayout(this);
        String[] ideas = {"Ek kahani sunao", "Motivational quote do", "Ek pyari si tasveer banao", "Mujhe English sikhao"};
        for (String idea : ideas) {
            Button chip = new Button(this);
            chip.setText(idea);
            chip.setTextColor(Color.parseColor("#FFD166"));
            chip.setBackground(round(Color.parseColor("#1B2440"), 40));
            chip.setOnClickListener(v -> input.setText(idea));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2,-2);
            clp.setMargins(0,6,14,10);
            chips.addView(chip, clp);
        }
        chipScroll.addView(chips);
        root.addView(chipScroll);

        LinearLayout row = new LinearLayout(this);
        input.setHint("Apna sawal likho...");
        input.setHintTextColor(Color.GRAY);
        input.setTextColor(Color.WHITE);
        input.setBackground(round(Color.parseColor("#131B2E"), 36));
        input.setPadding(30,20,30,20);
        row.addView(input, new LinearLayout.LayoutParams(0,-2,1f));
        Button send = new Button(this);
        send.setText("➤");
        send.setTextColor(Color.BLACK);
        send.setBackground(round(Color.parseColor("#FFD166"), 60));
        row.addView(send, new LinearLayout.LayoutParams(130,130));
        root.addView(row);
        setContentView(root);
        setMode(false);
        bubble("Assalam o Alaikum! Main YAMAN AI hun.\nChat mode mein sawal pocho, Image mode mein tasveer banao.", false);
        send.setOnClickListener(v -> sendMessage());
    }

    private void setMode(boolean img) {
        imageMode = img;
        chatBtn.setBackground(round(img ? Color.parseColor("#131B2E") : Color.parseColor("#FFD166"), 30));
        imgBtn.setBackground(round(img ? Color.parseColor("#FFD166") : Color.parseColor("#131B2E"), 30));
        chatBtn.setTextColor(img ? Color.WHITE : Color.BLACK);
        imgBtn.setTextColor(img ? Color.BLACK : Color.WHITE);
        input.setHint(img ? "Tasveer ki tafseel likho..." : "Apna sawal likho...");
    }

    private TextView bubble(String text, boolean mine) {
        final TextView[] holder = new TextView[1];
        runOnUiThread(() -> {
            TextView t = new TextView(this);
            holder[0] = t;
            t.setText(text); t.setTextSize(16);
            t.setTextColor(mine ? Color.BLACK : Color.WHITE);
            t.setBackground(round(mine ? Color.parseColor("#FFD166") : Color.parseColor("#182238"), 34));
            t.setPadding(28,20,28,20);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2,-2);
            lp.gravity = mine ? Gravity.END : Gravity.START;
            lp.setMargins(mine?90:0, 8, mine?0:90, 8);
            chatBox.addView(t, lp);
            scroll.post(() -> scroll.fullScroll(ScrollView.FOCUS_DOWN));
        });
        return holder[0];
    }

    private void showImage(Bitmap bmp) {
        runOnUiThread(() -> {
            ImageView iv = new ImageView(this);
            iv.setImageBitmap(bmp);
            iv.setAdjustViewBounds(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
            lp.setMargins(0,10,60,10);
            chatBox.addView(iv, lp);
            scroll.post(() -> scroll.fullScroll(ScrollView.FOCUS_DOWN));
        });
    }

    private void sendMessage() {
        String q = input.getText().toString().trim();
        String key = keyInput.getText().toString().trim();
        if (q.isEmpty()) return;
        if (key.isEmpty()) { bubble("Pehle upar apni Gemini API key likho.", false); return; }
        prefs.edit().putString("key", key).apply();
        input.setText("");
        bubble(q, true);
        final TextView typing = bubble(imageMode ? "🎨 Tasveer bana raha hun" : "✍️ Likh raha hun", false);
        final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
        final int[] dots = {0};
        final Runnable[] anim = new Runnable[1];
        anim[0] = () -> {
            dots[0] = (dots[0] + 1) % 4;
            StringBuilder sb = new StringBuilder(imageMode ? "🎨 Tasveer bana raha hun" : "✍️ Likh raha hun");
            for (int i=0;i<dots[0];i++) sb.append(".");
            if (typing != null) typing.setText(sb.toString());
            handler.postDelayed(anim[0], 450);
        };
        handler.postDelayed(anim[0], 450);
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                if (imageMode) showImage(makeImage(key, q));
                else bubble(askGemini(key, q), false);
            } catch (Exception e) {
                bubble("Error: " + e.getMessage(), false);
            } finally {
                handler.removeCallbacks(anim[0]);
                runOnUiThread(() -> { if (typing != null) chatBox.removeView(typing); });
            }
        });
    }

    private JSONObject callApi(String key, String model, JSONObject body) throws Exception {
        URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent");
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setRequestMethod("POST");
        c.setRequestProperty("Content-Type","application/json");
        c.setRequestProperty("x-goog-api-key", key);
        c.setDoOutput(true);
        c.setConnectTimeout(30000); c.setReadTimeout(120000);
        try (OutputStream os = c.getOutputStream()) { os.write(body.toString().getBytes(StandardCharsets.UTF_8)); }
        int code = c.getResponseCode();
        InputStream is = code>=200 && code<300 ? c.getInputStream() : c.getErrorStream();
        String resp = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        if (code<200 || code>=300) throw new Exception("API " + code + " " + resp.substring(0, Math.min(220, resp.length())));
        return new JSONObject(resp);
    }

    private JSONObject bodyFor(String text, boolean image) throws Exception {
        JSONObject body = new JSONObject();
        JSONArray parts = new JSONArray().put(new JSONObject().put("text", text));
        body.put("contents", new JSONArray().put(new JSONObject().put("parts", parts)));
        if (image) {
            JSONObject cfg = new JSONObject();
            cfg.put("responseModalities", new JSONArray().put("TEXT").put("IMAGE"));
            body.put("generationConfig", cfg);
        }
        return body;
    }

    private String askGemini(String key, String q) throws Exception {
        String system = "Tum YAMAN AI ho, ek advance aur dostana AI assistant. Jawab usi zuban mein do jis mein sawal ho (Roman Urdu, Urdu ya English).";
        JSONObject json = callApi(key, "gemini-3.5-flash-lite", bodyFor(system + "\n\nSawal: " + q, false));
        return json.getJSONArray("candidates").getJSONObject(0).getJSONObject("content")
                   .getJSONArray("parts").getJSONObject(0).getString("text");
    }

    private Bitmap makeImage(String key, String q) throws Exception {
        JSONObject json = callApi(key, "gemini-3.1-flash-image", bodyFor(q, true));
        JSONArray parts = json.getJSONArray("candidates").getJSONObject(0)
                              .getJSONObject("content").getJSONArray("parts");
        for (int i=0;i<parts.length();i++) {
            JSONObject p = parts.getJSONObject(i);
            if (p.has("inlineData")) {
                byte[] bytes = Base64.decode(p.getJSONObject("inlineData").getString("data"), Base64.DEFAULT);
                return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            }
        }
        throw new Exception("Tasveer nahi bani, dobara try karo");
    }
}
