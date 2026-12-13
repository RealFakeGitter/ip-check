package com.buddyapps.ipcheck;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.WindowInsets;
import android.view.ViewGroup;
import android.webkit.ConsoleMessage;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

public class MapActivity extends Activity {

    private static final int BG = 0xFF0B0D10;
    private static final int TEXT = 0xFFE8EAED;
    private static final int MUTED = 0xFF9AA1AC;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        double lat = getIntent().getDoubleExtra("lat", Double.NaN);
        double lon = getIntent().getDoubleExtra("lon", Double.NaN);
        String label = getIntent().getStringExtra("label");
        if (label == null) label = "";
        final String finalLabel = label;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = 0, bottom = 0;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                top = bars.top;
                bottom = bars.bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            v.setPadding(0, top, 0, bottom);
            return insets;
        });

        WebView web = new WebView(this);
        web.setBackgroundColor(BG);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setBuiltInZoomControls(false);
        s.setSupportZoom(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage cm) {
                Log.i("IPMap", cm.message());
                return true;
            }
        });
        root.addView(web, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        String url = String.format(Locale.US,
                "file:///android_asset/map.html?lat=%f&lon=%f&label=%s",
                lat, lon, Uri.encode(label));
        web.loadUrl(url);

        // bottom bar: coordinates + open in maps
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(android.view.Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(0xFF12151A);
        bar.setPadding(dp(18), dp(12), dp(12), dp(12));

        TextView coords = new TextView(this);
        coords.setTextColor(MUTED);
        coords.setTextSize(13);
        coords.setText(String.format(Locale.US, "%.4f, %.4f", lat, lon));
        bar.addView(coords, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView open = new TextView(this);
        open.setText("Open in Maps");
        open.setTextColor(Color.WHITE);
        open.setTextSize(14);
        open.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(0xFF4C8DFF);
        pill.setCornerRadius(dp(20));
        open.setBackground(pill);
        open.setPadding(dp(18), dp(10), dp(18), dp(10));
        open.setOnClickListener(v -> {
            String q = String.format(Locale.US, "geo:0,0?q=%f,%f(%s)", lat, lon,
                    Uri.encode(finalLabel.replace('\n', ' ')));
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(q)));
            } catch (Exception ignored) {
            }
        });
        bar.addView(open);

        root.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(root);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
