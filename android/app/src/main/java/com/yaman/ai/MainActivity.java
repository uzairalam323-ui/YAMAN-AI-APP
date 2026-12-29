package com.yaman.ai;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private LinearLayout chatBox, imageBox, root;
    private EditText input, imgInput, keyInput;
    private ScrollView chatScroll, imgScroll;
    private FrameLayout content;
    private LinearLayout chatPanel, imagePanel, settingsPanel;
    private Button navChat, navImage, navSettings;
    private SharedPreferences prefs;
    private TextToSpeech tts;
    private final List<String[]> history = new ArrayList<>();
    private boolean dark = true;

    private int bg() { return dark ? Color.parseColor("#0B0620") : Color.parseColor("#FFF7E6"); }
    private int card() { return dark ? Color.parseColor("#182238") : Color.WHITE; }
    private int textCol() { return dark ? Color.WHITE : Color.parseColor("#1A1A2E"); }
    private int gold() { return Color.parseColor("#FFD166"); }
    private GradientDrawable round(int c,int r){ GradientDrawable d=new GradientDrawable(); d.setColor(c); d.setCornerRadius(r); return d; }

    protected void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences("yaman",MODE_PRIVATE);
        dark=prefs.getBoolean("dark",true);
        if(prefs.getString("account","").isEmpty()){ showLogin(); return; }
        tts=new TextToSpeech(this,s->{});
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        buildHeader(); buildContent(); buildNav();
        setContentView(root);
        loadHistory(); showPanel(0); addChatBar();
        if(history.isEmpty()) bubble(chatBox,chatScroll,"Assalam o Alaikum! Main YAMAN AI hun. Kuch bhi pocho, main yaad bhi rakhunga.",false);
    }

    private void showLogin(){
        LinearLayout login=new LinearLayout(this); login.setOrientation(LinearLayout.VERTICAL);
        login.setGravity(Gravity.CENTER); login.setPadding(60,60,60,60);
        GradientDrawable bgd=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{Color.parseColor("#0B0620"),Color.parseColor("#071A2E"),Color.parseColor("#1A0B2E")});
        login.setBackground(bgd);
        TextView avatar=new TextView(this); avatar.setText("🤖"); avatar.setTextSize(64);
        avatar.setGravity(Gravity.CENTER); avatar.setBackground(round(gold(),200));
        LinearLayout.LayoutParams alp=new LinearLayout.LayoutParams(220,220); alp.gravity=Gravity.CENTER_HORIZONTAL;
        login.addView(avatar,alp);
        TextView title=new TextView(this); title.setText("✦ YAMAN AI ✦"); title.setTextSize(34);
        title.setTextColor(gold()); title.setGravity(Gravity.CENTER); title.setTypeface(Typeface.DEFAULT_BOLD);
        login.addView(title);
        TextView sub=new TextView(this); sub.setText("Aage badhne ke liye login karo");
        sub.setTextColor(Color.parseColor("#8E9BB5")); sub.setGravity(Gravity.CENTER); sub.setPadding(0,10,0,40);
        login.addView(sub);
        Button g=new Button(this); g.setText("🔵  Google se Login Karo");
        g.setTextSize(18); g.setTextColor(Color.BLACK); g.setBackground(round(Color.WHITE,40));
        g.setPadding(40,30,40,30); login.addView(g);
        g.setOnClickListener(v->{
            Intent i=android.accounts.AccountManager.newChooseAccountIntent(null,null,
                new String[]{"com.google"},null,null,null,null);
            startActivityForResult(i,99);
        });
        setContentView(login);
    }

    private void buildHeader(){
        LinearLayout head=new LinearLayout(this); head.setOrientation(LinearLayout.VERTICAL);
        head.setGravity(Gravity.CENTER); head.setPadding(30,36,30,10);
        TextView avatar=new TextView(this); avatar.setText("🤖"); avatar.setTextSize(46);
        avatar.setGravity(Gravity.CENTER); avatar.setBackground(round(gold(),200));
        LinearLayout.LayoutParams alp=new LinearLayout.LayoutParams(170,170); alp.gravity=Gravity.CENTER_HORIZONTAL;
        head.addView(avatar,alp);
        android.view.animation.TranslateAnimation bounce=new android.view.animation.TranslateAnimation(0,0,0,-14);
        bounce.setDuration(700); bounce.setRepeatMode(android.view.animation.Animation.REVERSE);
        bounce.setRepeatCount(android.view.animation.Animation.INFINITE); avatar.startAnimation(bounce);
        TextView title=new TextView(this); title.setText("✦ YAMAN AI ✦"); title.setTextSize(32);
        title.setTextColor(gold()); title.setGravity(Gravity.CENTER); title.setTypeface(Typeface.DEFAULT_BOLD);
        head.addView(title);
        TextView sub=new TextView(this); sub.setText("⚡ Advance AI • Chat • Image • Voice ⚡");
        sub.setTextColor(Color.parseColor("#8E9BB5")); sub.setGravity(Gravity.CENTER);
        head.addView(sub); root.addView(head);
        applyBg();
    }
    private void applyBg(){
        GradientDrawable bgd=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
          dark? new int[]{Color.parseColor("#0B0620"),Color.parseColor("#071A2E"),Color.parseColor("#1A0B2E")}
              : new int[]{Color.parseColor("#FFF7E6"),Color.parseColor("#FFE8C2"),Color.parseColor("#FFF1F6")});
        root.setBackground(bgd);
    }

    private LinearLayout panel(){ LinearLayout p=new LinearLayout(this); p.setOrientation(LinearLayout.VERTICAL); p.setPadding(28,8,28,8); return p; }

    private void buildContent(){
        content=new FrameLayout(this);
        root.addView(content,new LinearLayout.LayoutParams(-1,0,1f));
        // CHAT PANEL
        chatPanel=panel();
        chatScroll=new ScrollView(this); chatBox=new LinearLayout(this); chatBox.setOrientation(LinearLayout.VERTICAL);
        chatScroll.addView(chatBox); chatPanel.addView(chatScroll,new LinearLayout.LayoutParams(-1,0,1f));
        HorizontalScrollView cs=new HorizontalScrollView(this); LinearLayout chips=new LinearLayout(this);
        String[] ideas={"Ek kahani sunao","Motivational quote do","Mujhe English sikhao","Ek joke sunao"};
        for(String idea:ideas){ Button chip=new Button(this); chip.setText(idea); chip.setTextColor(gold());
            chip.setBackground(round(Color.parseColor("#1B2440"),40));
            chip.setOnClickListener(v->input.setText(idea));
            LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(-2,-2); clp.setMargins(0,6,14,10);
            chips.addView(chip,clp); }
        cs.addView(chips); chatPanel.addView(cs);
        LinearLayout row=new LinearLayout(this);
        Button mic=new Button(this); mic.setText("🎤"); mic.setBackground(round(card(),60));
        row.addView(mic,new LinearLayout.LayoutParams(120,120));
        input=new EditText(this); input.setHint("Apna sawal likho..."); input.setTextColor(textCol());
        input.setHintTextColor(Color.GRAY); input.setBackground(round(card(),36)); input.setPadding(30,20,30,20);
        row.addView(input,new LinearLayout.LayoutParams(0,-2,1f));
        Button send=new Button(this); send.setText("➤"); send.setTextColor(Color.BLACK); send.setBackground(round(gold(),60));
        row.addView(send,new LinearLayout.LayoutParams(130,130)); chatPanel.addView(row);
        send.setOnClickListener(v->sendChat());
        mic.setOnClickListener(v->{
            Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            try{ startActivityForResult(i,7); }catch(Exception e){ toast("Voice is phone mein nahi chal rahi"); }
        });
        content.addView(chatPanel);
        // IMAGE PANEL
        imagePanel=panel();
        imgScroll=new ScrollView(this); imageBox=new LinearLayout(this); imageBox.setOrientation(LinearLayout.VERTICAL);
        imgScroll.addView(imageBox); imagePanel.addView(imgScroll,new LinearLayout.LayoutParams(-1,0,1f));
        bubble(imageBox,imgScroll,"🎨 Tasveer ki tafseel likho, main bana dunga. Tasveer par dabane se gallery mein save ho jayegi.",false);
        LinearLayout irow=new LinearLayout(this);
        imgInput=new EditText(this); imgInput.setHint("Tasveer ki tafseel likho..."); imgInput.setTextColor(textCol());
        imgInput.setHintTextColor(Color.GRAY); imgInput.setBackground(round(card(),36)); imgInput.setPadding(30,20,30,20);
        irow.addView(imgInput,new LinearLayout.LayoutParams(0,-2,1f));
        Button isend=new Button(this); isend.setText("🎨"); isend.setBackground(round(gold(),60));
        irow.addView(isend,new LinearLayout.LayoutParams(130,130)); imagePanel.addView(irow);
        isend.setOnClickListener(v->sendImage());
        content.addView(imagePanel);
        // SETTINGS PANEL
        settingsPanel=panel();
        TextView st=new TextView(this); st.setText("⚙️ Settings"); st.setTextSize(24); st.setTextColor(gold());
        st.setTypeface(Typeface.DEFAULT_BOLD); settingsPanel.addView(st);
        TextView kl=new TextView(this); kl.setText("\nGemini API Key"); kl.setTextColor(textCol()); settingsPanel.addView(kl);
        keyInput=new EditText(this); keyInput.setText(prefs.getString("key","")); keyInput.setTextColor(textCol());
        keyInput.setBackground(round(card(),28)); keyInput.setPadding(28,18,28,18); settingsPanel.addView(keyInput);
        Button saveKey=new Button(this); saveKey.setText("Key Save Karo"); saveKey.setBackground(round(gold(),30));
        saveKey.setTextColor(Color.BLACK); settingsPanel.addView(saveKey);
        saveKey.setOnClickListener(v->{ prefs.edit().putString("key",keyInput.getText().toString().trim()).apply(); toast("Key save ho gayi ✅"); });
        TextView pl=new TextView(this); pl.setText("\n🎭 AI ka Andaaz (Persona)"); pl.setTextColor(textCol()); settingsPanel.addView(pl);
        String[][] personas={{"😎 Dost","dostana aur mazay daar dost jaisa, Boss keh kar bulana"},
            {"👔 Expert","professional expert jaisa, saaf aur mukammal jawab"},
            {"😂 Funny","mazahiya dost jaisa, jokes aur shararat ke sath"},
            {"🤖 Robot","robot jaisa mukhtasir aur technical"}};
        for(String[] pr:personas){ Button pb=new Button(this); pb.setText(pr[0]);
            pb.setBackground(round(card(),30)); pb.setTextColor(textCol()); settingsPanel.addView(pb);
            pb.setOnClickListener(v->{ prefs.edit().putString("persona",pr[1]).apply(); toast("Andaaz badal gaya: "+pr[0]); }); }
        Button theme=new Button(this); theme.setText(dark?"☀️ Light Mode Karo":"🌙 Dark Mode Karo");
        theme.setBackground(round(card(),30)); theme.setTextColor(textCol()); settingsPanel.addView(theme);
        theme.setOnClickListener(v->{ dark=!dark; prefs.edit().putBoolean("dark",dark).apply(); recreate(); });
        Button clear=new Button(this); clear.setText("🗑️ Chat History Saaf Karo");
        clear.setBackground(round(card(),30)); clear.setTextColor(textCol()); settingsPanel.addView(clear);
        clear.setOnClickListener(v->{ if(busy) return; history.clear(); prefs.edit().remove(histKey()).remove("history").apply(); chatBox.removeAllViews();
            bubble(chatBox,chatScroll,"History saaf ho gayi. Nayi baat shuru karte hain!",false); toast("History saaf ✅"); });
        Button logout=new Button(this); logout.setText("🚪 Logout ("+prefs.getString("account","")+")");
        logout.setBackground(round(card(),30)); logout.setTextColor(textCol()); settingsPanel.addView(logout);
        logout.setOnClickListener(v->{ prefs.edit().remove("account").apply(); recreate(); });
        TextView about=new TextView(this);
        about.setText("\nYAMAN AI v2.0\nChat, Image Creation, Voice aur Memory ke sath.\nBanaya gaya Yaman ke liye ❤️");
        about.setTextColor(Color.parseColor("#8E9BB5")); settingsPanel.addView(about);
        content.addView(settingsPanel);
    }

    private void buildNav(){
        LinearLayout nav=new LinearLayout(this); nav.setPadding(16,10,16,22);
        navChat=new Button(this); navChat.setText("💬 Chat");
        navImage=new Button(this); navImage.setText("🎨 Image");
        navSettings=new Button(this); navSettings.setText("⚙️ Settings");
        nav.addView(navChat,new LinearLayout.LayoutParams(0,-2,1f));
        nav.addView(navImage,new LinearLayout.LayoutParams(0,-2,1f));
        nav.addView(navSettings,new LinearLayout.LayoutParams(0,-2,1f));
        root.addView(nav);
        navChat.setOnClickListener(v->showPanel(0));
        navImage.setOnClickListener(v->showPanel(1));
        navSettings.setOnClickListener(v->showPanel(2));
    }
    private void showPanel(int i){
        chatPanel.setVisibility(i==0?View.VISIBLE:View.GONE);
        imagePanel.setVisibility(i==1?View.VISIBLE:View.GONE);
        settingsPanel.setVisibility(i==2?View.VISIBLE:View.GONE);
        Button[] bs={navChat,navImage,navSettings};
        for(int j=0;j<3;j++){ bs[j].setBackground(round(j==i?gold():card(),30));
            bs[j].setTextColor(j==i?Color.BLACK:textCol()); }
    }

    private TextView bubble(LinearLayout box,ScrollView sc,String text,boolean mine){
        final TextView[] h=new TextView[1];
        runOnUiThread(()->{ TextView t=new TextView(this); h[0]=t; t.setText(text); t.setTextSize(16);
            t.setTextColor(mine?Color.BLACK:textCol());
            t.setBackground(round(mine?gold():card(),34)); t.setPadding(28,20,28,20);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);
            lp.gravity=mine?Gravity.END:Gravity.START; lp.setMargins(mine?90:0,8,mine?0:90,8);
            box.addView(t,lp); sc.post(()->sc.fullScroll(ScrollView.FOCUS_DOWN)); });
        return h[0];
    }
    private void toast(String m){ Toast.makeText(this,m,Toast.LENGTH_SHORT).show(); }

    private TextView typing(LinearLayout box,ScrollView sc,String label){
        TextView t=bubble(box,sc,label,false);
        Handler handler=new Handler(Looper.getMainLooper()); int[] d={0}; Runnable[] anim=new Runnable[1];
        anim[0]=()->{ d[0]=(d[0]+1)%4; StringBuilder sb=new StringBuilder(label);
            for(int i=0;i<d[0];i++) sb.append(".");
            if(t!=null) t.setText(sb.toString()); handler.postDelayed(anim[0],450); };
        handler.postDelayed(anim[0],450);
        t.setTag(new Object[]{handler,anim[0]});
        return t;
    }
    private void stopTyping(LinearLayout box,TextView t){
        if(t==null) return; Object[] o=(Object[])t.getTag();
        if(o!=null) ((Handler)o[0]).removeCallbacks((Runnable)o[1]);
        runOnUiThread(()->box.removeView(t));
    }

    private volatile boolean busy=false;
    private void addChatBar(){
        LinearLayout bar=new LinearLayout(this);
        Button n=new Button(this); n.setText("➕ Nayi chat");
        Button m=new Button(this); m.setText("💬 Meri chats");
        for(Button x:new Button[]{n,m}){ x.setAllCaps(false); x.setBackground(round(card(),40)); x.setTextColor(textCol());
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1); lp.setMargins(6,0,6,8); bar.addView(x,lp); }
        n.setOnClickListener(v->newChat());
        m.setOnClickListener(v->showChats());
        chatPanel.addView(bar,0);
    }
    private void newChat(){
        if(busy){ toast("Pehle jawab aane do"); return; }
        if(history.isEmpty()){ toast("Yeh chat abhi khali hai"); return; }
        String id="chat"+System.currentTimeMillis();
        prefs.edit().putString("chat_ids",prefs.getString("chat_ids","chat1")+","+id).apply();
        openChat(id);
    }
    private void openChat(String id){
        saveHistory();
        prefs.edit().putString("current_chat",id).apply();
        history.clear(); chatBox.removeAllViews(); loadHistory();
        if(history.isEmpty()) bubble(chatBox,chatScroll,"Nayi chat shuru! Kuch bhi pocho.",false);
    }
    private String chatTitle(String id){
        try{ String s=prefs.getString("history_"+id,"");
            if(s.isEmpty() && id.equals("chat1")) s=prefs.getString("history","");
            JSONArray a=new JSONArray(s);
            for(int i=0;i<a.length();i++) if(a.getJSONArray(i).getString(0).equals("user")){
                String t=a.getJSONArray(i).getString(1); return t.length()>30?t.substring(0,30)+"...":t; }
        }catch(Exception ignored){}
        return "Nayi chat";
    }
    private void showChats(){
        if(busy){ toast("Pehle jawab aane do"); return; }
        saveHistory();
        final String[] ids=prefs.getString("chat_ids","chat1").split(",");
        String[] names=new String[ids.length];
        for(int i=0;i<ids.length;i++) names[i]=chatTitle(ids[i]);
        new android.app.AlertDialog.Builder(this).setTitle("Meri chats").setItems(names,(d,w)->openChat(ids[w])).show();
    }

    private void sendChat(){
        String q=input.getText().toString().trim(); if(q.isEmpty()) return; if(busy) return;
        String key=BuildConfig.GEMINI_KEY.isEmpty()?prefs.getString("key",""):BuildConfig.GEMINI_KEY;
        if(key.isEmpty()){ bubble(chatBox,chatScroll,"Pehle Settings mein apni Gemini API key save karo ⚙️",false); showPanel(2); return; }
        input.setText(""); bubble(chatBox,chatScroll,q,true);
        history.add(new String[]{"user",q}); busy=true;
        TextView ty=typing(chatBox,chatScroll,"✍️ Likh raha hun");
        Executors.newSingleThreadExecutor().execute(()->{
            try{ String ans=askGemini(key); stopTyping(chatBox,ty);
                TextView b=bubble(chatBox,chatScroll,ans,false);
                history.add(new String[]{"model",ans}); saveHistory(); busy=false;
                runOnUiThread(()->{ if(b!=null) b.setOnLongClickListener(v->{
                    tts.speak(ans,TextToSpeech.QUEUE_FLUSH,null,"yaman"); return true; }); });
            }catch(Exception e){ busy=false; stopTyping(chatBox,ty); bubble(chatBox,chatScroll,"😔 Kuch masla ho gaya. Dobara try karo, main yahin hun.",false); }
        });
    }

    private void sendImage(){
        String q=imgInput.getText().toString().trim(); if(q.isEmpty()) return;
        imgInput.setText(""); bubble(imageBox,imgScroll,q,true);
        TextView ty=typing(imageBox,imgScroll,"🎨 Tasveer bana raha hun");
        Executors.newSingleThreadExecutor().execute(()->{
            try{ Bitmap bmp=makeImage(q); stopTyping(imageBox,ty);
                runOnUiThread(()->{ ImageView iv=new ImageView(this); iv.setImageBitmap(bmp); iv.setAdjustViewBounds(true);
                    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,10,40,10);
                    imageBox.addView(iv,lp);
                    iv.setOnClickListener(v->saveToGallery(bmp));
                    imgScroll.post(()->imgScroll.fullScroll(ScrollView.FOCUS_DOWN)); });
                bubble(imageBox,imgScroll,"Tasveer tayyar hai 🎉 Save karne ke liye tasveer par dabao.",false);
            }catch(Exception e){ stopTyping(imageBox,ty); bubble(imageBox,imgScroll,"😔 Tasveer nahi ban saki. Dobara try karo.",false); }
        });
    }

    private void saveToGallery(Bitmap bmp){
        try{ ContentValues cv=new ContentValues();
            cv.put(MediaStore.Images.Media.DISPLAY_NAME,"YAMAN-AI-"+System.currentTimeMillis()+".jpg");
            cv.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");
            if(Build.VERSION.SDK_INT>=29) cv.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/YAMAN AI");
            Uri uri=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,cv);
            try(OutputStream os=getContentResolver().openOutputStream(uri)){ bmp.compress(Bitmap.CompressFormat.JPEG,95,os); }
            toast("Gallery mein save ho gayi ✅");
        }catch(Exception e){ toast("Save nahi hui: "+e.getMessage()); }
    }

    protected void onActivityResult(int req,int res,Intent data){
        super.onActivityResult(req,res,data);
        if(req==99 && res==RESULT_OK && data!=null){
            String acc=data.getStringExtra(android.accounts.AccountManager.KEY_ACCOUNT_NAME);
            if(acc!=null){ prefs.edit().putString("account",acc).apply(); recreate(); }
            return;
        }
        if(req==7 && res==RESULT_OK && data!=null){
            ArrayList<String> r=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if(r!=null && !r.isEmpty()) input.setText(r.get(0));
        }
    }

    private String chatId="chat1";
    private String histKey(){ return "history_"+chatId; }
    private void saveHistory(){
        try{ JSONArray arr=new JSONArray();
            int start=Math.max(0,history.size()-200);
            for(int i=start;i<history.size();i++) arr.put(new JSONArray().put(history.get(i)[0]).put(history.get(i)[1]));
            prefs.edit().putString(histKey(),arr.toString()).apply();
        }catch(Exception ignored){}
    }
    private void loadHistory(){
        try{ chatId=prefs.getString("current_chat","chat1");
            String s=prefs.getString(histKey(),"");
            if(s.isEmpty() && chatId.equals("chat1")) s=prefs.getString("history","");
            if(s.isEmpty()) return;
            JSONArray arr=new JSONArray(s);
            for(int i=0;i<arr.length();i++){ JSONArray p=arr.getJSONArray(i);
                history.add(new String[]{p.getString(0),p.getString(1)});
                bubble(chatBox,chatScroll,p.getString(1),p.getString(0).equals("user")); }
        }catch(Exception ignored){}
    }

    private String askGemini(String key) throws Exception {
        JSONObject body=new JSONObject(); JSONArray contents=new JSONArray();
        JSONObject sys=new JSONObject(); sys.put("role","user");
        sys.put("parts",new JSONArray().put(new JSONObject().put("text",
          "Tum YAMAN AI ho, Yaman ke apne advance AI assistant. Tumhe real-time web search aur code execution ki taqat hasil hai; jab taza khabar ya hisaab/code chahiye ho to khud istemal karo. Jawab hamesha usi zuban aur lehje mein do jis mein sawal ho: Roman Urdu, Urdu script, English, Punjabi, Saraiki, Pashto, Sindhi ya koi bhi local zuban. Pichli tamam baatein, projects aur Yaman ki pasand yaad rakho aur un ka hawala do. Tumhara andaaz: " + prefs.getString("persona","dostana aur mazay daar dost jaisa, Boss keh kar bulana") + ".")));
        contents.put(sys);
        int start=Math.max(0,history.size()-60);
        for(int i=start;i<history.size();i++){ JSONObject c=new JSONObject();
            c.put("role",history.get(i)[0]);
            c.put("parts",new JSONArray().put(new JSONObject().put("text",history.get(i)[1])));
            contents.put(c); }
        body.put("contents",contents);
        body.put("tools",new JSONArray()
            .put(new JSONObject().put("google_search",new JSONObject()))
            .put(new JSONObject().put("code_execution",new JSONObject())));
        URL url=new URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent");
        HttpURLConnection c=(HttpURLConnection)url.openConnection();
        c.setRequestMethod("POST"); c.setRequestProperty("Content-Type","application/json");
        c.setRequestProperty("x-goog-api-key",key); c.setDoOutput(true);
        c.setConnectTimeout(30000); c.setReadTimeout(120000);
        try(OutputStream os=c.getOutputStream()){ os.write(body.toString().getBytes(StandardCharsets.UTF_8)); }
        int code=c.getResponseCode();
        InputStream is=code>=200&&code<300?c.getInputStream():c.getErrorStream();
        String resp=new String(is.readAllBytes(),StandardCharsets.UTF_8);
        if(code==503) throw new Exception("Google ka server abhi busy hai, 1 minute baad dobara try karo 🙏");
        if(code<200||code>=300) throw new Exception("API "+code+" "+resp.substring(0,Math.min(200,resp.length())));
        return new JSONObject(resp).getJSONArray("candidates").getJSONObject(0)
            .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text");
    }

    private Bitmap makeImage(String q) throws Exception {
        String encoded=URLEncoder.encode(q,"UTF-8");
        URL url=new URL("https://image.pollinations.ai/prompt/"+encoded+"?width=1024&height=1024&nologo=true");
        HttpURLConnection c=(HttpURLConnection)url.openConnection();
        c.setConnectTimeout(30000); c.setReadTimeout(180000);
        c.setRequestProperty("User-Agent","YAMAN-AI-App");
        int code=c.getResponseCode();
        if(code<200||code>=300) throw new Exception("Image API "+code);
        try(InputStream is=c.getInputStream()){ Bitmap bmp=BitmapFactory.decodeStream(is);
            if(bmp==null) throw new Exception("Tasveer nahi bani, dobara try karo"); return bmp; }
    }
}
