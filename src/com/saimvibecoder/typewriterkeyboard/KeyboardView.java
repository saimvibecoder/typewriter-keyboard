package com.saimvibecoder.typewriterkeyboard;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.Iterator;

/** Touch handling and animation. All drawing lives in {@link Look}. */
public final class KeyboardView extends View {
    interface Host {
        void onStrike(int code);                    // finger lands: sound and feel
        void onKey(int code);                       // key commits
        void onBackspaceHeld(int repeat);
        void onCursor(int steps);
        void onSpaceHeld();
        void onIdea(int slot);
        void onStrip(int slot);
        void onQuick(int item);
        boolean hideLetters();
    }

    private static final long STRIKE_MS = 170, RELEASE_MS = 90;

    private final class Finger implements Runnable {
        int id; Keys.Key key; int strip = -1, quick = -1, repeat; float x0, lastX; boolean spent, swiping, alt;
        public void run() {
            if (key == null || spent) return;
            if (key.code == Keys.BACK) { host.onBackspaceHeld(repeat++); postDelayed(this, repeat < 18 ? 55 : 120); }
            else if (key.code == Keys.SPACE) { if (!swiping) { spent = true; host.onSpaceHeld(); } }
            else if (key.alt != 0) { alt = true; state.popupKey = key; state.popup = String.valueOf(key.alt); invalidate(); }
        }
    }

    final Look.State state = new Look.State();
    private final ArrayList<Finger> fingers = new ArrayList<Finger>();
    private final Typeface serif;
    private final float dp;
    private Host host;
    private Look look;
    private int page; private boolean numberRow; private char left; private float scale = 1;
    private long lastFrame;
    private int builtFor;

    public KeyboardView(Context c) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        serif = Typeface.createFromAsset(c.getAssets(), "key.ttf");
        setTheme(0);
    }

    void setHost(Host h) { host = h; }
    void setTheme(int i) {
        look = new Look(Look.THEMES[i], serif, Typeface.create("sans-serif", Typeface.NORMAL), Typeface.create("sans-serif-medium", Typeface.NORMAL));
        invalidate();
    }

    void setShape(int page, boolean numberRow, char left, float scale) {
        if (state.keys != null && this.page == page && this.numberRow == numberRow && this.left == left && this.scale == scale) return;
        boolean resize = this.numberRow != numberRow || this.scale != scale;
        this.page = page; this.numberRow = numberRow; this.left = left; this.scale = scale;
        if (getWidth() > 0) rebuild(getWidth());
        if (resize) requestLayout();
        invalidate();
    }

    private void rebuild(int width) {
        DisplayMetrics m = getResources().getDisplayMetrics();
        boolean land = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        state.keys = new Keys(width, m.heightPixels * (land ? .56f : .48f), scale, page, numberRow, left);
        builtFor = m.heightPixels;
        state.popupKey = null;
        for (int i = 0; i < fingers.size(); i++) { removeCallbacks(fingers.get(i)); fingers.get(i).key = null; fingers.get(i).spent = true; }
    }

    @Override protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        if (width <= 0) width = getResources().getDisplayMetrics().widthPixels;
        int sh = getResources().getDisplayMetrics().heightPixels;
        if (state.keys == null || state.keys.width != width || builtFor != sh) rebuild(width);
        setMeasuredDimension(width, (int) Math.ceil(state.keys.height));
    }
    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float dt = lastFrame == 0 ? 16 : Math.min(40, now - lastFrame);
        boolean busy = false;
        for (int i = 0; i < state.keys.keys.size(); i++) {
            Keys.Key k = state.keys.keys.get(i);
            if (k.held) k.down = 1;
            else if (k.down > 0) { k.down = Math.max(0, k.down - dt / RELEASE_MS); busy |= k.down > 0; }
        }
        for (Iterator<Look.Strike> it = state.strikes.iterator(); it.hasNext(); ) {
            Look.Strike s = it.next(); s.t += dt / STRIKE_MS; if (s.t >= 1) it.remove(); else busy = true;
        }
        look.draw(c, state);
        lastFrame = busy ? now : 0;
        if (busy) postInvalidateOnAnimation();
    }

    // ------------------------------------------------------------------ touch

    @Override public boolean onTouchEvent(MotionEvent e) {
        int i = e.getActionIndex();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: cancelAll(); down(e.getPointerId(i), e.getX(i), e.getY(i)); break;
            case MotionEvent.ACTION_POINTER_DOWN:
                // fast typing: the next finger lands before the last one lifts
                for (int k = 0; k < fingers.size(); k++) { Finger f = fingers.get(k); if (f.key != null && !f.spent && !f.swiping) commit(f); }
                down(e.getPointerId(i), e.getX(i), e.getY(i)); break;
            case MotionEvent.ACTION_MOVE:
                for (int k = 0; k < e.getPointerCount(); k++) move(find(e.getPointerId(k)), e.getX(k), e.getY(k)); break;
            case MotionEvent.ACTION_UP: case MotionEvent.ACTION_POINTER_UP: up(find(e.getPointerId(i))); break;
            case MotionEvent.ACTION_CANCEL: cancelAll(); break;
            default:
        }
        return true;
    }

    private Finger find(int id) { for (int i = 0; i < fingers.size(); i++) if (fingers.get(i).id == id) return fingers.get(i); return null; }

    private void down(int id, float x, float y) {
        Finger f = new Finger(); f.id = id; f.x0 = f.lastX = x; fingers.add(f);
        if (y < state.keys.combTop * .93f) { f.strip = Look.stripHit(x / getWidth()); state.stripHeld = f.strip; invalidate(); return; }
        if (state.panel) { f.quick = Look.quickHit(state.keys, x, y); state.quickHeld = f.quick; invalidate(); return; }
        f.key = state.keys.hit(x, y);
        if (f.key == null) return;
        press(f.key); fly(f.key);
        host.onStrike(f.key.code);
        if (f.key.code == Keys.SHIFT) { f.spent = true; host.onKey(Keys.SHIFT); }
        else if (f.key.code == Keys.BACK) { host.onKey(Keys.BACK); postDelayed(f, 380); }
        else postDelayed(f, f.key.code == Keys.SPACE ? 600 : 330);
    }

    private void press(Keys.Key k) { k.held = true; k.down = 1; invalidate(); }

    private void fly(Keys.Key k) {
        if (!k.isChar()) return;
        Look.Strike s = new Look.Strike();
        s.x = Look.barFor(k.cx / getWidth()); s.t = 0;
        if (!host.hideLetters()) s.label = String.valueOf((char) k.code).toUpperCase(java.util.Locale.ENGLISH);
        while (state.strikes.size() > 5) state.strikes.remove(0);
        state.strikes.add(s);
    }

    private void move(Finger f, float x, float y) {
        if (f == null || f.key == null || f.spent) return;
        if (f.key.code == Keys.SPACE) {
            if (!f.swiping && Math.abs(x - f.x0) > 16 * dp) { f.swiping = true; f.lastX = x; removeCallbacks(f); }
            if (f.swiping) { int n = (int) ((x - f.lastX) / (9 * dp)); if (n != 0) { f.lastX += n * 9 * dp; host.onCursor(n); } }
            return;
        }
        if (f.key.code == Keys.BACK || f.alt) return;
        float slack = 6 * dp;                                          // a rolling thumb should not change letters
        if (Math.abs(x - f.key.cx) < f.key.w / 2 + slack && Math.abs(y - f.key.cy) < f.key.h / 2 + slack) return;
        Keys.Key k = state.keys.hit(x, y);
        if (k != null && k != f.key && k.isChar() && f.key.isChar()) {
            f.key.held = false; f.key = k; press(k); fly(k); removeCallbacks(f); postDelayed(f, 330);
        }
    }

    private void commit(Finger f) {
        removeCallbacks(f);
        f.spent = true; f.key.held = false;
        int code = f.alt ? f.key.alt : f.key.code;
        if (f.alt) { state.popupKey = null; }
        if (f.key.code != Keys.BACK) host.onKey(code);
        invalidate();
    }

    private void up(Finger f) {
        if (f == null) return;
        fingers.remove(f); removeCallbacks(f);
        if (f.strip >= 0) {
            state.stripHeld = -1;
            if (f.strip >= 1 && f.strip <= 3) { if (!state.panel) host.onIdea(f.strip - 1); } else host.onStrip(f.strip);
        } else if (f.quick >= 0) { state.quickHeld = -1; host.onQuick(f.quick); }
        else if (f.key != null) { if (!f.spent && !f.swiping) commit(f); else f.key.held = false; }
        invalidate();
    }

    void cancelAll() {
        for (int i = 0; i < fingers.size(); i++) { Finger f = fingers.get(i); removeCallbacks(f); if (f.key != null) f.key.held = false; }
        fingers.clear(); state.popupKey = null; state.stripHeld = -1; state.quickHeld = -1; invalidate();
    }

    @Override protected void onDetachedFromWindow() { cancelAll(); super.onDetachedFromWindow(); }
}
