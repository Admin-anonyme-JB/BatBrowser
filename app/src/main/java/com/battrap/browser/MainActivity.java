package com.battrap.browser;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.net.Uri;
import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoView;

public class MainActivity extends Activity {
    private static final int BG=0xFF090C14, PANEL=0xFF131B2A, FIELD=0xFF202B3E;
    private static final int FG=0xFFF1F5F9, MUTED=0xFF9AA9BD, CYAN=0xFF47DCE2;
    private GeckoSession session;
    private GeckoView browser;
    private LinearLayout root, browserBar;
    private EditText address;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        GeckoRuntime runtime=GeckoRuntime.create(this);
        session=new GeckoSession();
        session.open(runtime);
        root=new LinearLayout(this);
        root.setOrientation(1);
        root.setBackgroundColor(BG);
        browserBar=makeBrowserBar();
        browser=new GeckoView(this);
        browser.setSession(session);
        root.addView(browserBar);
        root.addView(browser,new LinearLayout.LayoutParams(-1,0,1));
        browserBar.setVisibility(View.GONE);
        browser.setVisibility(View.GONE);
        setContentView(root);
        showHome();
    }

    private LinearLayout makeBrowserBar() {
        LinearLayout bar=new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(9),dp(9),dp(9),dp(9));
        bar.setBackgroundColor(BG);
        Button home=button("⌂");
        home.setOnClickListener(v->showHome());
        address=new EditText(this);
        address.setSingleLine(true);
        address.setTextSize(14);
        address.setTextColor(FG);
        address.setHintTextColor(MUTED);
        address.setHint("Adresse web uniquement");
        address.setInputType(1|0x10);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setPadding(dp(12),0,dp(12),0);
        address.setBackground(round(FIELD,15));
        Button open=button("OK");
        open.setOnClickListener(v->navigate(address.getText().toString()));
        LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(0,dp(46),1);
        a.setMargins(dp(8),0,dp(8),0);
        bar.addView(home,new LinearLayout.LayoutParams(dp(44),dp(46)));
        bar.addView(address,a);
        bar.addView(open,new LinearLayout.LayoutParams(dp(58),dp(46)));
        address.setOnEditorActionListener((v,id,event)->{
            if(id==EditorInfo.IME_ACTION_GO){navigate(address.getText().toString());return true;}
            return false;
        });
        return bar;
    }

    private void showHome() {
        browser.setVisibility(View.GONE);
        browserBar.setVisibility(View.GONE);
        View old=root.findViewWithTag("home");
        if(old!=null) root.removeView(old);

        LinearLayout page=new LinearLayout(this);
        page.setTag("home");
        page.setOrientation(1);
        page.setPadding(dp(22),dp(24),dp(22),dp(20));
        page.setBackgroundColor(BG);

        LinearLayout brand=new LinearLayout(this);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        TextView mark=label("B",24,FG,true);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(gradient(CYAN,0xFF9B7DFF,17));
        brand.addView(mark,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout name=new LinearLayout(this);
        name.setOrientation(1);
        name.setPadding(dp(12),0,0,0);
        name.addView(label("BATBROWSER",17,FG,true));
        name.addView(label("NAVIGATION PRIVÉE",10,MUTED,true));
        brand.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        TextView local=label("●  LOCAL",10,CYAN,true);
        local.setPadding(dp(10),dp(8),dp(10),dp(8));
        local.setBackground(round(PANEL,30));
        brand.addView(local);
        page.addView(brand);

        TextView over=label("VOTRE ESPACE DE NAVIGATION",11,CYAN,true);
        LinearLayout.LayoutParams op=new LinearLayout.LayoutParams(-2,-2);
        op.topMargin=dp(55);
        page.addView(over,op);
        TextView title=label("Explorez.\nEn toute liberté.",34,FG,true);
        title.setLineSpacing(dp(2),1f);
        LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);
        tp.topMargin=dp(12);
        page.addView(title,tp);
        TextView sub=label("Un navigateur sans moteur de recherche intégré. Entrez directement l’adresse du site à visiter.",14,MUTED,false);
        sub.setLineSpacing(dp(4),1f);
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);
        sp.topMargin=dp(12);
        page.addView(sub,sp);

        LinearLayout card=new LinearLayout(this);
        card.setOrientation(1);
        card.setPadding(dp(15),dp(15),dp(15),dp(15));
        card.setBackground(round(PANEL,22));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);
        cp.topMargin=dp(28);
        page.addView(card,cp);
        card.addView(label("ADRESSE DU SITE",10,MUTED,true));
        EditText input=new EditText(this);
        input.setSingleLine(true);
        input.setTextSize(15);
        input.setTextColor(FG);
        input.setHintTextColor(MUTED);
        input.setHint("exemple.com");
        input.setInputType(1|0x10);
        input.setImeOptions(EditorInfo.IME_ACTION_GO);
        input.setPadding(dp(14),0,dp(14),0);
        input.setBackground(round(FIELD,14));
        LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,dp(52));
        ip.topMargin=dp(10);
        card.addView(input,ip);
        Button go=button("Ouvrir le site   →");
        go.setTextColor(0xFF08121B);
        go.setBackground(gradient(CYAN,0xFF71C4FF,14));
        LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-1,dp(50));
        gp.topMargin=dp(12);
        card.addView(go,gp);
        go.setOnClickListener(v->navigate(input.getText().toString()));
        input.setOnEditorActionListener((v,id,event)->{
            if(id==EditorInfo.IME_ACTION_GO){navigate(input.getText().toString());return true;}
            return false;
        });

        LinearLayout privacy=new LinearLayout(this);
        privacy.setOrientation(1);
        privacy.setPadding(dp(16),dp(15),dp(16),dp(15));
        privacy.setBackground(round(FIELD,18));
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2);
        pp.topMargin=dp(18);
        page.addView(privacy,pp);
        privacy.addView(label("◈  CONFIDENTIALITÉ",11,CYAN,true));
        TextView pt=label("Aucune recherche transmise à DuckDuckGo",14,FG,true);
        LinearLayout.LayoutParams ptp=new LinearLayout.LayoutParams(-1,-2);
        ptp.topMargin=dp(9);
        privacy.addView(pt,ptp);
        TextView detail=label("Les saisies ne sont pas envoyées à un moteur. Les sites que tu ouvres reçoivent toutefois les requêtes nécessaires à leur affichage.",12,MUTED,false);
        detail.setLineSpacing(dp(3),1f);
        LinearLayout.LayoutParams dp=new LinearLayout.LayoutParams(-1,-2);
        dp.topMargin=dp(6);
        privacy.addView(detail,dp);
        TextView foot=label("BATBROWSER  •  POWERED BY GECKOVIEW",9,MUTED,true);
        foot.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,-2);
        fp.topMargin=dp(24);
        page.addView(foot,fp);
        root.addView(page,0,new LinearLayout.LayoutParams(-1,-1));
    }

    private void navigate(String raw) {
        String value=raw==null?"":raw.trim();
        if(value.isEmpty()) return;
        // Never forward free-text searches to DuckDuckGo or another search engine.
        if(value.contains(" ") || (!value.contains(".") && !value.matches("(?i)^https?://.*"))) {
            Toast.makeText(this,"Recherche désactivée : entre une adresse web (exemple.com).",Toast.LENGTH_LONG).show();
            return;
        }
        String url=value.matches("(?i)^https?://.*")?value:"https://"+value;
        Uri parsed=Uri.parse(url);
        String scheme=parsed.getScheme();
        if(parsed.getHost()==null || (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme))) {
            Toast.makeText(this,"Adresse web invalide.",Toast.LENGTH_SHORT).show();
            return;
        }
        View home=root.findViewWithTag("home");
        if(home!=null) root.removeView(home);
        browserBar.setVisibility(View.VISIBLE);
        browser.setVisibility(View.VISIBLE);
        address.setText(url);
        session.loadUri(url);
    }

    private Button button(String text) {
        Button b=new Button(this);
        b.setText(text);
        b.setTextAllCaps(false);
        b.setTextSize(13);
        b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        b.setTextColor(FG);
        b.setBackground(round(FIELD,14));
        return b;
    }
    private TextView label(String value,int size,int color,boolean bold) {
        TextView t=new TextView(this);
        t.setText(value);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return t;
    }
    private GradientDrawable round(int color,int radius) {
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    private GradientDrawable gradient(int a,int b,int radius) {
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{a,b});
        d.setCornerRadius(dp(radius));return d;
    }
    private int dp(int n) {return (int)(n*getResources().getDisplayMetrics().density+0.5f);}

    @Override public void onBackPressed() {
        if(browser.getVisibility()==View.VISIBLE && session.canGoBack()) session.goBack();
        else if(browser.getVisibility()==View.VISIBLE) showHome();
        else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        if(session!=null) session.close();
        super.onDestroy();
    }
}