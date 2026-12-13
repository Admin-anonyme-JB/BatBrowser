package com.battrap.browser;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoResult;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoView;
import org.mozilla.geckoview.GeckoRuntimeSettings;
import org.mozilla.geckoview.ContentBlocking;
import org.mozilla.geckoview.StorageController;

import com.wireguard.android.backend.GoBackend;
import com.wireguard.android.backend.Tunnel;
import com.wireguard.config.Config;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int BG = 0xFF171512;
    private static final int SURFACE = 0xFF24211D;
    private static final int FIELD = 0xFF302C26;
    private static final int FG = 0xFFF4EFE7;
    private static final int MUTED = 0xFFAAA197;
    private static final int ACCENT = 0xFFF08A45;

    private GeckoRuntime runtime;
    private GeckoSession session;
    private GeckoView browser;
    private FrameLayout browserHost;
    private LinearLayout root, browserBar;
    private EditText browserAddress;
    private Button backButton, tabsButton, clearAddressButton;
    private LinearLayout homeTabsBar;
    private Button homeTabsButton, homeNewTabButton;
    private final ArrayList<BrowserTab> tabs = new ArrayList<>();
    private BrowserTab activeTab;
    private static final int REQUEST_WALLPAPER = 2104;
    private static final String PREFS = "batbrowser_preferences";
    private static final String PREF_WALLPAPER = "home_wallpaper";

    private static class BrowserTab {
        final GeckoSession session;
        String url = "";
        boolean canGoBack = false;
        BrowserTab(GeckoSession session) { this.session = session; }
    }

    private static final int REQUEST_IMPORT_CONFIG = 2101;
    private static final int REQUEST_VPN_PERMISSION = 2102;
    private static final int REQUEST_IMPORT_OVPN = 2103;
    private GoBackend vpnBackend;
    private Config vpnConfig;
    private TextView vpnStatus;
    private Button vpnToggle;
    private boolean vpnActive = false;
    private final ExecutorService vpnExecutor = Executors.newSingleThreadExecutor();
    private final Tunnel vpnTunnel = new Tunnel() {
        @Override
        public String getName() {
            return "BATBROWSER";
        }

        @Override
        public void onStateChange(Tunnel.State newState) {
            runOnUiThread(() -> {
                vpnActive = newState == Tunnel.State.UP;
                updateVpnUi();
            });
        }
    };

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);

        vpnBackend = new GoBackend(getApplicationContext());

        ContentBlocking.Settings blockingSettings = new ContentBlocking.Settings.Builder()
            .antiTracking(ContentBlocking.AntiTracking.STRICT)
            .cookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_NON_TRACKERS)
            .cookiePurging(true)
            .strictSocialTrackingProtection(true)
            .queryParameterStrippingEnabled(true)
            .queryParameterStrippingPrivateBrowsingEnabled(true)
            .contentBlockingDatabase(true)
            .build();
        GeckoRuntimeSettings runtimeSettings = new GeckoRuntimeSettings.Builder()
            .contentBlocking(blockingSettings)
            .globalPrivacyControlEnabled(true)
            .build();
        runtime = GeckoRuntime.create(this, runtimeSettings);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        browserBar = makeBrowserBar();
        browser = new GeckoView(this);
        browserHost = new FrameLayout(this);
        browserHost.addView(browser, new FrameLayout.LayoutParams(-1, -1));

        root.addView(browserBar, new LinearLayout.LayoutParams(-1, dp(62)));
        root.addView(browserHost, new LinearLayout.LayoutParams(-1, 0, 1));
        browserBar.setVisibility(View.GONE);
        browserHost.setVisibility(View.GONE);

        setContentView(root);
        createTab("", true);
        showHome();
    }

    private LinearLayout makeBrowserBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(10), dp(8), dp(10), dp(8));
        bar.setBackgroundColor(BG);

        backButton = smallButton("‹");
        backButton.setOnClickListener(v -> handleBrowserBack());

        Button home = smallButton("⌂");
        home.setOnClickListener(v -> showHome());

        browserAddress = new EditText(this);
        browserAddress.setSingleLine(true);
        browserAddress.setTextSize(14);
        browserAddress.setTextColor(FG);
        browserAddress.setHintTextColor(MUTED);
        browserAddress.setHint("Rechercher ou saisir une adresse");
        browserAddress.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        browserAddress.setImeOptions(EditorInfo.IME_ACTION_GO);
        browserAddress.setImeActionLabel("Ouvrir", EditorInfo.IME_ACTION_GO);
        browserAddress.setSelectAllOnFocus(true);
        browserAddress.setPadding(dp(14), 0, dp(14), 0);
        browserAddress.setBackground(round(FIELD, 18));

        clearAddressButton = smallButton("×");
        clearAddressButton.setTextSize(18);
        clearAddressButton.setContentDescription("Effacer l’adresse");
        clearAddressButton.setOnClickListener(v -> {
            browserAddress.setText("");
            browserAddress.requestFocus();
        });

        Button go = smallButton("↗");
        go.setContentDescription("Ouvrir l’adresse ou lancer la recherche");
        go.setOnClickListener(v -> navigate(browserAddress.getText().toString()));

        tabsButton = smallButton("□ 1");
        tabsButton.setContentDescription("Afficher les onglets ouverts");
        tabsButton.setTextSize(12);
        tabsButton.setOnClickListener(v -> showTabsDialog());
        browserAddress.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_GO) {
                navigate(browserAddress.getText().toString());
                return true;
            }
            return false;
        });

        LinearLayout.LayoutParams fieldParams = new LinearLayout.LayoutParams(0, dp(44), 1);
        fieldParams.setMargins(dp(9), 0, dp(9), 0);
        bar.addView(backButton, new LinearLayout.LayoutParams(dp(38), dp(44)));
        LinearLayout.LayoutParams homeParams = new LinearLayout.LayoutParams(dp(38), dp(44));
        homeParams.setMargins(dp(4), 0, 0, 0);
        bar.addView(home, homeParams);
        bar.addView(browserAddress, fieldParams);
        bar.addView(clearAddressButton, new LinearLayout.LayoutParams(dp(32), dp(44)));
        bar.addView(go, new LinearLayout.LayoutParams(dp(40), dp(44)));
        LinearLayout.LayoutParams tabsParams = new LinearLayout.LayoutParams(dp(54), dp(44));
        tabsParams.setMargins(dp(4), 0, 0, 0);
        bar.addView(tabsButton, tabsParams);
        return bar;
    }

    private void showHome() {
        browser.setVisibility(View.GONE);
        browserBar.setVisibility(View.GONE);

        View old = root.findViewWithTag("home");
        if (old != null) root.removeView(old);
        View oldTabsBar = root.findViewWithTag("home_tabs_bar");
        if (oldTabsBar != null) root.removeView(oldTabsBar);

        ScrollView scroll = new ScrollView(this);
        scroll.setTag("home");
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(23), dp(25), dp(23), dp(26));
        page.setBackgroundColor(Color.TRANSPARENT);
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));
        applyHomeWallpaper(scroll);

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

        addVpnCard(page);
        addPrivacyCard(page);
        addWallpaperCard(page);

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

        root.addView(scroll, 0, new LinearLayout.LayoutParams(-1, 0, 1));
        homeTabsBar = buildHomeTabsBar();
        root.addView(homeTabsBar, 1, new LinearLayout.LayoutParams(-1, dp(62)));
    }

    private LinearLayout buildHomeTabsBar() {
        LinearLayout dock = new LinearLayout(this);
        dock.setTag("home_tabs_bar");
        dock.setGravity(Gravity.CENTER_VERTICAL);
        dock.setPadding(dp(16), dp(8), dp(16), dp(8));
        dock.setBackgroundColor(BG);

        homeTabsButton = smallButton("Onglets · " + tabs.size());
        homeTabsButton.setTextSize(13);
        homeTabsButton.setContentDescription("Gérer les onglets ouverts");
        homeTabsButton.setOnClickListener(v -> showTabsDialog());
        LinearLayout.LayoutParams tabsParams = new LinearLayout.LayoutParams(0, -1, 1);
        tabsParams.setMargins(0, 0, dp(8), 0);
        dock.addView(homeTabsButton, tabsParams);

        homeNewTabButton = smallButton("+ Nouvel onglet");
        homeNewTabButton.setTextSize(13);
        homeNewTabButton.setBackground(round(ACCENT, 14));
        homeNewTabButton.setTextColor(0xFF21160F);
        homeNewTabButton.setOnClickListener(v -> {
            createTab("", true);
            showHome();
        });
        dock.addView(homeNewTabButton, new LinearLayout.LayoutParams(dp(145), -1));
        return dock;
    }

    private void addPrivacyCard(LinearLayout page) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(round(SURFACE, 20));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(14);
        page.addView(card, params);

        card.addView(label("PROTECTION DE LA VIE PRIVÉE", 14, FG, true));
        TextView details = label(
            "Protection renforcée contre les traqueurs, empreintes numériques et mineurs de cryptomonnaie. "
            + "BATBROWSER envoie aussi le signal Global Privacy Control et retire certains paramètres de suivi des URL. "
            + "Cela bloque les traqueurs publicitaires connus, pas toutes les publicités.",
            11, MUTED, false
        );
        details.setLineSpacing(dp(3), 1.0f);
        LinearLayout.LayoutParams detailsParams = new LinearLayout.LayoutParams(-1, -2);
        detailsParams.topMargin = dp(9);
        card.addView(details, detailsParams);

        Button clearButton = smallButton("Effacer les données de navigation");
        clearButton.setTextSize(12);
        clearButton.setBackground(round(FIELD, 13));
        LinearLayout.LayoutParams clearParams = new LinearLayout.LayoutParams(-1, dp(44));
        clearParams.topMargin = dp(13);
        card.addView(clearButton, clearParams);
        clearButton.setOnClickListener(v -> clearBrowsingData());
    }

    private void clearBrowsingData() {
        Toast.makeText(this, "Effacement en cours…", Toast.LENGTH_SHORT).show();
        runtime.getStorageController().clearData(StorageController.ClearFlags.ALL).accept(
            value -> runOnUiThread(() ->
                Toast.makeText(this, "Données de navigation effacées.", Toast.LENGTH_LONG).show()
            ),
            error -> runOnUiThread(() ->
                Toast.makeText(this, "Impossible d’effacer toutes les données.", Toast.LENGTH_LONG).show()
            )
        );
    }

    private void addVpnCard(LinearLayout page) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(round(SURFACE, 20));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(24);
        page.addView(card, params);

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = label("VPN  ·  WIREGUARD", 14, FG, true);
        heading.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView protocol = label("OPEN SOURCE", 9, ACCENT, true);
        heading.addView(protocol);
        card.addView(heading);

        vpnStatus = label("Aucune configuration importée", 12, MUTED, false);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-1, -2);
        statusParams.topMargin = dp(10);
        card.addView(vpnStatus, statusParams);

        TextView explanation = label(
            "Le VPN protège le trafic de l’appareil selon les routes définies par le serveur. BATBROWSER ne fournit pas de serveur VPN.",
            11, MUTED, false
        );
        explanation.setLineSpacing(dp(2), 1.0f);
        LinearLayout.LayoutParams explanationParams = new LinearLayout.LayoutParams(-1, -2);
        explanationParams.topMargin = dp(8);
        card.addView(explanation, explanationParams);

        Button importButton = smallButton("Importer WireGuard (.conf)");
        importButton.setTextSize(12);
        importButton.setBackground(round(FIELD, 13));
        LinearLayout.LayoutParams importParams = new LinearLayout.LayoutParams(-1, dp(44));
        importParams.topMargin = dp(14);
        card.addView(importButton, importParams);
        importButton.setOnClickListener(v -> chooseVpnConfig());

        Button openVpnButton = smallButton("Importer OpenVPN (.ovpn)");
        openVpnButton.setTextSize(12);
        openVpnButton.setBackground(round(FIELD, 13));
        LinearLayout.LayoutParams openVpnParams = new LinearLayout.LayoutParams(-1, dp(44));
        openVpnParams.topMargin = dp(8);
        card.addView(openVpnButton, openVpnParams);
        openVpnButton.setOnClickListener(v -> chooseOpenVpnConfig());

        vpnToggle = smallButton("Importer avant de connecter");
        vpnToggle.setTextSize(12);
        vpnToggle.setEnabled(false);
        vpnToggle.setBackground(round(ACCENT, 13));
        vpnToggle.setTextColor(0xFF21160F);
        LinearLayout.LayoutParams toggleParams = new LinearLayout.LayoutParams(-1, dp(44));
        toggleParams.topMargin = dp(8);
        card.addView(vpnToggle, toggleParams);
        vpnToggle.setOnClickListener(v -> {
            if (vpnActive) disconnectVpn();
            else requestVpnPermissionAndConnect();
        });
    }

    private void chooseVpnConfig() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_TITLE, "Choisir une configuration WireGuard");
        startActivityForResult(intent, REQUEST_IMPORT_CONFIG);
    }

    private void chooseOpenVpnConfig() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_TITLE, "Choisir un profil OpenVPN .ovpn");
        startActivityForResult(intent, REQUEST_IMPORT_OVPN);
    }

    private void handOffOpenVpnProfile(Uri uri) {
        Intent open = new Intent(Intent.ACTION_VIEW);
        open.setDataAndType(uri, "*/*");
        open.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(Intent.createChooser(open, "Ouvrir avec une application OpenVPN"));
            Toast.makeText(this,
                "Choisis une application OpenVPN pour importer le profil.",
                Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this,
                "Aucune application compatible trouvée. Installe un client OpenVPN pour importer ce profil.",
                Toast.LENGTH_LONG).show();
        }
    }

    private void requestVpnPermissionAndConnect() {
        if (vpnConfig == null) {
            Toast.makeText(this, "Importe d’abord une configuration WireGuard.", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent permissionIntent = GoBackend.VpnService.prepare(this);
        if (permissionIntent != null) {
            startActivityForResult(permissionIntent, REQUEST_VPN_PERMISSION);
        } else {
            connectVpn();
        }
    }

    private void connectVpn() {
        vpnStatus.setText("Connexion WireGuard en cours…");
        vpnToggle.setEnabled(false);
        vpnExecutor.execute(() -> {
            try {
                vpnBackend.setState(vpnTunnel, Tunnel.State.UP, vpnConfig);
                runOnUiThread(() -> {
                    vpnActive = true;
                    updateVpnUi();
                    Toast.makeText(this, "VPN WireGuard connecté.", Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    vpnActive = false;
                    vpnStatus.setText("Connexion impossible : vérifie la configuration et le serveur.");
                    updateVpnUi();
                    Toast.makeText(this, "Échec de la connexion WireGuard.", Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void disconnectVpn() {
        vpnStatus.setText("Déconnexion…");
        vpnToggle.setEnabled(false);
        vpnExecutor.execute(() -> {
            try {
                vpnBackend.setState(vpnTunnel, Tunnel.State.DOWN, null);
                runOnUiThread(() -> {
                    vpnActive = false;
                    updateVpnUi();
                    Toast.makeText(this, "VPN déconnecté.", Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    vpnStatus.setText("Impossible de confirmer la déconnexion.");
                    updateVpnUi();
                });
            }
        });
    }

    private void updateVpnUi() {
        if (vpnToggle == null || vpnStatus == null) return;
        if (vpnActive) {
            vpnStatus.setText("Connecté · WireGuard actif");
            vpnToggle.setText("Déconnecter le VPN");
        } else {
            vpnStatus.setText(vpnConfig == null
                ? "Aucune configuration importée"
                : "Configuration importée · Prête à se connecter");
            vpnToggle.setText(vpnConfig == null
                ? "Importer avant de connecter"
                : "Connecter le VPN");
        }
        vpnToggle.setEnabled(vpnConfig != null);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_WALLPAPER && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) {
                try {
                    getContentResolver().takePersistableUriPermission(uri,
                        data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                        .putString(PREF_WALLPAPER, uri.toString()).apply();
                    Toast.makeText(this, "Fond d’écran enregistré.", Toast.LENGTH_SHORT).show();
                    showHome();
                } catch (Exception e) {
                    Toast.makeText(this, "Impossible d’enregistrer cette image.", Toast.LENGTH_LONG).show();
                }
            }
        } else if (requestCode == REQUEST_IMPORT_CONFIG && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri == null) return;
            try (InputStream input = getContentResolver().openInputStream(uri)) {
                if (input == null) throw new IllegalStateException("Fichier inaccessible");
                vpnConfig = Config.parse(input);
                updateVpnUi();
                Toast.makeText(this, "Configuration importée en mémoire.", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                vpnConfig = null;
                updateVpnUi();
                Toast.makeText(this, "Fichier WireGuard invalide ou illisible.", Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == REQUEST_IMPORT_OVPN && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) handOffOpenVpnProfile(uri);
        } else if (requestCode == REQUEST_VPN_PERMISSION) {
            if (resultCode == RESULT_OK) connectVpn();
            else Toast.makeText(this, "Autorisation VPN refusée.", Toast.LENGTH_SHORT).show();
        }
    }

    private void addWallpaperCard(LinearLayout page) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(round(SURFACE, 20));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(14);
        page.addView(card, params);
        card.addView(label("PERSONNALISER L’ACCUEIL", 14, FG, true));
        TextView description = label("Choisis une image de ton appareil comme fond d’écran de BATBROWSER.", 11, MUTED, false);
        LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(-1, -2);
        descParams.topMargin = dp(8);
        card.addView(description, descParams);
        Button choose = smallButton("Choisir un fond d’écran");
        choose.setTextSize(12);
        choose.setBackground(round(FIELD, 13));
        LinearLayout.LayoutParams chooseParams = new LinearLayout.LayoutParams(-1, dp(44));
        chooseParams.topMargin = dp(12);
        card.addView(choose, chooseParams);
        choose.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            startActivityForResult(intent, REQUEST_WALLPAPER);
        });
        Button reset = smallButton("Réinitialiser le fond");
        reset.setTextSize(12);
        reset.setBackground(round(FIELD, 13));
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(-1, dp(40));
        resetParams.topMargin = dp(7);
        card.addView(reset, resetParams);
        reset.setOnClickListener(v -> {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().remove(PREF_WALLPAPER).apply();
            Toast.makeText(this, "Fond d’écran réinitialisé.", Toast.LENGTH_SHORT).show();
            showHome();
        });
    }

    private void applyHomeWallpaper(ScrollView scroll) {
        String saved = getSharedPreferences(PREFS, MODE_PRIVATE).getString(PREF_WALLPAPER, null);
        if (saved == null) {
            scroll.setBackgroundColor(BG);
            return;
        }
        try (InputStream input = getContentResolver().openInputStream(Uri.parse(saved))) {
            Bitmap bitmap = BitmapFactory.decodeStream(input);
            if (bitmap != null) {
                BitmapDrawable drawable = new BitmapDrawable(getResources(), bitmap);
                drawable.setGravity(Gravity.FILL);
                scroll.setBackground(drawable);
            } else {
                scroll.setBackgroundColor(BG);
            }
        } catch (Exception e) {
            scroll.setBackgroundColor(BG);
        }
    }

    private BrowserTab createTab(String initialUri, boolean activate) {
        return createTab(initialUri, activate, true);
    }

    private BrowserTab createTab(String initialUri, boolean activate, boolean openImmediately) {
        GeckoSession newSession = new GeckoSession();
        newSession.getSettings().setUseTrackingProtection(true);
        if (openImmediately) newSession.open(runtime);
        BrowserTab tab = new BrowserTab(newSession);
        if (initialUri != null) tab.url = initialUri;
        newSession.setNavigationDelegate(new GeckoSession.NavigationDelegate() {
            @Override
            public GeckoResult<org.mozilla.geckoview.AllowOrDeny> onLoadRequest(
                    GeckoSession currentSession,
                    GeckoSession.NavigationDelegate.LoadRequest request) {
                String scheme = Uri.parse(request.uri).getScheme();
                if (scheme != null && !"http".equalsIgnoreCase(scheme)
                    && !"https".equalsIgnoreCase(scheme)
                    && !"about".equalsIgnoreCase(scheme)
                    && !"blob".equalsIgnoreCase(scheme)
                    && !"data".equalsIgnoreCase(scheme)) {
                    return GeckoResult.deny();
                }
                return GeckoResult.allow();
            }

            @Override
            public void onCanGoBack(GeckoSession currentSession, boolean canGoBack) {
                tab.canGoBack = canGoBack;
                if (activeTab == tab) updateBackButton();
            }

            @Override
            public void onLocationChange(GeckoSession currentSession, String url,
                    List<GeckoSession.PermissionDelegate.ContentPermission> permissions,
                    Boolean hasUserGesture) {
                tab.url = url == null ? "" : url;
                if (activeTab == tab && browserAddress != null) browserAddress.setText(tab.url);
                updateTabsButton();
            }

            @Override
            public GeckoResult<GeckoSession> onNewSession(GeckoSession currentSession, String uri) {
                // GeckoView requires a brand-new, unopened session from onNewSession.
                // Opening it here causes an AssertionError and closes the application.
                BrowserTab newTab = createTab(uri, false, false);
                browser.post(() -> {
                    activateTab(newTab);
                    showBrowser();
                });
                return GeckoResult.fromValue(newTab.session);
            }
        });
        tabs.add(tab);
        updateTabsButton();
        if (activate) activateTab(tab);
        return tab;
    }

    private void activateTab(BrowserTab tab) {
        if (activeTab != null && activeTab != tab) activeTab.session.setActive(false);
        activeTab = tab;
        session = tab.session;
        if (browser != null) {
            browser.setSession(tab.session);
            tab.session.setActive(true);
        }
        if (browserAddress != null) browserAddress.setText(tab.url);
        updateBackButton();
        updateTabsButton();
    }

    private void updateBackButton() {
        if (backButton != null) {
            backButton.setEnabled(activeTab != null && activeTab.canGoBack);
            backButton.setAlpha(activeTab != null && activeTab.canGoBack ? 1f : 0.45f);
        }
    }

    private void updateTabsButton() {
        if (tabsButton != null) tabsButton.setText("□ " + tabs.size());
        if (homeTabsButton != null) homeTabsButton.setText("Onglets · " + tabs.size());
    }

    private void showTabsDialog() {
        if (tabs.isEmpty()) return;
        String[] labels = new String[tabs.size()];
        for (int i = 0; i < tabs.size(); i++) {
            BrowserTab tab = tabs.get(i);
            String name = tab.url == null || tab.url.isEmpty() ? "Nouvel onglet" : tab.url;
            labels[i] = (tab == activeTab ? "● " : "") + name;
        }
        new AlertDialog.Builder(this)
            .setTitle("Onglets ouverts")
            .setItems(labels, (dialog, which) -> {
                BrowserTab chosen = tabs.get(which);
                activateTab(chosen);
                if (chosen.url == null || chosen.url.isEmpty()) showHome();
                else showBrowser();
            })
            .setPositiveButton("Nouvel onglet", (dialog, which) -> {
                createTab("", true);
                showHome();
            })
            .setNegativeButton("Fermer l’onglet actif", (dialog, which) -> closeActiveTab())
            .show();
    }

    private void closeActiveTab() {
        if (activeTab == null) return;
        BrowserTab closing = activeTab;
        tabs.remove(closing);
        if (tabs.isEmpty()) createTab("", false);
        BrowserTab next = tabs.get(Math.max(0, tabs.size() - 1));
        activateTab(next);
        if (closing.session.isOpen()) closing.session.close();
        if (next.url == null || next.url.isEmpty()) showHome();
        else showBrowser();
    }

    private void handleBrowserBack() {
        if (activeTab != null && activeTab.canGoBack) {
            activeTab.session.goBack();
        } else {
            showHome();
        }
    }

    private void showBrowser() {
        View old = root.findViewWithTag("home");
        if (old != null) root.removeView(old);
        View oldTabsBar = root.findViewWithTag("home_tabs_bar");
        if (oldTabsBar != null) root.removeView(oldTabsBar);
        homeTabsBar = null;
        homeTabsButton = null;
        homeNewTabButton = null;
        browserBar.setVisibility(View.VISIBLE);
        browserHost.setVisibility(View.VISIBLE);
        browser.setVisibility(View.VISIBLE);
        if (activeTab != null) {
            browser.setSession(activeTab.session);
            browserAddress.setText(activeTab.url);
        }
        updateBackButton();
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

        if (activeTab == null) createTab("", true);
        activeTab.url = url;
        browserAddress.setText(url);
        showBrowser();
        activeTab.session.loadUri(url);
    }

    private boolean looksLikeAddress(String value) {
        if (value.contains(" ")) return false;
        return value.matches("(?i)^(localhost|(?:[a-z0-9](?:[a-z0-9-]*[a-z0-9])?\\.)+[a-z]{2,})(:\\d+)?(/.*)?$");
    }

    private Button smallButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setTextColor(FG);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(10), dp(4), dp(10), dp(4));
        b.setMinimumHeight(dp(42));
        b.setMinWidth(dp(38));
        b.setBackground(round(FIELD, 14));
        b.setStateListAnimator(null);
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
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (runtime != null) {
            runtime.configurationChanged(newConfig);
            runtime.orientationChanged(newConfig.orientation);
        }
    }

    @Override
    public void onBackPressed() {
        if (browserHost.getVisibility() == View.VISIBLE) {
            if (activeTab != null && activeTab.canGoBack) activeTab.session.goBack();
            else showHome();
        } else if (tabs.size() > 1) {
            closeActiveTab();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (browser != null) browser.releaseSession();
        for (BrowserTab tab : tabs) {
            if (tab.session != null && tab.session.isOpen()) tab.session.close();
        }
        // Do not stop WireGuard here: the VPN is independent from browser tabs and pages.
        vpnExecutor.shutdown();
        super.onDestroy();
    }
}