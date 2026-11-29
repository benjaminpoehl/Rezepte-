package de.rezepte.app;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;

public class MainActivity extends Activity {
    /** Von hier holt sich die App neue Rezepte, ohne dass eine neue APK nötig ist. */
    static final String UPDATE_URL = "https://raw.githubusercontent.com/benjaminpoehl/Rezepte-/main/assets/";

    private WebView web;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        // Display bleibt beim Kochen an
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        final File www = new File(getFilesDir(), "www");
        try {
            // Stand aus der APK übernehmen, falls er neuer ist als der gespeicherte
            Updater.sync(new Updater.Source() {
                public InputStream open(String name) throws IOException { return getAssets().open(name); }
            }, www, new File(getFilesDir(), "www.apk"));
        } catch (Exception ignored) { }

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        // nötig, damit Bestätigungsdialoge der Seite angezeigt werden
        web.setWebChromeClient(new WebChromeClient());
        web.setBackgroundColor(getColor(R.color.bg));
        setContentView(web);
        if (saved == null || web.restoreState(saved) == null) {
            File index = new File(www, "index.html");
            web.loadUrl(index.isFile() ? Uri.fromFile(index).toString() : "file:///android_asset/index.html");
        }

        new Thread(new Runnable() {
            public void run() {
                try {
                    if (Updater.sync(Updater.http(UPDATE_URL), www, new File(getFilesDir(), "www.net"))) {
                        runOnUiThread(new Runnable() {
                            public void run() { web.evaluateJavascript("window.onAppUpdated&&onAppUpdated()", null); }
                        });
                    }
                } catch (Exception ignored) { }
            }
        }).start();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }
}
