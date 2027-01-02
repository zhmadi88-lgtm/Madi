package ru.energetik.pro;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.net.Uri;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private WebView web;
    private ClipboardManager clip;
    private String pendingShare;
    private boolean pageReady;
    private ValueCallback<Uri[]> fileCallback;
    private static final int PICK_FILE = 41;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        clip = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#EEF1F4"));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setTextZoom(100);
        // Выбор файла для <input type="file"> (ключ API из файла)
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.addCategory(Intent.CATEGORY_OPENABLE);
                pick.setType("*/*");
                try {
                    startActivityForResult(Intent.createChooser(pick, "Файл с ключом"), PICK_FILE);
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
                return true;
            }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                pageReady = true;
                deliverShare();
            }
        });
        web.addJavascriptInterface(new Bridge(), "Android");
        setContentView(web);
        if (savedInstanceState != null) web.restoreState(savedInstanceState);
        else web.loadUrl("file:///android_asset/index.html");
        takeShare(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        takeShare(intent);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_FILE || fileCallback == null) return;
        Uri[] result = null;
        if (resultCode == RESULT_OK && data != null && data.getData() != null) result = new Uri[] { data.getData() };
        fileCallback.onReceiveValue(result);
        fileCallback = null;
    }

    /** Текст, которым поделились из другого приложения (почта, WhatsApp, браузер). */
    private void takeShare(Intent intent) {
        if (intent == null || !Intent.ACTION_SEND.equals(intent.getAction())) return;
        CharSequence t = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
        if (t == null || t.length() == 0) return;
        pendingShare = t.toString();
        intent.setAction(Intent.ACTION_MAIN); // чтобы при повороте экрана не обработать повторно
        deliverShare();
    }

    private void deliverShare() {
        if (!pageReady || pendingShare == null) return;
        String js = "window.receiveSharedText && window.receiveSharedText(" + JSONObject.quote(pendingShare) + ")";
        pendingShare = null;
        web.evaluateJavascript(js, null);
    }

    /** Мост для страницы: печать и сохранение в PDF через системный диалог Android. */
    private class Bridge {
        @JavascriptInterface
        public String version() {
            try {
                return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            } catch (Exception e) {
                return "";
            }
        }

        /** Текст из буфера обмена: в поле пароля клавиатура часто не показывает «Вставить». */
        @JavascriptInterface
        public String clipboardText() {
            // Буфер читается в главном потоке: так надёжнее на разных версиях Android
            final String[] out = {""};
            final java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    try {
                        ClipData c = clip == null ? null : clip.getPrimaryClip();
                        if (c != null && c.getItemCount() > 0) {
                            CharSequence t = c.getItemAt(0).coerceToText(MainActivity.this);
                            if (t != null) out[0] = t.toString();
                        }
                    } catch (Exception e) {
                        out[0] = "";
                    } finally {
                        done.countDown();
                    }
                }
            });
            try { done.await(2, java.util.concurrent.TimeUnit.SECONDS); } catch (InterruptedException e) { /* вернём что есть */ }
            return out[0];
        }

        @JavascriptInterface
        public void print(final String name) {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    PrintManager pm = (PrintManager) getSystemService(PRINT_SERVICE);
                    String job = (name == null || name.isEmpty()) ? "Энергетик PRO" : name;
                    pm.print(job, web.createPrintDocumentAdapter(job),
                        new PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build());
                }
            });
        }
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
