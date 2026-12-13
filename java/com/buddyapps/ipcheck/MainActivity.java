package com.buddyapps.ipcheck;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    // colours
    private static final int BG        = 0xFF0B0D10;
    private static final int CARD      = 0xFF16191F;
    private static final int CARD_EDGE = 0xFF262B33;
    private static final int TEXT      = 0xFFE8EAED;
    private static final int MUTED     = 0xFF9AA1AC;
    private static final int ACCENT    = 0xFF4C8DFF;
    private static final int RED       = 0xFFFF5C5C;
    private static final int ORANGE    = 0xFFFFA94D;
    private static final int GREEN     = 0xFF48D07A;

    private static final Pattern IPV4 = Pattern.compile(
            "^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$");

    private EditText input;
    private Button checkBtn;
    private Button myIpBtn;
    private ProgressBar spinner;
    private TextView status;
    private LinearLayout results;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private boolean busy = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        final int padSide = dp(20), padTop = dp(28), padBottom = dp(28);
        root.setPadding(padSide, padTop, padSide, padBottom);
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
            v.setPadding(padSide, padTop + top, padSide, padBottom + bottom);
            return insets;
        });
        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = tv("IP Check", 30, TEXT, true);
        root.addView(title);

        TextView subtitle = tv("Find out whether an IP address belongs to a VPN, proxy, Tor node or datacenter.",
                14, MUTED, false);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(6);
        root.addView(subtitle, subLp);

        // input
        input = new EditText(this);
        input.setHint("IP address, e.g. 8.8.8.8");
        input.setHintTextColor(0xFF6B7280);
        input.setTextColor(TEXT);
        input.setTextSize(17);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_ACTION_GO);
        input.setBackground(roundRect(0xFF1B1F26, 14, 0xFF2B3139, 1));
        input.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams inLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        inLp.topMargin = dp(22);
        root.addView(input, inLp);

        // buttons
        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        checkBtn = new Button(this);
        checkBtn.setText("Check IP");
        checkBtn.setAllCaps(false);
        checkBtn.setTextSize(16);
        checkBtn.setTypeface(Typeface.DEFAULT_BOLD);
        checkBtn.setTextColor(0xFF07121F);
        checkBtn.setBackground(roundRect(ACCENT, 14, 0, 0));
        checkBtn.setPadding(0, dp(13), 0, dp(13));
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1.7f);
        b1.rightMargin = dp(10);
        btnRow.addView(checkBtn, b1);

        myIpBtn = new Button(this);
        myIpBtn.setText("My IP");
        myIpBtn.setAllCaps(false);
        myIpBtn.setTextSize(16);
        myIpBtn.setTextColor(TEXT);
        myIpBtn.setBackground(roundRect(0xFF1B1F26, 14, 0xFF2B3139, 1));
        myIpBtn.setPadding(0, dp(13), 0, dp(13));
        LinearLayout.LayoutParams b2 = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        btnRow.addView(myIpBtn, b2);

        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(12);
        root.addView(btnRow, rowLp);

        // loading
        LinearLayout loading = new LinearLayout(this);
        loading.setOrientation(LinearLayout.HORIZONTAL);
        loading.setGravity(Gravity.CENTER_VERTICAL);
        spinner = new ProgressBar(this);
        spinner.setIndeterminate(true);
        spinner.setVisibility(View.GONE);
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(dp(22), dp(22));
        loading.addView(spinner, spLp);
        status = tv("", 13, MUTED, false);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.leftMargin = dp(10);
        loading.addView(status, stLp);
        LinearLayout.LayoutParams loadLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        loadLp.topMargin = dp(14);
        root.addView(loading, loadLp);

        // results container
        results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams resLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        resLp.topMargin = dp(10);
        root.addView(results, resLp);

        // footer
        TextView footer = tv("Checked with proxycheck.io, ip-api.com and the Tor exit-node list. "
                + "Detection is based on public data, so it is a strong hint, not a guarantee.",
                11, 0xFF6B7280, false);
        LinearLayout.LayoutParams fLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fLp.topMargin = dp(22);
        root.addView(footer, fLp);

        setContentView(scroll);

        checkBtn.setOnClickListener(v -> {
            hideKeyboard();
            doCheck(input.getText().toString().trim());
        });
        myIpBtn.setOnClickListener(v -> doMyIp());
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO) {
                hideKeyboard();
                doCheck(input.getText().toString().trim());
                return true;
            }
            return false;
        });
    }

    private void hideKeyboard() {
        try {
            android.view.inputmethod.InputMethodManager im =
                    (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (im != null) im.hideSoftInputFromWindow(input.getWindowToken(), 0);
        } catch (Exception ignored) {
        }
    }

    // ---------------------------------------------------------------- checks

    private void doCheck(String ip) {
        if (busy) return;
        if (ip.isEmpty()) {
            toast("Type an IP address first");
            return;
        }
        if (!looksLikeIp(ip)) {
            toast("That does not look like an IPv4 or IPv6 address");
            return;
        }
        start(ip, false);
    }

    private void doMyIp() {
        if (busy) return;
        start(null, true);
    }

    private void start(final String givenIp, final boolean findMyIp) {
        busy = true;
        setLoading(true, findMyIp ? "Finding your IP…" : "Checking…");
        executor.execute(() -> {
            String ip = givenIp;
            if (findMyIp) {
                try {
                    ip = get("https://api.ipify.org", 9000).trim();
                } catch (Exception ignored) {
                    ip = null;
                }
                if (ip == null || !looksLikeIp(ip)) {
                    final String msg = "Could not get your IP address";
                    runOnUiThread(() -> {
                        busy = false;
                        setLoading(false, "");
                        toast(msg);
                    });
                    return;
                }
            }
            final String realIp = ip;
            final Report r = lookup(realIp);
            runOnUiThread(() -> {
                busy = false;
                setLoading(false, "");
                input.setText(realIp);
                input.setSelection(realIp.length());
                show(r);
            });
        });
    }

    private Report lookup(String ip) {
        Report r = new Report();
        r.ip = ip;
        r.isV6 = ip.contains(":");
        r.privateIp = isPrivate(ip);
        if (r.privateIp) return r;

        // --- ip-api.com (free, no key): proxy + hosting flags
        try {
            String body = get("http://ip-api.com/json/" + ip
                    + "?fields=status,message,country,city,isp,org,as,asname,proxy,hosting,mobile,query,lat,lon", 12000);
            JSONObject o = new JSONObject(body);
            if ("success".equals(o.optString("status"))) {
                r.iaOk = true;
                r.iaCountry = o.optString("country", "");
                r.iaCity = o.optString("city", "");
                r.iaIsp = o.optString("isp", "");
                r.iaOrg = o.optString("org", "");
                r.iaAs = o.optString("as", "");
                r.iaAsName = o.optString("asname", "");
                r.iaProxy = o.optBoolean("proxy", false);
                r.iaHosting = o.optBoolean("hosting", false);
                r.iaMobile = o.optBoolean("mobile", false);
                r.iaLat = o.optDouble("lat", Double.NaN);
                r.iaLon = o.optDouble("lon", Double.NaN);
            } else {
                r.iaError = o.optString("message", "failed");
            }
        } catch (Exception e) {
            r.iaError = "no answer";
        }

        // --- proxycheck.io (free, no key): VPN / proxy / Tor classification
        if (!r.isV6) {
            try {
                String body = get("https://proxycheck.io/v2/" + ip + "?vpn=1&asn=1", 12000);
                JSONObject root = new JSONObject(body);
                String st = root.optString("status", "");
                if ("ok".equals(st) || "warning".equals(st)) {
                    Iterator<String> keys = root.keys();
                    while (keys.hasNext()) {
                        String k = keys.next();
                        if ("status".equals(k) || "message".equals(k) || "query_time".equals(k)) continue;
                        JSONObject o = root.optJSONObject(k);
                        if (o == null) continue;
                        r.pcOk = true;
                        r.pcProxy = "yes".equalsIgnoreCase(o.optString("proxy", "no"));
                        r.pcType = o.optString("type", "");
                        r.pcProvider = o.optString("provider", "");
                        r.pcOrg = o.optString("organisation", "");
                        r.pcAsn = o.optString("asn", "");
                        r.pcCountry = o.optString("country", "");
                        r.pcCity = o.optString("city", "");
                        r.pcHostname = o.optString("hostname", "");
                        r.pcLat = o.optDouble("latitude", Double.NaN);
                        r.pcLon = o.optDouble("longitude", Double.NaN);
                        break;
                    }
                } else {
                    r.pcError = root.optString("message", st);
                }
            } catch (Exception e) {
                r.pcError = "no answer";
            }

            // --- Tor exit list (cached for a day)
            try {
                r.tor = torExitNodes().contains(ip);
            } catch (Exception ignored) {
                r.tor = false;
            }
            String h = r.pcHostname.toLowerCase();
            if (h.contains("tor-exit") || h.startsWith("exit.") || h.contains(".tor.")) r.tor = true;
        }

        // --- merge
        r.country = first(r.pcCountry, r.iaCountry);
        r.city = first(r.pcCity, r.iaCity);
        r.isp = first(r.pcProvider, r.iaIsp);
        r.org = first(r.pcOrg, r.iaOrg);
        r.asn = first(r.pcAsn, r.iaAs, r.iaAsName);
        r.hostname = r.pcHostname;

        r.lat = !Double.isNaN(r.iaLat) ? r.iaLat : r.pcLat;
        r.lon = !Double.isNaN(r.iaLon) ? r.iaLon : r.pcLon;
        r.hasCoords = !Double.isNaN(r.lat) && !Double.isNaN(r.lon)
                && (r.lat != 0.0 || r.lon != 0.0);

        r.flagProxy = r.pcProxy || r.iaProxy || r.tor;
        r.flagHosting = r.iaHosting || r.pcType.toLowerCase().contains("hosting");
        return r;
    }

    private static String first(String... vals) {
        for (String v : vals) {
            if (v != null && !v.isEmpty()) return v;
        }
        return "";
    }

    // ------------------------------------------------------------- rendering

    private void show(Report r) {
        results.removeAllViews();

        if (r.privateIp) {
            LinearLayout card = card();
            card.addView(tv("PRIVATE ADDRESS", 12, MUTED, true));
            card.addView(tv(r.ip, 24, TEXT, true));
            card.addView(tv("This is a local network address, so it can't belong to a VPN or to anyone else.",
                    13, MUTED, false));
            results.addView(card);
            return;
        }

        if (!r.iaOk && !r.pcOk) {
            LinearLayout card = card();
            card.addView(tv("COULD NOT CHECK", 20, ORANGE, true));
            card.addView(tv("No usable answer for " + r.ip + ".", 13, MUTED, false));
            if (r.iaError != null && !r.iaError.isEmpty()) {
                card.addView(tv("ip-api: " + r.iaError, 12, MUTED, false));
            }
            if (r.pcError != null && !r.pcError.isEmpty()) {
                card.addView(tv("proxycheck: " + r.pcError, 12, MUTED, false));
            }
            card.addView(tv("Tips: check the address, or try again in a moment if a free service is rate limited.",
                    12, MUTED, false));
            results.addView(card);
            return;
        }

        int verdictColor;
        String verdict;
        String explanation;
        if (r.flagProxy) {
            verdictColor = RED;
            verdict = "VPN / PROXY DETECTED";
            if (r.tor) {
                explanation = "This address is listed as a Tor exit node.";
            } else if (r.pcProxy) {
                if (r.pcType.isEmpty()) {
                    explanation = "Flagged as a VPN or proxy by proxycheck.io.";
                } else {
                    explanation = "Flagged as " + r.pcType + " by proxycheck.io.";
                }
            } else if (r.iaProxy) {
                explanation = "Flagged as a proxy or VPN by ip-api.com.";
            } else {
                explanation = "Flagged as a VPN or proxy by the lookup services.";
            }
        } else if (r.flagHosting) {
            verdictColor = ORANGE;
            verdict = "DATACENTER NETWORK";
            explanation = "This is a cloud/hosting range. Not flagged as a VPN, but many VPNs run on such ranges.";
        } else {
            verdictColor = GREEN;
            verdict = "NO VPN DETECTED";
            explanation = "Looks like a normal home or mobile connection.";
        }

        LinearLayout card = card();

        TextView badge = tv(verdict, 12, verdictColor, true);
        badge.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        card.addView(badge, bLp);

        TextView head = tv(r.ip, 26, TEXT, true);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hLp.topMargin = dp(6);
        card.addView(head, hLp);

        String place = join(", ", r.city, r.country);
        if (!place.isEmpty()) card.addView(tv(place, 14, MUTED, false));
        card.addView(tv(explanation, 13, MUTED, false));

        if (r.hasCoords) {
            Button mapBtn = new Button(this);
            mapBtn.setText("Show on map");
            mapBtn.setAllCaps(false);
            mapBtn.setTextSize(15);
            mapBtn.setTypeface(Typeface.DEFAULT_BOLD);
            mapBtn.setTextColor(ACCENT);
            mapBtn.setBackground(roundRect(0xFF1B1F26, 12, 0xFF2B3139, 1));
            LinearLayout.LayoutParams mbLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            mbLp.topMargin = dp(14);
            final Report fr = r;
            mapBtn.setOnClickListener(v -> {
                Intent i = new Intent(MainActivity.this, MapActivity.class);
                i.putExtra("lat", fr.lat);
                i.putExtra("lon", fr.lon);
                i.putExtra("label", fr.ip + "\n" + join(", ", fr.city, fr.country));
                startActivity(i);
            });
            card.addView(mapBtn, mbLp);
        }

        card.addView(divider());

        addRow(card, "ISP", r.isp);
        addRow(card, "Organisation", r.org);
        addRow(card, "ASN", r.asn);
        if (r.hasCoords) {
            addRow(card, "Coordinates", String.format(Locale.US, "%.4f, %.4f", r.lat, r.lon));
        }
        if (r.hostname != null && !r.hostname.isEmpty()) addRow(card, "Hostname", r.hostname);
        if (r.iaMobile) addRow(card, "Connection", "Mobile network");

        card.addView(divider());
        card.addView(tv("SIGNALS", 11, 0xFF6B7280, true));

        String pcLine;
        if (r.isV6) {
            pcLine = "not checked for IPv6";
        } else if (r.pcOk) {
            pcLine = "proxy: " + (r.pcProxy ? "YES" : "no")
                    + (r.pcType.isEmpty() ? "" : " · type: " + r.pcType);
        } else {
            pcLine = "unavailable" + (r.pcError == null || r.pcError.isEmpty() ? "" : " (" + r.pcError + ")");
        }
        addRow(card, "proxycheck.io", pcLine);

        String iaLine;
        if (r.iaOk) {
            iaLine = "proxy: " + (r.iaProxy ? "YES" : "no") + " · hosting: " + (r.iaHosting ? "yes" : "no");
        } else {
            iaLine = "unavailable" + (r.iaError == null || r.iaError.isEmpty() ? "" : " (" + r.iaError + ")");
        }
        addRow(card, "ip-api.com", iaLine);

        addRow(card, "Tor exit list", r.isV6 ? "not checked for IPv6"
                : (r.tor ? "YES — listed exit node" : "no"));

        results.addView(card);
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundRect(CARD, 18, CARD_EDGE, 1));
        card.setPadding(dp(18), dp(16), dp(18), dp(18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        card.setLayoutParams(lp);
        return card;
    }

    private View divider() {
        View v = new View(this);
        v.setBackgroundColor(0xFF23282F);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        lp.topMargin = dp(14);
        lp.bottomMargin = dp(10);
        v.setLayoutParams(lp);
        return v;
    }

    private void addRow(LinearLayout parent, String label, String value) {
        if (value == null || value.isEmpty()) return;
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.topMargin = dp(6);

        TextView l = tv(label, 12, 0xFF7C8593, false);
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0.42f);
        row.addView(l, lLp);

        TextView v = tv(value, 13, TEXT, false);
        LinearLayout.LayoutParams vLp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 0.58f);
        row.addView(v, vLp);

        parent.addView(row, rLp);
    }

    private TextView tv(String s, int sizeSp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sizeSp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLineSpacing(dp(3), 1f);
        return t;
    }

    private GradientDrawable roundRect(int fill, int radiusDp, int stroke, int strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (stroke != 0 && strokeDp > 0) g.setStroke(dp(strokeDp), stroke);
        return g;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void setLoading(boolean loading, String text) {
        spinner.setVisibility(loading ? View.VISIBLE : View.GONE);
        status.setText(text);
        checkBtn.setEnabled(!loading);
        myIpBtn.setEnabled(!loading);
        checkBtn.setAlpha(loading ? 0.6f : 1f);
        myIpBtn.setAlpha(loading ? 0.6f : 1f);
        if (loading) results.removeAllViews();
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    // ------------------------------------------------------------------ net

    private static String get(String urlStr, int timeoutMs) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        c.setConnectTimeout(timeoutMs);
        c.setReadTimeout(timeoutMs);
        c.setRequestProperty("User-Agent", "IPCheck/1.0 (Android)");
        c.setRequestProperty("Accept", "application/json, text/plain, */*");
        try {
            int code = c.getResponseCode();
            InputStream is = (code >= 200 && code < 300) ? c.getInputStream() : c.getErrorStream();
            if (is == null) throw new java.io.IOException("HTTP " + code);
            BufferedReader reader = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line).append('\n');
            reader.close();
            return sb.toString();
        } finally {
            c.disconnect();
        }
    }

    private Set<String> torExitNodes() {
        Set<String> set = new HashSet<>();
        File f = new File(getFilesDir(), "tor-exit-list.txt");
        boolean fresh = f.exists() && (System.currentTimeMillis() - f.lastModified()) < 24L * 3600L * 1000L;
        if (!fresh) {
            try {
                String body = get("https://check.torproject.org/torbulkexitlist", 9000);
                if (body != null && body.contains(".")) {
                    FileOutputStream out = new FileOutputStream(f);
                    out.write(body.getBytes("UTF-8"));
                    out.close();
                }
            } catch (Exception ignored) {
            }
        }
        if (f.exists()) {
            try {
                BufferedReader reader = new BufferedReader(new java.io.FileReader(f));
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (!line.isEmpty()) set.add(line);
                }
                reader.close();
            } catch (Exception ignored) {
            }
        }
        return set;
    }

    private static boolean isPrivate(String ip) {
        if (ip.contains(":")) {
            String s = ip.toLowerCase();
            return s.equals("::1") || s.startsWith("fc") || s.startsWith("fd")
                    || s.startsWith("fe80") || s.startsWith("::ffff:127.");
        }
        String[] p = ip.split("\\.");
        if (p.length != 4) return false;
        int a, b;
        try {
            a = Integer.parseInt(p[0]);
            b = Integer.parseInt(p[1]);
        } catch (NumberFormatException e) {
            return false;
        }
        return a == 10 || a == 127 || a == 0
                || (a == 192 && b == 168)
                || (a == 172 && b >= 16 && b <= 31)
                || (a == 169 && b == 254)
                || (a == 100 && b >= 64 && b <= 127);
    }

    private static boolean looksLikeIp(String s) {
        if (s == null || s.isEmpty() || s.length() > 45) return false;
        if (IPV4.matcher(s).matches()) return true;
        if (s.indexOf(':') >= 0 && s.matches("^[0-9a-fA-F:.]+$")) return true;
        return false;
    }

    private static String join(String sep, String a, String b) {
        StringBuilder sb = new StringBuilder();
        if (a != null && !a.isEmpty()) sb.append(a);
        if (b != null && !b.isEmpty()) {
            if (sb.length() > 0) sb.append(sep);
            sb.append(b);
        }
        return sb.toString();
    }

    // ----------------------------------------------------------------- data

    static class Report {
        String ip = "";
        boolean isV6 = false;
        boolean privateIp = false;

        boolean iaOk = false;
        String iaCountry = "", iaCity = "", iaIsp = "", iaOrg = "", iaAs = "", iaAsName = "";
        boolean iaProxy = false, iaHosting = false, iaMobile = false;
        double iaLat = Double.NaN, iaLon = Double.NaN;
        String iaError = "";

        boolean pcOk = false;
        boolean pcProxy = false;
        String pcType = "", pcProvider = "", pcOrg = "", pcAsn = "", pcCountry = "", pcCity = "";
        String pcHostname = "";
        double pcLat = Double.NaN, pcLon = Double.NaN;
        String pcError = "";

        boolean tor = false;

        String country = "", city = "", isp = "", org = "", asn = "", hostname = "";
        boolean flagProxy = false, flagHosting = false;
        double lat = Double.NaN, lon = Double.NaN;
        boolean hasCoords = false;
    }
}
