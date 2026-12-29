package com.saimvibecoder.typewriterkeyboard;

import java.util.ArrayList;
import java.util.List;

/** Pure geometry: which keys exist on a page and where they sit. No Android types. */
final class Keys {
    static final int SHIFT = -1, BACK = -2, SYM = -3, ABC = -4, SYM2 = -5, EMOJI = -6, SPACE = 32, ENTER = -7;
    static final int PAGE_ABC = 0, PAGE_SYM = 1, PAGE_SYM2 = 2;

    static final class Key {
        int code; char alt;
        float cx, cy, w, h;          // key cap
        int row;
        float down;                   // 0 = up, 1 = fully pressed (animated)
        boolean held;
        boolean isChar() { return code > 32; }
    }

    private static final String[][] CHARS = {
        {"qwertyuiop", "asdfghjkl", "zxcvbnm"},
        {"1234567890", "@#₹%&-+()", "*\"':/!?"},
        {"~`|•√π÷×<>", "£€$¢^°={}", "_;\\©™[]"},
    };
    private static final String[] ALTS = {"1234567890", "@#₹%&-+()", "*\"':/!?"};

    final List<Key> keys = new ArrayList<Key>();
    final float width, height, v;          // v = vertical unit, equal to width on a normal phone
    final float stripH, combTop, combBottom, rowsTop, pitch;
    final int page;

    /** @param left char placed left of space (0 = emoji key) */
    Keys(float width, float maxHeight, float scale, int page, boolean numberRow, char left) {
        this.width = width;
        this.page = page;
        boolean extra = numberRow && page == PAGE_ABC;
        float units = numberRow ? 0.871f : 0.757f;
        v = Math.min(width * scale, maxHeight / units);
        pitch = 0.1143f * v;
        stripH = 0.118f * v;
        combTop = 0.146f * v;
        combBottom = 0.236f * v;
        rowsTop = 0.275f * v;
        height = units * v;
        float y = rowsTop;
        if (numberRow && !extra) y += pitch * 0.5f; // keep the height steady when switching pages
        float d = 0.0857f, kh = 0.0857f * v;
        int row = 0;
        if (extra) {
            for (int i = 0; i < 10; i++) add("1234567890".charAt(i), (char) 0, 0.0635f + i * 0.0970f, y, d, kh, row);
            y += pitch; row++;
        }
        for (int r = 0; r < 3; r++) {
            String s = CHARS[page][r];
            float x0 = r == 0 ? 0.0635f : r == 1 ? 0.112f : 0.2090f;
            for (int i = 0; i < s.length(); i++)
                add(s.charAt(i), page == PAGE_ABC ? ALTS[r].charAt(i) : (char) 0, x0 + i * 0.0970f, y, d, kh, row);
            if (r == 2) {
                add(page == PAGE_ABC ? SHIFT : page == PAGE_SYM ? SYM2 : SYM, (char) 0, 0.0825f, y, 0.121f, kh, row);
                add(BACK, (char) 0, 0.9185f, y, 0.121f, kh, row);
            }
            y += pitch; row++;
        }
        add(page == PAGE_ABC ? SYM : ABC, (char) 0, 0.0825f, y, 0.121f, kh, row);
        add(page != PAGE_ABC ? ',' : left == 0 ? EMOJI : left, (char) 0, 0.2065f, y, d, kh, row);
        add(SPACE, (char) 0, 0.4555f, y, 0.387f, kh, row);
        add('.', ',', 0.7045f, y, d, kh, row);
        add(ENTER, (char) 0, 0.8680f, y, 0.222f, kh, row);
    }

    private void add(int code, char alt, float cx, float cy, float w, float h, int row) {
        Key k = new Key();
        k.code = code; k.alt = alt; k.cx = cx * width; k.cy = cy; k.w = w * width; k.h = h; k.row = row;
        keys.add(k);
    }

    /** Nearest key, so gaps between round caps never swallow a tap. Null in the suggestion strip. */
    Key hit(float x, float y) {
        if (y < combTop) return null;
        Key best = null; float bd = Float.MAX_VALUE;
        for (int i = 0; i < keys.size(); i++) {
            Key k = keys.get(i);
            float dx = Math.max(0, Math.abs(x - k.cx) - k.w / 2 + k.h * .5f);
            float dy = (y - k.cy) * 1.25f;
            float d = dx * dx + dy * dy;
            if (d < bd) { bd = d; best = k; }
        }
        return best;
    }
}
