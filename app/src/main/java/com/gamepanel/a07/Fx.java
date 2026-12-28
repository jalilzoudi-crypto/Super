package com.gamepanel.a07;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.View;

final class Fx {
    /** Jauge circulaire : plus l'anneau est plein, plus la charge est forte. */
    static final class Ring extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String name;
        private float shown;
        private int value = -1;

        Ring(Context c, String name) { super(c); this.name = name; }

        void set(int v) {
            value = Math.min(v, 100);
            ValueAnimator a = ValueAnimator.ofFloat(shown, Math.max(value, 0));
            a.addUpdateListener(x -> { shown = (float) x.getAnimatedValue(); invalidate(); });
            a.setDuration(600).start();
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), r = Math.min(w, h) * .4f;
            RectF o = new RectF(w / 2 - r, h / 2 - r, w / 2 + r, h / 2 + r);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(r * .18f);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0x33ffffff);
            c.drawOval(o, p);
            p.setColor(shown > 85 ? 0xffFF4D6D : 0xff22D3EE);
            c.drawArc(o, -90, shown * 3.6f, false, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(r * .42f);
            c.drawText(value < 0 ? "N/D" : (int) shown + "%", w / 2, h / 2, p);
            p.setTextSize(r * .3f);
            c.drawText(name, w / 2, h / 2 + r * .45f, p);
        }
    }

    /** Animation plein écran pendant la fermeture des apps. */
    static final class Boost extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final ValueAnimator spin = ValueAnimator.ofFloat(0, 1);
        private String line = "BOOST…", sub = "";

        Boost(Context c) {
            super(c);
            setClickable(true);
            spin.setDuration(900);
            spin.setRepeatCount(ValueAnimator.INFINITE);
            spin.addUpdateListener(a -> invalidate());
        }

        void start(String game, Runnable done) {
            spin.start();
            Context c = getContext().getApplicationContext();
            new Thread(() -> {
                long before = GpCore.freeMb(c), t = System.currentTimeMillis();
                String msg = GpCore.optimize(c, game);
                try { Thread.sleep(Math.max(600, 1800 - (System.currentTimeMillis() - t))); }
                catch (InterruptedException ignored) { }
                long gain = Math.max(0, GpCore.freeMb(c) - before);
                post(() -> {
                    line = "+" + gain + " Mo";
                    sub = msg;
                    postDelayed(() -> { spin.cancel(); done.run(); }, 1500);
                });
            }).start();
        }

        @Override protected void onDraw(Canvas c) {
            float x = getWidth() / 2f, y = getHeight() / 2f, u = Math.min(x, y);
            float t = (float) spin.getAnimatedValue();
            c.drawColor(0xEE060814);
            p.setStyle(Paint.Style.STROKE);
            for (int i = 0; i < 3; i++) {
                float k = (t + i / 3f) % 1;
                p.setStrokeWidth(u * .02f);
                p.setColor(Color.argb((int) (200 * (1 - k)), 34, 211, 238));
                c.drawCircle(x, y, u * (.3f + .7f * k), p);
                p.setStrokeWidth(u * .04f);
                p.setColor(0xff7C5CFF);
                c.drawArc(new RectF(x - u * .45f, y - u * .45f, x + u * .45f, y + u * .45f),
                        t * 360 + i * 120, 70, false, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(u * .18f);
            c.drawText(line, x, y + u * .06f, p);
            p.setTextSize(u * .07f);
            c.drawText(sub, x, y + u * .75f, p);
        }
    }

    /** Ciel étoilé animé de l'accueil. */
    static final class Sky extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Sky(Context c) { super(c); }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            p.setShader(new LinearGradient(0, 0, 0, h, 0xff080A18, 0xff241A4D, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);
            float t = System.currentTimeMillis() % 100000 / 100000f;
            for (int i = 0; i < 70; i++) {
                p.setColor(Color.argb(60 + i % 5 * 35, 255, 255, 255));
                c.drawCircle((i * 0.618f + t * (1 + i % 3)) % 1 * w, (i * 0.377f) % 1 * h, 1.5f + i % 4, p);
            }
            postInvalidateDelayed(50);
        }
    }
}
