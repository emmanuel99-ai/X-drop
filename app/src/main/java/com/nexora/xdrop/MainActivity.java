package com.nexora.xdrop;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.graphics.Color;
import android.widget.FrameLayout;

public class MainActivity extends Activity {
    private static final int FILE_CHOOSER_REQUEST = 4102;
    private WebView webView;
    private ValueCallback<Uri[]> fileCallback;

    private void applyClayGlassTypography(WebView view) {
        String css = "(()=>{const id='xdrop-clay-glass-type';let s=document.getElementById(id);if(!s){s=document.createElement('style');s.id=id;(document.head||document.documentElement).appendChild(s)}s.textContent="
            + JSON.stringify(":root{--xd-clay-text:rgba(232,229,222,.94);--xd-clay-muted:rgba(196,194,188,.76);--xd-clay-soft:rgba(218,215,208,.86);--xd-clay-placeholder:rgba(183,182,178,.58)}body{color:var(--xd-clay-text)!important}h1,h2,h3,h4,h5,h6,p,span,label,small,strong,b,em,i,li,a,button,input,textarea,select,option,legend,summary,[role=button],[role=tab],[role=menuitem],.muted,.tiny,.subtitle,.description,.hint,.secondary,.settings-item,.nav-label{color:var(--xd-clay-text)!important}small,.muted,.tiny,.subtitle,.description,.hint,.secondary,.placeholder{color:var(--xd-clay-muted)!important}input::placeholder,textarea::placeholder{color:var(--xd-clay-placeholder)!important;opacity:1}input,textarea,select{caret-color:#d8c6a1}button:disabled{color:rgba(196,194,188,.48)!important}"),
            ";if(!window.__xdClayGlassObserver){window.__xdClayGlassObserver=new MutationObserver(()=>{if(!document.getElementById(id)){const n=document.createElement('style');n.id=id;n.textContent="
            + JSON.stringify(":root{--xd-clay-text:rgba(232,229,222,.94);--xd-clay-muted:rgba(196,194,188,.76);--xd-clay-soft:rgba(218,215,208,.86);--xd-clay-placeholder:rgba(183,182,178,.58)}body{color:var(--xd-clay-text)!important}h1,h2,h3,h4,h5,h6,p,span,label,small,strong,b,em,i,li,a,button,input,textarea,select,option,legend,summary,[role=button],[role=tab],[role=menuitem],.muted,.tiny,.subtitle,.description,.hint,.secondary,.settings-item,.nav-label{color:var(--xd-clay-text)!important}small,.muted,.tiny,.subtitle,.description,.hint,.secondary,.placeholder{color:var(--xd-clay-muted)!important}input::placeholder,textarea::placeholder{color:var(--xd-clay-placeholder)!important;opacity:1}input,textarea,select{caret-color:#d8c6a1}button:disabled{color:rgba(196,194,188,.48)!important}"),
            ";(document.head||document.documentElement).appendChild(n)}});window.__xdClayGlassObserver.observe(document.documentElement,{childList:true,subtree:true})}})()";
        view.evaluateJavascript(css, null);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.rgb(12, 15, 19));
        getWindow().setNavigationBarColor(Color.rgb(12, 15, 19));
        getWindow().getDecorView().setSystemUiVisibility(0);

        FrameLayout root = new FrameLayout(this);
        webView = new WebView(this);
        root.addView(webView, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ));
        setContentView(root);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setSupportMultipleWindows(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);

        webView.setBackgroundColor(Color.rgb(12, 15, 19));
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String host = uri.getHost();
                if (host != null && (host.equals("x-drop.pages.dev") || host.endsWith(".supabase.co"))) {
                    return false;
                }
                if ("https".equalsIgnoreCase(uri.getScheme())) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); } catch (Exception ignored) {}
                    return true;
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                applyClayGlassTypography(view);
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                try {
                    startActivityForResult(Intent.createChooser(intent, "Choose a file"), FILE_CHOOSER_REQUEST);
                    return true;
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
            }
        });

        if (savedInstanceState == null) {
            webView.loadUrl("https://x-drop.pages.dev");
        } else {
            webView.restoreState(savedInstanceState);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER_REQUEST && fileCallback != null) {
            Uri[] results = null;
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                results = new Uri[]{data.getData()};
            }
            fileCallback.onReceiveValue(results);
            fileCallback = null;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) webView.saveState(outState);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (fileCallback != null) fileCallback.onReceiveValue(null);
        if (webView != null) {
            webView.stopLoading();
            webView.destroy();
        }
        super.onDestroy();
    }
}