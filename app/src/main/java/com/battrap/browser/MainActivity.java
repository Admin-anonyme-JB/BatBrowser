package com.battrap.browser;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.net.Uri;

import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoView;

public class MainActivity extends Activity {

    private GeckoRuntime runtime;
    private GeckoSession session;
    private EditText address;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        runtime = GeckoRuntime.create(this);
        session = new GeckoSession();
        session.open(runtime);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(8, 11, 18));

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(8, 8, 8, 8);

        address = new EditText(this);
        address.setSingleLine(true);
        address.setHint("Rechercher ou saisir une adresse");
        address.setTextColor(Color.WHITE);
        address.setHintTextColor(Color.GRAY);
        address.setTextSize(14);
        address.setInputType(17);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);

        Button go = new Button(this);
        go.setText("GO");

        Button back = new Button(this);
        back.setText("‹");

        Button reload = new Button(this);
        reload.setText("↻");

        toolbar.addView(back);
        toolbar.addView(address, new LinearLayout.LayoutParams(
            0, -2, 1
        ));
        toolbar.addView(go);
        toolbar.addView(reload);

        GeckoView browser = new GeckoView(this);
        browser.setSession(session);

        root.addView(toolbar);
        root.addView(browser, new LinearLayout.LayoutParams(
            -1, 0, 1
        ));

        setContentView(root);

        go.setOnClickListener(v -> loadAddress());
        address.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO) {
                loadAddress();
                return true;
            }
            return false;
        });

        back.setOnClickListener(v -> session.goBack());
        reload.setOnClickListener(v -> session.reload());

        session.loadUri("https://duckduckgo.com/");
    }

    private void loadAddress() {
        String value = address.getText().toString().trim();

        if (value.isEmpty()) return;

        if (value.matches("(?i)^https?://.*")) {
            session.loadUri(value);
        } else if (value.contains(".") && !value.contains(" ")) {
            session.loadUri("https://" + value);
        } else {
            session.loadUri(
                "https://duckduckgo.com/?q=" + Uri.encode(value)
            );
        }
    }

    @Override
    protected void onDestroy() {
        if (session != null) {
            session.close();
        }
        super.onDestroy();
    }
}
