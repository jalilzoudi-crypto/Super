package com.gamepanel.a07;

import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.Settings;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import rikka.shizuku.Shizuku;

/** Logique partagée : préférences, détection des applications, optimisation via Shizuku. */
final class GpCore {
    static final String PREFS = "gp_prefs";
    static final String KEY_FLOATING = "floating_apps";
    static final String KEY_GAMES = "game_panel_apps";
    static final String KEY_FLOAT_MODE = "open_floating";
    static final String SHIZUKU_PKG = "moe.shizuku.privileged.api";
    private static final String USAGE_OP = "android:get_usage_stats";
    private static final long OPTIMIZE_WINDOW_MS = 60L * 60L * 1000L;

    private GpCore() {}

    static final class AppItem {
        final String pkg;
        final String label;
        final boolean game;
        final boolean system;

        AppItem(String pkg, String label, boolean game, boolean system) {
            this.pkg = pkg;
            this.label = label;
            this.game = game;
            this.system = system;
        }
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Applications affichées dans le panneau flottant. */
    static Set<String> floatingSet(Context c) {
        return new HashSet<>(prefs(c).getStringSet(KEY_FLOATING, new HashSet<String>()));
    }

    static void saveFloating(Context c, Set<String> s) {
        prefs(c).edit().putStringSet(KEY_FLOATING, new HashSet<>(s)).apply();
    }

    /** Jeux où le bouton flottant apparaît. Au premier appel, tous les jeux détectés sont activés. */
    static Set<String> gamePanelSet(Context c) {
        SharedPreferences p = prefs(c);
        if (!p.contains(KEY_GAMES)) {
            Set<String> games = new HashSet<>();
            for (AppItem a : launchableApps(c)) {
                if (a.game) games.add(a.pkg);
            }
            p.edit().putStringSet(KEY_GAMES, games).apply();
        }
        return new HashSet<>(p.getStringSet(KEY_GAMES, new HashSet<String>()));
    }

    static void saveGamePanel(Context c, Set<String> s) {
        prefs(c).edit().putStringSet(KEY_GAMES, new HashSet<>(s)).apply();
    }

    /** Ouvrir les apps du panneau en fenêtre flottante (par défaut : oui). */
    static boolean floatingMode(Context c) {
        return prefs(c).getBoolean(KEY_FLOAT_MODE, true);
    }

    static void setFloatingMode(Context c, boolean on) {
        prefs(c).edit().putBoolean(KEY_FLOAT_MODE, on).apply();
    }

    /** Applications qui ont une icône de lancement, jeux en premier, puis ordre alphabétique. */
    static List<AppItem> launchableApps(Context c) {
        PackageManager pm = c.getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN, null);
        q.addCategory(Intent.CATEGORY_LAUNCHER);
        List<AppItem> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo ri : pm.queryIntentActivities(q, 0)) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(c.getPackageName()) || !seen.add(pkg)) continue;
            ApplicationInfo ai = ri.activityInfo.applicationInfo;
            boolean game = ai.category == ApplicationInfo.CATEGORY_GAME;
            boolean system = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            out.add(new AppItem(pkg, String.valueOf(ri.loadLabel(pm)), game, system));
        }
        out.sort((x, y) -> x.game != y.game ? (x.game ? -1 : 1) : x.label.compareToIgnoreCase(y.label));
        return out;
    }

    static String label(Context c, String pkg) {
        try {
            PackageManager pm = c.getPackageManager();
            return String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)));
        } catch (Exception e) {
            return pkg;
        }
    }

    /** Vrai si l'utilisateur a accordé « Accès à l'utilisation » à l'application. */
    static boolean hasUsageAccess(Context c) {
        AppOpsManager ao = (AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE);
        return ao != null
                && ao.checkOpNoThrow(USAGE_OP, android.os.Process.myUid(), c.getPackageName())
                        == AppOpsManager.MODE_ALLOWED;
    }

    /** Dernière application passée au premier plan, autre que la nôtre, sur la fenêtre donnée. */
    static String lastOtherForeground(Context c, long windowMs) {
        UsageStatsManager usm = (UsageStatsManager) c.getSystemService(Context.USAGE_STATS_SERVICE);
        if (usm == null) return null;
        long now = System.currentTimeMillis();
        UsageEvents ev = usm.queryEvents(now - windowMs, now);
        UsageEvents.Event e = new UsageEvents.Event();
        String last = null;
        while (ev.hasNextEvent()) {
            ev.getNextEvent(e);
            String pkg = e.getPackageName();
            if (e.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND
                    && pkg != null && !pkg.equals(c.getPackageName())) {
                last = pkg;
            }
        }
        return last;
    }

    static String defaultHome(Context c) {
        Intent h = new Intent(Intent.ACTION_MAIN);
        h.addCategory(Intent.CATEGORY_HOME);
        ResolveInfo ri = c.getPackageManager().resolveActivity(h, PackageManager.MATCH_DEFAULT_ONLY);
        return ri != null ? ri.activityInfo.packageName : "";
    }

    static String defaultKeyboard(Context c) {
        String ime = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
        if (ime == null) return "";
        int slash = ime.indexOf('/');
        return slash > 0 ? ime.substring(0, slash) : ime;
    }

    /**
     * Ouvre l'application en fenêtre libre (flottante) : am start --windowingMode 5, lancé via Shizuku.
     * Renvoie false si Shizuku n'est pas prêt, si la commande échoue, ou si Android signale une erreur.
     * Le mode est appliqué seulement si l'appareil accepte les fenêtres libres.
     */
    static boolean openFloating(Context c, String pkg) {
        if (!Shizuku.pingBinder()) return false;
        try {
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return false;
            Intent launch = c.getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch == null || launch.getComponent() == null) return false;
            String comp = pkg + "/" + launch.getComponent().getClassName();
            if (!comp.matches("[A-Za-z0-9._$/]+")) return false;
            Process p = newShizukuProcess(new String[]{"sh", "-c",
                    "am start --windowingMode 5 -n '" + comp + "' 2>&1"});
            StringBuilder out = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line;
            while ((line = r.readLine()) != null) out.append(line).append('\n');
            int code = p.waitFor();
            String text = out.toString();
            return code == 0 && !text.contains("Error") && !text.contains("Exception");
        } catch (Exception e) {
            return false;
        }
    }

    /** Lance une commande shell via Shizuku (appel par réflexion : fonctionne que newProcess soit public ou non). */
    static Process newShizukuProcess(String[] cmd) throws Exception {
        Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
        m.setAccessible(true);
        return (Process) m.invoke(null, cmd, null, null);
    }

    /**
     * Ferme les applications utilisateur inutilisées avec « am kill ».
     * Ne touche ni aux applications système, ni à l'app en cours, ni aux apps du panneau,
     * ni à l'accueil, au clavier par défaut ou à Shizuku. Renvoie un message pour l'utilisateur.
     */
    static String optimize(Context c) {
        if (!hasUsageAccess(c)) return "Autorise d'abord l'accès à l'utilisation.";
        if (!Shizuku.pingBinder()) return "Shizuku n'est pas démarré.";
        try {
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                return "Autorise Game Panel A07 dans Shizuku.";
            }
        } catch (Exception e) {
            return "Shizuku indisponible.";
        }

        Set<String> keep = floatingSet(c);
        keep.add(c.getPackageName());
        keep.add(SHIZUKU_PKG);
        keep.add(defaultHome(c));
        keep.add(defaultKeyboard(c));
        String inUse = lastOtherForeground(c, OPTIMIZE_WINDOW_MS);
        if (inUse != null) keep.add(inUse);

        StringBuilder cmd = new StringBuilder();
        int count = 0;
        for (ApplicationInfo ai : c.getPackageManager().getInstalledApplications(0)) {
            String pkg = ai.packageName;
            boolean system = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            if (system || keep.contains(pkg) || !pkg.matches("[A-Za-z0-9._]+")) continue;
            cmd.append("am kill ").append(pkg).append(" >/dev/null 2>&1; ");
            count++;
        }
        if (count == 0) return "Aucune application à fermer.";

        try {
            Process p = newShizukuProcess(new String[]{"sh", "-c", cmd.toString()});
            p.waitFor();
        } catch (Exception e) {
            return "Échec de l'optimisation : " + e.getMessage();
        }
        return "Commande envoyée pour " + count + " applications en arrière-plan. "
                + "L'app en cours et celles du panneau sont conservées.";
    }
}
