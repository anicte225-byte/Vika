package com.mika.assistant;

import android.Manifest;
import android.accessibilityservice.AccessibilityService;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.telephony.SmsManager;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int LISTEN = 1;
    private TextToSpeech tts;
    private TextView status;
    private Runnable pending;   // call/message: "haan" bolne par hi chalega

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(48, 48, 48, 48);
        box.setBackgroundColor(0xFF07111F);

        // Character photo: res/drawable/mika.png rakhte hi yahan dikhegi
        ImageView face = new ImageView(this);
        int id = getResources().getIdentifier("mika", "drawable", getPackageName());
        face.setImageResource(id != 0 ? id : android.R.drawable.ic_btn_speak_now);
        face.setAdjustViewBounds(true);
        box.addView(face, new LinearLayout.LayoutParams(700, 900));

        status = new TextView(this);
        status.setTextColor(0xFF7FE7FF);
        status.setTextSize(20);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 32, 0, 32);
        status.setText("Namaste, main Mika hu.");
        box.addView(status);

        button(box, "Bolo", () -> listen());
        button(box, "Screen control ON karo",
                () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        setContentView(box);

        tts = new TextToSpeech(this, s -> {
            if (s == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("en", "IN"));
        });
        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS,
                Manifest.permission.CALL_PHONE, Manifest.permission.SEND_SMS}, 2);
    }

    @Override protected void onDestroy() { tts.shutdown(); super.onDestroy(); }

    private void button(LinearLayout box, String text, Runnable action) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setOnClickListener(v -> action.run());
        box.addView(btn);
    }

    private void say(String text) {
        status.setText(text);
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mika");
    }

    private void listen() {
        tts.stop();
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN");
        try { startActivityForResult(i, LISTEN); }
        catch (Exception e) { say("Phone me Google voice input nahi mila."); }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req != LISTEN || res != RESULT_OK || data == null) return;
        ArrayList<String> r = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (r == null || r.isEmpty()) return;
        try { run(Command.parse(r.get(0))); }
        catch (SecurityException e) { say("Iske liye permission dijiye."); }
        catch (Exception e) { say("Ye kaam nahi ho paaya."); }
    }

    private void run(Command c) throws Exception {
        if (c.type == Command.Type.YES && pending != null) {
            Runnable p = pending; pending = null; p.run(); return;
        }
        pending = null;
        AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        switch (c.type) {
            case OPEN: open(c.target); break;
            case CALL: case SMS: case WHATSAPP: contact(c); break;
            case YOUTUBE:
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(
                        "https://www.youtube.com/results?search_query=" + Uri.encode(c.target))));
                break;
            case TORCH_ON: torch(true); break;
            case TORCH_OFF: torch(false); break;
            case VOLUME_UP: case VOLUME_DOWN:
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, c.type == Command.Type.VOLUME_UP
                        ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
                break;
            case NO: say("Theek hai, cancel."); break;
            case HOME: case BACK: case RECENTS: case NOTIFICATIONS:
            case SCROLL_DOWN: case SCROLL_UP: case TAP: control(c); break;
            default: say("Samajh nahi aaya: " + c.target);
        }
    }

    private void control(Command c) {
        MikaControlService s = MikaControlService.instance;
        if (s == null) { say("Pehle screen control ON karo."); return; }
        boolean ok;
        switch (c.type) {
            case HOME: ok = s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME); break;
            case BACK: ok = s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK); break;
            case RECENTS: ok = s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS); break;
            case NOTIFICATIONS: ok = s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS); break;
            case TAP: ok = s.tap(c.target); break;
            default: ok = s.scroll(c.type == Command.Type.SCROLL_DOWN);
        }
        if (!ok) say("Ye screen par nahi ho paaya.");
    }

    private void open(String name) {
        String want = key(name);
        if (want.equals("insta")) want = "instagram";
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        String best = null, bestLabel = "";
        for (ResolveInfo info : pm.queryIntentActivities(main, 0)) {
            String label = info.loadLabel(pm).toString();
            String k = key(label);
            if (k.equals(want)) { best = info.activityInfo.packageName; bestLabel = label; break; }
            if (best == null && !want.isEmpty() && k.contains(want)) {
                best = info.activityInfo.packageName; bestLabel = label;
            }
        }
        if (best == null) { say(name + " app nahi mila."); return; }
        say(bestLabel + " khol rahi hu.");
        startActivity(pm.getLaunchIntentForPackage(best));
    }

    private static String key(String s) { return s.toLowerCase().replaceAll("[^a-z0-9]", ""); }

    private void contact(Command c) {
        String name = null, number = null;
        Uri uri = Uri.withAppendedPath(Phone.CONTENT_FILTER_URI, Uri.encode(c.target));
        try (Cursor cur = getContentResolver().query(uri,
                new String[]{Phone.DISPLAY_NAME, Phone.NUMBER}, null, null, null)) {
            if (cur != null && cur.moveToFirst()) { name = cur.getString(0); number = cur.getString(1); }
        }
        if (number == null) { say(c.target + " contacts me nahi mila."); return; }
        final String num = number;
        if (c.type == Command.Type.CALL) {
            pending = () -> startActivity(new Intent(Intent.ACTION_CALL, Uri.fromParts("tel", num, null)));
            say(name + " ko call karu? Bolo button dabakar haan ya nahi boliye.");
        } else if (c.type == Command.Type.SMS) {
            pending = () -> {
                SmsManager sms = SmsManager.getDefault();
                sms.sendMultipartTextMessage(num, null, sms.divideMessage(c.message), null, null);
                say("Message bhej diya.");
            };
            say(name + " ko bheju: " + c.message + "? Bolo button dabakar haan ya nahi boliye.");
        } else {
            String digits = num.replaceAll("[^0-9]", "").replaceFirst("^0", "");
            if (digits.length() == 10) digits = "91" + digits;
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(
                    "https://wa.me/" + digits + "?text=" + Uri.encode(c.message))));
            say("WhatsApp me message likh diya, send dabaiye.");
        }
    }

    private void torch(boolean on) throws Exception {
        CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
        for (String id : cm.getCameraIdList()) {
            if (Boolean.TRUE.equals(cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) { cm.setTorchMode(id, on); return; }
        }
    }
}
