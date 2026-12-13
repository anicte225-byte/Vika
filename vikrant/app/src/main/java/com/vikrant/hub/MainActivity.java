package com.vikrant.hub;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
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
    private LinearLayout home;
    private WebView current;
    private View fullscreen;
    private WebChromeClient.CustomViewCallback fullscreenDone;
    private ValueCallback<Uri[]> picking;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        root = new FrameLayout(this);
        root.setBackgroundColor(0xFF101018);
        home = new LinearLayout(this);
        home.setOrientation(LinearLayout.VERTICAL);
        home.setGravity(Gravity.CENTER);
        home.setPadding(64, 64, 64, 64);
        TextView title = new TextView(this);
        title.setText("Vikrant");
        title.setTextSize(36);
        title.setTextColor(0xFFFFFFFF);
        title.setGravity(Gravity.CENTER);
        home.addView(title);
        for (String[] app : APPS) {
            Button btn = new Button(this);
            btn.setText(app[0]);
            btn.setOnClickListener(v -> show(app[0], app[1]));
            home.addView(btn);
        }
        root.addView(home);
        setContentView(root);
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
        if (fullscreen != null) { current.getWebChromeClient().onHideCustomView(); return; }
        if (current == null) { super.onBackPressed(); return; }
        if (current.canGoBack()) { current.goBack(); return; }
        current.setVisibility(View.GONE);
        current = null;
        home.setVisibility(View.VISIBLE);
    }
}
