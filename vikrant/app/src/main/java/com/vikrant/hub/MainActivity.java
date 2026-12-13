package com.vikrant.hub;

import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.view.inputmethod.InputMethodManager;
import java.security.MessageDigest;
import android.view.Gravity;
import android.view.View;
import android.webkit.*;
import android.widget.*;
import java.util.HashMap;
import java.util.Map;

/** Ek app, andar official websites. Har service ka apna WebView, taaki wapas aane par wahi page mile. */
public class MainActivity extends Activity {
    private static final String[][] APPS = {
        {"YouTube", "https://m.youtube.com"},
        {"Instagram", "https://www.instagram.com"},
        {"Spotify", "https://open.spotify.com"},
        {"Facebook", "https://m.facebook.com"},
        {"X (Twitter)", "https://x.com"},
    };
    private static final int PICK = 1;

    private final Map<String, WebView> pages = new HashMap<>();
    private FrameLayout root;
    private View home;
    private View lock;
    private EditText password;
    private static final String PASS_HASH =
        "4933c2790da70c85f97be7f8a300a350a79cb61598b8b83550a13ffa1aca9778";
    private WebView current;
    private View fullscreen;
    private WebChromeClient.CustomViewCallback fullscreenDone;
    private ValueCallback<Uri[]> picking;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        root = new FrameLayout(this);
        root.setBackgroundColor(0xFF101018);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setGravity(Gravity.CENTER_HORIZONTAL);
        list.setPadding(64, 96, 64, 64);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        list.addView(logo, new LinearLayout.LayoutParams(280, 280));

        TextView title = new TextView(this);
        title.setText("VIKRANT");
        title.setTextSize(36);
        title.setLetterSpacing(0.25f);
        title.setTextColor(0xFFFFFFFF);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 24, 0, 48);
        list.addView(title);

        for (int i = 0; i < APPS.length; i++) {
            String[] app = APPS[i];
            Button btn = new Button(this);
            btn.setText(app[0]);
            btn.setTextColor(0xFFFFFFFF);
            btn.setTextSize(18);
            btn.setAllCaps(false);
            GradientDrawable card = new GradientDrawable();
            card.setColor(0x33FFFFFF);
            card.setStroke(2, 0x66FFB27A);
            card.setCornerRadius(48);
            btn.setBackground(card);
            btn.setOnClickListener(v -> show(app[0], app[1]));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 160);
            lp.setMargins(0, 16, 0, 16);
            list.addView(btn, lp);
            // Buttons ek-ek karke neeche se aate hain
            btn.setAlpha(0f);
            btn.setTranslationY(80f);
            btn.animate().alpha(1f).translationY(0f).setStartDelay(150L * i).setDuration(450).start();
        }

        TextView madeBy = new TextView(this);
        madeBy.setText("Made By VIKRANT");
        madeBy.setTextColor(0xFFFFB27A);
        madeBy.setGravity(Gravity.CENTER);
        madeBy.setPadding(0, 48, 0, 0);
        list.addView(madeBy);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(list);
        FrameLayout screen = new FrameLayout(this);
        screen.addView(new Background(this));
        screen.addView(scroll);
        home = screen;
        root.addView(home);
        // Upar ki parat: app, uske upar watermark, sabse upar password screen
        FrameLayout outer = new FrameLayout(this);
        outer.addView(root);

        TextView mark = new TextView(this);
        mark.setText("Vikrant");
        mark.setTextSize(22);
        mark.setTextColor(0x55FFB27A);
        mark.setShadowLayer(4, 0, 0, 0x55000000);
        FrameLayout.LayoutParams corner = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END);
        corner.setMargins(0, 0, 32, 160);
        outer.addView(mark, corner);

        lock = lockScreen();
        outer.addView(lock);
        setContentView(outer);
        lockApp();
    }

    private View lockScreen() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(64, 64, 64, 64);

        TextView title = new TextView(this);
        title.setText("VIKRANT");
        title.setTextSize(36);
        title.setTextColor(0xFFFFFFFF);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        password = new EditText(this);
        password.setHint("Password");
        password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setTextColor(0xFFFFFFFF);
        password.setHintTextColor(0x88FFFFFF);
        password.setGravity(Gravity.CENTER);
        box.addView(password, new LinearLayout.LayoutParams(-1, -2));

        Button open = new Button(this);
        open.setText("Unlock");
        open.setOnClickListener(v -> unlock());
        box.addView(open);
        password.setOnEditorActionListener((v, action, event) -> { unlock(); return true; });
        password.setSingleLine(true);
        // setSingleLine password dots hata deta hai, isliye dobara lagao
        password.setTransformationMethod(PasswordTransformationMethod.getInstance());

        TextView madeBy = new TextView(this);
        madeBy.setText("Made By VIKRANT");
        madeBy.setTextColor(0xFFFFB27A);
        madeBy.setGravity(Gravity.CENTER);
        madeBy.setPadding(0, 48, 0, 0);
        box.addView(madeBy);

        FrameLayout screen = new FrameLayout(this);
        screen.addView(new Background(this));
        screen.addView(box);
        screen.setClickable(true);
        return screen;
    }

    private void lockApp() {
        password.setText("");
        root.setVisibility(View.INVISIBLE);
        lock.setVisibility(View.VISIBLE);
    }

    private void unlock() {
        if (!PASS_HASH.equals(sha256(password.getText().toString()))) {
            password.setText("");
            password.setError("Galat password");
            return;
        }
        ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(password.getWindowToken(), 0);
        lock.setVisibility(View.GONE);
        root.setVisibility(View.VISIBLE);
    }

    private static String sha256(String text) {
        try {
            StringBuilder out = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(text.getBytes("UTF-8")))
                out.append(String.format("%02x", b));
            return out.toString();
        } catch (Exception e) { return ""; }
    }

    // App se bahar jaate hi dobara lock (photo chunte waqt nahi)
    @Override protected void onStop() {
        super.onStop();
        if (!isChangingConfigurations() && picking == null) lockApp();
    }

    private void show(String name, String url) {
        WebView w = pages.get(name);
        if (w == null) {
            w = create();
            pages.put(name, w);
            root.addView(w);
            w.loadUrl(url);
        }
        current = w;
        home.setVisibility(View.GONE);
        w.setVisibility(View.VISIBLE);
    }

    private WebView create() {
        WebView w = new WebView(this);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(w, true);
        w.setWebViewClient(new WebViewClient() {
            // intent:// aur market:// wale "app download karo" links rok do
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String scheme = r.getUrl().getScheme();
                return !"https".equals(scheme) && !"http".equals(scheme);
            }
        });
        w.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(PermissionRequest r) {
                // Spotify ko gaane chalane ke liye DRM permission chahiye
                String drm = PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID;
                String host = r.getOrigin().getHost();
                boolean spotify = host != null && (host.equals("spotify.com") || host.endsWith(".spotify.com"));
                for (String res : r.getResources()) {
                    if (spotify && res.equals(drm)) { r.grant(new String[]{drm}); return; }
                }
                r.deny();
            }
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (picking != null) picking.onReceiveValue(null);
                picking = cb;
                try { startActivityForResult(p.createIntent(), PICK); }
                catch (Exception e) { picking = null; return false; }
                return true;
            }
            @Override public void onShowCustomView(View v, CustomViewCallback cb) {
                fullscreen = v;
                fullscreenDone = cb;
                v.setBackgroundColor(0xFF000000);
                root.addView(v);
            }
            @Override public void onHideCustomView() {
                if (fullscreen == null) return;
                root.removeView(fullscreen);
                fullscreen = null;
                fullscreenDone.onCustomViewHidden();
            }
        });
        return w;
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req != PICK || picking == null) return;
        picking.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
        picking = null;
    }

    @Override public void onBackPressed() {
        if (lock.getVisibility() == View.VISIBLE) { super.onBackPressed(); return; }
        if (fullscreen != null) { current.getWebChromeClient().onHideCustomView(); return; }
        if (current == null) { super.onBackPressed(); return; }
        if (current.canGoBack()) { current.goBack(); return; }
        current.setVisibility(View.GONE);
        current = null;
        home.setVisibility(View.VISIBLE);
    }
}
