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
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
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
import android.view.Window;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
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
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.InputStreamReader;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.List;

public class MainActivity extends Activity {
    private static final String HOME = "about:home";
    private static final int REQ_FILE = 1001;
    private static final int REQ_IMPORT = 1003;
    private static final int REQ_EXPORT = 1004;
    private static final int VERSION_CODE = 30;
    private static final String VERSION_NAME = "0.30";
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
    private Button homeBtn, shieldBtn, storeInstallBtn;
    private LinearLayout addressRow, toolbarRow;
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
    private boolean isTablet;
    private HorizontalScrollView tabStripScroll;
    private LinearLayout tabStrip;
    private final AtomicInteger blockedCount = new AtomicInteger(0);
    private LinearLayout rootLayout;
    private static final String AUTO_PAGING_JS = "(function(){"
            + "if(window.__ohbPaging)return;window.__ohbPaging=true;"
            + "var visited={};visited[location.href]=1;var loading=false;"
            + "function findNext(doc){"
            + "var l=doc.querySelector('link[rel=next]');"
            + "if(l&&l.href)return l.href;"
            + "var as=doc.querySelectorAll('a[href]');"
            + "for(var i=0;i<as.length;i++){var a=as[i];"
            + "var t=(a.textContent||'').trim();"
            + "var rel=(a.getAttribute('rel')||'');"
            + "if(rel.indexOf('next')>=0)return a.href;"
            + "if(/^(次へ|次のページ|次|Next|›|»|＞|>)$/i.test(t))return a.href;"
            + "if(/(next|pagination-next|pager-next)/i.test(a.className||''))"
            + "return a.href;}"
            + "return null;}"
            + "var nextUrl=findNext(document);"
            + "if(!nextUrl||visited[nextUrl])return;"
            + "var sentinel=document.createElement('div');"
            + "sentinel.style.cssText='height:1px';"
            + "document.body.appendChild(sentinel);"
            + "var note=document.createElement('div');"
            + "note.style.cssText='text-align:center;padding:18px;color:#9ca3af;"
            + "font-size:14px;display:none';"
            + "note.textContent='次のページを読み込み中…';"
            + "document.body.appendChild(note);"
            + "function mainOf(doc){return doc.querySelector('article')"
            + "||doc.querySelector('main')||doc.querySelector('[role=main]')"
            + "||doc.body;}"
            + "function load(){"
            + "if(loading||!nextUrl||visited[nextUrl])return;"
            + "loading=true;note.style.display='block';"
            + "fetch(nextUrl,{credentials:'same-origin'})"
            + ".then(function(r){return r.text()})"
            + ".then(function(html){"
            + "var doc=new DOMParser().parseFromString(html,'text/html');"
            + "var src=mainOf(doc);var dst=mainOf(document);"
            + "if(src&&dst){"
            + "var sep=document.createElement('hr');"
            + "sep.style.cssText='border:0;border-top:2px solid #374151;"
            + "margin:28px 0';dst.appendChild(sep);"
            + "Array.prototype.slice.call(src.childNodes).forEach(function(n){"
            + "if(n.nodeType===1&&(n.tagName==='SCRIPT'||n.tagName==='STYLE'))return;"
            + "dst.appendChild(document.importNode(n,true));});}"
            + "visited[nextUrl]=1;"
            + "try{history.replaceState(null,'',nextUrl)}catch(e){}"
            + "nextUrl=findNext(doc);"
            + "if(nextUrl&&!visited[nextUrl]){"
            + "document.body.appendChild(sentinel);"
            + "document.body.appendChild(note);}"
            + "loading=false;note.style.display='none';})"
            + ".catch(function(){loading=false;note.style.display='none';"
            + "nextUrl=null;});}"
            + "var io=new IntersectionObserver(function(es){"
            + "es.forEach(function(e){if(e.isIntersecting)load();});"
            + "},{rootMargin:'600px'});"
            + "io.observe(sentinel);"
            + "})()";
    private String fullUrl = "";
    private final Set<String> filterHosts = new HashSet<>();
    private final List<String> cosmeticSelectors = new ArrayList<>();
    private final List<String> urlPatterns = new ArrayList<>();
    private final Set<String> exceptionHosts = new HashSet<>();
    private final java.util.Map<String, List<String>> hostCosmetic =
            new java.util.HashMap<>();
    private final Map<WebView, Bitmap> favicons = new IdentityHashMap<>();
    private final List<WebView> tabBackStack = new ArrayList<>();
    private boolean homeEditMode = false;
    private final java.util.Map<WebView, String> homeReturnUrl =
            new java.util.HashMap<>();
    private LinearLayout findBar;
    private EditText findInput;
    private String searchTemplate = "https://duckduckgo.com/?q=%s";
    private String customJs = "";
    private final Set<String> blockedHosts = new HashSet<>(Arrays.asList(
            "doubleclick.net", "googlesyndication.com", "googleadservices.com",
            "adservice.google.com", "amazon-adsystem.com", "ads.yahoo.com",
            "scorecardresearch.com", "taboola.com", "outbrain.com",
            "google-analytics.com", "analytics.google.com", "googletagmanager.com",
            "connect.facebook.net", "ads-twitter.com", "analytics.twitter.com",
            "bat.bing.com", "clarity.ms", "hotjar.com", "mixpanel.com",
            "segment.com", "segment.io", "amplitude.com", "fullstory.com",
            "mouseflow.com", "criteo.com", "adnxs.com", "pubmatic.com",
            "rubiconproject.com", "openx.net", "smartadserver.com",
            "sharethrough.com", "teads.tv", "casalemedia.com", "sovrn.com",
            "adsrvr.org", "demdex.net", "bluekai.com", "krxd.net",
            "moatads.com", "media.net", "propellerads.com", "popads.net",
            "exoclick.com", "adsterra.com", "aax.amazon-adsystem.com"));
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
        isTablet = getResources().getConfiguration().smallestScreenWidthDp >= 600;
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
        applyTheme();
        loadFilterLists();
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
        rootLayout = root;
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

        tabStripScroll = new HorizontalScrollView(this);
        tabStripScroll.setHorizontalScrollBarEnabled(false);
        tabStripScroll.setBackgroundColor(Color.rgb(17, 24, 39));
        tabStrip = new LinearLayout(this);
        tabStrip.setOrientation(LinearLayout.HORIZONTAL);
        tabStrip.setPadding(dp(4), dp(3), dp(4), dp(1));
        tabStripScroll.addView(tabStrip);
        tabStripScroll.setVisibility(isTablet ? View.VISIBLE : View.GONE);
        root.addView(tabStripScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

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
        Button findPrev = navButton("", "前へ");
        Button findNext = navButton("", "次へ");
        Button findClose = navButton("", "閉じる");
        findPrev.setCompoundDrawables(
                iconDrawable("arrow-up", Color.WHITE, 20), null, null, null);
        findNext.setCompoundDrawables(
                iconDrawable("arrow-down", Color.WHITE, 20), null, null, null);
        findClose.setCompoundDrawables(
                iconDrawable("x-lg", Color.WHITE, 18), null, null, null);
        findPrev.setOnClickListener(v -> currentWeb().findNext(false));
        findNext.setOnClickListener(v -> currentWeb().findNext(true));
        findClose.setOnClickListener(v -> {
            currentWeb().clearMatches();
            findBar.setVisibility(View.GONE);
            hideKeyboard();
        });
        findBar.addView(findPrev, new LinearLayout.LayoutParams(dp(42), dp(42)));
        findBar.addView(findNext, new LinearLayout.LayoutParams(dp(42), dp(42)));
        findBar.addView(findClose, new LinearLayout.LayoutParams(dp(42), dp(42)));
        root.addView(findBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        storeInstallBtn = new Button(this);
        storeInstallBtn.setText("この拡張機能をインストール");
        storeInstallBtn.setTextSize(17);
        storeInstallBtn.setTextColor(Color.WHITE);
        storeInstallBtn.setAllCaps(false);
        GradientDrawable storeBg = new GradientDrawable();
        storeBg.setColor(Color.rgb(249, 115, 22));
        storeBg.setCornerRadius(dp(16));
        storeInstallBtn.setBackground(storeBg);
        storeInstallBtn.setVisibility(View.GONE);
        storeInstallBtn.setOnClickListener(v -> {
            if (fullUrl != null) installCrxFromStore(fullUrl);
        });
        LinearLayout.LayoutParams storeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        storeLp.setMargins(dp(12), dp(6), dp(12), dp(6));
        root.addView(storeInstallBtn, storeLp);

        bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.VERTICAL);
        bottomBar.setPadding(dp(4), dp(3), dp(4), dp(3));
        bottomBar.setBackgroundColor(Color.rgb(17, 24, 39));
        addressRow = new LinearLayout(this);
        addressRow.setOrientation(LinearLayout.HORIZONTAL);
        addressRow.setGravity(Gravity.CENTER_VERTICAL);
        toolbarRow = new LinearLayout(this);
        toolbarRow.setOrientation(LinearLayout.HORIZONTAL);
        toolbarRow.setGravity(Gravity.CENTER_VERTICAL);

        backBtn = navButton("戻る", "戻る");
        forwardBtn = navButton("進む", "進む");
        reloadBtn = navButton("", "再読み込み");
        homeBtn = navButton("ホーム", "ホーム");
        shieldBtn = navButton("0", "Shields");
        tabBtn = navButton("タブ", "タブ");
        menuBtn = navButton("メニュー", "メニュー");

        address = new AutoCompleteTextView(this);
        address.setSingleLine(true);
        address.setHint("検索またはURL");
        address.setHintTextColor(Color.rgb(156, 163, 175));
        address.setTextColor(Color.WHITE);
        address.setTextSize(14);
        address.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setPadding(dp(14), 0, dp(14), 0);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.rgb(31, 41, 55));
        bg.setCornerRadius(dp(20));
        address.setBackground(bg);
        address.setSelectAllOnFocus(true);
        address.setThreshold(1);
        address.setDropDownHeight(dp(240));
        address.setDropDownVerticalOffset(-dp(252));
        refreshSuggestions();
        address.setOnItemClickListener((parent, view, pos, id) -> {
            String sel = String.valueOf(parent.getItemAtPosition(pos));
            String url = sel.contains(" — ") ? sel.substring(sel.lastIndexOf(" — ") + 3) : sel;
            address.setText(url);
            loadInput(url);
            hideKeyboard();
        });
        address.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && fullUrl != null && !fullUrl.isEmpty()
                    && !HOME.equals(fullUrl)) {
                address.setText(fullUrl);
                address.selectAll();
            } else if (!hasFocus) {
                updateChrome();
            }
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

        backBtn.setOnClickListener(v -> {
            String u = currentWeb().getUrl();
            if (HOME.equals(u)) {
                String ret = homeReturnUrl.remove(currentWeb());
                if (ret != null && !HOME.equals(ret)) {
                    currentWeb().loadUrl(ret);
                    return;
                }
            }
            if (currentWeb().canGoBack()) currentWeb().goBack();
        });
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
        homeBtn.setOnClickListener(v -> {
            String u = currentWeb().getUrl();
            if (u != null && !HOME.equals(u)) {
                homeReturnUrl.put(currentWeb(), u);
            }
            loadHome(currentWeb());
        });
        homeBtn.setOnLongClickListener(v -> { showHomeCustomize(); return true; });
        shieldBtn.setOnClickListener(v -> showShields());
        menuBtn.setOnClickListener(v -> showMenu());
        menuBtn.setOnLongClickListener(v -> { addBookmark(); return true; });

        setContentView(root);
        fullscreenContainer = new FrameLayout(this);
        fullscreenContainer.setBackgroundColor(Color.BLACK);
        fullscreenContainer.setVisibility(View.GONE);
        addContentView(fullscreenContainer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private Drawable iconDrawable(String name, int color, int sizeDp) {
        int id = getResources().getIdentifier("ic_" + name.replace('-', '_'),
                "drawable", getPackageName());
        if (id == 0) return null;
        Drawable d = getDrawable(id);
        if (d == null) return null;
        d = d.mutate();
        d.setTint(color);
        d.setBounds(0, 0, dp(sizeDp), dp(sizeDp));
        return d;
    }

    private void refreshIcons() {
        int color = themeColors()[2];
        boolean labels = prefs.getBoolean("buttonLabels", true);
        int size = labels ? 20 : 24;
        backBtn.setCompoundDrawables(null,
                iconDrawable("chevron-left", color, size), null, null);
        forwardBtn.setCompoundDrawables(null,
                iconDrawable("chevron-right", color, size), null, null);
        homeBtn.setCompoundDrawables(null,
                iconDrawable("house", color, size), null, null);
        tabBtn.setCompoundDrawables(null,
                iconDrawable("layers", color, size), null, null);
        menuBtn.setCompoundDrawables(null,
                iconDrawable("three-dots-vertical", color, size), null, null);
        reloadBtn.setCompoundDrawables(
                iconDrawable("arrow-clockwise", color, 22), null, null, null);
        shieldBtn.setCompoundDrawables(
                iconDrawable("shield-check", Color.rgb(251, 146, 60), 22),
                null, null, null);
        shieldBtn.setCompoundDrawablePadding(dp(4));
        for (Button b : new Button[]{backBtn, forwardBtn, homeBtn, tabBtn, menuBtn}) {
            b.setCompoundDrawablePadding(dp(2));
        }
    }

    private Button navButton(String text, String desc) {
        Button b = new Button(this);
        b.setText(text);
        b.setContentDescription(desc);
        b.setTextColor(Color.WHITE);
        b.setTextSize(isTablet ? 24 : 21);
        b.setAllCaps(false);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(0, 0, 0, 0);
        b.setBackgroundColor(Color.TRANSPARENT);
        return b;
    }

    private void applyHandedness() {
        bottomBar.removeAllViews();
        addressRow.removeAllViews();
        toolbarRow.removeAllViews();
        int btnH = dp(isTablet ? 46 : 42);
        if (leftHanded) {
            addressRow.addView(reloadBtn, new LinearLayout.LayoutParams(dp(44), btnH));
            addressRow.addView(address, new LinearLayout.LayoutParams(
                    0, dp(isTablet ? 42 : 38), 1f));
            addressRow.addView(shieldBtn, new LinearLayout.LayoutParams(dp(56), btnH));
            View[] order = {menuBtn, tabBtn, homeBtn, forwardBtn, backBtn};
            for (View v : order) {
                toolbarRow.addView(v, new LinearLayout.LayoutParams(0, btnH, 1f));
            }
        } else {
            addressRow.addView(shieldBtn, new LinearLayout.LayoutParams(dp(56), btnH));
            addressRow.addView(address, new LinearLayout.LayoutParams(
                    0, dp(isTablet ? 42 : 38), 1f));
            addressRow.addView(reloadBtn, new LinearLayout.LayoutParams(dp(44), btnH));
            View[] order = {backBtn, forwardBtn, homeBtn, tabBtn, menuBtn};
            for (View v : order) {
                toolbarRow.addView(v, new LinearLayout.LayoutParams(0, btnH, 1f));
            }
        }
        bottomBar.addView(addressRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        bottomBar.addView(toolbarRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (bottomBar.getParent() == null) {
            LinearLayout root = (LinearLayout) ((ViewGroup) findViewById(
                    android.R.id.content)).getChildAt(0);
            root.addView(bottomBar, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private WebView currentWeb() { return tabs.get(current); }

    private WebView createWebView() {
        WebView web = new WebView(this);
        web.addJavascriptInterface(new HomeBridge(web), "HomeBridge");
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setVerticalScrollBarEnabled(true);
        web.setScrollbarFadingEnabled(true);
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
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setSafeBrowsingEnabled(prefs.getBoolean("safeBrowsing", false));
        s.setTextZoom(prefs.getInt("textZoom", 100));
        if (defaultUa == null) defaultUa = s.getUserAgentString();
        applyUa(web);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, !prefs.getBoolean("block3p", true));

        web.setWebViewClient(new WebViewClient() {
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                String url = req.getUrl().toString();
                if (url.contains(".user.js")) {
                    promptInstallExtension(url);
                    return true;
                }
                if (req.isForMainFrame() && url.startsWith("http")) {
                    String cleaned = url;
                    if (prefs.getBoolean("stripParams", true)) cleaned = stripTrackingParams(cleaned);
                    if (prefs.getBoolean("httpsOnly", true) && cleaned.startsWith("http://")
                            && !isLocalHost(Uri.parse(cleaned).getHost())) {
                        cleaned = "https://" + cleaned.substring(7);
                    }
                    if (!cleaned.equals(url)) {
                        view.loadUrl(cleaned);
                        return true;
                    }
                }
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
                    if (host != null && prefs.getBoolean("block3pScripts", false)) {
                        String dest = req.getRequestHeaders().get("Sec-Fetch-Dest");
                        String pageHost = view.getUrl() == null ? null
                                : Uri.parse(view.getUrl()).getHost();
                        if (pageHost != null && !host.equals(pageHost)
                                && !host.endsWith("." + pageHost)
                                && ("script".equals(dest) || "iframe".equals(dest))) {
                            blockedCount.incrementAndGet();
                            return new WebResourceResponse("text/plain", "utf-8",
                                    new ByteArrayInputStream(new byte[0]));
                        }
                    }
                    if (host != null) {
                        String dest2 = req.getRequestHeaders()
                                .get("Sec-Fetch-Dest");
                        boolean isImage = "image".equals(dest2)
                                || req.getUrl().toString().matches(
                                        "(?i).*\\.(png|jpe?g|gif|webp|svg|avif)"
                                                + "(\\?.*)?$");
                        boolean strongAdHost = host.contains("doubleclick")
                                || host.contains("googlesyndication")
                                || host.contains("adservice")
                                || host.startsWith("ads.")
                                || host.startsWith("ad.")
                                || host.contains(".ads.")
                                || host.contains("banner")
                                || host.contains("adnxs")
                                || host.contains("criteo");
                        if (!exceptionHosts.contains(host)
                                && ((isFilterBlocked(host)
                                        && (!isImage || strongAdHost))
                                || (!isImage && matchesUrlPattern(
                                        req.getUrl().toString())))) {
                            blockedCount.incrementAndGet();
                            return new WebResourceResponse("text/plain", "utf-8",
                                    new ByteArrayInputStream(new byte[0]));
                        }
                        for (String blocked : blockedHosts) {
                            if (isImage && !strongAdHost) break;
                            if (host.equals(blocked) || host.endsWith("." + blocked)) {
                                blockedCount.incrementAndGet();
                                return new WebResourceResponse("text/plain", "utf-8",
                                        new ByteArrayInputStream(new byte[0]));
                            }
                        }
                    }
                }
                return super.shouldInterceptRequest(view, req);
            }
            @Override public void onPageStarted(WebView view, String url,
                    android.graphics.Bitmap favicon) {
                injectExtensions(view, url, true);
            }

            @Override public void onPageFinished(WebView view, String url) {
                if (url != null && url.startsWith("http")) {
                    StringBuilder js = new StringBuilder();
                    js.append("try{Object.defineProperty(navigator,'doNotTrack',{get:()=>'1'});}catch(e){}");
                    if (prefs.getBoolean("disableWebRtc", true)) {
                        js.append("try{window.RTCPeerConnection=undefined;"
                                + "window.webkitRTCPeerConnection=undefined;}catch(e){}");
                    }
                    if (prefs.getBoolean("adblock", true)) {
                        js.append("try{var st=document.createElement('style');"
                                + "st.textContent='ins.adsbygoogle,[id*=\"google_ads\"],"
                                + "[class*=\"ad-banner\"],[class*=\"adsbygoogle\"],"
                                + "[class*=\"cookie-banner\"],[id*=\"cookie-consent\"],"
                                + "[class*=\"consent-banner\"]"
                                + "{display:none!important}';"
                                + "document.head.appendChild(st);}catch(e){}");
                        if (!cosmeticSelectors.isEmpty()) {
                            StringBuilder css = new StringBuilder();
                            int limit = Math.min(cosmeticSelectors.size(), 800);
                            boolean firstSel = true;
                            for (int i = 0; i < limit; i++) {
                                String sel = cosmeticSelectors.get(i);
                                if (sel.contains("img")) continue;
                                if (!firstSel) css.append(',');
                                css.append(sel);
                                firstSel = false;
                            }
                            js.append("try{var st2=document.createElement('style');"
                                    + "st2.textContent=")
                                    .append(JSONObject.quote(css.toString()
                                            + "{display:none!important}"))
                                    .append(";document.head.appendChild(st2);}catch(e){}");
                        }
                        String host = Uri.parse(url).getHost();
                        List<String> hostSel = host == null ? null
                                : hostCosmetic.get(host);
                        if (hostSel != null && !hostSel.isEmpty()) {
                            StringBuilder hcss = new StringBuilder();
                            for (int i = 0; i < hostSel.size(); i++) {
                                if (i > 0) hcss.append(',');
                                hcss.append(hostSel.get(i));
                            }
                            js.append("try{var st4=document.createElement('style');"
                                    + "st4.textContent=")
                                    .append(JSONObject.quote(hcss.toString()
                                            + "{display:none!important}"))
                                    .append(";document.head.appendChild(st4);}catch(e){}");
                        }
                        String hidden = prefs.getString("hidden_" + host, "");
                        if (hidden != null && !hidden.isEmpty()) {
                            js.append("try{var st3=document.createElement('style');"
                                    + "st3.textContent=")
                                    .append(JSONObject.quote(hidden
                                            + "{display:none!important}"))
                                    .append(";document.head.appendChild(st3);}catch(e){}");
                        }
                    }
                    if (prefs.getBoolean("forceDark", false)) {
                        String darkCss;
                        if ("invert".equals(prefs.getString("darkModeStyle", "smart"))) {
                            darkCss = "html{filter:invert(1) hue-rotate(180deg)"
                                    + " !important;background:#111!important}"
                                    + "img,video,canvas,picture{filter:invert(1)"
                                    + " hue-rotate(180deg)!important}";
                        } else {
                            darkCss = "html{color-scheme:dark!important}"
                                    + "html,body{background-color:#121212!important;"
                                    + "color:#e5e7eb!important}"
                                    + "div,section,article,main,header,footer,nav,aside,"
                                    + "li,ul,ol,table,tr,td,th,form,fieldset,figure,"
                                    + "blockquote,pre,code,p,span,h1,h2,h3,h4,h5,h6,"
                                    + "label,strong,em,small{"
                                    + "background-color:transparent!important;"
                                    + "color:inherit!important;border-color:#374151!important}"
                                    + "a{color:#8ab4f8!important}"
                                    + "input,textarea,select,button{"
                                    + "background-color:#1f2937!important;"
                                    + "color:#e5e7eb!important;"
                                    + "border-color:#4b5563!important}"
                                    + "img,video{opacity:.92}";
                        }
                        js.append("try{var dk=document.createElement('style');"
                                + "dk.textContent=")
                                .append(JSONObject.quote(darkCss))
                                .append(";document.head.appendChild(dk);}catch(e){}");
                    }
                    view.evaluateJavascript(js.toString(), null);
                    if (prefs.getBoolean("allowCustomJs", false)
                            && customJs != null && !customJs.isEmpty()) {
                        view.evaluateJavascript(customJs, null);
                    }
                    injectExtensions(view, url, false);
                    if (prefs.getBoolean("autoPaging", true)) {
                        view.evaluateJavascript(AUTO_PAGING_JS, null);
                    }
                }
                if (view == currentWeb()) updateChrome();
                if (!prefs.getBoolean("privateMode", false)
                        && url != null && (url.startsWith("http://") || url.startsWith("https://"))) {
                    addEntry("history", view.getTitle(), url, 100);
                }
                refreshTabStrip();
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
                refreshTabStrip();
            }
            @Override public void onReceivedIcon(WebView view, Bitmap icon) {
                if (icon != null) favicons.put(view, icon);
                refreshTabStrip();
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
                if (prefs.getBoolean("autoDenyPerms", true)) { request.deny(); return; }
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
                if (prefs.getBoolean("autoDenyPerms", true)) {
                    cb.invoke(origin, false, false);
                    return;
                }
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
        if (show) {
            if (tabs.size() > 1 && current >= 0 && current < tabs.size() - 1) {
                tabBackStack.add(tabs.get(current));
            }
            showTab(tabs.size() - 1);
        }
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
        boolean labels = prefs.getBoolean("buttonLabels", true);
        backBtn.setText(labels ? "戻る" : "");
        forwardBtn.setText(labels ? "進む" : "");
        reloadBtn.setText("");
        tabBtn.setText(labels ? tabs.size() + " タブ" : String.valueOf(tabs.size()));
        menuBtn.setText(labels ? "メニュー" : "");
        homeBtn.setText(labels ? "ホーム" : "");
        shieldBtn.setText(String.valueOf(blockedCount.get()));
        shieldBtn.setTextSize(14);
        int ts = labels ? 12 : 15;
        backBtn.setTextSize(ts); forwardBtn.setTextSize(ts);
        homeBtn.setTextSize(ts);
        tabBtn.setTextSize(ts); menuBtn.setTextSize(ts);
        refreshIcons();
        backBtn.setAlpha(web.canGoBack() ? 1f : 0.35f);
        forwardBtn.setAlpha(web.canGoForward() ? 1f : 0.35f);
        refreshTabStrip();
        String url = web.getUrl();
        fullUrl = url == null ? "" : url;
        if (storeInstallBtn != null) {
            boolean storePage = fullUrl.contains("chromewebstore.google.com/detail/");
            storeInstallBtn.setVisibility(storePage ? View.VISIBLE : View.GONE);
        }
        if (!address.hasFocus()) {
            if (url == null || HOME.equals(url)) {
                address.setText("");
            } else {
                Uri uri = Uri.parse(url);
                String host = uri.getHost();
                String lock = "";
                address.setText(host == null ? url : lock + host);
            }
        }
    }

    private void loadInput(String input) {
        if (input == null) return;
        String q = input.trim();
        if (q.isEmpty()) return;
        if (q.contains(".user.js")) {
            String u = q.startsWith("http") ? q : "https://" + q;
            promptInstallExtension(u);
            return;
        }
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

    private List<String[]> homeShortcuts() {
        String saved = prefs.getString("homeShortcuts", "");
        if (saved != null && !saved.isEmpty()) {
            List<String[]> list = new ArrayList<>();
            try {
                JSONArray arr = new JSONArray(saved);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null) {
                        list.add(new String[]{o.optString("name"),
                                o.optString("url")});
                    }
                }
                if (!list.isEmpty()) return list;
            } catch (Exception ignored) { }
        }
        return shortcuts;
    }

    private void saveHomeShortcuts(List<String[]> list) {
        JSONArray arr = new JSONArray();
        for (String[] sc : list) {
            JSONObject o = new JSONObject();
            try {
                o.put("name", sc[0]);
                o.put("url", sc[1]);
            } catch (Exception ignored) { }
            arr.put(o);
        }
        prefs.edit().putString("homeShortcuts", arr.toString()).apply();
    }

    private void loadHome(WebView web) {
        StringBuilder links = new StringBuilder();
        List<String[]> scList = homeShortcuts();
        for (int i = 0; i < scList.size(); i++) {
            String[] sc = scList.get(i);
            String initial = sc[0].isEmpty() ? "?"
                    : sc[0].substring(0, 1).toUpperCase();
            links.append("<div class='tile'>");
            if (homeEditMode) {
                links.append("<button class='del' onclick='HomeBridge")
                        .append(".deleteShortcut(").append(i)
                        .append(")'>✕</button>");
                links.append("<button class='mv mvL' onclick='HomeBridge")
                        .append(".moveShortcut(").append(i)
                        .append(",-1)'>◀</button>");
                links.append("<button class='mv mvR' onclick='HomeBridge")
                        .append(".moveShortcut(").append(i)
                        .append(",1)'>▶</button>");
            }
            String host = Uri.parse(sc[1]).getHost();
            String fav = host == null ? "" : "https://" + host + "/favicon.ico";
            links.append("<a href='")
                    .append(homeEditMode ? "#" : sc[1].replace("'", "%27"))
                    .append("'>")
                    .append("<span class='ico'>")
                    .append(initial.replace("<", "&lt;"));
            if (!fav.isEmpty()) {
                links.append("<img class='fav' src='").append(fav)
                        .append("' onerror='this.remove()'>");
            }
            links.append("</span><span class='nm'>")
                    .append(sc[0].replace("<", "&lt;"))
                    .append("</span></a></div>");
        }
        if (homeEditMode) {
            links.append("<div class='tile'><a href='#' ")
                    .append("onclick='HomeBridge.addShortcut();return false'>")
                    .append("<span class='ico'>＋</span>")
                    .append("<span class='nm'>追加</span></a></div>");
        }
        String html = "<!doctype html><html lang='ja'><head><meta name='viewport' "
                + "content='width=device-width,initial-scale=1'><style>"
                + "body{margin:0;background:"
                + prefs.getString("homeBg", "#111827")
                + ";color:#fff;font-family:sans-serif;padding:48px 22px}"
                + "h1{font-size:28px;margin:0 0 6px}p{color:#9ca3af;margin:0 0 28px}"
                + "form{display:flex;gap:8px}input{flex:1;min-width:0;padding:16px;border:0;border-radius:28px;font-size:17px}"
                + "button{padding:0 20px;border:0;border-radius:28px;background:#38bdf8;font-size:16px}"
                + ".grid{display:grid;grid-template-columns:repeat("
                + prefs.getInt("homeColumns", isTablet ? 4 : 3)
                + ",1fr);gap:14px;margin-top:26px}"
                + "a{display:flex;flex-direction:column;align-items:center;gap:10px;"
                + "padding:20px 8px;background:rgba(31,41,55,.85);color:#fff;"
                + "text-decoration:none;border-radius:20px;font-size:15px}"
                + ".ico{display:flex;align-items:center;justify-content:center;"
                + "width:52px;height:52px;border-radius:50%;background:#374151;"
                + "font-size:24px;font-weight:bold}"
                + ".nm{max-width:100%;overflow:hidden;text-overflow:ellipsis;"
                + "white-space:nowrap}"
                + "#clock{font-size:44px;font-weight:bold;margin:0 0 4px}"
                + ".tile{position:relative}"
                + ".ico{position:relative;overflow:hidden}"
                + ".fav{position:absolute;inset:0;width:100%;height:100%;"
                + "object-fit:contain;background:#fff;border-radius:50%}"
                + ".mv{position:absolute;bottom:-6px;z-index:2;width:32px;"
                + "height:32px;border:0;border-radius:50%;background:#374151;"
                + "color:#fff;font-size:13px;padding:0}"
                + ".mvL{left:-4px}.mvR{right:-4px}"
                + ".del{position:absolute;top:-8px;right:-4px;z-index:2;"
                + "width:34px;height:34px;border:0;border-radius:50%;"
                + "background:#dc2626;color:#fff;font-size:16px;padding:0}"
                + ".editbar{display:flex;flex-wrap:wrap;gap:8px;margin:24px 0}"
                + ".editbar button{flex:1 1 30%;padding:14px 6px;border:0;"
                + "border-radius:14px;background:#1f2937;color:#fff;font-size:15px}"
                + ".customize{display:block;width:100%;margin-top:28px;"
                + "padding:16px;border:0;border-radius:16px;background:#1f2937;"
                + "color:#fff;font-size:16px}"
                + ".stats{display:flex;gap:12px;margin:22px 0}"
                + ".stat{flex:1;background:#1f2937;border-radius:18px;padding:16px;text-align:center}"
                + ".stat b{display:block;font-size:26px;color:#fb923c}"
                + ".stat span{color:#9ca3af;font-size:13px}"
                + "</style></head><body>"
                + (prefs.getBoolean("homeClock", true)
                        ? "<div id='clock'></div>"
                                + "<script>function tick(){var d=new Date();"
                                + "document.getElementById('clock').textContent="
                                + "d.getHours()+':'+String(d.getMinutes())"
                                + ".padStart(2,'0')}tick();setInterval(tick,10000)"
                                + "</script>"
                        : "")
                + "<h1>"
                + prefs.getString("homeTitle", "片手ブラウザ")
                        .replace("<", "&lt;")
                + "</h1><p>操作は全部、下にあります。</p>"
                + (prefs.getBoolean("homeStats", true)
                        ? "<div class='stats'><div class='stat'><b>"
                                + blockedCount.get()
                                + "</b><span>ブロックした追跡・広告</span></div>"
                                + "<div class='stat'><b>" + filterHosts.size()
                                + "</b><span>フィルタドメイン</span></div></div>"
                        : "")
                + (prefs.getBoolean("homeSearch", true)
                        ? "<form action='https://duckduckgo.com/'>"
                                + "<input name='q' placeholder='検索'>"
                                + "<button>検索</button></form>"
                        : "")
                + "<div class='grid'>"
                + links.toString()
                + "</div>"
                + (homeEditMode
                        ? "<div class='editbar'>"
                                + "<button onclick='HomeBridge.cycleBg()'>背景色</button>"
                                + "<button onclick='HomeBridge.cycleColumns()'>列数</button>"
                                + "<button onclick='HomeBridge.toggleClock()'>時計</button>"
                                + "<button onclick='HomeBridge.toggleStats()'>統計</button>"
                                + "<button onclick='HomeBridge.toggleSearch()'>検索バー</button>"
                                + "<button onclick='HomeBridge.editTitle()'>タイトル</button>"
                                + "</div>"
                                + "<button class='customize' "
                                + "onclick='HomeBridge.setEditMode(false)'>完了</button>"
                        : "<button class='customize' "
                                + "onclick='HomeBridge.setEditMode(true)'>"
                                + "ホームをカスタマイズ</button>")
                + "</body></html>";
        web.loadDataWithBaseURL(HOME, html, "text/html", "UTF-8", HOME);
    }

    private void showTabs() {
        int[] colors = themeColors();
        ListView list = new ListView(this);
        list.setBackgroundColor(colors[0]);
        list.setDividerHeight(dp(1));
        final AlertDialog[] holder = new AlertDialog[1];
        ArrayAdapter<Integer> adapter = new ArrayAdapter<Integer>(this, 0,
                java.util.stream.IntStream.range(0, tabs.size())
                        .boxed().toArray(Integer[]::new)) {
            @Override public View getView(int pos, View convert, ViewGroup parent) {
                LinearLayout row = new LinearLayout(MainActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(14), dp(10), dp(6), dp(10));
                row.setMinimumHeight(dp(72));
                if (pos == current) {
                    row.setBackgroundColor(Color.argb(60, 37, 99, 235));
                }
                ImageView fav = new ImageView(MainActivity.this);
                Bitmap icon = favicons.get(tabs.get(pos));
                if (icon != null) {
                    fav.setImageBitmap(icon);
                } else {
                    fav.setImageDrawable(iconDrawable("globe", colors[3], 24));
                }
                row.addView(fav, new LinearLayout.LayoutParams(dp(30), dp(30)));

                LinearLayout texts = new LinearLayout(MainActivity.this);
                texts.setOrientation(LinearLayout.VERTICAL);
                texts.setPadding(dp(12), 0, dp(6), 0);
                String url = tabs.get(pos).getUrl();
                TextView title = new TextView(MainActivity.this);
                String t = tabs.get(pos).getTitle();
                if (t == null || t.isEmpty() || HOME.equals(url)) {
                    t = HOME.equals(url) ? "ホーム" : "新しいタブ";
                }
                title.setText(t);
                title.setTextSize(16);
                title.setTextColor(colors[2]);
                title.setMaxLines(2);
                title.setEllipsize(android.text.TextUtils.TruncateAt.END);
                texts.addView(title);
                TextView domain = new TextView(MainActivity.this);
                String host = url == null || HOME.equals(url) ? "ホーム"
                        : Uri.parse(url).getHost();
                domain.setText(host == null ? "" : host);
                domain.setTextSize(12);
                domain.setTextColor(colors[3]);
                domain.setSingleLine(true);
                domain.setEllipsize(android.text.TextUtils.TruncateAt.END);
                texts.addView(domain);
                row.addView(texts, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView close = new TextView(MainActivity.this);
                close.setText("✕");
                close.setTextSize(18);
                close.setTextColor(colors[3]);
                close.setPadding(dp(14), dp(12), dp(14), dp(12));
                close.setOnClickListener(v -> {
                    closeTab(pos);
                    if (holder[0] != null) holder[0].dismiss();
                    showTabs();
                });
                row.addView(close);
                return row;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, pos, id) -> {
            showTab(pos);
            if (holder[0] != null) holder[0].dismiss();
        });
        holder[0] = new AlertDialog.Builder(this)
                .setTitle("タブ（" + tabs.size() + "）")
                .setView(list)
                .setPositiveButton("新しいタブ", (d, w) -> newTab(HOME, true))
                .setNeutralButton("タブを復元", (d, w) -> restoreClosedTab())
                .setNegativeButton("キャンセル", null)
                .show();
        bottomize(holder[0]);
    }

    private void showMenu() {
        String[] items = {
                "新しいタブ",
                "閉じたタブを復元",
                "ブックマークに追加",
                "ブックマーク",
                "履歴",
                "インポート",
                "エクスポート",
                lowered ? "画面を元に戻す" : "画面を下げる",
                leftHanded ? "右手用配置にする" : "左手用配置にする",
                desktopMode ? "スマホ表示に戻す" : "PC表示にする",
                "ページ内検索",
                "リーダーモード",
                prefs.getBoolean("forceDark", false)
                        ? "全ページダーク: ON" : "全ページダーク: OFF",
                "UI設定",
                "フィルタリスト更新",
                "要素をブロック",
                "拡張機能",
                "文字サイズ",
                "検索エンジン",
                prefs.getBoolean("adblock", true) ? "広告ブロック: ON" : "広告ブロック: OFF",
                "プライバシー設定",
                "プライバシー状態",
                "データを削除",
                "URLをコピー",
                "共有",
                "既定ブラウザ",
                "アップデート確認",
                "更新設定URL",
                "バージョン情報",
                "ホーム",
                "ホームカスタマイズ"
        };
        String[] menuIcons = {
                "plus-lg", "arrow-counterclockwise", "bookmark-plus", "bookmarks",
                "clock-history", "download", "upload", "chevron-bar-down",
                "arrow-left-right", "display", "search", "book", "moon", "palette",
                "shield-check", "slash-circle", "puzzle", "type", "globe",
                "shield-slash", "lock", "activity", "trash", "clipboard", "share",
                "window", "arrow-repeat", "gear", "info-circle", "house",
                "palette"};
        GridView grid = new GridView(this);
        grid.setNumColumns(3);
        grid.setPadding(dp(12), dp(12), dp(12), dp(12));
        grid.setVerticalSpacing(dp(8));
        grid.setHorizontalSpacing(dp(8));
        int[] colors = themeColors();
        grid.setBackgroundColor(colors[0]);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, 0, items) {
            @Override public View getView(int pos, View convert, ViewGroup parent) {
                TextView tv = convert instanceof TextView ? (TextView) convert
                        : new TextView(MainActivity.this);
                tv.setText(items[pos]);
                if (pos < menuIcons.length) {
                    tv.setCompoundDrawables(null,
                            iconDrawable(menuIcons[pos], colors[2], 26), null, null);
                    tv.setCompoundDrawablePadding(dp(8));
                }
                tv.setTextColor(colors[2]);
                tv.setTextSize(12);
                tv.setGravity(Gravity.CENTER);
                tv.setMaxLines(2);
                tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
                tv.setPadding(dp(4), dp(10), dp(4), dp(10));
                tv.setLayoutParams(new GridView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(92)));
                GradientDrawable cell = new GradientDrawable();
                cell.setColor(colors[1]);
                cell.setCornerRadius(dp(16));
                tv.setBackground(cell);
                return tv;
            }
        };
        grid.setAdapter(adapter);
        final AlertDialog[] holder = new AlertDialog[1];
        grid.setOnItemClickListener((parent, view, pos, id) -> {
            if (holder[0] != null) holder[0].dismiss();
            handleMenu(pos);
        });
        holder[0] = new AlertDialog.Builder(this)
                .setTitle("メニュー")
                .setView(grid)
                .show();
        Window mw = holder[0].getWindow();
        if (mw != null) {
            mw.setGravity(Gravity.BOTTOM
                    | (leftHanded ? Gravity.LEFT : Gravity.RIGHT));
            int screenW = getResources().getDisplayMetrics().widthPixels;
            int menuW = Math.min(dp(430), (int) (screenW * 0.92));
            mw.setLayout(menuW, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private void handleMenu(int which) {
        switch (which) {
            case 0: newTab(HOME, true); break;
            case 1: restoreClosedTab(); break;
            case 2: addBookmark(); break;
            case 3: showList("ブックマーク", loadEntries("bookmarks")); break;
            case 4: showList("履歴", loadEntries("history")); break;
            case 5: showImportHelp(); break;
            case 6: exportBookmarks(); break;
            case 7: toggleLowered(); break;
            case 8:
                leftHanded = !leftHanded;
                prefs.edit().putBoolean("leftHanded", leftHanded).apply();
                applyHandedness();
                refreshTabStrip();
                break;
            case 9: toggleDesktop(); break;
            case 10: findInPage(); break;
            case 11: openReader(); break;
            case 12: {
                boolean on = !prefs.getBoolean("forceDark", false);
                prefs.edit().putBoolean("forceDark", on).apply();
                Toast.makeText(this, "全ページダーク " + (on ? "ON" : "OFF"),
                        Toast.LENGTH_SHORT).show();
                currentWeb().reload();
                break;
            }
            case 13: showUiSettings(); break;
            case 14: updateFilterLists(true); break;
            case 15: showElementBlockMenu(); break;
            case 16: showExtensions(); break;
            case 17: chooseTextZoom(); break;
            case 18: chooseSearchEngine(); break;
            case 19: {
                boolean on = !prefs.getBoolean("adblock", true);
                prefs.edit().putBoolean("adblock", on).apply();
                Toast.makeText(this, "広告・トラッキングブロック " + (on ? "ON" : "OFF"),
                        Toast.LENGTH_SHORT).show();
                currentWeb().reload();
                break;
            }
            case 20: showPrivacySettings(); break;
            case 21: showPrivacyStatus(); break;
            case 22: showDeleteData(); break;
            case 23: copyText(currentWeb().getUrl()); break;
            case 24: sharePage(); break;
            case 25: setDefaultBrowser(); break;
            case 26: checkUpdate(true); break;
            case 27: showUpdateSettings(); break;
            case 28: showVersion(); break;
            case 29: loadHome(currentWeb()); break;
            case 30: showHomeCustomize(); break;
        }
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
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setItems(items, (d, which) -> currentWeb().loadUrl(entries.get(which)[1]))
                .setNegativeButton("閉じる", null)
                .show();
        bottomize(dialog);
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
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) "
                + "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 "
                + "Mobile Safari/537.36 OneHandBrowser/" + VERSION_NAME);
        conn.setInstanceFollowRedirects(true);
        int code = conn.getResponseCode();
        if (code < 200 || code >= 300) {
            throw new java.io.IOException("HTTP " + code);
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
        }
        return sb.toString();
    }

    private void fetchRemoteConfig(boolean manual) {
        if (!manual && !prefs.getBoolean("remoteConfig", true)) return;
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
        if (prefs.getBoolean("autoUpdate", true)
                && System.currentTimeMillis() - last > 60L * 60 * 1000) checkUpdate(false);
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
                String fetchUrl = url.trim()
                        + (url.contains("?") ? "&" : "?")
                        + "t=" + System.currentTimeMillis();
                JSONObject o = new JSONObject(fetchText(fetchUrl));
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
                        "アップデート確認に失敗しました: " + e.getMessage(),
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


    private void bottomize(AlertDialog dialog) {
        Window w = dialog.getWindow();
        if (w != null) {
            w.setGravity(Gravity.BOTTOM
                    | (leftHanded ? Gravity.LEFT : Gravity.RIGHT));
            int screenW = getResources().getDisplayMetrics().widthPixels;
            int width = Math.min(dp(560), (int) (screenW * 0.94));
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private boolean isLocalHost(String host) {
        if (host == null) return false;
        return host.equals("localhost") || host.startsWith("192.168.")
                || host.startsWith("10.") || host.endsWith(".local")
                || host.matches("^172\\.(1[6-9]|2\\d|3[01])\\..*");
    }

    private String stripTrackingParams(String url) {
        try {
            Uri uri = Uri.parse(url);
            if (uri.getQuery() == null) return url;
            Uri.Builder b = uri.buildUpon().clearQuery();
            boolean changed = false;
            for (String name : uri.getQueryParameterNames()) {
                String low = name.toLowerCase();
                if (low.startsWith("utm_") || low.equals("gclid") || low.equals("fbclid")
                        || low.equals("msclkid") || low.equals("mc_eid")
                        || low.equals("igshid") || low.equals("_ga")
                        || low.equals("yclid") || low.equals("dclid")) {
                    changed = true;
                    continue;
                }
                for (String v : uri.getQueryParameters(name)) b.appendQueryParameter(name, v);
            }
            return changed ? b.build().toString() : url;
        } catch (Exception e) {
            return url;
        }
    }

    private void refreshTabStrip() {
        if (tabStrip == null) return;
        boolean show = isTablet && prefs.getBoolean("showTabStrip", true);
        tabStripScroll.setVisibility(show ? View.VISIBLE : View.GONE);
        if (!show) return;
        tabStrip.removeAllViews();
        Button plus = new Button(this);
        plus.setText("");
        plus.setCompoundDrawables(iconDrawable("plus-lg", Color.WHITE, 22),
                null, null, null);
        plus.setTextSize(20);
        plus.setOnClickListener(v -> newTab(HOME, true));
        if (leftHanded) {
            tabStrip.addView(plus, new LinearLayout.LayoutParams(dp(42), dp(42)));
        }
        int chipWidth = dp(180);
        for (int i = 0; i < tabs.size(); i++) {
            final int index = i;
            String title = tabs.get(i).getTitle();
            if (title == null || title.isEmpty()) {
                String u = tabs.get(i).getUrl();
                title = u == null || HOME.equals(u) ? "新しいタブ" : u;
            }
            LinearLayout chip = new LinearLayout(this);
            chip.setOrientation(LinearLayout.HORIZONTAL);
            chip.setGravity(Gravity.CENTER_VERTICAL);
            chip.setPadding(dp(10), dp(6), dp(4), dp(6));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(i == current ? Color.rgb(37, 99, 235) : Color.rgb(31, 41, 55));
            bg.setCornerRadius(dp(14));
            chip.setBackground(bg);
            ImageView fav = new ImageView(this);
            Bitmap icon = favicons.get(tabs.get(i));
            if (icon != null) {
                fav.setImageBitmap(icon);
            } else {
                fav.setImageDrawable(iconDrawable("globe",
                        Color.rgb(209, 213, 219), 18));
            }
            chip.addView(fav, new LinearLayout.LayoutParams(dp(20), dp(20)));
            TextView label = new TextView(this);
            label.setText(title);
            label.setTextSize(13);
            label.setSingleLine(false);
            label.setMaxLines(2);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            label.setTextColor(i == current ? Color.WHITE
                    : Color.rgb(209, 213, 219));
            label.setPadding(dp(8), 0, dp(4), 0);
            chip.addView(label, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView close = new TextView(this);
            close.setText("✕");
            close.setTextSize(15);
            close.setTextColor(Color.rgb(209, 213, 219));
            close.setPadding(dp(8), dp(6), dp(8), dp(6));
            close.setOnClickListener(v -> closeTab(index));
            chip.addView(close);
            chip.setOnClickListener(v -> showTab(index));
            chip.setOnLongClickListener(v -> { closeTab(index); return true; });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    chipWidth, dp(48));
            lp.setMargins(dp(3), 0, dp(3), 0);
            tabStrip.addView(chip, lp);
        }
        if (!leftHanded) {
            tabStrip.addView(plus, new LinearLayout.LayoutParams(dp(42), dp(42)));
        }
    }

    // ---------- privacy ----------

    private void showPrivacySettings() {
        final String[][] defs = {
                {"adblock", "広告・トラッキング防止", "1"},
                {"block3p", "サードパーティCookieを遮断", "1"},
                {"stripParams", "URLの追跡パラメータを除去", "1"},
                {"httpsOnly", "HTTPS優先（ローカルIP除く）", "1"},
                {"privateMode", "履歴を保存しない", "0"},
                {"clearOnExit", "終了時にCookie・キャッシュ削除", "0"},
                {"autoDenyPerms", "カメラ・マイク・位置情報を自動拒否", "1"},
                {"disableWebRtc", "WebRTC無効化（IP漏れ防止）", "1"},
                {"remoteConfig", "リモート設定(config.json)を取得", "1"},
                {"allowCustomJs", "リモートのカスタムJSを実行", "0"},
                {"autoUpdate", "アップデートを自動確認", "1"},
                {"safeBrowsing", "セーフブラウジング（Google照会あり）", "0"},
                {"block3pScripts", "外部スクリプト/フレームを遮断（強力）", "0"},
                {"filterAutoUpdate", "フィルタリストを自動更新", "1"},
        };
        String[] labels = new String[defs.length];
        for (int i = 0; i < defs.length; i++) {
            boolean on = prefs.getBoolean(defs[i][0], defs[i][2].equals("1"));
            labels[i] = (on ? "● " : "○ ") + defs[i][1];
        }
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("プライバシー設定（タップで切替）")
                .setItems(labels, (d, which) -> {
                    String key = defs[which][0];
                    boolean on = !prefs.getBoolean(key, defs[which][2].equals("1"));
                    prefs.edit().putBoolean(key, on).apply();
                    if (key.equals("block3p")) {
                        for (WebView w : tabs) {
                            CookieManager.getInstance()
                                    .setAcceptThirdPartyCookies(w, !on);
                        }
                    }
                    if (key.equals("safeBrowsing")) {
                        for (WebView w : tabs) w.getSettings().setSafeBrowsingEnabled(on);
                    }
                    showPrivacySettings();
                })
                .setNegativeButton("閉じる", null)
                .show();
        bottomize(dialog);
    }

    private void showPrivacyStatus() {
        String msg = "このアプリ自体は、閲覧データをどこにも送信しません。\n\n"
                + "・履歴・ブックマーク・タブ: この端末内だけに保存\n"
                + "・解析SDK・広告SDK: なし\n"
                + "・通信先: 閲覧するサイト自体と、更新確認/リモート設定の"
                + "GitHub（IPアドレスとアクセス時刻はGitHub側に見えます。"
                + "閲覧内容は送りません）\n"
                + "・検索エンジン既定: DuckDuckGo\n"
                + "・今回ブロックした広告・計測リクエスト: " + blockedCount.get() + "件\n\n"
                + "注意: ログインしたサイト自体は、そのサイトにあなたの操作が見えます。"
                + "完全な匿名化にはVPNやTorが別途必要です。";
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("プライバシー状態")
                .setMessage(msg)
                .setPositiveButton("プライバシー設定", (d, w) -> showPrivacySettings())
                .setNegativeButton("閉じる", null)
                .show();
        bottomize(dialog);
    }

    private void showDeleteData() {
        String[] items = {"履歴を削除", "Cookie・キャッシュを削除",
                "履歴＋Cookie・キャッシュを削除", "ブックマークを全削除"};
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("データを削除")
                .setItems(items, (d, which) -> {
                    new AlertDialog.Builder(this)
                            .setTitle("確認")
                            .setMessage(items[which] + "しますか？")
                            .setNegativeButton("キャンセル", null)
                            .setPositiveButton("削除", (d2, w2) -> {
                                if (which == 0 || which == 2) {
                                    prefs.edit().remove("history").apply();
                                    refreshSuggestions();
                                }
                                if (which == 1 || which == 2) clearBrowsingData();
                                if (which == 3) {
                                    prefs.edit().remove("bookmarks").apply();
                                    refreshSuggestions();
                                }
                                Toast.makeText(this, "削除しました",
                                        Toast.LENGTH_SHORT).show();
                            })
                            .show();
                })
                .setNegativeButton("キャンセル", null)
                .show();
        bottomize(dialog);
    }

    private void clearBrowsingData() {
        CookieManager.getInstance().removeAllCookies(null);
        CookieManager.getInstance().flush();
        WebStorage.getInstance().deleteAllData();
        for (WebView w : tabs) {
            w.clearCache(true);
            w.clearFormData();
        }
    }

    // ---------- bookmark import / export ----------

    private void showImportHelp() {
        String msg = "FirefoxやChromeからエクスポートしたブックマークファイル"
                + "（HTML形式 / FirefoxのJSON形式）を読み込みます。\n\n"
                + "Firefox（PC）: ブックマーク管理（Ctrl+Shift+O）→"
                + "インポートとバックアップ → HTMLにエクスポート\n"
                + "Chrome（PC）: ブックマークマネージャ → ︙ → ブックマークをエクスポート\n\n"
                + "既存のブックマークと統合され、重複は自動で除かれます。";
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("ブックマークをインポート")
                .setMessage(msg)
                .setNegativeButton("キャンセル", null)
                .setPositiveButton("ファイルを選ぶ", (d, w) -> {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("*/*");
                    i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                            "text/html", "application/json", "text/plain", "*/*"});
                    try {
                        startActivityForResult(i, REQ_IMPORT);
                    } catch (Exception e) {
                        Intent fallback = new Intent(Intent.ACTION_GET_CONTENT);
                        fallback.setType("*/*");
                        fallback.addCategory(Intent.CATEGORY_OPENABLE);
                        startActivityForResult(
                                Intent.createChooser(fallback, "ブックマークファイル"),
                                REQ_IMPORT);
                    }
                })
                .setNeutralButton("URLから取得", (d, w) -> {
                    EditText input = new EditText(this);
                    input.setHint("https://…/bookmarks.html");
                    AlertDialog inputDialog = new AlertDialog.Builder(this)
                            .setTitle("URLからインポート")
                            .setMessage("NASやクラウドに置いたブックマークファイルのURL")
                            .setView(input)
                            .setPositiveButton("取得", (dd, ww) -> {
                                String u = input.getText().toString().trim();
                                if (!u.isEmpty()) importBookmarksFromUrl(u);
                            })
                            .setNegativeButton("キャンセル", null)
                            .show();
                    bottomize(inputDialog);
                })
                .show();
        bottomize(dialog);
    }

    private void importBookmarksFromUrl(String url) {
        Toast.makeText(this, "取得中…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                String text = fetchText(url);
                File tmp = new File(getCacheDir(), "import_bookmarks.tmp");
                try (FileOutputStream fos = new FileOutputStream(tmp)) {
                    fos.write(text.getBytes("UTF-8"));
                }
                runOnUiThread(() -> importBookmarks(Uri.fromFile(tmp)));
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        "取得できませんでした: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void exportBookmarks() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("text/html");
        i.putExtra(Intent.EXTRA_TITLE, "bookmarks.html");
        startActivityForResult(i, REQ_EXPORT);
    }

    private String readText(Uri uri) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (InputStream in = getContentResolver().openInputStream(uri);
             BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"))) {
            char[] buf = new char[8192];
            int n;
            while ((n = r.read(buf)) != -1) {
                sb.append(buf, 0, n);
                if (sb.length() > 10 * 1024 * 1024) break;
            }
        }
        return sb.toString();
    }

    private void importBookmarks(Uri uri) {
        new Thread(() -> {
            try {
                String text = readText(uri);
                List<String[]> found = new ArrayList<>();
                String trimmed = text.trim();
                if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
                    collectJsonBookmarks(new org.json.JSONTokener(trimmed).nextValue(), found);
                } else {
                    Pattern p = Pattern.compile(
                            "(?is)<a\\s+[^>]*href\\s*=\\s*[\"']([^\"']+)[\"'][^>]*>(.*?)</a>");
                    Matcher m = p.matcher(text);
                    while (m.find()) {
                        String url = unescapeHtml(m.group(1).trim());
                        String title = unescapeHtml(
                                m.group(2).replaceAll("(?is)<[^>]+>", "").trim());
                        if (url.startsWith("http://") || url.startsWith("https://")) {
                            found.add(new String[]{title.isEmpty() ? url : title, url});
                        }
                    }
                }
                runOnUiThread(() -> {
                    List<String[]> entries = loadEntries("bookmarks");
                    Set<String> seen = new HashSet<>();
                    for (String[] e : entries) seen.add(e[1]);
                    int added = 0;
                    for (String[] f : found) {
                        if (seen.add(f[1])) { entries.add(f); added++; }
                    }
                    while (entries.size() > 2000) entries.remove(entries.size() - 1);
                    StringBuilder sb = new StringBuilder();
                    for (String[] e : entries) {
                        sb.append(e[0].replace("\n", " ").replace("\t", " "))
                                .append('\t').append(e[1]).append('\n');
                    }
                    prefs.edit().putString("bookmarks", sb.toString()).apply();
                    refreshSuggestions();
                    Toast.makeText(this,
                            "インポート完了: " + added + "件追加（合計"
                                    + entries.size() + "件）",
                            Toast.LENGTH_LONG).show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        "読み込めませんでした。HTML/JSON形式か確認してください",
                        Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void collectJsonBookmarks(Object node, List<String[]> out) {
        if (node instanceof JSONObject) {
            JSONObject o = (JSONObject) node;
            String uri = o.optString("uri", "");
            if (uri.startsWith("http://") || uri.startsWith("https://")) {
                String title = o.optString("title", uri);
                out.add(new String[]{title.isEmpty() ? uri : title, uri});
            }
            JSONArray children = o.optJSONArray("children");
            if (children != null) {
                for (int i = 0; i < children.length(); i++) {
                    collectJsonBookmarks(children.opt(i), out);
                }
            }
        } else if (node instanceof JSONArray) {
            JSONArray a = (JSONArray) node;
            for (int i = 0; i < a.length(); i++) collectJsonBookmarks(a.opt(i), out);
        }
    }

    private String unescapeHtml(String s) {
        return s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'");
    }

    private void writeExport(Uri uri) {
        new Thread(() -> {
            try {
                StringBuilder sb = new StringBuilder();
                sb.append("<!DOCTYPE NETSCAPE-Bookmark-file-1>\n"
                        + "<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">\n"
                        + "<TITLE>Bookmarks</TITLE>\n<H1>Bookmarks</H1>\n<DL><p>\n");
                for (String[] e : loadEntries("bookmarks")) {
                    sb.append("<DT><A HREF=\"").append(e[1].replace("\"", "%22"))
                            .append("\">").append(e[0].replace("<", "&lt;"))
                            .append("</A>\n");
                }
                sb.append("</DL><p>\n");
                try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                    out.write(sb.toString().getBytes("UTF-8"));
                }
                runOnUiThread(() -> Toast.makeText(this,
                        "エクスポートしました", Toast.LENGTH_SHORT).show());
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        "エクスポートに失敗しました", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }


    // ---------- theme / UI ----------

    private int[] themeColors() {
        String theme = prefs.getString("uiTheme", "dark");
        if ("light".equals(theme)) {
            return new int[]{Color.rgb(243, 244, 246), Color.WHITE,
                    Color.rgb(17, 24, 39), Color.rgb(107, 114, 128)};
        }
        if ("sepia".equals(theme)) {
            return new int[]{Color.rgb(244, 236, 216), Color.rgb(237, 224, 196),
                    Color.rgb(67, 52, 34), Color.rgb(140, 120, 95)};
        }
        return new int[]{Color.rgb(17, 24, 39), Color.rgb(31, 41, 55),
                Color.WHITE, Color.rgb(156, 163, 175)};
    }

    private void applyTheme() {
        if (rootLayout == null) return;
        int[] c = themeColors();
        rootLayout.setBackgroundColor(c[0]);
        webContainer.setBackgroundColor(c[0]);
        bottomBar.setBackgroundColor(c[0]);
        if (tabStripScroll != null) tabStripScroll.setBackgroundColor(c[0]);
        if (findBar != null) findBar.setBackgroundColor(c[1]);
        if (findInput != null) {
            findInput.setTextColor(c[2]);
            findInput.setHintTextColor(c[3]);
        }
        for (Button b : new Button[]{backBtn, forwardBtn, reloadBtn, tabBtn, menuBtn, homeBtn, shieldBtn}) {
            if (b != null) b.setTextColor(c[2]);
        }
        address.setTextColor(c[2]);
        address.setHintTextColor(c[3]);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(c[1]);
        bg.setCornerRadius(dp(24));
        address.setBackground(bg);
        if (backBtn != null) refreshIcons();
        refreshTabStrip();
    }

    private void showUiSettings() {
        String theme = prefs.getString("uiTheme", "dark");
        String themeName = "light".equals(theme) ? "ライト"
                : "sepia".equals(theme) ? "セピア" : "ダーク";
        String[] items = {
                "テーマ: " + themeName + "（タップで切替）",
                prefs.getBoolean("forceDark", false)
                        ? "全ページダーク: ON" : "全ページダーク: OFF",
                prefs.getBoolean("buttonLabels", true)
                        ? "ボタンラベル: ON" : "ボタンラベル: OFF",
                prefs.getBoolean("showTabStrip", true)
                        ? "下部タブバー: ON" : "下部タブバー: OFF",
                leftHanded ? "配置: 左手用" : "配置: 右手用",
                "文字サイズ",
                "ホーム画面カスタマイズ",
                "smart".equals(prefs.getString("darkModeStyle", "smart"))
                        ? "ダーク方式: スマートCSS" : "ダーク方式: 反転",
                prefs.getBoolean("autoPaging", true)
                        ? "自動ページング（スクロールで次ページ）: ON"
                        : "自動ページング（スクロールで次ページ）: OFF",
        };
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("UI設定")
                .setItems(items, (d, which) -> {
                    switch (which) {
                        case 0: {
                            String next = "dark".equals(theme) ? "light"
                                    : "light".equals(theme) ? "sepia" : "dark";
                            prefs.edit().putString("uiTheme", next).apply();
                            applyTheme();
                            showUiSettings();
                            break;
                        }
                        case 8:
                            prefs.edit().putBoolean("autoPaging",
                                    !prefs.getBoolean("autoPaging", true)).apply();
                            currentWeb().reload();
                            showUiSettings();
                            break;
                        case 1:
                            prefs.edit().putBoolean("forceDark",
                                    !prefs.getBoolean("forceDark", false)).apply();
                            currentWeb().reload();
                            showUiSettings();
                            break;
                        case 2:
                            prefs.edit().putBoolean("buttonLabels",
                                    !prefs.getBoolean("buttonLabels", true)).apply();
                            updateChrome();
                            showUiSettings();
                            break;
                        case 3:
                            prefs.edit().putBoolean("showTabStrip",
                                    !prefs.getBoolean("showTabStrip", true)).apply();
                            refreshTabStrip();
                            showUiSettings();
                            break;
                        case 4:
                            leftHanded = !leftHanded;
                            prefs.edit().putBoolean("leftHanded", leftHanded).apply();
                            applyHandedness();
                            applyTheme();
                            showUiSettings();
                            break;
                        case 5: chooseTextZoom(); break;
                        case 6: showHomeCustomize(); break;
                        case 7: {
                            String cur = prefs.getString("darkModeStyle", "smart");
                            prefs.edit().putString("darkModeStyle",
                                    "smart".equals(cur) ? "invert" : "smart").apply();
                            if (prefs.getBoolean("forceDark", false)) {
                                currentWeb().reload();
                            }
                            showUiSettings();
                            break;
                        }
                    }
                })
                .setNegativeButton("閉じる", null)
                .show();
        bottomize(dialog);
    }

    // ---------- reader mode ----------

    private void openReader() {
        String url = currentWeb().getUrl();
        if (url == null || HOME.equals(url)) {
            Toast.makeText(this, "記事ページで使ってください", Toast.LENGTH_SHORT).show();
            return;
        }
        String script = "(function(){"
                + "var clone=document.cloneNode(true);"
                + "clone.querySelectorAll('script,style,nav,header,footer,aside,form,iframe,"
                + "[class*=\\\"ad\\\"],[id*=\\\"ad\\\"],[class*=\\\"banner\\\"],"
                + "[class*=\\\"sidebar\\\"],[class*=\\\"related\\\"],[class*=\\\"share\\\"]')"
                + ".forEach(function(e){e.remove()});"
                + "var main=clone.querySelector('article')||clone.querySelector('main')"
                + "||clone.querySelector('[role=main]');"
                + "if(!main){var best=null,bestLen=0;"
                + "clone.querySelectorAll('div,section').forEach(function(e){"
                + "var len=(e.innerText||'').length;"
                + "if(len>bestLen){bestLen=len;best=e}});main=best||clone.body;}"
                + "main.querySelectorAll('*').forEach(function(e){"
                + "[...e.attributes].forEach(function(a){"
                + "if(a.name.indexOf('on')===0||a.name==='style')e.removeAttribute(a.name)});});"
                + "return JSON.stringify({title:document.title,html:main.innerHTML});"
                + "})()";
        currentWeb().evaluateJavascript(script, value -> {
            try {
                String json = new org.json.JSONTokener(value).nextValue().toString();
                JSONObject o = new JSONObject(json);
                showReader(url, o.optString("title", ""), o.optString("html", ""));
            } catch (Exception e) {
                Toast.makeText(this, "リーダーモードで抽出できませんでした",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showReader(String url, String title, String bodyHtml) {
        String theme = prefs.getString("uiTheme", "dark");
        String bg = "light".equals(theme) ? "#ffffff"
                : "sepia".equals(theme) ? "#f4ecd8" : "#121212";
        String fg = "dark".equals(theme) ? "#e5e7eb" : "#1f2937";
        String html = "<!doctype html><html lang='ja'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<style id='rs'>body{margin:0;padding:28px 22px 110px;background:" + bg
                + ";color:" + fg + ";font-family:sans-serif;line-height:1.9;font-size:19px}"
                + ".wrap{max-width:760px;margin:0 auto}h1{font-size:28px;line-height:1.4}"
                + "img{max-width:100%;height:auto;border-radius:10px}"
                + "a{color:#38bdf8}pre{overflow-x:auto}table{max-width:100%}"
                + "#bar{position:fixed;left:0;right:0;bottom:0;display:flex;gap:8px;"
                + "padding:12px;background:rgba(17,24,39,.95)}"
                + "#bar button{flex:1;padding:16px 4px;font-size:17px;border:0;"
                + "border-radius:14px;background:#1f2937;color:#fff}</style></head><body>"
                + "<div class='wrap'><h1>" + title.replace("<", "&lt;") + "</h1>"
                + bodyHtml + "</div>"
                + "<div id='bar'>"
                + "<button onclick=\"location.href=" + JSONObject.quote(url) + "\">元に戻る</button>"
                + "<button onclick='fs(-2)'>文字−</button>"
                + "<button onclick='fs(2)'>文字＋</button>"
                + "<button onclick='th()'>テーマ</button></div>"
                + "<script>var size=19,themes=[['#121212','#e5e7eb'],"
                + "['#ffffff','#1f2937'],['#f4ecd8','#433422']],ti="
                + ("dark".equals(theme) ? 0 : "light".equals(theme) ? 1 : 2) + ";"
                + "function fs(d){size=Math.max(14,Math.min(30,size+d));"
                + "document.body.style.fontSize=size+'px'}"
                + "function th(){ti=(ti+1)%3;document.body.style.background=themes[ti][0];"
                + "document.body.style.color=themes[ti][1]}</script>"
                + "</body></html>";
        currentWeb().loadDataWithBaseURL(url, html, "text/html", "UTF-8", url);
        Toast.makeText(this, "リーダーモード", Toast.LENGTH_SHORT).show();
    }

    // ---------- filter lists (Brave/uBlock style) ----------

    private void readLinesInto(File f, List<String> out) throws Exception {
        if (!f.exists()) return;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                new FileInputStream(f), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (!line.trim().isEmpty()) out.add(line.trim());
            }
        }
    }

    private boolean matchesUrlPattern(String url) {
        if (urlPatterns.isEmpty() || url == null) return false;
        String lower = url.toLowerCase();
        for (String pat : urlPatterns) {
            String[] parts = pat.split("\\*");
            boolean ok = true;
            int pos = 0;
            for (String part : parts) {
                if (part.isEmpty()) continue;
                int i = lower.indexOf(part, pos);
                if (i < 0) { ok = false; break; }
                pos = i + part.length();
            }
            if (ok) return true;
        }
        return false;
    }

    private boolean isFilterBlocked(String host) {
        String h = host;
        while (true) {
            if (filterHosts.contains(h)) return true;
            int dot = h.indexOf('.');
            if (dot < 0) return false;
            h = h.substring(dot + 1);
            if (!h.contains(".")) return filterHosts.contains(h);
        }
    }

    private void loadFilterLists() {
        new Thread(() -> {
            try {
                File hf = new File(getFilesDir(), "filter_hosts.txt");
                if (hf.exists()) {
                    try (BufferedReader r = new BufferedReader(new InputStreamReader(
                            new FileInputStream(hf), "UTF-8"))) {
                        String line;
                        while ((line = r.readLine()) != null) {
                            if (!line.trim().isEmpty()) filterHosts.add(line.trim());
                        }
                    }
                }
                File cf = new File(getFilesDir(), "filter_cosmetic.txt");
                if (cf.exists()) {
                    try (BufferedReader r = new BufferedReader(new InputStreamReader(
                            new FileInputStream(cf), "UTF-8"))) {
                        String line;
                        while ((line = r.readLine()) != null) {
                            if (!line.trim().isEmpty()) cosmeticSelectors.add(line.trim());
                        }
                    }
                }
                readLinesInto(new File(getFilesDir(), "filter_patterns.txt"),
                        urlPatterns);
                List<String> exc = new ArrayList<>();
                readLinesInto(new File(getFilesDir(), "filter_exceptions.txt"), exc);
                exceptionHosts.addAll(exc);
                File hcf = new File(getFilesDir(), "filter_host_cosmetic.txt");
                if (hcf.exists()) {
                    try (BufferedReader r = new BufferedReader(new InputStreamReader(
                            new FileInputStream(hcf), "UTF-8"))) {
                        String line;
                        while ((line = r.readLine()) != null) {
                            int tab = line.indexOf('\t');
                            if (tab > 0) {
                                hostCosmetic.computeIfAbsent(
                                        line.substring(0, tab),
                                        k -> new ArrayList<>())
                                        .add(line.substring(tab + 1));
                            }
                        }
                    }
                }
            } catch (Exception ignored) { }
            long last = prefs.getLong("filterUpdatedAt", 0);
            if (prefs.getBoolean("filterAutoUpdate", true)
                    && System.currentTimeMillis() - last > 7L * 24 * 60 * 60 * 1000) {
                updateFilterLists(false);
            }
        }).start();
    }

    private void updateFilterLists(boolean manual) {
        if (manual) Toast.makeText(this, "フィルタリストを取得中…",
                Toast.LENGTH_SHORT).show();
        String[] urls = {
                "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/filters.txt",
                "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/privacy.txt",
                "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/badware.txt",
                "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/resource-abuse.txt",
                "https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/annoyances-cookies.txt",
                "https://raw.githubusercontent.com/k2jp/abp-japanese-filters/master/abpjf.txt",
                "https://easylist.to/easylist/easylist.txt",
                "https://easylist.to/easylist/easyprivacy.txt",
        };
        new Thread(() -> {
            Set<String> hosts = new HashSet<>();
            List<String> cosmetic = new ArrayList<>();
            List<String> patterns = new ArrayList<>();
            Set<String> exceptions = new HashSet<>();
            java.util.Map<String, List<String>> hostCos =
                    new java.util.HashMap<>();
            int ok = 0;
            for (String u : urls) {
                try {
                    String text = fetchText(u);
                    ok++;
                    for (String line : text.split("\n")) {
                        line = line.trim();
                        if (line.isEmpty() || line.startsWith("!")) continue;
                        if (line.startsWith("@@||")) {
                            String rest = line.substring(4);
                            int end = rest.length();
                            for (char sep : new char[]{'^', '/', '$', '*', ':'}) {
                                int i = rest.indexOf(sep);
                                if (i >= 0 && i < end) end = i;
                            }
                            String host = rest.substring(0, end).toLowerCase();
                            if (host.contains(".") && host.matches("[a-z0-9.-]+")) {
                                exceptions.add(host);
                            }
                        } else if (line.startsWith("||")) {
                            String rest = line.substring(2);
                            int end = rest.length();
                            for (char sep : new char[]{'^', '/', '$', '*', ':'}) {
                                int i = rest.indexOf(sep);
                                if (i >= 0 && i < end) end = i;
                            }
                            String host = rest.substring(0, end).toLowerCase();
                            if (host.contains(".") && !host.contains("*")
                                    && host.matches("[a-z0-9.-]+")) {
                                hosts.add(host);
                            }
                        } else if (line.startsWith("##")) {
                            String sel = line.substring(2).trim();
                            if (!sel.isEmpty() && sel.length() < 120
                                    && !sel.contains(":has(") && !sel.contains(":style(")
                                    && !sel.contains("{") && cosmetic.size() < 4000) {
                                cosmetic.add(sel);
                            }
                        } else if (line.contains("##") && !line.contains("#@#")) {
                            int idx = line.indexOf("##");
                            String domains = line.substring(0, idx);
                            String sel = line.substring(idx + 2).trim();
                            if (!sel.isEmpty() && sel.length() < 120
                                    && !sel.contains(":has(") && !sel.contains("{")) {
                                for (String d : domains.split(",")) {
                                    d = d.trim().toLowerCase();
                                    if (d.contains(".") && !d.startsWith("~")) {
                                        hostCos.computeIfAbsent(d,
                                                k -> new ArrayList<>()).add(sel);
                                    }
                                }
                            }
                        } else if ((line.startsWith("/") || line.contains("*"))
                                && !line.startsWith("@@")
                                && patterns.size() < 6000) {
                            String pat = line;
                            int dollar = pat.indexOf('$');
                            if (dollar >= 0) pat = pat.substring(0, dollar);
                            pat = pat.toLowerCase();
                            if (pat.length() >= 6 && pat.length() < 120
                                    && pat.matches(".*(^|[/_\\-.?&])"
                                            + "(ads?|adserver|adservice|track(er|ing)?"
                                            + "|banner|analytics|sponsor|popup|promo)"
                                            + "([/_\\-.?&*]|$).*")) {
                                patterns.add(pat);
                            }
                        }
                    }
                } catch (Exception ignored) { }
            }
            if (ok == 0) {
                if (manual) runOnUiThread(() -> Toast.makeText(this,
                        "フィルタリストを取得できませんでした",
                        Toast.LENGTH_SHORT).show());
                return;
            }
            try {
                try (FileOutputStream fos = new FileOutputStream(
                        new File(getFilesDir(), "filter_hosts.txt"))) {
                    for (String h : hosts) fos.write((h + "\n").getBytes("UTF-8"));
                }
                try (FileOutputStream fos = new FileOutputStream(
                        new File(getFilesDir(), "filter_cosmetic.txt"))) {
                    for (String c : cosmetic) fos.write((c + "\n").getBytes("UTF-8"));
                }
                try (FileOutputStream fos = new FileOutputStream(
                        new File(getFilesDir(), "filter_patterns.txt"))) {
                    for (String c : patterns) fos.write((c + "\n").getBytes("UTF-8"));
                }
                try (FileOutputStream fos = new FileOutputStream(
                        new File(getFilesDir(), "filter_exceptions.txt"))) {
                    for (String c : exceptions) fos.write((c + "\n").getBytes("UTF-8"));
                }
                try (FileOutputStream fos = new FileOutputStream(
                        new File(getFilesDir(), "filter_host_cosmetic.txt"))) {
                    for (java.util.Map.Entry<String, List<String>> e
                            : hostCos.entrySet()) {
                        for (String sel : e.getValue()) {
                            fos.write((e.getKey() + "\t" + sel + "\n")
                                    .getBytes("UTF-8"));
                        }
                    }
                }
            } catch (Exception ignored) { }
            filterHosts.clear();
            filterHosts.addAll(hosts);
            cosmeticSelectors.clear();
            cosmeticSelectors.addAll(cosmetic);
            urlPatterns.clear();
            urlPatterns.addAll(patterns);
            exceptionHosts.clear();
            exceptionHosts.addAll(exceptions);
            hostCosmetic.clear();
            hostCosmetic.putAll(hostCos);
            prefs.edit().putLong("filterUpdatedAt", System.currentTimeMillis()).apply();
            runOnUiThread(() -> Toast.makeText(this,
                    "フィルタ更新完了: " + hosts.size() + "ドメイン / "
                            + cosmetic.size() + "表示ルール / "
                            + patterns.size() + "URLパターン",
                    Toast.LENGTH_LONG).show());
        }).start();
    }

    // ---------- element picker ----------

    public class PickerBridge {
        @JavascriptInterface
        public void onElementPicked(String selector) {
            runOnUiThread(() -> {
                String url = currentWeb().getUrl();
                String host = url == null ? "" : Uri.parse(url).getHost();
                if (host != null && selector != null && !selector.isEmpty()) {
                    String key = "hidden_" + host;
                    String existing = prefs.getString(key, "");
                    String updated = existing == null || existing.isEmpty()
                            ? selector : existing + "," + selector;
                    prefs.edit().putString(key, updated).apply();
                    Toast.makeText(MainActivity.this,
                            "この要素を今後ブロックします", Toast.LENGTH_SHORT).show();
                    currentWeb().reload();
                }
                currentWeb().removeJavascriptInterface("AndroidPicker");
            });
        }
    }

    private void showElementBlockMenu() {
        String url = currentWeb().getUrl();
        String host = url == null ? "" : Uri.parse(url).getHost();
        String hidden = host == null ? "" : prefs.getString("hidden_" + host, "");
        int count = hidden == null || hidden.isEmpty()
                ? 0 : hidden.split(",").length;
        String[] items = {
                "要素を選んでブロック",
                "このサイトのブロック済み要素（" + count + "件）",
                "このサイトのブロックを全解除",
        };
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("要素をブロック" + (host == null ? "" : " — " + host))
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        startElementPicker();
                    } else if (which == 1) {
                        if (count == 0) {
                            Toast.makeText(this, "ブロック済み要素はありません",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        String[] selectors = hidden.split(",");
                        AlertDialog list = new AlertDialog.Builder(this)
                                .setTitle("タップで解除")
                                .setItems(selectors, (dd, w) -> {
                                    List<String> next = new ArrayList<>();
                                    for (int i = 0; i < selectors.length; i++) {
                                        if (i != w) next.add(selectors[i]);
                                    }
                                    prefs.edit().putString("hidden_" + host,
                                            String.join(",", next)).apply();
                                    currentWeb().reload();
                                })
                                .setNegativeButton("閉じる", null)
                                .show();
                        bottomize(list);
                    } else {
                        prefs.edit().remove("hidden_" + host).apply();
                        Toast.makeText(this, "全解除しました",
                                Toast.LENGTH_SHORT).show();
                        currentWeb().reload();
                    }
                })
                .setNegativeButton("閉じる", null)
                .show();
        bottomize(dialog);
    }

    private void startElementPicker() {
        Toast.makeText(this, "消したい広告要素をタップしてください",
                Toast.LENGTH_LONG).show();
        currentWeb().addJavascriptInterface(new PickerBridge(), "AndroidPicker");
        String script = "(function(){"
                + "if(window.__ohbPicker)return;window.__ohbPicker=true;"
                + "var target=null;"
                + "var shield=document.createElement('div');"
                + "shield.style.cssText='position:fixed;inset:0;"
                + "z-index:2147483645;background:rgba(0,0,0,0.01);"
                + "';"
                + "document.body.appendChild(shield);"
                + "var hl=document.createElement('div');"
                + "hl.style.cssText='position:fixed;z-index:2147483646;pointer-events:none;"
                + "border:3px solid #f97316;background:rgba(249,115,22,.25);display:none';"
                + "document.body.appendChild(hl);"
                + "var bar=document.createElement('div');"
                + "bar.style.cssText='position:fixed;left:0;right:0;bottom:0;"
                + "z-index:2147483647;display:none;gap:8px;padding:12px;"
                + "background:rgba(17,24,39,.97)';"
                + "bar.innerHTML=\"<button id='__ohbBlock' style='flex:2;padding:16px;"
                + "border:0;border-radius:14px;background:#f97316;color:#fff;"
                + "font-size:17px'>この要素をブロック</button>\""
                + "+\"<button id='__ohbParent' style='flex:1;padding:16px;border:0;"
                + "border-radius:14px;background:#374151;color:#fff;"
                + "font-size:16px'>範囲を広げる</button>\""
                + "+\"<button id='__ohbCancel' style='flex:1;padding:16px;border:0;"
                + "border-radius:14px;background:#1f2937;color:#fff;"
                + "font-size:16px'>キャンセル</button>\";"
                + "document.body.appendChild(bar);"
                + "function highlight(e){target=e;var r=e.getBoundingClientRect();"
                + "hl.style.display='block';hl.style.left=r.left+'px';"
                + "hl.style.top=r.top+'px';hl.style.width=r.width+'px';"
                + "hl.style.height=r.height+'px';bar.style.display='flex';}"
                + "function sel(e){if(e.id)return '#'+CSS.escape(e.id);"
                + "var parts=[];while(e&&e.nodeType===1&&parts.length<5){"
                + "var part=e.tagName.toLowerCase();"
                + "if(e.className&&typeof e.className==='string'){"
                + "var cls=e.className.trim().split(/\\s+/).filter(Boolean).slice(0,3);"
                + "if(cls.length)part+='.'+cls.map(function(c){"
                + "return CSS.escape(c)}).join('.');}"
                + "parts.unshift(part);e=e.parentElement;}"
                + "return parts.join(' > ');}"
                + "function cleanup(){hl.remove();bar.remove();shield.remove();"
                + "window.__ohbPicker=false;}"
                + "shield.addEventListener('click',function(ev){"
                + "ev.preventDefault();ev.stopPropagation();"
                + "shield.style.display='none';"
                + "var el=document.elementFromPoint(ev.clientX,ev.clientY);"
                + "shield.style.display='block';"
                + "if(el&&el!==document.body&&el!==document.documentElement)"
                + "highlight(el);},true);"
                + "document.getElementById('__ohbBlock').onclick=function(){"
                + "if(!target)return;var s=sel(target);cleanup();"
                + "AndroidPicker.onElementPicked(s);};"
                + "document.getElementById('__ohbParent').onclick=function(){"
                + "if(target&&target.parentElement"
                + "&&target.parentElement!==document.body)"
                + "highlight(target.parentElement);};"
                + "document.getElementById('__ohbCancel').onclick=function(){"
                + "cleanup();};"
                + "})()";
        currentWeb().evaluateJavascript(script, null);
    }


    // ---------- Shields (Brave-like) ----------

    private void showShields() {
        String host = "";
        try { host = Uri.parse(currentWeb().getUrl()).getHost(); } catch (Exception ignored) { }
        String[] keys = {"adblock", "block3pCookies", "block3pScripts",
                "stripTracking", "httpsFirst", "forceDark"};
        String[] labels = {"広告・トラッキング遮断", "サードパーティCookie遮断",
                "外部スクリプト/フレーム遮断", "追跡パラメータ除去",
                "HTTPS優先", "全ページダーク"};
        boolean[] defaults = {true, true, false, true, true, false};
        String[] items = new String[labels.length + 1];
        for (int i = 0; i < labels.length; i++) {
            items[i] = (prefs.getBoolean(keys[i], defaults[i]) ? "● " : "○ ")
                    + labels[i];
        }
        items[labels.length] = "要素を選んでブロック";
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Shields" + (host == null || host.isEmpty() ? "" : " — " + host)
                        + "\nブロック済み: " + blockedCount.get() + "件")
                .setItems(items, (d, which) -> {
                    if (which == labels.length) {
                        startElementPicker();
                        return;
                    }
                    prefs.edit().putBoolean(keys[which],
                            !prefs.getBoolean(keys[which], defaults[which])).apply();
                    currentWeb().reload();
                    showShields();
                })
                .setNegativeButton("閉じる", null)
                .show();
        bottomize(dialog);
    }

    // ---------- extensions (userscript engine) ----------

    private JSONArray loadExtensions() {
        try {
            return new JSONArray(prefs.getString("extensions", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private void saveExtensions(JSONArray arr) {
        prefs.edit().putString("extensions", arr.toString()).apply();
    }

    private boolean matchPattern(String pattern, String url) {
        if (pattern == null || url == null) return false;
        if ("<all_urls>".equals(pattern) || "*".equals(pattern)) return true;
        String regex = "^" + pattern.replace(".", "\\.")
                .replace("*", ".*") + "$";
        try {
            return url.matches(regex);
        } catch (Exception e) {
            return false;
        }
    }

    private void injectExtensions(WebView view, String url, boolean start) {
        if (url == null || HOME.equals(url) || url.startsWith("data:")) return;
        JSONArray arr = loadExtensions();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject ext = arr.optJSONObject(i);
            if (ext == null || !ext.optBoolean("enabled", true)) continue;
            boolean atStart = "document-start".equals(ext.optString("runAt", ""));
            if (atStart != start) continue;
            JSONArray matches = ext.optJSONArray("match");
            boolean hit = matches == null || matches.length() == 0;
            if (matches != null) {
                for (int j = 0; j < matches.length(); j++) {
                    if (matchPattern(matches.optString(j), url)) { hit = true; break; }
                }
            }
            if (hit) {
                view.evaluateJavascript(
                        "(function(){try{" + ext.optString("code", "")
                                + "}catch(e){}})()", null);
            }
        }
    }

    private JSONObject parseUserscript(String code, String sourceUrl) throws Exception {
        String name = "拡張機能";
        String runAt = "document-end";
        JSONArray matches = new JSONArray();
        boolean inMeta = false;
        for (String line : code.split("\n")) {
            String t = line.trim();
            if (t.contains("==UserScript==")) inMeta = true;
            else if (t.contains("==/UserScript==")) break;
            else if (inMeta && t.startsWith("//")) {
                String body = t.substring(2).trim();
                if (body.startsWith("@name")) {
                    name = body.substring(5).trim();
                } else if (body.startsWith("@match")
                        || body.startsWith("@include")) {
                    String pat = body.substring(body.indexOf(' ')).trim();
                    matches.put(pat);
                } else if (body.startsWith("@run-at")) {
                    runAt = body.substring(7).trim();
                }
            }
        }
        JSONObject ext = new JSONObject();
        ext.put("name", name);
        ext.put("match", matches);
        ext.put("runAt", runAt);
        ext.put("code", code);
        ext.put("enabled", true);
        ext.put("source", sourceUrl);
        return ext;
    }

    private void installExtensionFromUrl(String url) {
        Toast.makeText(this, "拡張機能を取得中…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                String code = fetchText(url);
                JSONObject ext = parseUserscript(code, url);
                runOnUiThread(() -> {
                    AlertDialog dialog = new AlertDialog.Builder(this)
                            .setTitle("拡張機能をインストール")
                            .setMessage(ext.optString("name")
                                    + "\n\n対象: " + ext.optJSONArray("match")
                                    + "\n\n※拡張機能のコードはページ内で実行されます。"
                                    + "信頼できる提供元のものだけ入れてください。")
                            .setPositiveButton("インストール", (d, w) -> {
                                JSONArray arr = loadExtensions();
                                JSONArray next = new JSONArray();
                                for (int i = 0; i < arr.length(); i++) {
                                    JSONObject e = arr.optJSONObject(i);
                                    if (e != null && !ext.optString("name")
                                            .equals(e.optString("name"))) {
                                        next.put(e);
                                    }
                                }
                                next.put(ext);
                                saveExtensions(next);
                                Toast.makeText(this, "インストールしました: "
                                        + ext.optString("name"),
                                        Toast.LENGTH_SHORT).show();
                                currentWeb().reload();
                            })
                            .setNegativeButton("キャンセル", null)
                            .show();
                    bottomize(dialog);
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        "取得できませんでした: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void promptInstallExtension(String url) {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("拡張機能（ユーザースクリプト）")
                .setMessage(url + "\n\nインストールしますか？")
                .setPositiveButton("インストール", (d, w) -> installExtensionFromUrl(url))
                .setNegativeButton("キャンセル", null)
                .show();
        bottomize(dialog);
    }


    private byte[] fetchBytes(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(30000);
        conn.setInstanceFollowRedirects(true);
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (X11; Linux x86_64) "
                + "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36");
        int code = conn.getResponseCode();
        if (code < 200 || code >= 300) {
            throw new java.io.IOException("HTTP " + code);
        }
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        try (InputStream in = conn.getInputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
                if (out.size() > 30 * 1024 * 1024) {
                    throw new java.io.IOException("ファイルが大きすぎます");
                }
            }
        }
        return out.toByteArray();
    }

    private void installCrxFromStore(String input) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("[a-p]{32}").matcher(input);
        if (!m.find()) {
            Toast.makeText(this, "拡張機能IDが見つかりません",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        String id = m.group();
        Toast.makeText(this, "ストアから取得中…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                String[] urls = {
                        "https://clients2.google.com/service/update2/crx"
                                + "?response=redirect&os=win&arch=x64"
                                + "&os_arch=x86_64&nacl_arch=x86-64"
                                + "&prod=chromiumcrx&prodchannel="
                                + "&prodversion=131.0.6778.86&lang=ja"
                                + "&acceptformat=crx3&x=id%3D" + id + "%26uc",
                        "https://clients2.google.com/service/update2/crx"
                                + "?response=redirect&os=win&arch=x64"
                                + "&os_arch=x86_64&nacl_arch=x86-64"
                                + "&prod=chromecrx&prodchannel="
                                + "&prodversion=131.0.6778.86&lang=ja"
                                + "&acceptformat=crx2,crx3&x=id%3D" + id
                                + "%26installsource%3Dondemand%26uc",
                        "https://clients2.google.com/service/update2/crx"
                                + "?response=redirect&prodversion=131.0"
                                + "&acceptformat=crx3&x=id%3D" + id + "%26uc",
                        "https://clients2.google.com/service/update2/crx"
                                + "?response=redirect&prod=chromiumcrx"
                                + "&prodchannel=unknown&prodversion=131.0.0.0"
                                + "&acceptformat=crx3&x=id%3D" + id
                                + "%26installsource%3Dondemand%26uc",
                        "https://clients2.google.com/service/update2/crx"
                                + "?response=redirect&prodversion=120.0"
                                + "&acceptformat=crx2,crx3&x=id%3D" + id
                                + "%26installsource%3Dondemand%26uc"
                };
                byte[] crx = null;
                String lastInfo = "";
                for (String url : urls) {
                    try {
                        byte[] data = fetchBytes(url);
                        boolean isCrx = data.length > 4
                                && data[0] == 'C' && data[1] == 'r'
                                && data[2] == '2' && data[3] == '4';
                        boolean isZip = data.length > 4
                                && data[0] == 'P' && data[1] == 'K';
                        if (isCrx || isZip) {
                            crx = data;
                            break;
                        }
                        lastInfo = "size=" + data.length + " head="
                                + new String(data, 0,
                                        Math.min(60, data.length), "UTF-8")
                                        .replaceAll("\\s+", " ");
                    } catch (Exception e) {
                        lastInfo = String.valueOf(e.getMessage());
                    }
                }
                if (crx == null) {
                    throw new java.io.IOException(
                            "CRXを取得できませんでした (" + lastInfo + ")");
                }
                int pk = -1;
                for (int i = 0; i + 3 < crx.length; i++) {
                    if (crx[i] == 'P' && crx[i + 1] == 'K'
                            && crx[i + 2] == 3 && crx[i + 3] == 4) {
                        pk = i;
                        break;
                    }
                }
                if (pk < 0) throw new java.io.IOException("CRX形式ではありません");
                java.util.Map<String, byte[]> files = new java.util.HashMap<>();
                try (java.util.zip.ZipInputStream zip = new java.util.zip
                        .ZipInputStream(new java.io.ByteArrayInputStream(
                                crx, pk, crx.length - pk))) {
                    java.util.zip.ZipEntry entry;
                    while ((entry = zip.getNextEntry()) != null) {
                        if (entry.isDirectory()) continue;
                        java.io.ByteArrayOutputStream out =
                                new java.io.ByteArrayOutputStream();
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = zip.read(buf)) != -1) out.write(buf, 0, n);
                        files.put(entry.getName(), out.toByteArray());
                    }
                }
                byte[] manifestBytes = files.get("manifest.json");
                if (manifestBytes == null) {
                    throw new java.io.IOException("manifest.jsonがありません");
                }
                JSONObject manifest = new JSONObject(
                        new String(manifestBytes, "UTF-8"));
                String name = manifest.optString("name", "Chrome拡張機能");
                if (name.startsWith("__MSG_")) {
                    String key = name.substring(6, name.length() - 2);
                    for (String loc : new String[]{"ja", "en", "en_US"}) {
                        byte[] mb = files.get("_locales/" + loc + "/messages.json");
                        if (mb != null) {
                            JSONObject msgs = new JSONObject(
                                    new String(mb, "UTF-8"));
                            JSONObject item = msgs.optJSONObject(key);
                            if (item != null) {
                                name = item.optString("message", name);
                                break;
                            }
                        }
                    }
                }
                JSONArray scripts = manifest.optJSONArray("content_scripts");
                if (scripts == null || scripts.length() == 0) {
                    throw new java.io.IOException(
                            "コンテンツスクリプトが無い拡張機能は動作しません");
                }
                JSONArray matches = new JSONArray();
                StringBuilder code = new StringBuilder();
                boolean hasBackground = manifest.has("background")
                        || manifest.has("service_worker");
                for (int i = 0; i < scripts.length(); i++) {
                    JSONObject cs = scripts.optJSONObject(i);
                    if (cs == null) continue;
                    JSONArray ms = cs.optJSONArray("matches");
                    if (ms != null) {
                        for (int j = 0; j < ms.length(); j++) {
                            matches.put(ms.optString(j));
                        }
                    }
                    JSONArray cssFiles = cs.optJSONArray("css");
                    if (cssFiles != null) {
                        for (int j = 0; j < cssFiles.length(); j++) {
                            byte[] css = files.get(cssFiles.optString(j));
                            if (css != null) {
                                code.append("try{var st=document.createElement"
                                        + "('style');st.textContent=")
                                        .append(JSONObject.quote(
                                                new String(css, "UTF-8")))
                                        .append(";document.head.appendChild(st);"
                                                + "}catch(e){}\n");
                            }
                        }
                    }
                    JSONArray jsFiles = cs.optJSONArray("js");
                    if (jsFiles != null) {
                        for (int j = 0; j < jsFiles.length(); j++) {
                            byte[] js = files.get(jsFiles.optString(j));
                            if (js != null) {
                                code.append("try{\n")
                                        .append(new String(js, "UTF-8"))
                                        .append("\n}catch(e){}\n");
                            }
                        }
                    }
                }
                JSONObject ext = new JSONObject();
                ext.put("name", name);
                ext.put("match", matches);
                ext.put("runAt", "document-end");
                ext.put("code", code.toString());
                ext.put("enabled", true);
                ext.put("source", "chrome-web-store:" + id);
                String finalName = name;
                runOnUiThread(() -> {
                    AlertDialog dialog = new AlertDialog.Builder(this)
                            .setTitle("拡張機能をインストール")
                            .setMessage(finalName
                                    + (hasBackground
                                            ? "\n\n※背景処理を使う拡張機能のため、"
                                                    + "一部機能は動作しません"
                                            : ""))
                            .setPositiveButton("インストール", (d, w) -> {
                                JSONArray arr = loadExtensions();
                                JSONArray next = new JSONArray();
                                for (int i = 0; i < arr.length(); i++) {
                                    JSONObject e = arr.optJSONObject(i);
                                    if (e != null && !finalName.equals(
                                            e.optString("name"))) {
                                        next.put(e);
                                    }
                                }
                                next.put(ext);
                                saveExtensions(next);
                                Toast.makeText(this, "インストールしました: "
                                        + finalName, Toast.LENGTH_SHORT).show();
                                currentWeb().reload();
                            })
                            .setNegativeButton("キャンセル", null)
                            .show();
                    bottomize(dialog);
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        "取得できませんでした: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void showExtensions() {
        JSONArray arr = loadExtensions();
        List<String> items = new ArrayList<>();
        items.add("＋ URLからインストール");
        items.add("Chromeウェブストアからインストール");
        items.add("おすすめ拡張機能");
        for (int i = 0; i < arr.length(); i++) {
            JSONObject e = arr.optJSONObject(i);
            if (e != null) {
                items.add((e.optBoolean("enabled", true) ? "● " : "○ ")
                        + e.optString("name"));
            }
        }
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("拡張機能")
                .setItems(items.toArray(new String[0]), (d, which) -> {
                    if (which == 0) {
                        EditText input = new EditText(this);
                        input.setHint("https://…/xxx.user.js");
                        AlertDialog inputDialog = new AlertDialog.Builder(this)
                                .setTitle("URLからインストール")
                                .setMessage("Greasy Fork等の .user.js URLを貼ってください")
                                .setView(input)
                                .setPositiveButton("取得", (dd, w) -> {
                                    String u = input.getText().toString().trim();
                                    if (!u.isEmpty()) installExtensionFromUrl(u);
                                })
                                .setNegativeButton("キャンセル", null)
                                .show();
                        bottomize(inputDialog);
                    } else if (which == 1) {
                        EditText input = new EditText(this);
                        input.setHint("ストアのURL または 拡張機能ID");
                        AlertDialog inputDialog = new AlertDialog.Builder(this)
                                .setTitle("Chromeウェブストアからインストール")
                                .setMessage("拡張機能ページのURLを貼ってください。"
                                        + "コンテンツスクリプト型の拡張機能に対応します"
                                        + "（背景処理やchrome.* APIを使うものは"
                                        + "一部動作しません）")
                                .setView(input)
                                .setPositiveButton("取得", (dd, w) -> {
                                    String u = input.getText().toString().trim();
                                    if (!u.isEmpty()) installCrxFromStore(u);
                                })
                                .setNegativeButton("キャンセル", null)
                                .show();
                        bottomize(inputDialog);
                    } else if (which == 2) {
                        showExtensionGallery();
                    } else {
                        int idx = which - 3;
                        JSONObject e = arr.optJSONObject(idx);
                        if (e == null) return;
                        AlertDialog action = new AlertDialog.Builder(this)
                                .setTitle(e.optString("name"))
                                .setItems(new String[]{
                                        e.optBoolean("enabled", true)
                                                ? "無効にする" : "有効にする",
                                        "削除する"}, (dd, w) -> {
                                    try {
                                        if (w == 0) {
                                            e.put("enabled",
                                                    !e.optBoolean("enabled", true));
                                            saveExtensions(arr);
                                        } else {
                                            JSONArray next = new JSONArray();
                                            for (int i = 0; i < arr.length(); i++) {
                                                if (i != idx) next.put(arr.get(i));
                                            }
                                            saveExtensions(next);
                                        }
                                    } catch (Exception ignored) { }
                                    showExtensions();
                                })
                                .show();
                        bottomize(action);
                    }
                })
                .setNegativeButton("閉じる", null)
                .show();
        bottomize(dialog);
    }

    private void showExtensionGallery() {
        Toast.makeText(this, "おすすめを取得中…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                String json = fetchText("https://raw.githubusercontent.com/"
                        + "takeyato/onehandbrowser/main/extensions/index.json");
                JSONArray list = new JSONArray(json);
                String[] names = new String[list.length()];
                for (int i = 0; i < list.length(); i++) {
                    JSONObject e = list.optJSONObject(i);
                    names[i] = e.optString("name") + "\n" + e.optString("desc");
                }
                runOnUiThread(() -> {
                    AlertDialog dialog = new AlertDialog.Builder(this)
                            .setTitle("おすすめ拡張機能")
                            .setItems(names, (d, which) -> {
                                JSONObject e = list.optJSONObject(which);
                                if (e != null) {
                                    installExtensionFromUrl(e.optString("url"));
                                }
                            })
                            .setNegativeButton("閉じる", null)
                            .show();
                    bottomize(dialog);
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        "取得できませんでした", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }


    private void showHomeCustomize() {
        String[] items = {
                "ショートカットを追加",
                "ショートカットを削除",
                prefs.getBoolean("homeStats", true)
                        ? "統計カード: ON" : "統計カード: OFF",
                prefs.getBoolean("homeSearch", true)
                        ? "検索バー: ON" : "検索バー: OFF",
                "背景色を変更",
                "タイトルを変更",
                "ショートカット列数: " + prefs.getInt("homeColumns",
                        isTablet ? 4 : 3) + "列",
                prefs.getBoolean("homeClock", true)
                        ? "時計表示: ON" : "時計表示: OFF",
                "初期状態に戻す",
        };
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("ホーム画面カスタマイズ")
                .setItems(items, (d, which) -> {
                    switch (which) {
                        case 0: {
                            LinearLayout form = new LinearLayout(this);
                            form.setOrientation(LinearLayout.VERTICAL);
                            EditText name = new EditText(this);
                            name.setHint("名前（例: YouTube）");
                            EditText url = new EditText(this);
                            url.setHint("URL（例: https://youtube.com）");
                            form.addView(name);
                            form.addView(url);
                            AlertDialog add = new AlertDialog.Builder(this)
                                    .setTitle("ショートカットを追加")
                                    .setView(form)
                                    .setPositiveButton("追加", (dd, w) -> {
                                        String n = name.getText().toString().trim();
                                        String u = url.getText().toString().trim();
                                        if (n.isEmpty() || u.isEmpty()) return;
                                        if (!u.startsWith("http")) u = "https://" + u;
                                        List<String[]> list =
                                                new ArrayList<>(homeShortcuts());
                                        list.add(new String[]{n, u});
                                        saveHomeShortcuts(list);
                                        loadHome(currentWeb());
                                    })
                                    .setNegativeButton("キャンセル", null)
                                    .show();
                            bottomize(add);
                            break;
                        }
                        case 1: {
                            List<String[]> list = homeShortcuts();
                            String[] names = new String[list.size()];
                            for (int i = 0; i < list.size(); i++) {
                                names[i] = list.get(i)[0] + "\n" + list.get(i)[1];
                            }
                            AlertDialog del = new AlertDialog.Builder(this)
                                    .setTitle("削除するショートカット")
                                    .setItems(names, (dd, w) -> {
                                        List<String[]> next =
                                                new ArrayList<>(list);
                                        next.remove(w);
                                        saveHomeShortcuts(next);
                                        loadHome(currentWeb());
                                    })
                                    .setNegativeButton("キャンセル", null)
                                    .show();
                            bottomize(del);
                            break;
                        }
                        case 2:
                            prefs.edit().putBoolean("homeStats",
                                    !prefs.getBoolean("homeStats", true)).apply();
                            loadHome(currentWeb());
                            showHomeCustomize();
                            break;
                        case 3:
                            prefs.edit().putBoolean("homeSearch",
                                    !prefs.getBoolean("homeSearch", true)).apply();
                            loadHome(currentWeb());
                            showHomeCustomize();
                            break;
                        case 4: {
                            String[] colors = {"#111827", "#0f172a", "#1c1917",
                                    "#052e16", "#2e1065", "#500724",
                                    "linear-gradient(160deg,#0f172a,#312e81)",
                                    "linear-gradient(160deg,#111827,#7c2d12)",
                                    "linear-gradient(160deg,#022c22,#134e4a)"};
                            String[] names = {"ダークグレー", "ネイビー", "ブラウン",
                                    "グリーン", "パープル", "ワイン",
                                    "グラデーション: 夜空",
                                    "グラデーション: 夕焼け",
                                    "グラデーション: 森"};
                            AlertDialog pick = new AlertDialog.Builder(this)
                                    .setTitle("背景色")
                                    .setItems(names, (dd, w) -> {
                                        prefs.edit().putString("homeBg",
                                                colors[w]).apply();
                                        loadHome(currentWeb());
                                    })
                                    .show();
                            bottomize(pick);
                            break;
                        }
                        case 5: {
                            EditText input = new EditText(this);
                            input.setText(prefs.getString("homeTitle",
                                    "片手ブラウザ"));
                            AlertDialog edit = new AlertDialog.Builder(this)
                                    .setTitle("タイトル")
                                    .setView(input)
                                    .setPositiveButton("保存", (dd, w) -> {
                                        prefs.edit().putString("homeTitle",
                                                input.getText().toString()
                                                        .trim()).apply();
                                        loadHome(currentWeb());
                                    })
                                    .setNegativeButton("キャンセル", null)
                                    .show();
                            bottomize(edit);
                            break;
                        }
                        case 6: {
                            int cur = prefs.getInt("homeColumns",
                                    isTablet ? 4 : 3);
                            int next = cur >= 5 ? 2 : cur + 1;
                            prefs.edit().putInt("homeColumns", next).apply();
                            loadHome(currentWeb());
                            showHomeCustomize();
                            break;
                        }
                        case 7:
                            prefs.edit().putBoolean("homeClock",
                                    !prefs.getBoolean("homeClock", true)).apply();
                            loadHome(currentWeb());
                            showHomeCustomize();
                            break;
                        case 8:
                            prefs.edit().remove("homeShortcuts")
                                    .remove("homeBg").remove("homeTitle")
                                    .remove("homeStats").remove("homeSearch")
                                    .remove("homeColumns").remove("homeClock")
                                    .apply();
                            loadHome(currentWeb());
                            break;
                    }
                })
                .setNegativeButton("閉じる", null)
                .show();
        bottomize(dialog);
    }


    public class HomeBridge {
        private final WebView owner;

        HomeBridge(WebView owner) { this.owner = owner; }

        private boolean onHome() {
            String u = owner.getUrl();
            return u == null || HOME.equals(u);
        }

        @JavascriptInterface
        public void setEditMode(boolean on) {
            runOnUiThread(() -> {
                if (!onHome()) return;
                homeEditMode = on;
                loadHome(owner);
            });
        }

        @JavascriptInterface
        public void deleteShortcut(int index) {
            runOnUiThread(() -> {
                if (!onHome()) return;
                List<String[]> list = new ArrayList<>(homeShortcuts());
                if (index >= 0 && index < list.size()) {
                    list.remove(index);
                    saveHomeShortcuts(list);
                    loadHome(owner);
                }
            });
        }

        @JavascriptInterface
        public void moveShortcut(int index, int dir) {
            runOnUiThread(() -> {
                if (!onHome()) return;
                List<String[]> list = new ArrayList<>(homeShortcuts());
                int target = index + dir;
                if (index >= 0 && index < list.size()
                        && target >= 0 && target < list.size()) {
                    String[] tmp = list.get(index);
                    list.set(index, list.get(target));
                    list.set(target, tmp);
                    saveHomeShortcuts(list);
                    loadHome(owner);
                }
            });
        }

        @JavascriptInterface
        public void addShortcut() {
            runOnUiThread(() -> {
                if (!onHome()) return;
                LinearLayout form = new LinearLayout(MainActivity.this);
                form.setOrientation(LinearLayout.VERTICAL);
                EditText name = new EditText(MainActivity.this);
                name.setHint("名前（例: YouTube）");
                EditText url = new EditText(MainActivity.this);
                url.setHint("URL（例: https://youtube.com）");
                form.addView(name);
                form.addView(url);
                AlertDialog add = new AlertDialog.Builder(MainActivity.this)
                        .setTitle("ショートカットを追加")
                        .setView(form)
                        .setPositiveButton("追加", (dd, w) -> {
                            String n = name.getText().toString().trim();
                            String u = url.getText().toString().trim();
                            if (n.isEmpty() || u.isEmpty()) return;
                            if (!u.startsWith("http")) u = "https://" + u;
                            List<String[]> list = new ArrayList<>(homeShortcuts());
                            list.add(new String[]{n, u});
                            saveHomeShortcuts(list);
                            loadHome(owner);
                        })
                        .setNegativeButton("キャンセル", null)
                        .show();
                bottomize(add);
            });
        }

        @JavascriptInterface
        public void cycleBg() {
            runOnUiThread(() -> {
                if (!onHome()) return;
                String[] colors = {"#111827", "#0f172a", "#1c1917", "#052e16",
                        "#2e1065", "#500724",
                        "linear-gradient(160deg,#0f172a,#312e81)",
                        "linear-gradient(160deg,#111827,#7c2d12)",
                        "linear-gradient(160deg,#022c22,#134e4a)"};
                String cur = prefs.getString("homeBg", colors[0]);
                int idx = 0;
                for (int i = 0; i < colors.length; i++) {
                    if (colors[i].equals(cur)) idx = i;
                }
                prefs.edit().putString("homeBg",
                        colors[(idx + 1) % colors.length]).apply();
                loadHome(owner);
            });
        }

        @JavascriptInterface
        public void cycleColumns() {
            runOnUiThread(() -> {
                if (!onHome()) return;
                int cur = prefs.getInt("homeColumns", isTablet ? 4 : 3);
                prefs.edit().putInt("homeColumns", cur >= 5 ? 2 : cur + 1).apply();
                loadHome(owner);
            });
        }

        @JavascriptInterface
        public void toggleClock() {
            runOnUiThread(() -> {
                if (!onHome()) return;
                prefs.edit().putBoolean("homeClock",
                        !prefs.getBoolean("homeClock", true)).apply();
                loadHome(owner);
            });
        }

        @JavascriptInterface
        public void toggleStats() {
            runOnUiThread(() -> {
                if (!onHome()) return;
                prefs.edit().putBoolean("homeStats",
                        !prefs.getBoolean("homeStats", true)).apply();
                loadHome(owner);
            });
        }

        @JavascriptInterface
        public void toggleSearch() {
            runOnUiThread(() -> {
                if (!onHome()) return;
                prefs.edit().putBoolean("homeSearch",
                        !prefs.getBoolean("homeSearch", true)).apply();
                loadHome(owner);
            });
        }

        @JavascriptInterface
        public void editTitle() {
            runOnUiThread(() -> {
                if (!onHome()) return;
                EditText input = new EditText(MainActivity.this);
                input.setText(prefs.getString("homeTitle", "片手ブラウザ"));
                AlertDialog edit = new AlertDialog.Builder(MainActivity.this)
                        .setTitle("タイトル")
                        .setView(input)
                        .setPositiveButton("保存", (dd, w) -> {
                            prefs.edit().putString("homeTitle",
                                    input.getText().toString().trim()).apply();
                            loadHome(owner);
                        })
                        .setNegativeButton("キャンセル", null)
                        .show();
                bottomize(edit);
            });
        }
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
        if (requestCode == REQ_IMPORT && resultCode == RESULT_OK
                && data != null && data.getData() != null) {
            importBookmarks(data.getData());
            return;
        }
        if (requestCode == REQ_EXPORT && resultCode == RESULT_OK
                && data != null && data.getData() != null) {
            writeExport(data.getData());
            return;
        }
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
        if (!tabs.isEmpty()) {
            String u = currentWeb().getUrl();
            if (HOME.equals(u)) {
                String ret = homeReturnUrl.remove(currentWeb());
                if (ret != null && !HOME.equals(ret)) {
                    currentWeb().loadUrl(ret);
                    return;
                }
            }
            if (currentWeb().canGoBack()) {
                currentWeb().goBack();
                return;
            }
        }
        // 新しく開いたタブで戻る → そのタブを閉じて前のタブへ
        while (!tabBackStack.isEmpty()) {
            WebView prev = tabBackStack.remove(tabBackStack.size() - 1);
            int prevIndex = tabs.indexOf(prev);
            if (prevIndex >= 0 && prevIndex != current && tabs.size() > 1) {
                int closing = current;
                current = prevIndex;
                closeTab(closing);
                showTab(tabs.indexOf(prev));
                return;
            }
        }
        super.onBackPressed();
    }

    @Override protected void onPause() {
        saveTabs();
        CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override protected void onDestroy() {
        if (prefs != null && prefs.getBoolean("clearOnExit", false)) clearBrowsingData();
        for (WebView w : tabs) w.destroy();
        super.onDestroy();
    }
}
