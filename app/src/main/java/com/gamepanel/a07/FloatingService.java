package com.gamepanel.a07;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Set;

/** Bouton flottant et panneau, affichés pendant les jeux de la liste. */
public class FloatingService extends Service {
    static volatile boolean running = false;

    private static final String CHANNEL_ID = "gp_panel";
    private static final int NOTIF_ID = 1;
    private static final long POLL_MS = 1000L;
    private static final long INITIAL_WINDOW_MS = 6L * 60L * 60L * 1000L;
    private static final int PURPLE = 0xff7C5CFF;
    private static final int BG = 0xff10111A;
    private static final int MUTED = 0xffA7A9B9;
    private static final int PANEL_DP = 250;

    private WindowManager wm;
    private Handler main;
    private TextView bubble;
    private WindowManager.LayoutParams bubbleLp;
    private boolean bubbleShown;
    private LinearLayout panel;
    private WindowManager.LayoutParams panelLp;
    private String fg;   // application au premier plan, détectée via UsageStats
    private long since;  // on ne relit les événements qu'à partir de ce moment

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;
        main = new Handler(Looper.getMainLooper());
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        since = System.currentTimeMillis() - INITIAL_WINDOW_MS;
        startInForeground();
        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }
        buildBubble();
        main.post(poll);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        running = false;
        if (main != null) main.removeCallbacks(poll);
        hidePanel();
        hideBubble();
        super.onDestroy();
    }

    private final Runnable poll = new Runnable() {
        @Override
        public void run() {
            try {
                updateFromUsage();
            } catch (Exception ignored) {
                // Accès à l'utilisation absent ou service indisponible : on réessaie au prochain tour.
            }
            if (running) main.postDelayed(this, POLL_MS);
        }
    };

    private void updateFromUsage() {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(USAGE_STATS_SERVICE);
        if (usm == null) return;
        long now = System.currentTimeMillis();
        UsageEvents ev = usm.queryEvents(since, now);
        UsageEvents.Event e = new UsageEvents.Event();
        long maxTs = since;
        while (ev.hasNextEvent()) {
            ev.getNextEvent(e);
            if (e.getTimeStamp() > maxTs) maxTs = e.getTimeStamp();
            String pkg = e.getPackageName();
            if (e.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                fg = pkg;
            } else if (e.getEventType() == UsageEvents.Event.MOVE_TO_BACKGROUND
                    && pkg != null && pkg.equals(fg)) {
                fg = null;
            }
        }
        since = maxTs;

        boolean show = fg != null && !fg.equals(getPackageName())
                && (GpCore.gamePanelSet(this).contains(fg) || GpCore.floatingSet(this).contains(fg));
        if (show) showBubble(); else hideBubble();
    }

    private void showBubble() {
        if (bubbleShown) return;
        wm.addView(bubble, bubbleLp);
        bubbleShown = true;
    }

    private void hideBubble() {
        if (!bubbleShown) return;
        hidePanel();
        wm.removeView(bubble);
        bubbleShown = false;
    }

    private void buildBubble() {
        bubble = new TextView(this);
        bubble.setText("❯");
        bubble.setTextSize(13);
        bubble.setTextColor(Color.WHITE);
        bubble.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        bubble.setGravity(Gravity.CENTER);
        GradientDrawable round = new GradientDrawable();
        round.setColor(0xCC10111A);
        round.setCornerRadius(dp(18));
        round.setStroke(dp(2), 0xff22D3EE);
        bubble.setBackground(round);

        int size = dp(52);
        bubbleLp = new WindowManager.LayoutParams(dp(28), size + dp(24),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        bubbleLp.gravity = Gravity.TOP | Gravity.START;
        bubbleLp.x = 0;
        bubbleLp.y = dp(160);

        bubble.setOnTouchListener(new View.OnTouchListener() {
            private int startX, startY;
            private float downX, downY;
            private boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = bubbleLp.x;
                        startY = bubbleLp.y;
                        downX = e.getRawX();
                        downY = e.getRawY();
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dx = e.getRawX() - downX;
                        float dy = e.getRawY() - downY;
                        if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) moved = true;
                        bubbleLp.x = startX + (int) dx;
                        bubbleLp.y = startY + (int) dy;
                        wm.updateViewLayout(bubble, bubbleLp);
                        placePanel();
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                        if (!moved) togglePanel();
                        return true;
                    default:
                        return false;
                }
            }
        });
    }

    private void togglePanel() {
        if (panel != null) hidePanel(); else showPanel();
    }

    private void showPanel() {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(dp(12), dp(12), dp(12), dp(12));
        GradientDrawable card = new GradientDrawable();
        card.setColor(BG);
        card.setCornerRadius(dp(20));
        card.setStroke(dp(1), 0xff22D3EE);
        p.setBackground(card);

        p.addView(text("Game Panel", 15, Color.WHITE, true));
        LinearLayout rings = new LinearLayout(this);
        Fx.Ring cpu = new Fx.Ring(this, "CPU");
        Fx.Ring gpu = new Fx.Ring(this, "GPU");
        rings.addView(cpu, new LinearLayout.LayoutParams(0, dp(100), 1));
        rings.addView(gpu, new LinearLayout.LayoutParams(0, dp(100), 1));
        p.addView(rings, lp(8, 0));
        new Thread(() -> {
            try {
                Thread.sleep(200);
                do {
                    int[] l = GpCore.load();
                    main.post(() -> { cpu.set(l[0]); gpu.set(l[1]); });
                    Thread.sleep(1000);
                } while (running && p.isAttachedToWindow());
            } catch (InterruptedException ignored) { }
        }).start();

        p.addView(text("Apps du panneau", 12, MUTED, false), lp(8, 6));

        Set<String> floating = GpCore.floatingSet(this);
        boolean any = false;
        for (GpCore.AppItem a : GpCore.launchableApps(this)) {
            if (!floating.contains(a.pkg)) continue;
            any = true;
            final String pkg = a.pkg;
            p.addView(button(a.label, () -> launch(pkg)), lp(0, 6));
        }
        if (!any) {
            p.addView(text("Aucune application. Touche « Modifier les apps » pour en ajouter.", 12, MUTED, false), lp(0, 6));
        }

        p.addView(button("MODIFIER LES APPS", () -> {
            hidePanel();
            startPicker(PickerActivity.MODE_FLOATING);
        }), lp(6, 6));
        p.addView(button("⚡ BOOST", () -> {
            hidePanel();
            optimizeAsync();
        }), lp(0, 6));

        final String game = fg;
        if (game != null && GpCore.gamePanelSet(this).contains(game)) {
            p.addView(button("RETIRER CE JEU DU PANNEAU", () -> removeGame(game)), lp(0, 6));
        }
        p.addView(button(GpCore.floatingMode(this) ? "OUVERTURE FLOTTANTE : OUI" : "OUVERTURE FLOTTANTE : NON",
                () -> toggleFloatingMode()), lp(0, 6));
        p.addView(button("FERMER", () -> hidePanel()), lp(0, 0));

        panelLp = new WindowManager.LayoutParams(dp(PANEL_DP), WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        panelLp.gravity = Gravity.TOP | Gravity.START;
        wm.addView(p, panelLp);
        panel = p;
        placePanel();
    }

    private void placePanel() {
        if (panel == null) return;
        int screenW = getResources().getDisplayMetrics().widthPixels;
        panelLp.x = Math.max(0, Math.min(bubbleLp.x, screenW - dp(PANEL_DP)));
        panelLp.y = bubbleLp.y + dp(60);
        wm.updateViewLayout(panel, panelLp);
    }

    private void hidePanel() {
        if (panel == null) return;
        wm.removeView(panel);
        panel = null;
    }

    private void launch(String pkg) {
        hidePanel();
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) {
            toast("Application introuvable.");
            return;
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (!GpCore.floatingMode(this)) {
            startActivity(i);
            return;
        }
        final Intent fallback = i;
        new Thread(() -> {
            if (GpCore.openFloating(this, pkg)) return;
            main.post(() -> {
                toast("Mode flottant indisponible (Shizuku ou firmware). Ouverture en plein écran.");
                startActivity(fallback);
            });
        }).start();
    }

    private void toggleFloatingMode() {
        GpCore.setFloatingMode(this, !GpCore.floatingMode(this));
        hidePanel();
        showPanel();
    }

    private void startPicker(String mode) {
        Intent i = new Intent(this, PickerActivity.class);
        i.putExtra(PickerActivity.EXTRA_MODE, mode);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }

    private void optimizeAsync() {
        Fx.Boost b = new Fx.Boost(this);
        WindowManager.LayoutParams l = new WindowManager.LayoutParams(-1, -1,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        wm.addView(b, l);
        b.start(fg, () -> wm.removeView(b));
    }

    private void removeGame(String pkg) {
        Set<String> games = GpCore.gamePanelSet(this);
        games.remove(pkg);
        GpCore.saveGamePanel(this, games);
        hidePanel();
        toast("Panneau retiré pour ce jeu.");
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    private void startInForeground() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(
                new NotificationChannel(CHANNEL_ID, "Panneau flottant", NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_gp)
                .setContentTitle("Game Panel A07 actif")
                .setContentText("Le bouton flottant apparaît pendant tes jeux.")
                .setOngoing(true)
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIF_ID, n);
        }
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + .5f);
    }

    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private TextView button(String s, Runnable r) {
        TextView t = text(s, 13, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(10), dp(10), dp(10), dp(10));
        GradientDrawable g = new GradientDrawable();
        g.setColor(PURPLE);
        g.setCornerRadius(dp(12));
        t.setBackground(g);
        t.setOnClickListener(v -> r.run());
        return t;
    }

    private LinearLayout.LayoutParams lp(int top, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(top);
        p.bottomMargin = dp(bottom);
        return p;
    }
}
