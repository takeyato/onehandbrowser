package com.take.onehandbrowser;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.app.ProgressDialog;
import android.app.role.RoleManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.InputType;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.GeolocationPermissions;
import android.webkit.PermissionRequest;
import android.webkit.SslErrorHandler;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.List;

public class MainActivity extends Activity {
    private static final String HOME = "about:home";
    private static final int REQ_FILE = 1001;
    private static final int VERSION_CODE = 3;
    private static final String VERSION_NAME = "0.3";
    private static final String DEFAULT_UPDATE_URL =
            "https://raw.githubusercontent.com/takeyato/onehandbrowser/main/version.json";
    private static final String DEFAULT_CONFIG_URL =
            "https://raw.githubusercontent.com/takeyato/onehandbrowser/main/config.json";
    private final List<WebView> tabs = new ArrayList<>();
    private int current = 0;
    private FrameLayout webContainer;
    private LinearLayout bottomBar;
    private AutoCompleteTextView address;
    private Button backBtn, forwardBtn, reloadBtn, tabBtn, menuBtn;
    private ProgressBar progress;
    private SharedPreferences prefs;
    private ValueCallback<Uri[]> fileCallback;
    private View customView;
    private WebChromeClient.CustomViewCallback customCallback;
    private FrameLayout fullscreenContainer;
    private boolean desktopMode = false;
    private boolean lowered = false;
    private boolean leftHanded = false;
    private String defaultUa;
    private String lastClosedUrl;
    private LinearLayout findBar;
    private EditText findInput;
    private String searchTemplate = "https://www.google.com/search?q=%s";
    private String customJs = "";
    private final Set<String> blockedHosts = new HashSet<>(Arrays.asList(
            "doubleclick.net", "googlesyndication.com", "googleadservices.com",
            "adservice.google.com", "amazon-adsystem.com", "ads.yahoo.com",
            "scorecardresearch.com", "taboola.com", "outbrain.com"));
    private List<String[]> shortcuts = new ArrayList<>(Arrays.asList(
            new String[]{"Google", "https://www.google.com"},
            new String[]{"YouTube", "https://www.youtube.com"},
            new String[]{"Wikipedia", "https://ja.wikipedia.org"},
            new String[]{"Amazon", "https://www.amazon.co.jp"}));

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        prefs = getSharedPreferences("browser", MODE_PRIVATE);
        if (!prefs.contains("updateUrl")) {
            prefs.edit().putString("updateUrl", DEFAULT_UPDATE_URL)
                    .putString("configUrl", DEFAULT_CONFIG_URL).apply();
        }
        leftHanded = prefs.getBoolean("leftHanded", false);
        desktopMode = prefs.getBoolean("desktop", false);
        loadConfigCache();
        buildUi();

        String intentUrl = getIntent() != null && getIntent().getData() != null
                ? getIntent().getDataString() : null;
        if (intentUrl != null) {
            newTab(intentUrl, true);
        } else {
            String savedTabs = prefs.getString("tabs", "");
            if (savedTabs != null && !savedTabs.trim().isEmpty()) {
                for (String u : savedTabs.split("\n")) {
                    if (!u.trim().isEmpty()) newTab(u.trim(), false);
                }
                current = Math.min(prefs.getInt("currentTab", 0), tabs.size() - 1);
                if (current < 0) current = 0;
                showTab(current);
            } else {
                newTab(HOME, true);
            }
        }
        applyHandedness();
        updateChrome();
        maybeAutoCheck();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.getData() != null) newTab(intent.getDataString(), true);
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(17, 24, 39));

        webContainer = new FrameLayout(this);
        webContainer.setBackgroundColor(Color.rgb(17, 24, 39));
        root.addView(webContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setVisibility(View.GONE);
        root.addView(progress, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

        findBar = new LinearLayout(this);
        findBar.setOrientation(LinearLayout.HORIZONTAL);
        findBar.setGravity(Gravity.CENTER_VERTICAL);
        findBar.setPadding(dp(8), dp(4), dp(8), dp(4));
        findBar.setBackgroundColor(Color.rgb(31, 41, 55));
        findBar.setVisibility(View.GONE);
        findInput = new EditText(this);
        findInput.setHint("ページ内検索");
        findInput.setHintTextColor(Color.rgb(156, 163, 175));
        findInput.setTextColor(Color.WHITE);
        findInput.setSingleLine(true);
        findInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        findInput.setOnEditorActionListener((v, a, e) -> {
            currentWeb().findAllAsync(findInput.getText().toString());
            return true;
        });
        findBar.addView(findInput, new LinearLayout.LayoutParams(0, dp(44), 1f));
        Button findPrev = navButton("↑", "前へ");
        Button findNext = navButton("↓", "次へ");
        Button findClose = navButton("✕", "閉じる");
        findPrev.setOnClickListener(v -> currentWeb().findNext(false));
        findNext.setOnClickListener(v -> currentWeb().findNext(true));
        findClose.setOnClickListener(v -> {
            currentWeb().clearMatches();
            findBar.setVisibility(View.GONE);
            hideKeyboard();
        });
        findBar.addView(findPrev, new LinearLayout.LayoutParams(dp(48), dp(48)));
        findBar.addView(findNext, new LinearLayout.LayoutParams(dp(48), dp(48)));
        findBar.addView(findClose, new LinearLayout.LayoutParams(dp(48), dp(48)));
        root.addView(findBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomBar.setPadding(dp(4), dp(6), dp(4), dp(8));
        bottomBar.setBackgroundColor(Color.rgb(17, 24, 39));

        backBtn = navButton("‹", "戻る");
        forwardBtn = navButton("›", "進む");
        reloadBtn = navButton("↻", "再読み込み");
        tabBtn = navButton("1", "タブ");
        menuBtn = navButton("☰", "メニュー");

        address = new AutoCompleteTextView(this);
        address.setSingleLine(true);
        address.setHint("検索またはURL");
        address.setHintTextColor(Color.rgb(156, 163, 175));
        address.setTextColor(Color.WHITE);
        address.setTextSize(15);
        address.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setPadding(dp(14), 0, dp(14), 0);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.rgb(31, 41, 55));
        bg.setCornerRadius(dp(24));
        address.setBackground(bg);
        address.setSelectAllOnFocus(true);
        address.setThreshold(1);
        address.setDropDownHeight(dp(240));
        address.setDropDownVerticalOffset(-dp(292));
        refreshSuggestions();
        address.setOnItemClickListener((parent, view, pos, id) -> {
            String sel = String.valueOf(parent.getItemAtPosition(pos));
            String url = sel.contains(" — ") ? sel.substring(sel.lastIndexOf(" — ") + 3) : sel;
            address.setText(url);
            loadInput(url);
            hideKeyboard();
        });
        address.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                loadInput(address.getText().toString());
                hideKeyboard();
                currentWeb().requestFocus();
                return true;
            }
            return false;
        });

        backBtn.setOnClickListener(v -> { if (currentWeb().canGoBack()) currentWeb().goBack(); });
        backBtn.setOnLongClickListener(v -> { showList("履歴", loadEntries("history")); return true; });
        forwardBtn.setOnClickListener(v -> { if (currentWeb().canGoForward()) currentWeb().goForward(); });
        reloadBtn.setOnClickListener(v -> {
            String u = currentWeb().getUrl();
            if (u == null || HOME.equals(u)) loadHome(currentWeb()); else currentWeb().reload();
        });
        reloadBtn.setOnLongClickListener(v -> { toggleDesktop(); return true; });
        tabBtn.setOnClickListener(v -> showTabs());
        tabBtn.setOnLongClickListener(v -> { newTab(HOME, true); return true; });
        tabBtn.setOnTouchListener(new SwipeTabs());
        menuBtn.setOnClickListener(v -> showMenu());
        menuBtn.setOnLongClickListener(v -> { addBookmark(); return true; });

        setContentView(root);
        fullscreenContainer = new FrameLayout(this);
        fullscreenContainer.setBackgroundColor(Color.BLACK);
        fullscreenContainer.setVisibility(View.GONE);
        addContentView(fullscreenContainer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private Button navButton(String text, String desc) {
        Button b = new Button(this);
        b.setText(text);
        b.setContentDescription(desc);
        b.setTextColor(Color.WHITE);
        b.setTextSize(21);
        b.setAllCaps(false);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(0, 0, 0, 0);
        b.setBackgroundColor(Color.TRANSPARENT);
        return b;
    }

    private void applyHandedness() {
        bottomBar.removeAllViews();
        View[] order = leftHanded
                ? new View[]{menuBtn, tabBtn, address, reloadBtn, forwardBtn, backBtn}
                : new View[]{backBtn, forwardBtn, reloadBtn, address, tabBtn, menuBtn};
        for (View v : order) {
            if (v == address) {
                bottomBar.addView(v, new LinearLayout.LayoutParams(0, dp(48), 1f));
            } else {
                bottomBar.addView(v, new LinearLayout.LayoutParams(dp(44), dp(52)));
            }
        }
        if (bottomBar.getParent() == null) {
            LinearLayout root = (LinearLayout) ((ViewGroup) findViewById(android.R.id.content)).getChildAt(0);
            root.addView(bottomBar, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private WebView currentWeb() { return tabs.get(current); }

    private WebView createWebView() {
        WebView web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setSupportMultipleWindows(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        s.setSafeBrowsingEnabled(true);
        s.setTextZoom(prefs.getInt("textZoom", 100));
        if (defaultUa == null) defaultUa = s.getUserAgentString();
        applyUa(web);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);

        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                String url = req.getUrl().toString();
                if (url.startsWith("http://") || url.startsWith("https://")
                        || url.startsWith("about:") || url.startsWith("data:")) return false;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "開けるアプリがありません", Toast.LENGTH_SHORT).show();
                }
                return true;
            }
            @Override public WebResourceResponse shouldInterceptRequest(
                    WebView view, WebResourceRequest req) {
                if (!req.isForMainFrame() && prefs.getBoolean("adblock", true)) {
                    String host = req.getUrl().getHost();
                    if (host != null) {
                        for (String blocked : blockedHosts) {
                            if (host.equals(blocked) || host.endsWith("." + blocked)) {
                                return new WebResourceResponse("text/plain", "utf-8",
                                        new ByteArrayInputStream(new byte[0]));
                            }
                        }
                    }
                }
                return super.shouldInterceptRequest(view, req);
            }
            @Override public void onPageFinished(WebView view, String url) {
                if (customJs != null && !customJs.isEmpty()
                        && url != null && url.startsWith("http")) {
                    view.evaluateJavascript(customJs, null);
                }
                if (view == currentWeb()) updateChrome();
                if (url != null && (url.startsWith("http://") || url.startsWith("https://"))) {
                    addEntry("history", view.getTitle(), url, 100);
                }
                saveTabs();
            }
            @Override public void doUpdateVisitedHistory(WebView view, String url, boolean reload) {
                if (view == currentWeb()) updateChrome();
            }
            @Override public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("証明書の警告")
                        .setMessage("このサイトの証明書に問題があります。\n" + error.getUrl())
                        .setNegativeButton("戻る", (d, w) -> handler.cancel())
                        .setPositiveButton("続行", (d, w) -> handler.proceed())
                        .show();
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView view, int p) {
                if (view != currentWeb()) return;
                progress.setProgress(p);
                progress.setVisibility(p >= 100 ? View.GONE : View.VISIBLE);
            }
            @Override public void onReceivedTitle(WebView view, String title) {
                if (view == currentWeb()) updateChrome();
            }
            @Override public boolean onCreateWindow(WebView view, boolean dialog,
                    boolean userGesture, android.os.Message resultMsg) {
                WebView child = newTab(null, true);
                WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(child);
                resultMsg.sendToTarget();
                return true;
            }
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> cb,
                    FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = cb;
                try {
                    startActivityForResult(params.createIntent(), REQ_FILE);
                    return true;
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
            }
            @Override public void onPermissionRequest(PermissionRequest request) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("サイトからの許可リクエスト")
                        .setMessage(request.getOrigin().toString())
                        .setNegativeButton("拒否", (d, w) -> request.deny())
                        .setPositiveButton("許可", (d, w) -> request.grant(request.getResources()))
                        .setOnCancelListener(d -> request.deny())
                        .show();
            }
            @Override public void onGeolocationPermissionsShowPrompt(String origin,
                    GeolocationPermissions.Callback cb) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("位置情報")
                        .setMessage(origin + " に位置情報を許可しますか？")
                        .setNegativeButton("拒否", (d, w) -> cb.invoke(origin, false, false))
                        .setPositiveButton("許可", (d, w) -> cb.invoke(origin, true, false))
                        .setOnCancelListener(d -> cb.invoke(origin, false, false))
                        .show();
            }
            @Override public void onShowCustomView(View view, CustomViewCallback cb) {
                customView = view;
                customCallback = cb;
                fullscreenContainer.addView(view, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                fullscreenContainer.setVisibility(View.VISIBLE);
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            }
            @Override public void onHideCustomView() { exitFullscreen(); }
        });

        web.setDownloadListener((url, ua, disposition, mime, length) -> {
            try {
                DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
                req.setMimeType(mime);
                String name = URLUtil.guessFileName(url, disposition, mime);
                req.addRequestHeader("User-Agent", ua);
                String cookie = CookieManager.getInstance().getCookie(url);
                if (cookie != null) req.addRequestHeader("Cookie", cookie);
                req.setTitle(name);
                req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
                ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(req);
                Toast.makeText(this, "ダウンロード開始: " + name, Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "ダウンロードできませんでした", Toast.LENGTH_SHORT).show();
            }
        });
        web.setOnLongClickListener(v -> {
            WebView.HitTestResult result = web.getHitTestResult();
            String extra = result.getExtra();
            int type = result.getType();
            if (extra == null || (type != WebView.HitTestResult.SRC_ANCHOR_TYPE
                    && type != WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE
                    && type != WebView.HitTestResult.IMAGE_TYPE)) return false;
            String[] items = {"新しいタブで開く", "リンクをコピー", "リンクを共有"};
            new AlertDialog.Builder(this)
                    .setTitle(extra)
                    .setItems(items, (d, which) -> {
                        if (which == 0) newTab(extra, true);
                        else if (which == 1) copyText(extra);
                        else {
                            Intent i = new Intent(Intent.ACTION_SEND);
                            i.setType("text/plain");
                            i.putExtra(Intent.EXTRA_TEXT, extra);
                            startActivity(Intent.createChooser(i, "共有"));
                        }
                    })
                    .show();
            return true;
        });
        return web;
    }

    private void applyUa(WebView web) {
        web.getSettings().setUserAgentString(desktopMode
                ? "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36"
                : defaultUa);
    }

    private WebView newTab(String url, boolean show) {
        WebView web = createWebView();
        web.setVisibility(View.GONE);
        tabs.add(web);
        webContainer.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (url == null || HOME.equals(url)) loadHome(web); else web.loadUrl(url);
        if (show) showTab(tabs.size() - 1);
        updateChrome();
        saveTabs();
        return web;
    }

    private void showTab(int index) {
        if (tabs.isEmpty()) return;
        current = Math.max(0, Math.min(index, tabs.size() - 1));
        for (int i = 0; i < tabs.size(); i++) {
            tabs.get(i).setVisibility(i == current ? View.VISIBLE : View.GONE);
            if (i == current) tabs.get(i).onResume(); else tabs.get(i).onPause();
        }
        if (tabBtn != null) tabBtn.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        updateChrome();
        saveTabs();
    }

    private void closeTab(int index) {
        String closing = tabs.get(index).getUrl();
        if (closing != null && !HOME.equals(closing)) lastClosedUrl = closing;
        if (tabs.size() == 1) {
            loadHome(tabs.get(0));
            showTab(0);
            return;
        }
        WebView removed = tabs.remove(index);
        webContainer.removeView(removed);
        removed.destroy();
        showTab(Math.min(index, tabs.size() - 1));
    }

    private void updateChrome() {
        if (tabs.isEmpty() || address == null) return;
        WebView web = currentWeb();
        tabBtn.setText(String.valueOf(tabs.size()));
        backBtn.setAlpha(web.canGoBack() ? 1f : 0.35f);
        forwardBtn.setAlpha(web.canGoForward() ? 1f : 0.35f);
        if (!address.hasFocus()) {
            String url = web.getUrl();
            address.setText(url == null || HOME.equals(url) ? "" : url);
        }
    }

    private void loadInput(String input) {
        if (input == null) return;
        String q = input.trim();
        if (q.isEmpty()) return;
        String url;
        if (q.startsWith("http://") || q.startsWith("https://") || q.startsWith("about:")) {
            url = q;
        } else if (!q.contains(" ") && (q.contains(".") || q.startsWith("localhost")
                || q.matches("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?(/.*)?$"))) {
            boolean local = q.startsWith("localhost") || q.startsWith("192.168.")
                    || q.startsWith("10.") || q.matches("^172\\.(1[6-9]|2\\d|3[01])\\..*");
            url = (local ? "http://" : "https://") + q;
        } else {
            try { url = searchTemplate.replace("%s", URLEncoder.encode(q, "UTF-8")); }
            catch (UnsupportedEncodingException e) { url = searchTemplate.replace("%s", q); }
        }
        currentWeb().loadUrl(url);
    }

    private void loadHome(WebView web) {
        StringBuilder links = new StringBuilder();
        for (String[] sc : shortcuts) {
            links.append("<a href='").append(sc[1].replace("'", "%27")).append("'>")
                    .append(sc[0].replace("<", "&lt;")).append("</a>");
        }
        String html = "<!doctype html><html lang='ja'><head><meta name='viewport' "
                + "content='width=device-width,initial-scale=1'><style>"
                + "body{margin:0;background:#111827;color:#fff;font-family:sans-serif;padding:48px 22px}"
                + "h1{font-size:28px;margin:0 0 6px}p{color:#9ca3af;margin:0 0 28px}"
                + "form{display:flex;gap:8px}input{flex:1;min-width:0;padding:16px;border:0;border-radius:28px;font-size:17px}"
                + "button{padding:0 20px;border:0;border-radius:28px;background:#38bdf8;font-size:16px}"
                + ".grid{display:grid;grid-template-columns:1fr 1fr;gap:12px;margin-top:26px}"
                + "a{display:block;padding:20px 16px;background:#1f2937;color:#fff;text-decoration:none;border-radius:18px;font-size:17px}"
                + "</style></head><body><h1>片手ブラウザ</h1><p>操作は全部、下にあります。</p>"
                + "<form action='https://www.google.com/search'><input name='q' placeholder='検索' autofocus>"
                + "<button>検索</button></form><div class='grid'>"
                + links.toString()
                + "</div></body></html>";
        web.loadDataWithBaseURL(HOME, html, "text/html", "UTF-8", HOME);
    }

    private void showTabs() {
        String[] items = new String[tabs.size()];
        for (int i = 0; i < tabs.size(); i++) {
            String title = tabs.get(i).getTitle();
            String url = tabs.get(i).getUrl();
            items[i] = (i == current ? "● " : "　")
                    + (title == null || title.isEmpty() ? "新しいタブ" : title)
                    + "\n　" + (url == null ? "" : url);
        }
        ListView list = new ListView(this);
        list.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, items));
        final AlertDialog[] holder = new AlertDialog[1];
        list.setOnItemClickListener((parent, view, pos, id) -> {
            showTab(pos);
            if (holder[0] != null) holder[0].dismiss();
        });
        list.setOnItemLongClickListener((parent, view, pos, id) -> {
            closeTab(pos);
            if (holder[0] != null) holder[0].dismiss();
            Toast.makeText(this, "タブを閉じました（長押し）", Toast.LENGTH_SHORT).show();
            return true;
        });
        holder[0] = new AlertDialog.Builder(this)
                .setTitle("タブ（長押しで閉じる）")
                .setView(list)
                .setPositiveButton("＋ 新しいタブ", (d, w) -> newTab(HOME, true))
                .setNeutralButton("閉じたタブを復元", (d, w) -> restoreClosedTab())
                .setNegativeButton("キャンセル", null)
                .show();
    }

    private void showMenu() {
        String[] items = {
                "＋ 新しいタブ",
                "閉じたタブを復元",
                "☆ ブックマークに追加",
                "ブックマーク",
                "履歴",
                lowered ? "画面を元に戻す" : "画面を下げて片手操作",
                leftHanded ? "右手用配置にする" : "左手用配置にする",
                desktopMode ? "スマホ表示に戻す" : "PC表示にする",
                "ページ内検索",
                "文字サイズ",
                "検索エンジン",
                prefs.getBoolean("adblock", true) ? "広告ブロック: ON" : "広告ブロック: OFF",
                "URLをコピー",
                "共有",
                "既定のブラウザにする",
                "アップデート確認",
                "アップデート・リモート設定URL",
                "バージョン情報",
                "ホーム"
        };
        new AlertDialog.Builder(this)
                .setTitle("メニュー")
                .setItems(items, (d, which) -> {
                    switch (which) {
                        case 0: newTab(HOME, true); break;
                        case 1: restoreClosedTab(); break;
                        case 2: addBookmark(); break;
                        case 3: showList("ブックマーク", loadEntries("bookmarks")); break;
                        case 4: showList("履歴", loadEntries("history")); break;
                        case 5: toggleLowered(); break;
                        case 6:
                            leftHanded = !leftHanded;
                            prefs.edit().putBoolean("leftHanded", leftHanded).apply();
                            applyHandedness();
                            break;
                        case 7: toggleDesktop(); break;
                        case 8: findInPage(); break;
                        case 9: chooseTextZoom(); break;
                        case 10: chooseSearchEngine(); break;
                        case 11: {
                            boolean on = !prefs.getBoolean("adblock", true);
                            prefs.edit().putBoolean("adblock", on).apply();
                            Toast.makeText(this, "広告ブロック " + (on ? "ON" : "OFF"),
                                    Toast.LENGTH_SHORT).show();
                            currentWeb().reload();
                            break;
                        }
                        case 12: copyText(currentWeb().getUrl()); break;
                        case 13: sharePage(); break;
                        case 14: setDefaultBrowser(); break;
                        case 15: checkUpdate(true); break;
                        case 16: showUpdateSettings(); break;
                        case 17: showVersion(); break;
                        case 18: loadHome(currentWeb()); break;
                    }
                })
                .show();
    }

    private void toggleLowered() {
        lowered = !lowered;
        int top = lowered ? (int) (getResources().getDisplayMetrics().heightPixels * 0.28f) : 0;
        webContainer.setPadding(0, top, 0, 0);
        Toast.makeText(this, lowered ? "画面を下げました" : "画面を戻しました", Toast.LENGTH_SHORT).show();
    }

    private void toggleDesktop() {
        desktopMode = !desktopMode;
        prefs.edit().putBoolean("desktop", desktopMode).apply();
        for (WebView w : tabs) applyUa(w);
        currentWeb().reload();
        Toast.makeText(this, desktopMode ? "PC表示" : "スマホ表示", Toast.LENGTH_SHORT).show();
    }

    private void findInPage() {
        findBar.setVisibility(View.VISIBLE);
        findInput.requestFocus();
        findInput.selectAll();
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.showSoftInput(findInput, InputMethodManager.SHOW_IMPLICIT);
    }

    private void sharePage() {
        String url = currentWeb().getUrl();
        if (url == null || HOME.equals(url)) return;
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_SUBJECT, currentWeb().getTitle());
        i.putExtra(Intent.EXTRA_TEXT, url);
        startActivity(Intent.createChooser(i, "共有"));
    }

    private void addBookmark() {
        String url = currentWeb().getUrl();
        if (url == null || HOME.equals(url)) {
            Toast.makeText(this, "保存できるページがありません", Toast.LENGTH_SHORT).show();
            return;
        }
        addEntry("bookmarks", currentWeb().getTitle(), url, 500);
        Toast.makeText(this, "ブックマークに追加しました", Toast.LENGTH_SHORT).show();
    }

    private List<String[]> loadEntries(String key) {
        List<String[]> out = new ArrayList<>();
        String raw = prefs.getString(key, "");
        if (raw == null || raw.isEmpty()) return out;
        for (String line : raw.split("\n")) {
            String[] p = line.split("\t", 2);
            if (p.length == 2) out.add(p);
        }
        return out;
    }

    private void addEntry(String key, String title, String url, int cap) {
        if (url == null) return;
        List<String[]> entries = loadEntries(key);
        entries.removeIf(e -> e[1].equals(url));
        String cleanTitle = (title == null || title.isEmpty() ? url : title)
                .replace("\n", " ").replace("\t", " ");
        entries.add(0, new String[]{cleanTitle, url});
        while (entries.size() > cap) entries.remove(entries.size() - 1);
        StringBuilder sb = new StringBuilder();
        for (String[] e : entries) sb.append(e[0]).append('\t').append(e[1]).append('\n');
        prefs.edit().putString(key, sb.toString()).apply();
        refreshSuggestions();
    }

    private void showList(String title, List<String[]> entries) {
        if (entries.isEmpty()) {
            Toast.makeText(this, title + "はまだありません", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] items = new String[entries.size()];
        for (int i = 0; i < entries.size(); i++) items[i] = entries.get(i)[0] + "\n" + entries.get(i)[1];
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setItems(items, (d, which) -> currentWeb().loadUrl(entries.get(which)[1]))
                .setNegativeButton("閉じる", null)
                .show();
    }


    private void restoreClosedTab() {
        if (lastClosedUrl == null) {
            Toast.makeText(this, "復元できるタブがありません", Toast.LENGTH_SHORT).show();
            return;
        }
        newTab(lastClosedUrl, true);
        lastClosedUrl = null;
    }

    private void copyText(String text) {
        if (text == null || text.isEmpty()) return;
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("url", text));
        Toast.makeText(this, "コピーしました", Toast.LENGTH_SHORT).show();
    }

    private void refreshSuggestions() {
        if (address == null) return;
        List<String> items = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String key : new String[]{"bookmarks", "history"}) {
            for (String[] e : loadEntries(key)) {
                if (seen.add(e[1])) items.add(e[0] + " — " + e[1]);
            }
        }
        address.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, items));
    }

    private void chooseTextZoom() {
        final int[] zooms = {85, 100, 115, 130, 150};
        String[] labels = {"85%", "100%（標準）", "115%", "130%", "150%"};
        new AlertDialog.Builder(this)
                .setTitle("文字サイズ")
                .setItems(labels, (d, which) -> {
                    prefs.edit().putInt("textZoom", zooms[which]).apply();
                    for (WebView w : tabs) w.getSettings().setTextZoom(zooms[which]);
                })
                .show();
    }

    private void chooseSearchEngine() {
        String[] names = {"Google", "Bing", "DuckDuckGo", "Yahoo! JAPAN"};
        String[] templates = {
                "https://www.google.com/search?q=%s",
                "https://www.bing.com/search?q=%s",
                "https://duckduckgo.com/?q=%s",
                "https://search.yahoo.co.jp/search?p=%s"};
        new AlertDialog.Builder(this)
                .setTitle("検索エンジン")
                .setItems(names, (d, which) -> {
                    searchTemplate = templates[which];
                    prefs.edit().putString("searchTemplate", searchTemplate).apply();
                    Toast.makeText(this, names[which] + "で検索します", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void setDefaultBrowser() {
        if (Build.VERSION.SDK_INT >= 29) {
            RoleManager rm = (RoleManager) getSystemService(Context.ROLE_SERVICE);
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_BROWSER)
                    && !rm.isRoleHeld(RoleManager.ROLE_BROWSER)) {
                startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_BROWSER), 1002);
                return;
            }
            if (rm != null && rm.isRoleHeld(RoleManager.ROLE_BROWSER)) {
                Toast.makeText(this, "すでに既定のブラウザです", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        try {
            startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));
        } catch (Exception e) {
            Toast.makeText(this, "設定アプリから変更してください", Toast.LENGTH_SHORT).show();
        }
    }

    // ---------- remote config & self-update ----------

    private void loadConfigCache() {
        searchTemplate = prefs.getString("searchTemplate", searchTemplate);
        String cached = prefs.getString("configJson", "");
        if (cached != null && !cached.isEmpty()) {
            try { applyConfig(new JSONObject(cached)); } catch (Exception ignored) { }
        }
    }

    private void applyConfig(JSONObject o) {
        String se = o.optString("searchEngineUrl", "");
        if (!se.isEmpty() && se.contains("%s")) searchTemplate = se;
        JSONArray sc = o.optJSONArray("shortcuts");
        if (sc != null && sc.length() > 0) {
            List<String[]> list = new ArrayList<>();
            for (int i = 0; i < sc.length(); i++) {
                JSONObject item = sc.optJSONObject(i);
                if (item != null) {
                    list.add(new String[]{item.optString("title", "リンク"),
                            item.optString("url", "")});
                }
            }
            if (!list.isEmpty()) shortcuts = list;
        }
        JSONArray blocked = o.optJSONArray("blockedHosts");
        if (blocked != null) {
            for (int i = 0; i < blocked.length(); i++) {
                String h = blocked.optString(i, "").trim().toLowerCase();
                if (!h.isEmpty()) blockedHosts.add(h);
            }
        }
        customJs = o.optString("customJs", customJs);
    }

    private String fetchText(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(15000);
        conn.setRequestProperty("User-Agent", "OneHandBrowser/" + VERSION_NAME);
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
        }
        return sb.toString();
    }

    private void fetchRemoteConfig(boolean manual) {
        String url = prefs.getString("configUrl", "");
        if (url == null || url.trim().isEmpty()) {
            if (manual) showUpdateSettings();
            return;
        }
        new Thread(() -> {
            try {
                String text = fetchText(url.trim());
                JSONObject o = new JSONObject(text);
                prefs.edit().putString("configJson", text).apply();
                runOnUiThread(() -> {
                    applyConfig(o);
                    String cur = currentWeb().getUrl();
                    if (cur == null || HOME.equals(cur)) loadHome(currentWeb());
                    if (manual) Toast.makeText(this,
                            "リモート設定を反映しました（APK更新なし）",
                            Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                if (manual) runOnUiThread(() -> Toast.makeText(this,
                        "リモート設定を取得できませんでした", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private void maybeAutoCheck() {
        fetchRemoteConfig(false);
        String url = prefs.getString("updateUrl", "");
        if (url == null || url.trim().isEmpty()) return;
        long last = prefs.getLong("lastUpdateCheck", 0);
        if (System.currentTimeMillis() - last > 6L * 60 * 60 * 1000) checkUpdate(false);
    }

    private void checkUpdate(boolean manual) {
        String url = prefs.getString("updateUrl", "");
        if (url == null || url.trim().isEmpty()) {
            if (manual) showUpdateSettings();
            return;
        }
        prefs.edit().putLong("lastUpdateCheck", System.currentTimeMillis()).apply();
        if (manual) Toast.makeText(this, "アップデートを確認中…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                JSONObject o = new JSONObject(fetchText(url.trim()));
                int code = o.optInt("versionCode", 0);
                String name = o.optString("versionName", "");
                String apkUrl = o.optString("apkUrl", "");
                String notes = o.optString("notes", "");
                runOnUiThread(() -> {
                    if (code > VERSION_CODE && !apkUrl.isEmpty()) {
                        new AlertDialog.Builder(this)
                                .setTitle("新しいバージョン v" + name)
                                .setMessage(notes + "\n\nデータ（ブックマーク・履歴・タブ）は"
                                        + "そのまま引き継がれます。アンインストールは不要です。")
                                .setNegativeButton("あとで", null)
                                .setPositiveButton("今すぐ更新",
                                        (d, w) -> downloadAndInstall(apkUrl))
                                .show();
                    } else if (manual) {
                        Toast.makeText(this, "最新版です（v" + VERSION_NAME + "）",
                                Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception e) {
                if (manual) runOnUiThread(() -> Toast.makeText(this,
                        "アップデート確認に失敗しました。URLを確認してください",
                        Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private void downloadAndInstall(String apkUrl) {
        if (!getPackageManager().canRequestPackageInstalls()) {
            new AlertDialog.Builder(this)
                    .setTitle("インストール許可が必要です")
                    .setMessage("このアプリからの更新インストールを許可してください。"
                            + "許可は最初の1回だけです。")
                    .setNegativeButton("キャンセル", null)
                    .setPositiveButton("設定を開く", (d, w) -> {
                        Intent i = new Intent(
                                android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + getPackageName()));
                        startActivity(i);
                    })
                    .show();
            return;
        }
        ProgressDialog dialog = new ProgressDialog(this);
        dialog.setTitle("アップデートをダウンロード中");
        dialog.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        dialog.setMax(100);
        dialog.setCancelable(false);
        dialog.show();
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(apkUrl).openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);
                int total = conn.getContentLength();
                File dir = new File(getFilesDir(), "updates");
                if (!dir.exists()) dir.mkdirs();
                File out = new File(dir, "update.apk");
                try (InputStream in = conn.getInputStream();
                     FileOutputStream fos = new FileOutputStream(out)) {
                    byte[] buf = new byte[8192];
                    long done = 0;
                    int n;
                    while ((n = in.read(buf)) != -1) {
                        fos.write(buf, 0, n);
                        done += n;
                        if (total > 0) {
                            int pct = (int) (done * 100 / total);
                            runOnUiThread(() -> dialog.setProgress(pct));
                        }
                    }
                }
                runOnUiThread(() -> {
                    dialog.dismiss();
                    Uri uri = Uri.parse("content://com.take.onehandbrowser.apkprovider/update.apk");
                    Intent i = new Intent(Intent.ACTION_VIEW);
                    i.setDataAndType(uri, "application/vnd.android.package-archive");
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                            | Intent.FLAG_ACTIVITY_NEW_TASK);
                    try {
                        startActivity(i);
                    } catch (Exception e) {
                        Toast.makeText(this, "インストーラーを開けませんでした",
                                Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    dialog.dismiss();
                    Toast.makeText(this, "ダウンロードに失敗しました",
                            Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }

    private void showUpdateSettings() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        EditText updateInput = new EditText(this);
        updateInput.setHint("version.json のURL");
        updateInput.setSingleLine(true);
        updateInput.setText(prefs.getString("updateUrl", ""));
        EditText configInput = new EditText(this);
        configInput.setHint("config.json のURL（任意）");
        configInput.setSingleLine(true);
        configInput.setText(prefs.getString("configUrl", ""));
        box.addView(updateInput);
        box.addView(configInput);
        new AlertDialog.Builder(this)
                .setTitle("アップデート・リモート設定")
                .setMessage("version.json を置いた場所のURLを設定すると、"
                        + "アプリ内からワンタップで更新できます。\n"
                        + "config.json を設定すると、ショートカット・検索エンジン・"
                        + "広告ブロックリスト等をAPK更新なしで変更できます。")
                .setView(box)
                .setNegativeButton("キャンセル", null)
                .setPositiveButton("保存して確認", (d, w) -> {
                    prefs.edit()
                            .putString("updateUrl", updateInput.getText().toString().trim())
                            .putString("configUrl", configInput.getText().toString().trim())
                            .putLong("lastUpdateCheck", 0)
                            .apply();
                    fetchRemoteConfig(true);
                    checkUpdate(true);
                })
                .show();
    }

    private void showVersion() {
        new AlertDialog.Builder(this)
                .setTitle("片手ブラウザ v" + VERSION_NAME)
                .setMessage("更新の仕組み:\n"
                        + "・version.json のURLを設定すると、起動時に自動確認し、"
                        + "アプリ内ダウンロード→確認1タップで上書き更新できます。"
                        + "アンインストール不要、データは保持されます。\n"
                        + "・config.json でショートカット・検索エンジン・"
                        + "広告ブロックリスト・カスタムJSはAPK更新なしで変更できます。\n"
                        + "・Androidの仕様上、APK本体の更新だけは"
                        + "インストール確認が最低1回必要です。")
                .setNegativeButton("閉じる", null)
                .setNeutralButton("URL設定", (d, w) -> showUpdateSettings())
                .setPositiveButton("アップデート確認", (d, w) -> checkUpdate(true))
                .show();
    }

    private void saveTabs() {
        if (prefs == null || tabs.isEmpty()) return;
        StringBuilder sb = new StringBuilder();
        for (WebView w : tabs) {
            String u = w.getUrl();
            sb.append(u == null ? HOME : u).append('\n');
        }
        prefs.edit().putString("tabs", sb.toString()).putInt("currentTab", current).apply();
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(address.getWindowToken(), 0);
    }

    private void exitFullscreen() {
        if (customView == null) return;
        fullscreenContainer.removeView(customView);
        fullscreenContainer.setVisibility(View.GONE);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if (customCallback != null) customCallback.onCustomViewHidden();
        customView = null;
        customCallback = null;
    }

    private class SwipeTabs implements View.OnTouchListener {
        private float startX;
        @Override public boolean onTouch(View v, MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) startX = e.getX();
            if (e.getAction() == MotionEvent.ACTION_UP) {
                float dx = e.getX() - startX;
                if (Math.abs(dx) > dp(48) && tabs.size() > 1) {
                    int next = dx < 0
                            ? Math.min(current + 1, tabs.size() - 1)
                            : Math.max(current - 1, 0);
                    showTab(next);
                    return true;
                }
            }
            return false;
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FILE && fileCallback != null) {
            Uri[] result = null;
            if (resultCode == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    result = new Uri[data.getClipData().getItemCount()];
                    for (int i = 0; i < result.length; i++) {
                        result[i] = data.getClipData().getItemAt(i).getUri();
                    }
                } else if (data.getData() != null) {
                    result = new Uri[]{data.getData()};
                }
            }
            fileCallback.onReceiveValue(result);
            fileCallback = null;
        }
    }

    @Override public void onBackPressed() {
        if (customView != null) { exitFullscreen(); return; }
        if (!tabs.isEmpty() && currentWeb().canGoBack()) currentWeb().goBack();
        else super.onBackPressed();
    }

    @Override protected void onPause() {
        saveTabs();
        CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override protected void onDestroy() {
        for (WebView w : tabs) w.destroy();
        super.onDestroy();
    }
}
