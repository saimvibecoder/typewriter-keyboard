package com.saimvibecoder.typewriterkeyboard;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/** Draws the machine: housing, typebars, linkage, caps and the strip above them. */
final class Look {
    static final class Theme {
        final String name; final boolean light;
        final int bgTop, bgBot, strip, capTop, capBot, rimHi, rimLo, letter, hotTop, hotBot, hotInk, rod, rodHi;
        Theme(String n, boolean l, int... c) {
            name = n; light = l; bgTop = c[0]; bgBot = c[1]; strip = c[2]; capTop = c[3]; capBot = c[4]; rimHi = c[5]; rimLo = c[6];
            letter = c[7]; hotTop = c[8]; hotBot = c[9]; hotInk = c[10]; rod = c[11]; rodHi = c[12];
        }
    }
    static final Theme[] THEMES = {
        new Theme("Porcelain", true, 0xFFDFE2EB, 0xFFCDD1DC, 0xFF3C3F49, 0xFFFFFFFF, 0xFFE7E8ED, 0xFFFFFFFF, 0xFF8F939F,
            0xFF26272D, 0xFFE8304A, 0xFFBE1430, 0xFFFFE9EC, 0xFF22242A, 0xFF7C808B),
        new Theme("Noir", false, 0xFF2A2C32, 0xFF17181C, 0xFFD9D2BF, 0xFF3A3C44, 0xFF1D1E23, 0xFFE9DDB8, 0xFF7D7148,
            0xFFF6EDD6, 0xFFD7263D, 0xFF9C1023, 0xFFFFE9EC, 0xFF08080A, 0xFF62656F),
        new Theme("Oxblood", false, 0xFF74182A, 0xFF430B16, 0xFFF4E6D2, 0xFFFFFBF2, 0xFFEADFC9, 0xFFFFFFFF, 0xFFA38C6A,
            0xFF3F0D17, 0xFF33343A, 0xFF17181B, 0xFFF6EDD6, 0xFF17060A, 0xFF9A5A62),
    };

    static final int I_GRID = 0, I_GHOST = 1, I_MIC = 2, I_SHIFT = 3, I_BACK = 4, I_SMILE = 5, I_RETURN = 6, I_SEARCH = 7, I_GO = 8,
        I_DONE = 9, I_SEND = 10, I_SOUND = 11, I_MUTE = 12, I_BUZZ = 13, I_DROP = 14, I_NUM = 15, I_SIZE = 16, I_GEAR = 17,
        I_BOARD = 18, I_TRASH = 19, I_SHARE = 20, I_CAPS = 21, I_ARROW = 22;

    /** A typebar in flight. */
    static final class Strike { float x, t; String label; }

    static final class State {
        Keys keys;
        int shift;                       // 0 off, 1 next letter, 2 locked
        int enterIcon = I_RETURN;
        boolean ghost, showMic = true, panel;
        String[] ideas = {"", "", ""};
        boolean boldMiddle;
        final List<Strike> strikes = new ArrayList<Strike>();
        Keys.Key popupKey; String popup;
        int stripHeld = -1;              // 0 grid, 1..3 ideas, 4 ghost, 5 mic
        String[] quickNames = {"", "", "", "", "", ""}; int[] quickIcons = new int[6]; boolean[] quickOn = new boolean[6];
        int quickHeld = -1;
    }

    private static final int NORMAL = 0, HOT = 1, ACTIVE = 2;
    private final Typeface serif, sans, sansBold;
    private final Theme th;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), txt = new Paint(Paint.ANTI_ALIAS_FLAG), ic = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blit = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();
    private final HashMap<String, Bitmap> sprites = new HashMap<String, Bitmap>();
    private Bitmap housing;
    private Keys built;
    private float W;

    Look(Theme th, Typeface serif, Typeface sans, Typeface sansBold) {
        this.th = th; this.serif = serif; this.sans = sans; this.sansBold = sansBold;
        txt.setTextAlign(Paint.Align.CENTER);
        ic.setStyle(Paint.Style.STROKE); ic.setStrokeCap(Paint.Cap.ROUND); ic.setStrokeJoin(Paint.Join.ROUND);
    }

    // ------------------------------------------------------------------ frame

    void draw(Canvas c, State s) {
        if (built != s.keys) { W = s.keys.width; buildHousing(s.keys); built = s.keys; }
        c.drawBitmap(housing, 0, 0, blit);
        strip(c, s);
        if (s.panel) { panel(c, s); return; }
        List<Keys.Key> ks = s.keys.keys;
        for (int i = 0; i < ks.size(); i++) key(c, s, ks.get(i));
        for (int i = 0; i < s.strikes.size(); i++) strike(c, s.keys, s.strikes.get(i));
        if (s.popupKey != null) popup(c, s);
    }

    private void key(Canvas c, State s, Keys.Key k) {
        boolean on = k.code == Keys.SHIFT && s.shift > 0;
        cap(c, k.cx, k.cy, k.w, k.h, k.code == Keys.BACK ? HOT : on ? ACTIVE : NORMAL, k.down);
        float y = k.cy + k.down * W * .0065f, v = s.keys.v;
        int ink = k.code == Keys.BACK ? th.hotInk : on ? th.capTop : th.letter;
        int icon = -1; String label = null;
        switch (k.code) {
            case Keys.SHIFT: icon = s.shift == 2 ? I_CAPS : I_SHIFT; break;
            case Keys.BACK: icon = I_BACK; break;
            case Keys.EMOJI: icon = I_SMILE; break;
            case Keys.ENTER: icon = s.enterIcon; break;
            case Keys.SYM: label = s.keys.page == Keys.PAGE_ABC ? "123" : "1/2"; break;
            case Keys.SYM2: label = "2/2"; break;
            case Keys.ABC: label = "ABC"; break;
            case Keys.SPACE: break;
            default: label = String.valueOf((char) k.code).toUpperCase(java.util.Locale.ENGLISH);
        }
        if (icon >= 0) { ic.setColor(ink); ic.setStrokeWidth(W * .0052f); icon(c, ic, icon, k.cx, y, v * .043f); }
        else if (label != null) {
            txt.setTypeface(face(label)); txt.setColor(ink);
            txt.setTextSize(v * (label.length() > 1 ? .036f : .046f));
            center(c, label, k.cx, y);
        }
    }

    /** The key font predates the rupee sign and draws a rouble in its place. */
    private Typeface face(String t) { return t.equals("\u20B9") ? sans : serif; }

    private void center(Canvas c, String t, float x, float y) {
        c.drawText(t, x, y - (txt.ascent() + txt.descent()) / 2, txt);
    }

    private void cap(Canvas c, float cx, float cy, float w, float h, int kind, float down) {
        float pad = W * .03f;
        String id = (int) w + "x" + (int) h;
        Bitmap sh = sprites.get("s" + id);
        if (sh == null) sprites.put("s" + id, sh = shadow(w, h, pad));
        Bitmap up = sprites.get(kind + "u" + id);
        if (up == null) sprites.put(kind + "u" + id, up = capSprite(w, h, pad, kind, false));
        float x = cx - w / 2 - pad, y = cy - h / 2 - pad;
        blit.setAlpha((int) (255 * (1 - .55f * down)));
        c.drawBitmap(sh, x, y + W * .012f * (1 - .55f * down), blit);
        blit.setAlpha(255);
        y += down * W * .0065f;
        c.drawBitmap(up, x, y, blit);
        if (down > .02f) {
            Bitmap dn = sprites.get(kind + "d" + id);
            if (dn == null) sprites.put(kind + "d" + id, dn = capSprite(w, h, pad, kind, true));
            blit.setAlpha((int) (255 * Math.min(1, down))); c.drawBitmap(dn, x, y, blit); blit.setAlpha(255);
        }
    }

    private Bitmap shadow(float w, float h, float pad) {
        Bitmap b = Bitmap.createBitmap((int) (w + pad * 2) + 1, (int) (h + pad * 2) + 1, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(th.light ? 0x8C1B1E2B : 0xB0000000);
        p.setMaskFilter(new BlurMaskFilter(W * .011f, BlurMaskFilter.Blur.NORMAL));
        r.set(pad, pad, pad + w, pad + h); c.drawRoundRect(r, h / 2, h / 2, p);
        p.setMaskFilter(null);
        return b;
    }

    private Bitmap capSprite(float w, float h, float pad, int kind, boolean pressed) {
        Bitmap b = Bitmap.createBitmap((int) (w + pad * 2) + 1, (int) (h + pad * 2) + 1, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        int top = kind == HOT ? th.hotTop : kind == ACTIVE ? mix(th.letter, 0xFFFFFFFF, th.light ? .12f : 0) : th.capTop;
        int bot = kind == HOT ? th.hotBot : kind == ACTIVE ? th.letter : th.capBot;
        if (pressed) { int t = top; top = mix(bot, 0xFF000000, .10f); bot = mix(t, 0xFF000000, .03f); }
        p.setStyle(Paint.Style.FILL); p.setMaskFilter(null); p.setColor(0xFFFFFFFF);
        // metal ring
        ring(c, pad, w, h, 0, th.rimHi, th.rimLo);
        ring(c, pad, w, h, W * .0028f, th.rimLo, th.rimHi);
        // dished face
        ring(c, pad, w, h, W * .0052f, top, bot);
        ring(c, pad, w, h, W * .0105f, mix(top, bot, .55f), mix(top, bot, .05f));
        // gloss along the upper lip
        p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(W * .0018f);
        p.setColor(pressed ? 0x22000000 : kind == NORMAL && th.light ? 0xCCFFFFFF : 0x40FFFFFF);
        float i = W * .0065f; r.set(pad + i, pad + i, pad + w - i, pad + h - i);
        float a = r.height() / 2;
        path.reset(); path.moveTo(r.left + a * .3f, r.top + a * .3f); path.quadTo(r.left + a * .62f, r.top, r.left + a, r.top);
        path.lineTo(r.right - a, r.top); path.quadTo(r.right - a * .62f, r.top, r.right - a * .3f, r.top + a * .3f);
        c.drawPath(path, p); p.setStyle(Paint.Style.FILL);
        return b;
    }

    private void ring(Canvas c, float pad, float w, float h, float in, int a, int b) {
        r.set(pad + in, pad + in, pad + w - in, pad + h - in);
        p.setShader(new LinearGradient(0, r.top, 0, r.bottom, a, b, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, r.height() / 2, r.height() / 2, p); p.setShader(null);
    }

    // ------------------------------------------------------------------ housing

    private void buildHousing(Keys k) {
        sprites.clear();
        float v = k.v; int H = (int) Math.ceil(k.height);
        housing = Bitmap.createBitmap((int) W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(housing);
        p.setStyle(Paint.Style.FILL); p.setMaskFilter(null); p.setColor(0xFFFFFFFF);
        p.setShader(new LinearGradient(0, 0, 0, H, th.bgTop, th.bgBot, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p); p.setShader(null);

        float lastRow = k.rowsTop;                            // centre of the bottom letter row
        for (int i = 0; i < k.keys.size(); i++) if (k.keys.get(i).code == Keys.BACK) lastRow = k.keys.get(i).cy;

        // shade the well the linkage sits in
        p.setMaskFilter(new BlurMaskFilter(v * .05f, BlurMaskFilter.Blur.NORMAL));
        p.setColor(th.light ? 0x59353945 : 0x80000000);
        r.set(W * .10f, k.combBottom + v * .01f, W * .90f, lastRow + v * .03f); c.drawRoundRect(r, v * .05f, v * .05f, p);
        r.set(W * .27f, k.combBottom + v * .02f, W * .73f, lastRow + v * .01f); c.drawRoundRect(r, v * .05f, v * .05f, p);
        p.setMaskFilter(null);

        // cross shafts
        for (int i = 0; i < k.keys.size(); i++) {
            Keys.Key a = k.keys.get(i);
            if (a.row > 0 && (i == 0 || k.keys.get(i - 1).row != a.row) && a.cy <= lastRow + 1)
                shaft(c, W * .055f, a.cy - k.pitch * .46f, W * .945f, a.cy - k.pitch * .46f, W * .0042f);
        }
        // a pair of levers from every key up to the bars
        for (int i = 0; i < k.keys.size(); i++) {
            Keys.Key a = k.keys.get(i);
            if (!a.isChar() || a.cy > lastRow + 1) continue;
            boolean outer = a.cx < W * .20f || a.cx > W * .80f;   // no bar above these, so start behind the first row
            shaft(c, a.cx - W * .012f, outer ? k.rowsTop : k.combBottom - v * .012f, a.cx - W * .012f, a.cy, W * .0052f);
            shaft(c, a.cx + W * .012f, outer ? k.rowsTop : k.combBottom + v * .004f, a.cx + W * .012f, a.cy, W * .0036f);
        }
        // rail and the typebars at rest
        for (int i = 0; i < BARS; i++) {
            float x = barX(i), w = W * .0165f;
            p.setMaskFilter(new BlurMaskFilter(W * .005f, BlurMaskFilter.Blur.NORMAL)); p.setColor(0x66000000);
            r.set(x - w / 2 + W * .004f, k.combTop + v * .006f, x + w / 2 + W * .005f, k.combBottom + v * .006f); c.drawRoundRect(r, w / 2, w / 2, p);
            p.setMaskFilter(null);
            r.set(x - w / 2, k.combTop, x + w / 2, k.combBottom);
            p.setShader(new LinearGradient(r.left, 0, r.right, 0, new int[]{th.rod, mix(th.rod, th.rodHi, .75f), th.rod, 0xFF050506},
                new float[]{0, .34f, .62f, 1}, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, w * .45f, w * .45f, p); p.setShader(null);
            p.setColor(th.rodHi); r.set(x - w * .27f, k.combTop + v * .007f, x + w * .27f, k.combTop + v * .011f); c.drawRoundRect(r, w * .1f, w * .1f, p);
            p.setColor(0xFF050506); r.set(x - w * .16f, k.combTop + v * .020f, x + w * .16f, k.combBottom - v * .022f); c.drawRoundRect(r, w * .1f, w * .1f, p);
        }
        // feet and return springs under the space bar
        float fy = 0; for (int i = 0; i < k.keys.size(); i++) fy = Math.max(fy, k.keys.get(i).cy);
        float t = fy + v * .046f, b = Math.min(t + v * .056f, H - v * .008f);
        spring(c, W * .300f, W * .385f, t + v * .006f, v); spring(c, W * .555f, W * .640f, t + v * .006f, v);
        for (float x : new float[]{.296f, .428f, .553f, .643f}) shaft(c, W * x, t - v * .01f, W * x, b, W * .0075f);
    }

    private void spring(Canvas c, float a, float b, float y, float v) {
        p.setStrokeCap(Paint.Cap.ROUND);
        for (float x = a; x < b; x += W * .0085f) {
            p.setStrokeWidth(W * .0042f); p.setColor(th.rod); c.drawLine(x, y, x + W * .003f, y + v * .019f, p);
            p.setStrokeWidth(W * .0014f); p.setColor(th.rodHi); c.drawLine(x, y + v * .004f, x + W * .002f, y + v * .014f, p);
        }
        p.setStrokeCap(Paint.Cap.BUTT);
    }

    private void shaft(Canvas c, float x1, float y1, float x2, float y2, float w) {
        p.setStrokeWidth(w); p.setColor(th.rod); c.drawLine(x1, y1, x2, y2, p);
        p.setStrokeWidth(w * .3f); p.setColor(th.rodHi);
        float o = w * .16f; if (x1 == x2) c.drawLine(x1 - o, y1, x2 - o, y2, p); else c.drawLine(x1, y1 - o, x2, y2 - o, p);
    }

    static final int BARS = 17;
    private float barX(int i) { return W * (.215f + i * (.57f / (BARS - 1))); }
    /** Which resting bar a key at x drives. */
    static float barFor(float fraction) { return .215f + Math.round(Math.max(0, Math.min(1, (fraction - .05f) / .9f)) * (BARS - 1)) * (.57f / (BARS - 1)); }

    private void strike(Canvas c, Keys k, Strike s) {
        float e = s.t < .32f ? s.t / .32f : 1 - (s.t - .32f) / .68f;
        e = s.t < .32f ? 1 - (1 - e) * (1 - e) : e * e * (3 - 2 * e);
        float bx = s.x * W, by = k.combBottom - k.v * .012f;
        float ty = by + (k.v * .036f - by) * e - (1 - e) * (k.combBottom - k.combTop) * .85f;
        ty = Math.max(k.v * .036f, ty);
        float tx = bx + (W * .5f - bx) * e * .92f;
        float dx = tx - bx, dy = ty - by, len = (float) Math.sqrt(dx * dx + dy * dy), nx = -dy / len, ny = dx / len;
        float a = W * .0085f, b = W * .0052f;
        p.setStyle(Paint.Style.FILL);
        path.reset(); path.moveTo(bx - nx * a, by - ny * a); path.lineTo(tx - nx * b, ty - ny * b);
        path.lineTo(tx + nx * b, ty + ny * b); path.lineTo(bx + nx * a, by + ny * a); path.close();
        p.setColor(th.rod); c.drawPath(path, p);
        p.setStrokeWidth(W * .0022f); p.setColor(th.rodHi); c.drawLine(bx + nx * a * .3f, by + ny * a * .3f, tx + nx * b * .3f, ty + ny * b * .3f, p);
        // the type slug
        float w = k.v * .060f, h = k.v * .066f;
        c.save(); c.translate(tx, ty); c.rotate((float) Math.toDegrees(Math.atan2(dx, -dy)) * .8f); c.scale(.55f + .45f * e, .55f + .45f * e);
        r.set(-w / 2, -h / 2, w / 2, h / 2);
        p.setShader(new LinearGradient(-w / 2, -h / 2, w / 2, h / 2, new int[]{0xFFF3F4F7, 0xFFA9ADB8, 0xFFE2E4EA, 0xFF858995}, null, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, w * .16f, w * .16f, p); p.setShader(null);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(W * .0022f); p.setColor(0xFF3A3C44); c.drawRoundRect(r, w * .16f, w * .16f, p); p.setStyle(Paint.Style.FILL);
        if (s.label != null) { txt.setTypeface(face(s.label)); txt.setColor(0xFF1B1C20); txt.setTextSize(k.v * .046f); center(c, s.label, 0, 0); }
        c.restore();
    }

    // ------------------------------------------------------------------ strip, popup, panel

    static final float[] SLOT = {.045f, .205f, .443f, .680f, .840f, .945f};

    /** 0 grid, 1..3 suggestions, 4 ghost, 5 mic */
    static int stripHit(float fraction) {
        return fraction < .09f ? 0 : fraction < .325f ? 1 : fraction < .56f ? 2 : fraction < .79f ? 3 : fraction < .893f ? 4 : 5;
    }

    private void strip(Canvas c, State s) {
        float y = s.keys.v * .076f, v = s.keys.v;
        int soft = (th.strip & 0xFFFFFF) | 0xB8000000;
        if (s.stripHeld >= 0 && (s.stripHeld < 1 || s.stripHeld > 3 || s.ideas[s.stripHeld - 1].length() > 0)) {
            float hw = s.stripHeld > 0 && s.stripHeld < 4 ? W * .112f : W * .043f;
            p.setColor((th.strip & 0xFFFFFF) | 0x1E000000); r.set(SLOT[s.stripHeld] * W - hw, y - v * .042f, SLOT[s.stripHeld] * W + hw, y + v * .042f);
            c.drawRoundRect(r, v * .042f, v * .042f, p);
        }
        ic.setStrokeWidth(W * .0046f);
        ic.setColor(s.panel ? th.hotTop : soft); icon(c, ic, I_GRID, W * SLOT[0], y, v * .036f);
        if (s.ghost) { p.setColor(th.strip); c.drawCircle(W * SLOT[4], y, v * .034f, p); }
        ic.setColor(s.ghost ? th.bgTop : soft); icon(c, ic, I_GHOST, W * SLOT[4], y, v * (s.ghost ? .032f : .040f));
        if (s.showMic) { ic.setColor(soft); icon(c, ic, I_MIC, W * SLOT[5], y, v * .046f); }
        if (s.panel) {
            txt.setTypeface(sans); txt.setTextSize(v * .036f); txt.setColor(th.strip); center(c, "Tap the grid to go back to typing", W * .443f, y); return;
        }
        for (int i = 0; i < 3; i++) {
            String t = s.ideas[i]; if (t == null || t.length() == 0) continue;
            txt.setTypeface(i == 1 && s.boldMiddle ? sansBold : sans); txt.setColor(i == 1 ? th.strip : (th.strip & 0xFFFFFF) | 0xCC000000);
            float size = v * .041f; txt.setTextSize(size);
            float m = txt.measureText(t), max = W * .222f;
            if (m > max) { txt.setTextSize(Math.max(size * .72f, size * max / m)); while (t.length() > 3 && txt.measureText(t) > max) t = t.substring(0, t.length() - 2) + "\u2026"; }
            center(c, t, W * SLOT[i + 1], y);
        }
        p.setColor((th.strip & 0xFFFFFF) | 0x26000000);
        for (float x : new float[]{.324f, .562f}) c.drawRect(x * W - W * .001f, y - v * .018f, x * W + W * .001f, y + v * .018f, p);
    }

    private void popup(Canvas c, State s) {
        Keys.Key k = s.popupKey; float v = s.keys.v, w = v * .118f, h = v * .118f;
        float x = Math.max(w * .6f, Math.min(W - w * .6f, k.cx)), y = Math.max(h * .56f, k.cy - v * .125f);
        cap(c, x, y, w, h, ACTIVE, 0);
        txt.setTypeface(face(s.popup)); txt.setColor(th.capTop); txt.setTextSize(v * .060f); center(c, s.popup, x, y);
    }

    static int quickHit(Keys k, float x, float y) {
        if (y < k.combTop) return -1;
        int col = Math.min(2, (int) (x / k.width * 3)), row = y < k.combTop + (k.height - k.combTop) / 2 ? 0 : 1;
        return row * 3 + col;
    }

    private void panel(Canvas c, State s) {
        Keys k = s.keys; float v = k.v, top = k.combTop, h = k.height - top;
        p.setShader(new LinearGradient(0, 0, 0, k.height, th.bgTop, th.bgBot, Shader.TileMode.CLAMP)); c.drawRect(0, top - v * .01f, W, k.height, p); p.setShader(null);
        for (int i = 0; i < 6; i++) {
            float x = W * (.5f + (i % 3 - 1) * .30f), y = top + h * (i < 3 ? .20f : .68f), d = Math.min(v * .150f, h * .28f);
            cap(c, x, y, d, d, s.quickOn[i] ? ACTIVE : NORMAL, s.quickHeld == i ? 1 : 0);
            ic.setColor(s.quickOn[i] ? th.capTop : th.letter); ic.setStrokeWidth(W * .0056f); icon(c, ic, s.quickIcons[i], x, y, d * .40f);
            txt.setTypeface(sans); txt.setTextSize(v * .033f); txt.setColor(th.strip); center(c, s.quickNames[i], x, y + d * .5f + v * .040f);
        }
    }

    // ------------------------------------------------------------------ icons (stroked, s = full size)

    private static final Path ip = new Path();
    private static final RectF ir = new RectF();

    static void icon(Canvas c, Paint k, int id, float x, float y, float s) {
        float h = s / 2; ip.reset();
        switch (id) {
            case I_GRID:
                for (int i = 0; i < 4; i++) { float a = x + (i % 2 == 0 ? -h : h * .14f), b = y + (i < 2 ? -h : h * .14f); ir.set(a, b, a + h * .86f, b + h * .86f); c.drawRoundRect(ir, h * .22f, h * .22f, k); }
                return;
            case I_GHOST:
                ip.moveTo(x - h * .78f, y + h * .86f); ip.lineTo(x - h * .78f, y - h * .1f);
                ip.cubicTo(x - h * .78f, y - h * 1.2f, x + h * .78f, y - h * 1.2f, x + h * .78f, y - h * .1f); ip.lineTo(x + h * .78f, y + h * .86f);
                ip.lineTo(x + h * .39f, y + h * .56f); ip.lineTo(x, y + h * .86f); ip.lineTo(x - h * .39f, y + h * .56f); ip.close(); c.drawPath(ip, k);
                c.drawLine(x - h * .28f, y - h * .16f, x - h * .28f, y - h * .08f, k); c.drawLine(x + h * .28f, y - h * .16f, x + h * .28f, y - h * .08f, k); return;
            case I_MIC:
                ir.set(x - h * .34f, y - h, x + h * .34f, y + h * .28f); c.drawRoundRect(ir, h * .34f, h * .34f, k);
                ip.moveTo(x - h * .68f, y - h * .1f); ip.cubicTo(x - h * .68f, y + h * .85f, x + h * .68f, y + h * .85f, x + h * .68f, y - h * .1f); c.drawPath(ip, k);
                c.drawLine(x, y + h * .62f, x, y + h, k); c.drawLine(x - h * .34f, y + h, x + h * .34f, y + h, k); return;
            case I_SHIFT: case I_CAPS:
                float u = id == I_CAPS ? -h * .12f : 0;
                ip.moveTo(x, y - h * .9f + u); ip.lineTo(x + h * .88f, y + u); ip.lineTo(x + h * .4f, y + u); ip.lineTo(x + h * .4f, y + h * .72f + u);
                ip.lineTo(x - h * .4f, y + h * .72f + u); ip.lineTo(x - h * .4f, y + u); ip.lineTo(x - h * .88f, y + u); ip.close(); c.drawPath(ip, k);
                if (id == I_CAPS) c.drawLine(x - h * .4f, y + h, x + h * .4f, y + h, k); return;
            case I_BACK:
                ip.moveTo(x - h * 1.1f, y); ip.lineTo(x - h * .45f, y - h * .68f); ip.lineTo(x + h, y - h * .68f); ip.lineTo(x + h, y + h * .68f); ip.lineTo(x - h * .45f, y + h * .68f); ip.close(); c.drawPath(ip, k);
                c.drawLine(x - h * .05f, y - h * .26f, x + h * .47f, y + h * .26f, k); c.drawLine(x + h * .47f, y - h * .26f, x - h * .05f, y + h * .26f, k); return;
            case I_SMILE:
                c.drawCircle(x, y, h, k); c.drawLine(x - h * .33f, y - h * .3f, x - h * .33f, y - h * .2f, k); c.drawLine(x + h * .33f, y - h * .3f, x + h * .33f, y - h * .2f, k);
                ip.moveTo(x - h * .48f, y + h * .2f); ip.quadTo(x, y + h * .78f, x + h * .48f, y + h * .2f); c.drawPath(ip, k); return;
            case I_RETURN:
                ip.moveTo(x + h, y - h * .68f); ip.lineTo(x + h, y + h * .16f); ip.lineTo(x - h * .95f, y + h * .16f); c.drawPath(ip, k);
                ip.reset(); ip.moveTo(x - h * .42f, y - h * .36f); ip.lineTo(x - h * .95f, y + h * .16f); ip.lineTo(x - h * .42f, y + h * .68f); c.drawPath(ip, k); return;
            case I_SEARCH: c.drawCircle(x - h * .15f, y - h * .15f, h * .65f, k); c.drawLine(x + h * .33f, y + h * .33f, x + h * .9f, y + h * .9f, k); return;
            case I_GO: case I_ARROW:
                c.drawLine(x - h * .9f, y, x + h * .9f, y, k); ip.moveTo(x + h * .3f, y - h * .6f); ip.lineTo(x + h * .9f, y); ip.lineTo(x + h * .3f, y + h * .6f); c.drawPath(ip, k); return;
            case I_DONE: ip.moveTo(x - h * .85f, y); ip.lineTo(x - h * .25f, y + h * .6f); ip.lineTo(x + h * .9f, y - h * .6f); c.drawPath(ip, k); return;
            case I_SEND:
                ip.moveTo(x - h * .85f, y - h * .8f); ip.lineTo(x + h, y); ip.lineTo(x - h * .85f, y + h * .8f); ip.lineTo(x - h * .5f, y); ip.close(); c.drawPath(ip, k); c.drawLine(x - h * .5f, y, x + h * .1f, y, k); return;
            case I_SOUND: case I_MUTE:
                ip.moveTo(x - h, y - h * .32f); ip.lineTo(x - h * .55f, y - h * .32f); ip.lineTo(x, y - h * .8f); ip.lineTo(x, y + h * .8f); ip.lineTo(x - h * .55f, y + h * .32f); ip.lineTo(x - h, y + h * .32f); ip.close(); c.drawPath(ip, k);
                if (id == I_MUTE) { c.drawLine(x + h * .4f, y - h * .3f, x + h, y + h * .3f, k); c.drawLine(x + h, y - h * .3f, x + h * .4f, y + h * .3f, k); return; }
                ip.reset(); ip.moveTo(x + h * .38f, y - h * .38f); ip.quadTo(x + h * .74f, y, x + h * .38f, y + h * .38f); ip.moveTo(x + h * .68f, y - h * .72f); ip.quadTo(x + h * 1.34f, y, x + h * .68f, y + h * .72f); c.drawPath(ip, k); return;
            case I_BUZZ:
                ir.set(x - h * .42f, y - h * .85f, x + h * .42f, y + h * .85f); c.drawRoundRect(ir, h * .18f, h * .18f, k);
                c.drawLine(x - h * .8f, y - h * .4f, x - h * .8f, y + h * .4f, k); c.drawLine(x + h * .8f, y - h * .4f, x + h * .8f, y + h * .4f, k); return;
            case I_DROP:
                ip.moveTo(x, y - h); ip.cubicTo(x + h * .3f, y - h * .5f, x + h * .78f, y - h * .05f, x + h * .78f, y + h * .3f); ip.cubicTo(x + h * .78f, y + h * 1.2f, x - h * .78f, y + h * 1.2f, x - h * .78f, y + h * .3f);
                ip.cubicTo(x - h * .78f, y - h * .05f, x - h * .3f, y - h * .5f, x, y - h); c.drawPath(ip, k); return;
            case I_NUM:
                c.drawLine(x - h * .3f, y - h * .85f, x - h * .5f, y + h * .85f, k); c.drawLine(x + h * .5f, y - h * .85f, x + h * .3f, y + h * .85f, k);
                c.drawLine(x - h * .85f, y - h * .32f, x + h * .9f, y - h * .32f, k); c.drawLine(x - h * .9f, y + h * .32f, x + h * .85f, y + h * .32f, k); return;
            case I_SIZE:
                c.drawLine(x, y - h, x, y + h, k); ip.moveTo(x - h * .42f, y - h * .58f); ip.lineTo(x, y - h); ip.lineTo(x + h * .42f, y - h * .58f);
                ip.moveTo(x - h * .42f, y + h * .58f); ip.lineTo(x, y + h); ip.lineTo(x + h * .42f, y + h * .58f); c.drawPath(ip, k); return;
            case I_GEAR:
                for (int i = 0; i < 32; i++) {                     // eight square teeth
                    double a = (i - .5) * Math.PI / 16 ; float q = i % 4 < 2 ? h : h * .76f;
                    float px = x + (float) Math.cos(a) * q, py = y + (float) Math.sin(a) * q; if (i == 0) ip.moveTo(px, py); else ip.lineTo(px, py);
                }
                ip.close(); c.drawPath(ip, k); c.drawCircle(x, y, h * .34f, k); return;
            case I_BOARD:
                ir.set(x - h * 1.1f, y - h * .72f, x + h * 1.1f, y + h * .72f); c.drawRoundRect(ir, h * .2f, h * .2f, k);
                for (int row = 0; row < 2; row++) for (int i = 0; i < 4; i++) { float a = x + (i - 1.5f) * h * .46f, b = y - h * .3f + row * h * .32f; c.drawLine(a, b, a + .1f, b, k); }
                c.drawLine(x - h * .42f, y + h * .38f, x + h * .42f, y + h * .38f, k); return;
            case I_TRASH:
                c.drawLine(x - h * .85f, y - h * .62f, x + h * .85f, y - h * .62f, k); ip.moveTo(x - h * .35f, y - h * .62f); ip.lineTo(x - h * .35f, y - h); ip.lineTo(x + h * .35f, y - h); ip.lineTo(x + h * .35f, y - h * .62f);
                ip.moveTo(x - h * .64f, y - h * .62f); ip.lineTo(x - h * .64f, y + h); ip.lineTo(x + h * .64f, y + h); ip.lineTo(x + h * .64f, y - h * .62f); c.drawPath(ip, k);
                c.drawLine(x - h * .2f, y - h * .15f, x - h * .2f, y + h * .55f, k); c.drawLine(x + h * .2f, y - h * .15f, x + h * .2f, y + h * .55f, k); return;
            case I_SHARE:
                c.drawLine(x, y - h, x, y + h * .3f, k); ip.moveTo(x - h * .4f, y - h * .6f); ip.lineTo(x, y - h); ip.lineTo(x + h * .4f, y - h * .6f);
                ip.moveTo(x - h * .8f, y); ip.lineTo(x - h * .8f, y + h); ip.lineTo(x + h * .8f, y + h); ip.lineTo(x + h * .8f, y); c.drawPath(ip, k); return;
            default:
        }
    }

    static int mix(int a, int b, float t) {
        int o = 0;
        for (int s = 0; s < 32; s += 8) { int x = a >>> s & 255, y = b >>> s & 255; o |= Math.round(x + (y - x) * t) << s; }
        return o;
    }
}
