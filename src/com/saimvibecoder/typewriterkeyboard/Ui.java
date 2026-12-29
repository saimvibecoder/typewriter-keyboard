package com.saimvibecoder.typewriterkeyboard;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.TextView;

/** Small helpers shared by the two screens. */
final class Ui {
    static final int INK = 0xFF1F2026, SOFT = 0xFF6A6D78, PAPER = 0xFFFCFBF9, LINE = 0xFFE3E2DF, RED = 0xFFC8203A;

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
    static Typeface font(Context c, String n) { return Typeface.createFromAsset(c.getAssets(), n + ".ttf"); }

    static void bars(Activity a) {
        a.getWindow().setStatusBarColor(PAPER); a.getWindow().setNavigationBarColor(Build.VERSION.SDK_INT >= 26 ? PAPER : 0xFF000000);
        a.getWindow().getDecorView().setSystemUiVisibility(0x2000 | (Build.VERSION.SDK_INT >= 26 ? 0x10 : 0));
    }

    static TextView text(Context c, String s, float sp, int color) {
        TextView t = new TextView(c); t.setText(s); t.setTextSize(sp); t.setTextColor(color); t.setLineSpacing(0, 1.18f); return t;
    }

    static TextView pill(Context c, String s, boolean solid, View.OnClickListener l) {
        TextView t = text(c, s, 15, solid ? 0xFFFFFFFF : INK); t.setGravity(Gravity.CENTER); t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        GradientDrawable g = new GradientDrawable(); g.setCornerRadius(dp(c, 26)); g.setColor(solid ? INK : 0xFFFFFFFF); if (!solid) g.setStroke(dp(c, 1), LINE);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(solid ? 0x40FFFFFF : 0x1F000000), g, null));
        t.setPadding(dp(c, 22), 0, dp(c, 22), 0); t.setMinHeight(dp(c, 50)); t.setOnClickListener(l); return t;
    }

    /** One of the keyboard's own line icons as a view. */
    static final class Icon extends View {
        private final int id; private final float size; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Icon(Context c, int id, int color, float sizeDp) {
            super(c); this.id = id; size = sizeDp * c.getResources().getDisplayMetrics().density;
            p.setColor(color); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeWidth(1.7f * c.getResources().getDisplayMetrics().density);
        }
        @Override protected void onDraw(Canvas c) { Look.icon(c, p, id, getWidth() / 2f, getHeight() / 2f, size); }
    }
    private Ui() { }
}
