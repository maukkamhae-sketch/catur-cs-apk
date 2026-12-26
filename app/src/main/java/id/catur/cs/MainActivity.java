package id.catur.cs;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    static final String BASE = "https://catur-indonesia.duckdns.org";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        WebView web = new WebView(this);
        setContentView(web);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void setKey(String k) {
                if (k == null || !k.matches("\\w{0,64}")) return;
                getSharedPreferences("cs", MODE_PRIVATE).edit().putString("key", k).apply();
            }
        }, "CaturCS");
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        CsPoll.schedule(this);
        web.loadUrl(BASE + "/cs.html");
    }
}
