package com.gamepanel.a07;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Set;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    private final int BG = 0xff10111A, CARD = 0xff1D1F2D, PURPLE = 0xff7C5CFF;
    private static final int SHIZUKU_REQ = 7001;
    private static final int NOTIF_REQ = 7002;

    private LinearLayout root, chosenList;
    private TextView panelStatus, panelToggle, gamesInfo, shizukuStatus, floatToggle;

    private final Shizuku.OnRequestPermissionResultListener permissionListener =
        (requestCode, grantResult) -> {
            if (requestCode == SHIZUKU_REQ) {
                updateShizukuStatus();
                toast(grantResult == PackageManager.PERMISSION_GRANTED
                    ? "Accès Shizuku autorisé." : "Autorisation Shizuku refusée.");
            }
        };

    int dp(float v) { return (int) (v * getResources().getDisplayMetrics().density + .5f); }

    GradientDrawable shape(int c, int r) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(c);
        d.setCornerRadius(dp(r));
        return d;
    }

    TextView txt(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    LinearLayout col() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    TextView action(String s, Runnable r) {
        TextView t = txt(s, 14, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(14), dp(14), dp(14), dp(14));
        t.setBackground(shape(PURPLE, 14));
        t.setOnClickListener(v -> r.run());
        return t;
    }

    LinearLayout.LayoutParams lp(int w, int h, int top, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.topMargin = dp(top);
        p.bottomMargin = dp(bottom);
        return p;
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        Shizuku.addRequestPermissionResultListener(permissionListener);
        ScrollView sc = new ScrollView(this);
        root = col();
        root.setPadding(dp(20), dp(22), dp(20), dp(24));
        root.setBackgroundColor(BG);
        sc.addView(root);
        setContentView(sc);
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener);
        super.onDestroy();
    }

    void heading(String title, String sub) {
        TextView h = txt(title, 19, Color.WHITE, true);
        root.addView(h);
        TextView s = txt(sub, 12, 0xffA7A9B9, false);
        s.setPadding(0, dp(4), 0, dp(10));
        root.addView(s);
    }

    void gap(int h) {
        android.view.View v = new android.view.View(this);
        root.addView(v, new LinearLayout.LayoutParams(1, dp(h)));
    }

    void render() {
        root.removeAllViews();
        root.addView(txt("GAME PANEL  /  A07", 12, 0xffB6A9FF, true));
        TextView title = txt("Ton espace de jeu.", 29, Color.WHITE, true);
        title.setPadding(0, dp(10), 0, dp(4));
        root.addView(title);
        root.addView(txt("Un bouton discret pour garder tes outils à portée de main pendant tes jeux.", 14, 0xffA7A9B9, false));
        gap(22);

        heading("Panneau flottant", "Un bouton apparaît pendant les jeux de ta liste. Touche-le pour ouvrir le panneau.");
        panelStatus = txt("", 13, 0xffC8C5D8, false);
        root.addView(panelStatus);
        panelToggle = action("", () -> togglePanelService());
        root.addView(panelToggle, lp(-1, -2, 8, 8));
        root.addView(action("AUTORISER L'AFFICHAGE PAR-DESSUS LES APPS", () -> enableOverlay()), lp(-1, -2, 0, 8));
        root.addView(action("AUTORISER L'ACCÈS À L'UTILISATION", () -> openUsageAccess()), lp(-1, -2, 0, 8));
        gap(16);

        heading("Jeux avec panneau", "Le bouton n'apparaît que dans les jeux de cette liste. Retire un jeu pour qu'il n'affiche plus le bouton.");
        gamesInfo = txt("", 13, 0xffC8C5D8, false);
        root.addView(gamesInfo);
        root.addView(action("CHOISIR LES JEUX", () -> openPicker(PickerActivity.MODE_GAMES)), lp(-1, -2, 0, 8));
        gap(16);

        heading("Apps du panneau", "Ces applications sont accessibles depuis le panneau. Touche une app ci-dessous pour la retirer.");
        root.addView(action("CHOISIR LES APPS", () -> openPicker(PickerActivity.MODE_FLOATING)), lp(-1, -2, 0, 8));
        floatToggle = action("", () -> {
            GpCore.setFloatingMode(this, !GpCore.floatingMode(this));
            refreshStatus();
        });
        root.addView(floatToggle, lp(-1, -2, 0, 8));
        chosenList = col();
        root.addView(chosenList);
        gap(16);

        heading("Optimisation avec Shizuku", "Ferme les applications en arrière-plan. L'app en cours et les apps du panneau restent ouvertes.");
        shizukuStatus = txt("", 13, 0xffC8C5D8, false);
        root.addView(shizukuStatus);
        root.addView(action("CONNECTER / VÉRIFIER SHIZUKU", () -> connectShizuku()), lp(-1, -2, 0, 8));
        root.addView(action("OPTIMISER MAINTENANT", () -> optimizeNow()), lp(-1, -2, 0, 8));
        gap(16);

        heading("Mode de jeu Android (expérimental)", "Essai de la commande Game Mode. Le résultat dépend du firmware et du jeu.");
        root.addView(action("ESSAYER LE MODE PERFORMANCE", () -> applyGameMode("performance")), lp(-1, -2, 0, 8));
        root.addView(action("REVENIR AU MODE STANDARD", () -> applyGameMode("standard")), lp(-1, -2, 0, 8));
        gap(16);

        root.addView(action("OUVRIR LES RÉGLAGES", () -> startActivity(new Intent(Settings.ACTION_SETTINGS))), lp(-1, -2, 0, 8));
        TextView foot = txt("À savoir : Shizuku ne garantit pas une hausse des FPS. L'optimisation ferme les applications inutilisées, jamais le système. Aucun overclocking ni modification permanente n'est effectué.", 12, 0xff8F91A2, false);
        foot.setPadding(0, dp(18), 0, 0);
        root.addView(foot);
    }

    void refreshStatus() {
        if (root == null) return;
        boolean running = FloatingService.running;
        panelStatus.setText("Panneau : " + (running ? "actif" : "inactif")
            + "\nAffichage par-dessus les apps : " + (Settings.canDrawOverlays(this) ? "oui" : "non")
            + "\nAccès à l'utilisation : " + (GpCore.hasUsageAccess(this) ? "oui" : "non"));
        panelToggle.setText(running ? "DÉSACTIVER LE PANNEAU" : "ACTIVER LE PANNEAU");
        gamesInfo.setText(GpCore.gamePanelSet(this).size() + " jeu(x) dans la liste.");
        floatToggle.setText(GpCore.floatingMode(this) ? "OUVRIR EN MODE FLOTTANT : OUI" : "OUVRIR EN MODE FLOTTANT : NON");
        refreshChosen();
        updateShizukuStatus();
    }

    void togglePanelService() {
        if (FloatingService.running) {
            stopService(new Intent(this, FloatingService.class));
            toast("Panneau désactivé.");
            refreshStatus();
            return;
        }
        if (!Settings.canDrawOverlays(this)) {
            enableOverlay();
            return;
        }
        if (!GpCore.hasUsageAccess(this)) {
            toast("Autorise d'abord l'accès à l'utilisation.");
            openUsageAccess();
            return;
        }
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, NOTIF_REQ);
        }
        startForegroundService(new Intent(this, FloatingService.class));
        toast("Panneau activé. Il apparaîtra pendant tes jeux.");
        root.postDelayed(this::refreshStatus, 600);
    }

    void enableOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            toast("Autorise l'affichage par-dessus les autres applications, puis reviens ici.");
        } else {
            toast("Affichage par-dessus les autres apps : autorisé.");
        }
    }

    void openUsageAccess() {
        startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
        toast("Trouve « Game Panel A07 » dans la liste et active l'accès.");
    }

    void openPicker(String mode) {
        startActivity(new Intent(this, PickerActivity.class).putExtra(PickerActivity.EXTRA_MODE, mode));
    }

    void refreshChosen() {
        if (chosenList == null) return;
        chosenList.removeAllViews();
        Set<String> floating = GpCore.floatingSet(this);
        if (floating.isEmpty()) {
            chosenList.addView(txt("Aucune application sélectionnée.", 12, 0xff8F91A2, false));
            return;
        }
        for (String pkg : floating) {
            TextView t = txt("•  " + GpCore.label(this, pkg) + "     RETIRER", 13, Color.WHITE, true);
            t.setPadding(dp(12), dp(12), dp(12), dp(12));
            t.setBackground(shape(CARD, 12));
            t.setOnClickListener(v -> {
                Set<String> s = GpCore.floatingSet(this);
                s.remove(pkg);
                GpCore.saveFloating(this, s);
                refreshStatus();
            });
            chosenList.addView(t, lp(-1, -2, 0, 6));
        }
    }

    void connectShizuku() {
        try {
            if (!Shizuku.pingBinder()) { toast("Shizuku n'est pas démarré. Lance Shizuku puis réessaie."); return; }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) toast("Shizuku est déjà autorisé.");
            else Shizuku.requestPermission(SHIZUKU_REQ);
            updateShizukuStatus();
        } catch (Exception e) {
            toast("Impossible de joindre Shizuku : " + e.getMessage());
        }
    }

    void updateShizukuStatus() {
        if (shizukuStatus == null) return;
        try {
            if (!Shizuku.pingBinder()) shizukuStatus.setText("État Shizuku : non connecté.");
            else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) shizukuStatus.setText("État Shizuku : connecté et autorisé.");
            else shizukuStatus.setText("État Shizuku : détecté, autorisation nécessaire.");
        } catch (Exception e) {
            shizukuStatus.setText("État Shizuku : vérification indisponible.");
        }
    }

    void optimizeNow() {
        toast("Optimisation en cours…");
        new Thread(() -> {
            String msg = GpCore.optimize(this);
            runOnUiThread(() -> toast(msg));
        }).start();
    }

    void applyGameMode(String mode) {
        try {
            if (!Shizuku.pingBinder()) { toast("Démarre Shizuku avant de continuer."); return; }
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) { toast("Autorise d'abord Game Panel A07 dans Shizuku."); return; }
            String command = "cmd game mode " + mode + " " + getPackageName();
            Process p = GpCore.newShizukuProcess(new String[]{"sh", "-c", command});
            BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()));
            while (reader.readLine() != null) { /* on consomme la sortie */ }
            int code = p.waitFor();
            if (code == 0) toast("Commande envoyée. Le résultat dépend du support Game Mode de ton Samsung.");
            else toast("Mode non pris en charge ou commande refusée par le système.");
        } catch (Exception e) {
            toast("Impossible d'appliquer ce mode : " + e.getMessage());
        }
    }
}
