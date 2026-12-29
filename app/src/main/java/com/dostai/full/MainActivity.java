package com.dostai.full;

import android.app.*;
import android.os.*;
import android.content.*;
import android.speech.*;
import android.speech.tts.TextToSpeech;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.text.*;

public class MainActivity extends Activity {
    private static final String PREF = "dost_ai_store";
    private static final String KEY = "state";
    private JSONObject state;
    private String activeId = "friend";
    private LinearLayout root, chat, header;
    private EditText message;
    private TextToSpeech tts;
    private SpeechRecognizer speech;
    private String lastReply = "";
    private final int GREEN = 0xFF176B50;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        loadState();
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("ur","PK"));
        });
        showHome();
    }

    private void loadState() {
        try {
            String raw = getSharedPreferences(PREF,0).getString(KEY,null);
            state = raw == null ? new JSONObject() : new JSONObject(raw);
            if (!state.has("characters")) state.put("characters", new JSONArray());
            if (state.getJSONArray("characters").length()==0) seedCharacters();
            if (!state.has("onlineEnabled")) state.put("onlineEnabled",false);
        } catch(Exception e) { state = new JSONObject(); try { state.put("characters",new JSONArray()); seedCharacters(); } catch(Exception ignored){} }
        save();
    }

    private void seedCharacters() throws Exception {
        JSONArray a = state.getJSONArray("characters");
        addCharacterRaw(a,"girlfriend","Girlfriend","Caring, warm, affectionate and respectful companion.");
        addCharacterRaw(a,"friend","Best Friend","Funny, loyal, relaxed friend who listens and gives honest advice.");
        addCharacterRaw(a,"brother","Bhai","Protective, supportive older brother who gives practical advice.");
        addCharacterRaw(a,"teacher","Teacher","Patient teacher who explains topics step by step with examples.");
        addCharacterRaw(a,"sister","Sister","Kind, supportive sister who listens and encourages.");
        addCharacterRaw(a,"advisor","Advisor","Thoughtful general advisor who explains options and uncertainty.");
    }

    private void addCharacterRaw(JSONArray a,String id,String name,String persona) throws Exception {
        JSONObject c = new JSONObject();
        c.put("id",id); c.put("name",name); c.put("persona",persona); c.put("messages",new JSONArray());
        a.put(c);
    }

    private void save() {
        getSharedPreferences(PREF,0).edit().putString(KEY,state.toString()).apply();
    }

    private JSONArray chars() { return state.optJSONArray("characters"); }
    private JSONObject findChar(String id) {
        JSONArray a=chars();
        for(int i=0;i<a.length();i++) { JSONObject c=a.optJSONObject(i); if(c!=null && id.equals(c.optString("id"))) return c; }
        return null;
    }
    private String activeName() { JSONObject c=findChar(activeId); return c==null?"Dost":c.optString("name","Dost"); }

    private TextView text(String s,int size,int color) {
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setPadding(12,10,12,10); return t;
    }
    private Button button(String s) { Button b=new Button(this); b.setText(s); return b; }
    private LinearLayout vertical() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout horizontal() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); return l; }

    private void showHome() {
        root=vertical(); root.setPadding(14,14,14,12); root.setBackgroundColor(0xFFF3F7F4);
        TextView title=text("Dost AI  •  Character Studio",23,GREEN); root.addView(title);
        root.addView(text("Har character ki alag personality aur apni conversation.",14,0xFF555555));
        Button create=button("+ Naya character banao"); root.addView(create);
        create.setOnClickListener(v->createCharacter());
        Button online=button(state.optBoolean("onlineEnabled")?"Online mode: ON (service not connected)":"Online mode: OFF (offline engine active)");
        root.addView(online);
        online.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Online AI connection")
            .setMessage("Online AI ke liye provider aur API key/server setup chahiye. Is starter mein abhi koi online AI service connect nahi hai. Offline chat phir bhi kaam karti hai.")
            .setPositiveButton("Theek hai",null).show());
        root.addView(text("YOUR CHARACTERS",12,GREEN));
        ScrollView sc=new ScrollView(this); LinearLayout list=vertical(); sc.addView(list);
        JSONArray a=chars();
        for(int i=0;i<a.length();i++) {
            JSONObject c=a.optJSONObject(i); if(c==null) continue;
            LinearLayout card=horizontal(); card.setPadding(8,5,8,5); card.setBackgroundColor(0xFFFFFFFF);
            TextView info=text("●  "+c.optString("name")+"\n    "+c.optString("persona"),15,0xFF222222);
            card.addView(info,new LinearLayout.LayoutParams(0,-2,1));
            Button open=button("Open"); card.addView(open);
            String id=c.optString("id");
            open.setOnClickListener(v->{activeId=id; showChat();});
            card.setOnLongClickListener(v->{characterOptions(id); return true;});
            list.addView(card); View gap=new View(this); list.addView(gap,new LinearLayout.LayoutParams(1,7));
        }
        root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        root.addView(text("Tip: character par long-press karke rename, edit ya delete karein.",12,0xFF666666));
        setContentView(root);
    }

    private void createCharacter() {
        LinearLayout form=vertical(); EditText name=new EditText(this); name.setHint("Character ka naam");
        EditText persona=new EditText(this); persona.setHint("Personality / role, misal: funny dost"); persona.setMinLines(3);
        form.addView(name); form.addView(persona);
        new AlertDialog.Builder(this).setTitle("Naya character").setView(form)
            .setPositiveButton("Save",(d,w)->{
                String n=name.getText().toString().trim(), p=persona.getText().toString().trim();
                if(n.isEmpty()) { toast("Naam likhna zaroori hai"); return; }
                try { String id="c"+System.currentTimeMillis(); JSONObject c=new JSONObject(); c.put("id",id); c.put("name",n); c.put("persona",p.isEmpty()?"Friendly general companion.":p); c.put("messages",new JSONArray()); chars().put(c); save(); activeId=id; showChat(); }
                catch(Exception e){toast("Save nahi ho saka");}
            }).setNegativeButton("Cancel",null).show();
    }

    private void characterOptions(String id) {
        JSONObject c=findChar(id); if(c==null)return;
        String[] opts={"Rename / edit personality","Delete character","Cancel"};
        new AlertDialog.Builder(this).setTitle(c.optString("name")).setItems(opts,(d,which)->{
            if(which==0) editCharacter(id);
            if(which==1) new AlertDialog.Builder(this).setMessage("Is character aur uski chat delete kar dein?")
                .setPositiveButton("Delete",(x,y)->{ JSONArray old=chars(), n=new JSONArray(); for(int i=0;i<old.length();i++){JSONObject q=old.optJSONObject(i); if(q!=null&&!id.equals(q.optString("id")))n.put(q);} try{state.put("characters",n);}catch(Exception e){} save(); showHome();})
                .setNegativeButton("Cancel",null).show();
        }).show();
    }

    private void editCharacter(String id) {
        JSONObject c=findChar(id); if(c==null)return;
        LinearLayout f=vertical(); EditText n=new EditText(this); n.setText(c.optString("name"));
        EditText p=new EditText(this); p.setText(c.optString("persona")); p.setMinLines(3); f.addView(n);f.addView(p);
        new AlertDialog.Builder(this).setTitle("Character edit").setView(f).setPositiveButton("Save",(d,w)->{try{c.put("name",n.getText().toString().trim());c.put("persona",p.getText().toString().trim());save();showHome();}catch(Exception e){}}).setNegativeButton("Cancel",null).show();
    }

    private void showChat() {
        root=vertical(); root.setPadding(10,8,10,8); root.setBackgroundColor(0xFFF6F8F6);
        LinearLayout top=horizontal();
        Button back=button("‹ Characters"); back.setOnClickListener(v->showHome()); top.addView(back);
        TextView name=text(activeName(),20,GREEN); top.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        Button clear=button("Clear"); clear.setOnClickListener(v->clearChat()); top.addView(clear);
        root.addView(top);
        chat=vertical(); ScrollView sc=new ScrollView(this); sc.addView(chat); root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        renderMessages();
        message=new EditText(this); message.setHint("Message likhein..."); root.addView(message);
        LinearLayout actions=horizontal();
        Button send=button("Send"), mic=button("🎤"), speak=button("🔊");
        actions.addView(send,new LinearLayout.LayoutParams(0,-2,2));
        actions.addView(mic,new LinearLayout.LayoutParams(0,-2,1));
        actions.addView(speak,new LinearLayout.LayoutParams(0,-2,1));
        root.addView(actions);
        send.setOnClickListener(v->sendMessage());
        mic.setOnClickListener(v->startVoice());
        speak.setOnClickListener(v->{if(tts!=null&&!lastReply.isEmpty())tts.speak(lastReply,TextToSpeech.QUEUE_FLUSH,null,"dost");});
        setContentView(root);
    }

    private void renderMessages() {
        chat.removeAllViews(); JSONObject c=findChar(activeId); if(c==null)return;
        JSONArray m=c.optJSONArray("messages"); if(m==null)return;
        if(m.length()==0) chat.addView(text("Assalam-o-alaikum! Main "+activeName()+" hoon. Aap kya baat karna chahenge?",16,GREEN));
        for(int i=0;i<m.length();i++){JSONObject x=m.optJSONObject(i); if(x!=null) addBubble(x.optString("who"),x.optString("text"));}
    }
    private void addBubble(String who,String value) {
        TextView t=text(who+": "+value,16,0xFF222222);
        t.setBackgroundColor(who.equals("You")?0xFFFFFFFF:0xFFE1F1E8);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,4,0,4); chat.addView(t,p);
    }

    private void sendMessage() {
        String q=message.getText().toString().trim(); if(q.isEmpty())return;
        message.setText(""); addSaved("You",q);
        String a=offlineAnswer(q); addSaved(activeName(),a); lastReply=a;
        renderMessages();
    }
    private void addSaved(String who,String value) {
        JSONObject c=findChar(activeId); if(c==null)return;
        try { JSONArray m=c.optJSONArray("messages"); if(m==null){m=new JSONArray();c.put("messages",m);} JSONObject x=new JSONObject();x.put("who",who);x.put("text",value);x.put("time",System.currentTimeMillis());m.put(x); save(); }
        catch(Exception e){}
    }
    private void clearChat() {
        new AlertDialog.Builder(this).setMessage("Is character ki conversation clear kar dein?")
            .setPositiveButton("Clear",(d,w)->{try{findChar(activeId).put("messages",new JSONArray());save();showChat();}catch(Exception e){}})
            .setNegativeButton("Cancel",null).show();
    }

    private String offlineAnswer(String raw) {
        String q=raw.toLowerCase(Locale.ROOT);
        JSONObject c=findChar(activeId); String persona=c==null?"":c.optString("persona");
        if(has(q,"salam","assalam","hello","hi","hey")) return "Wa alaikum assalam! Kya haal hain? Aaj kis bare mein baat karein?";
        if(has(q,"tum kon","who are you","your name","naam")) return "Main "+activeName()+" hoon. Meri personality: "+persona;
        if(has(q,"2+2","2 + 2","do plus do")) return "2 + 2 = 4.";
        if(has(q,"gravity","kashish")) return "Gravity woh quwwat hai jo mass wali cheezon ko ek doosre ki taraf kheenchti hai.";
        if(has(q,"computer","cpu")) return "CPU computer ka central processing unit hai. Ye instructions process karta hai.";
        if(has(q,"internet")) return "Internet interconnected networks ka global system hai.";
        if(has(q,"joke","latifa")) return "Teacher: Homework kahan hai? Student: Sir, homework ghar par araam kar raha hai!";
        if(has(q,"sad","udaas","pareshan")) return "Main sun raha hoon. Aap araam se bata sakte hain kya hua.";
        if(has(q,"thank","shukriya")) return "Khushi hui! Aap jab chahein baat kar sakte hain.";
        if(has(q,"help","madad")) return "Aap mujh se general knowledge, maths, science, technology aur rozmarra ke sawalat pooch sakte hain.";
        if(has(q,"time","waqt")) return "Phone ki current time dekhne ke liye status bar ya Clock app check karein.";
        if(persona.toLowerCase().contains("teacher")) return "Chaliye isay step by step samajhte hain. Aap apna sawal thora detail se batayein; meri offline knowledge abhi limited hai.";
        if(persona.toLowerCase().contains("funny") || activeId.equals("friend")) return "Haan yaar, sun raha hoon! 😄 Is bare mein thora aur batao.";
        if(activeId.equals("girlfriend")) return "Main yahan hoon, tumhari baat sunne ke liye. Aaj tumhara din kaisa guzra?";
        if(activeId.equals("brother")) return "Bhai, pehle poori baat samajhte hain. Kya hua?";
        return "Main "+activeName()+" ke role mein aapki baat sun raha hoon. Is sawal ka detailed jawab meri built-in offline knowledge mein abhi nahi hai. Online AI connect karne par zyada wasee jawab mil sakenge.";
    }
    private boolean has(String q,String... terms){for(String t:terms)if(q.contains(t))return true;return false;}

    private void startVoice() {
        if(!SpeechRecognizer.isRecognitionAvailable(this)){toast("Speech recognition service available nahi.");return;}
        if(android.os.Build.VERSION.SDK_INT>=23 && checkSelfPermission("android.permission.RECORD_AUDIO")!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{"android.permission.RECORD_AUDIO"},42);return;}
        if(speech!=null)speech.destroy();
        speech=SpeechRecognizer.createSpeechRecognizer(this);
        speech.setRecognitionListener(new RecognitionListener(){
            public void onReadyForSpeech(Bundle p){} public void onBeginningOfSpeech(){} public void onRmsChanged(float r){} public void onBufferReceived(byte[] b){} public void onEndOfSpeech(){}
            public void onError(int e){toast("Voice input available nahi ya speech samajh nahi aayi.");}
            public void onResults(Bundle b){ArrayList<String> a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(a!=null&&!a.isEmpty()){message.setText(a.get(0));sendMessage();}}
            public void onPartialResults(Bundle b){} public void onEvent(int t,Bundle b){}
        });
        Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"ur-PK");
        i.putExtra(RecognizerIntent.EXTRA_PROMPT,"Dost AI se baat karein");
        speech.startListening(i);
    }
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==42&&g.length>0&&g[0]==0)startVoice();else toast("Microphone permission chahiye.");}
    @Override protected void onDestroy(){if(speech!=null)speech.destroy();if(tts!=null)tts.shutdown();super.onDestroy();}
}
