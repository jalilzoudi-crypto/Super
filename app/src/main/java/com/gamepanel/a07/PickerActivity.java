package com.gamepanel.a07;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Petit écran transparent qui affiche la liste de choix (apps du panneau ou jeux). */
public class PickerActivity extends Activity {
    static final String EXTRA_MODE = "mode";
    static final String MODE_FLOATING = "floating";
    static final String MODE_GAMES = "games";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        final boolean games = MODE_GAMES.equals(getIntent().getStringExtra(EXTRA_MODE));
        List<GpCore.AppItem> apps = GpCore.launchableApps(this);

        final List<String> pkgs = new ArrayList<>();
        final String[] labels = new String[apps.size()];
        boolean[] checked = new boolean[apps.size()];
        Set<String> current = games ? GpCore.gamePanelSet(this) : GpCore.floatingSet(this);
        final Set<String> selected = new HashSet<>(current);
        for (int i = 0; i < apps.size(); i++) {
            GpCore.AppItem a = apps.get(i);
            pkgs.add(a.pkg);
            labels[i] = (a.game ? "🎮 " : "") + a.label;
            checked[i] = selected.contains(a.pkg);
        }

        new AlertDialog.Builder(this)
                .setTitle(games ? "Jeux avec panneau" : "Apps du panneau")
                .setMultiChoiceItems(labels, checked, (d, w, on) -> {
                    String p = pkgs.get(w);
                    if (on) selected.add(p); else selected.remove(p);
                })
                .setPositiveButton("Enregistrer", (d, w) -> {
                    if (games) GpCore.saveGamePanel(this, selected);
                    else GpCore.saveFloating(this, selected);
                })
                .setNegativeButton("Annuler", null)
                .setOnDismissListener(d -> finish())
                .show();
    }
}
