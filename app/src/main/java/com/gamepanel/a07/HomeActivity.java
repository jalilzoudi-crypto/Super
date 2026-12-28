package com.gamepanel.a07;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.Set;

/** Accueil : carrousel des jeux et bouton BOOST. */
public class HomeActivity extends Activity {
    private String selected;
    private View current;
    private FrameLayout root;

    @Override protected void onResume() {
        super.onResume();
        root = new FrameLayout(this);
        root.addView(new Fx.Sky(this));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(24), dp(16), dp(24), dp(16));

        TextView settings = label("GAME PANEL A07      ⚙ Réglages", 16);
        settings.setOnClickListener(v -> startActivity(new Intent(this, MainActivity.class)));
        col.addView(settings);

        LinearLayout row = new LinearLayout(this);
        Set<String> games = GpCore.gamePanelSet(this);
        selected = null;
        for (GpCore.AppItem a : GpCore.launchableApps(this)) {
            if (!games.contains(a.pkg)) continue;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            ImageView icon = new ImageView(this);
            try { icon.setImageDrawable(getPackageManager().getApplicationIcon(a.pkg)); }
            catch (Exception ignored) { }
            card.addView(icon, new LinearLayout.LayoutParams(dp(72), dp(72)));
            card.addView(label(a.label, 15));
            card.setOnClickListener(v -> select(card, a.pkg));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(220), dp(170));
            lp.setMargins(dp(10), dp(10), dp(10), dp(10));
            row.addView(card, lp);
            card.setBackground(box(0xDD15172A, 0x33ffffff));
            if (selected == null) select(card, a.pkg);
        }
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.addView(row);
        col.addView(scroll, new LinearLayout.LayoutParams(-2, 0, 1));

        TextView boost = label("⚡ BOOST", 24);
        boost.setBackground(box(0xff7C5CFF, 0xff22D3EE));
        boost.setOnClickListener(v -> boost());
        col.addView(boost, new LinearLayout.LayoutParams(dp(280), dp(60)));
        root.addView(col);
        setContentView(root);
    }

    private void select(View card, String pkg) {
        if (current != null) {
            current.setBackground(box(0xDD15172A, 0x33ffffff));
            current.animate().scaleX(1).scaleY(1);
        }
        current = card;
        selected = pkg;
        card.setBackground(box(0xEE1E2140, 0xff22D3EE));
        card.animate().scaleX(1.06f).scaleY(1.06f);
    }

    private void boost() {
        if (selected == null) {
            Toast.makeText(this, "Ajoute un jeu dans les réglages.", Toast.LENGTH_LONG).show();
            return;
        }
        String game = selected;
        Fx.Boost b = new Fx.Boost(this);
        root.addView(b);
        b.start(game, () -> {
            root.removeView(b);
            Intent i = getPackageManager().getLaunchIntentForPackage(game);
            if (i != null) startActivity(i);
        });
    }

    private TextView label(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private GradientDrawable box(int fill, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(18));
        g.setStroke(dp(2), stroke);
        return g;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
