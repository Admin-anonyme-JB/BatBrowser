package com.battrap.browser;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoResult;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoView;

public class MainActivity extends Activity {
    private static final int BG = 0xFF171512;
    private static final int SURFACE = 0xFF24211D;
    private static final int FIELD = 0xFF302C26;
    private static final int FG = 0xFFF4EFE7;
    private static final int MUTED = 0xFFAAA197;
    private static final int ACCENT = 0xFFF08A45;

    private GeckoSession session;
    private GeckoView browser;
    private LinearLayout root, browserBar;
    private EditText browserAddress;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);

        GeckoRuntime runtime = GeckoRuntime.create(this);
        session = new GeckoSession();
        session.open(runtime);
        session.setNavigationDelegate(new GeckoSession.NavigationDelegate() {
            @Override
            public GeckoResult<org.mozilla.geckoview.AllowOrDeny> onLoadRequest(
                    GeckoSession currentSession,
                    GeckoSession.NavigationDelegate.LoadRequest request) {
                if (request.target == GeckoSession.NavigationDelegate.TARGET_WINDOW_NEW) {
                    // Open links that request a new tab in the current browser view.
                    currentSession.loadUri(request.uri);
                    return GeckoResult.deny();
                }
                return GeckoResult.allow();
            }
        });

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        browserBar = makeBrowserBar();
        browser = new GeckoView(this);
        browser.setSession(session);

        root.addView(browserBar, new LinearLayout.LayoutParams(-1, dp(62)));
        root.addView(browser, new LinearLayout.LayoutParams(-1, 0, 1));
        browserBar.setVisibility(View.GONE);
        browser.setVisibility(View.GONE);

        setContentView(root);
        showHome();
    }

    private LinearLayout makeBrowserBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(10), dp(8), dp(10), dp(8));
        bar.setBackgroundColor(BG);

        Button home = smallButton("⌂");
        home.setOnClickListener(v -> showHome());

        browserAddress = new EditText(this);
        browserAddress.setSingleLine(true);
        browserAddress.setTextSize(14);
        browserAddress.setTextColor(FG);
        browserAddress.setHintTextColor(MUTED);
        browserAddress.setHint("Rechercher ou saisir une adresse");
        browserAddress.setInputType(InputType.TYPE_CLASS_TEXT);
        browserAddress.setImeOptions(EditorInfo.IME_ACTION_GO);
        browserAddress.setPadding(dp(14), 0, dp(14), 0);
        browserAddress.setBackground(round(FIELD, 18));

        Button go = smallButton("↗");
        go.setOnClickListener(v -> navigate(browserAddress.getText().toString()));
        browserAddress.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_GO) {
                navigate(browserAddress.getText().toString());
                return true;
            }
            return false;
        });

        LinearLayout.LayoutParams fieldParams = new LinearLayout.LayoutParams(0, dp(44), 1);
        fieldParams.setMargins(dp(9), 0, dp(9), 0);
        bar.addView(home, new LinearLayout.LayoutParams(dp(42), dp(44)));
        bar.addView(browserAddress, fieldParams);
        bar.addView(go, new LinearLayout.LayoutParams(dp(44), dp(44)));
        return bar;
    }

    private void showHome() {
        browser.setVisibility(View.GONE);
        browserBar.setVisibility(View.GONE);

        View old = root.findViewWithTag("home");
        if (old != null) root.removeView(old);

        ScrollView scroll = new ScrollView(this);
        scroll.setTag("home");
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(23), dp(25), dp(23), dp(26));
        page.setBackgroundColor(BG);
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));

        LinearLayout brand = new LinearLayout(this);
        brand.setGravity(Gravity.CENTER_VERTICAL);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.batbrowser_logo);
        brand.addView(logo, new LinearLayout.LayoutParams(dp(48), dp(48)));

        LinearLayout wordmark = new LinearLayout(this);
        wordmark.setOrientation(LinearLayout.VERTICAL);
        wordmark.setPadding(dp(12), 0, 0, 0);
        wordmark.addView(label("BATBROWSER", 17, FG, true));
        wordmark.addView(label("NAVIGATEUR WEB", 10, MUTED, true));
        brand.addView(wordmark, new LinearLayout.LayoutParams(0, -2, 1));

        TextView beta = label("BÊTA", 10, ACCENT, true);
        beta.setPadding(dp(12), dp(7), dp(12), dp(7));
        beta.setBackground(round(0xFF33251C, 30));
        brand.addView(beta);
        page.addView(brand);

        TextView eyebrow = label("VOTRE NAVIGATEUR", 11, ACCENT, true);
        LinearLayout.LayoutParams eyebrowParams = new LinearLayout.LayoutParams(-2, -2);
        eyebrowParams.topMargin = dp(62);
        page.addView(eyebrow, eyebrowParams);

        TextView title = label("Internet.\nSans détour.", 38, FG, true);
        title.setLineSpacing(dp(1), 1.0f);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(13);
        page.addView(title, titleParams);

        TextView subtitle = label(
            "Ouvrez un site ou lancez une recherche depuis un seul endroit.",
            15, MUTED, false
        );
        subtitle.setLineSpacing(dp(4), 1.0f);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.topMargin = dp(13);
        page.addView(subtitle, subtitleParams);

        LinearLayout searchCard = new LinearLayout(this);
        searchCard.setOrientation(LinearLayout.VERTICAL);
        searchCard.setPadding(dp(14), dp(14), dp(14), dp(14));
        searchCard.setBackground(round(SURFACE, 22));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.topMargin = dp(32);
        page.addView(searchCard, cardParams);

        LinearLayout addressRow = new LinearLayout(this);
        addressRow.setGravity(Gravity.CENTER_VERTICAL);
        addressRow.setPadding(dp(13), 0, dp(7), 0);
        addressRow.setBackground(round(FIELD, 16));

        TextView searchIcon = label("⌕", 25, MUTED, false);
        searchIcon.setGravity(Gravity.CENTER);
        addressRow.addView(searchIcon, new LinearLayout.LayoutParams(dp(30), dp(52)));

        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextSize(15);
        input.setTextColor(FG);
        input.setHintTextColor(MUTED);
        input.setHint("Rechercher ou saisir une adresse");
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setImeOptions(EditorInfo.IME_ACTION_GO);
        input.setPadding(dp(5), 0, dp(5), 0);
        input.setBackgroundColor(Color.TRANSPARENT);
        addressRow.addView(input, new LinearLayout.LayoutParams(0, dp(52), 1));

        Button open = smallButton("↗");
        open.setBackground(round(ACCENT, 13));
        open.setTextColor(0xFF21160F);
        addressRow.addView(open, new LinearLayout.LayoutParams(dp(42), dp(42)));
        searchCard.addView(addressRow);

        open.setOnClickListener(v -> navigate(input.getText().toString()));
        input.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_GO) {
                navigate(input.getText().toString());
                return true;
            }
            return false;
        });

        TextView hint = label("Un nom de site, une adresse ou quelques mots…", 12, MUTED, false);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
        hintParams.topMargin = dp(13);
        page.addView(hint, hintParams);

        View separator = new View(this);
        separator.setBackgroundColor(0xFF39342D);
        LinearLayout.LayoutParams separatorParams = new LinearLayout.LayoutParams(-1, dp(1));
        separatorParams.topMargin = dp(46);
        page.addView(separator, separatorParams);

        TextView footer = label("BATBROWSER  •  PROPULSÉ PAR GECKOVIEW", 10, MUTED, true);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(-1, -2);
        footerParams.topMargin = dp(20);
        page.addView(footer, footerParams);

        root.addView(scroll, 0, new LinearLayout.LayoutParams(-1, -1));
    }

    private void navigate(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) return;

        String url;
        if (value.matches("(?i)^https?://.*")) {
            url = value;
        } else if (looksLikeAddress(value)) {
            url = "https://" + value;
        } else {
            // Search text is handled without sending it to DuckDuckGo.
            url = "https://www.startpage.com/sp/search?query=" + Uri.encode(value);
        }

        Uri parsed = Uri.parse(url);
        String scheme = parsed.getScheme();
        if (parsed.getHost() == null ||
            (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme))) {
            Toast.makeText(this, "Adresse invalide.", Toast.LENGTH_SHORT).show();
            return;
        }

        View home = root.findViewWithTag("home");
        if (home != null) root.removeView(home);

        browserBar.setVisibility(View.VISIBLE);
        browser.setVisibility(View.VISIBLE);
        browserAddress.setText(url);
        session.loadUri(url);
    }

    private boolean looksLikeAddress(String value) {
        if (value.contains(" ")) return false;
        return value.matches("(?i)^(localhost|(?:[a-z0-9](?:[a-z0-9-]*[a-z0-9])?\\.)+[a-z]{2,})(:\\d+)?(/.*)?$");
    }

    private Button smallButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(19);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setTextColor(FG);
        b.setBackground(round(FIELD, 14));
        return b;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onBackPressed() {
        if (browser.getVisibility() == View.VISIBLE) showHome();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (session != null) session.close();
        super.onDestroy();
    }
}