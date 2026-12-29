package com.niuma.converter;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends Activity {
    private static final String HOST = "converter.local";
    private static final int REQ_PICK_FILE = 101;
    private static final int REQ_SAVE_AS = 102;

    private WebView webView;
    private android.webkit.ValueCallback<Uri[]> fileCallback;
    // 「另存为」待写数据：用户在系统对话框选好位置后写入选中 URI
    private byte[] pendingSaveData;
    private String pendingSaveName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);

        webView.addJavascriptInterface(new JsBridge(), "__appBridge");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (request != null && request.getUrl() != null && HOST.equals(request.getUrl().getHost())) {
                    InputStream in;
                    try {
                        in = getAssets().open("index.html");
                    } catch (Exception e) {
                        String msg = "<html><body style='font-family:sans-serif;padding:24px'>加载失败：" +
                                e.getClass().getSimpleName() + " " + e.getMessage() + "</body></html>";
                        in = new ByteArrayInputStream(msg.getBytes(StandardCharsets.UTF_8));
                    }
                    WebResourceResponse resp = new WebResourceResponse("text/html", "UTF-8", in);
                    Map<String, String> headers = new HashMap<String, String>();
                    headers.put("Cache-Control", "no-store");
                    resp.setResponseHeaders(headers);
                    return resp;
                }
                return super.shouldInterceptRequest(view, request);
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, android.webkit.ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                // 支持网页里的 <input type="file">，让「选择文件」在手机上可用
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                try {
                    Intent intent = params.createIntent();
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("*/*");
                    startActivityForResult(intent, REQ_PICK_FILE);
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
                return true;
            }
        });

        webView.loadUrl("https://" + HOST + "/index.html");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_PICK_FILE && fileCallback != null) {
            Uri[] results = null;
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                results = new Uri[]{ data.getData() };
            }
            fileCallback.onReceiveValue(results);
            fileCallback = null;
        } else if (requestCode == REQ_SAVE_AS) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null && pendingSaveData != null) {
                try {
                    OutputStream out = getContentResolver().openOutputStream(data.getData());
                    out.write(pendingSaveData);
                    out.close();
                    Toast.makeText(this, "已保存：" + pendingSaveName, Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    Toast.makeText(this, "保存失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            } else if (pendingSaveData != null) {
                Toast.makeText(this, "已取消保存", Toast.LENGTH_SHORT).show();
            }
            pendingSaveData = null;
            pendingSaveName = null;
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    // JS 桥：saveFile 直存「下载」目录；saveFileAs 弹系统对话框任选位置
    private class JsBridge {
        @JavascriptInterface
        public void saveFile(String base64, String name, String mime) {
            try {
                final byte[] bytes = Base64.decode(base64, Base64.NO_WRAP);
                final String fileName = (name == null || name.length() == 0 ? "output.txt" : name);
                final String savedPath = writeToDownloads(bytes, fileName,
                        mime == null || mime.length() == 0 ? "text/plain" : mime);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(MainActivity.this, "已保存：" + savedPath, Toast.LENGTH_LONG).show();
                    }
                });
            } catch (final Exception e) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(MainActivity.this, "保存失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
            }
        }

        @JavascriptInterface
        public void saveFileAs(String base64, String name, String mime) {
            try {
                final byte[] bytes = Base64.decode(base64, Base64.NO_WRAP);
                final String fileName = (name == null || name.length() == 0 ? "output.txt" : name);
                pendingSaveData = bytes;
                pendingSaveName = fileName;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                            intent.addCategory(Intent.CATEGORY_OPENABLE);
                            intent.setType(mime == null || mime.length() == 0 ? "application/octet-stream" : mime);
                            intent.putExtra(Intent.EXTRA_TITLE, fileName);
                            startActivityForResult(intent, REQ_SAVE_AS);
                        } catch (Exception e) {
                            pendingSaveData = null;
                            pendingSaveName = null;
                            Toast.makeText(MainActivity.this, "无法打开保存窗口：" + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    }
                });
            } catch (final Exception e) {
                pendingSaveData = null;
                pendingSaveName = null;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(MainActivity.this, "保存失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
            }
        }

        private String writeToDownloads(byte[] bytes, String name, String mime) throws Exception {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                values.put(MediaStore.MediaColumns.MIME_TYPE, mime);
                values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) throw new Exception("无法写入下载目录");
                OutputStream out = getContentResolver().openOutputStream(uri);
                out.write(bytes);
                out.close();
                return "下载/" + name;
            }
            // 旧系统：写入应用专属目录（无需存储权限）
            File dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            if (dir == null) dir = getFilesDir();
            File file = new File(dir, name);
            FileOutputStream out = new FileOutputStream(file);
            out.write(bytes);
            out.close();
            return file.getAbsolutePath();
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
