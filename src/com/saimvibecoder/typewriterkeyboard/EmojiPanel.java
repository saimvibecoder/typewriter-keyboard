package com.saimvibecoder.typewriterkeyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Emoji drawer: recents first, then the nine Unicode groups. */
final class EmojiPanel extends LinearLayout {
    interface Host { boolean mayRemember(); void emoji(String s); void back(); void letters(); }
    private static final String[] TABS = {"\uD83D\uDD52", "\uD83D\uDE00", "\uD83D\uDC4B", "\uD83D\uDC3B", "\uD83C\uDF54", "\uD83D\uDE97", "\u26BD", "\uD83D\uDCA1", "\u2764\uFE0F", "\uD83C\uDFC1"};

    private final List<List<String>> groups = new ArrayList<List<String>>();
    private final boolean[] checked = new boolean[TABS.length];
    private final TextView[] tabs = new TextView[TABS.length];
    private final SharedPreferences sp; private final Host host; private final Look.Theme th; private final float dp;
    private final GridView grid; private int tab = 1;
    private List<String> shown = Collections.emptyList();
    private final BaseAdapter adapter = new BaseAdapter() {
        public int getCount() { return shown.size(); }
        public Object getItem(int i) { return shown.get(i); }
        public long getItemId(int i) { return i; }
        public View getView(int i, View v, ViewGroup g) {
            TextView t = (TextView) v;
            if (t == null) { t = new TextView(getContext()); t.setGravity(Gravity.CENTER); t.setTextSize(26); t.setTextColor(0xFF000000); t.setIncludeFontPadding(false);
                t.setLayoutParams(new GridView.LayoutParams(-1, Math.round(44 * dp))); }
            t.setText(shown.get(i)); return t;
        }
    };

    EmojiPanel(Context c, Look.Theme theme, Host h) {
        super(c); host = h; th = theme; dp = getResources().getDisplayMetrics().density;
        sp = c.getSharedPreferences("settings", Context.MODE_PRIVATE);
        setOrientation(VERTICAL); setClickable(true);
        setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{th.bgTop, th.bgBot}));
        groups.add(new ArrayList<String>());
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("emoji.txt"), "UTF-8"));
            for (String s; (s = r.readLine()) != null; ) groups.add(new ArrayList<String>(Arrays.asList(s.split(" "))));
            r.close();
        } catch (IOException ignored) { }

        LinearLayout top = new LinearLayout(c);
        for (int i = 0; i < TABS.length; i++) {
            final int n = i; TextView t = tabs[i] = new TextView(c);
            t.setText(TABS[i]); t.setTextSize(17); t.setTextColor(th.strip); t.setGravity(Gravity.CENTER);
            t.setOnClickListener(new OnClickListener() { public void onClick(View v) { show(n); } });
            top.addView(t, new LayoutParams(0, -1, 1));
        }
        addView(top, new LayoutParams(-1, Math.round(44 * dp)));

        grid = new GridView(c); grid.setNumColumns(8); grid.setAdapter(adapter); grid.setVerticalScrollBarEnabled(false); grid.setPadding(Math.round(6 * dp), 0, Math.round(6 * dp), 0);
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() { public void onItemClick(AdapterView<?> a, View v, int i, long id) { String e = shown.get(i); if (host.mayRemember()) remember(e); host.emoji(e); } });
        addView(grid, new LayoutParams(-1, 0, 1));

        LinearLayout bottom = new LinearLayout(c); bottom.setGravity(Gravity.CENTER_VERTICAL); int m = Math.round(8 * dp); bottom.setPadding(m, m / 2, m, m);
        TextView abc = new TextView(c); abc.setText("ABC"); abc.setTextSize(14); abc.setGravity(Gravity.CENTER); abc.setTextColor(th.letter); abc.setTypeface(Typeface.createFromAsset(c.getAssets(), "key.ttf"));
        abc.setBackground(pill(th.capTop, th.capBot, th.rimLo));
        abc.setOnClickListener(new OnClickListener() { public void onClick(View v) { host.letters(); } });
        bottom.addView(abc, new LayoutParams(Math.round(72 * dp), Math.round(40 * dp)));
        bottom.addView(new View(c), new LayoutParams(0, 1, 1));
        Ui.Icon back = new Ui.Icon(c, Look.I_BACK, th.hotInk, 19); back.setBackground(pill(th.hotTop, th.hotBot, th.hotBot));
        back.setOnTouchListener(new Repeat());
        bottom.addView(back, new LayoutParams(Math.round(72 * dp), Math.round(40 * dp)));
        addView(bottom, new LayoutParams(-1, -2));
    }

    private GradientDrawable pill(int a, int b, int rim) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{a, b}); g.setCornerRadius(20 * dp); g.setStroke(Math.max(1, Math.round(dp)), rim); return g;
    }

    private final class Repeat implements OnTouchListener, Runnable {
        private final Handler h = new Handler();
        public void run() { host.back(); h.postDelayed(this, 70); }
        public boolean onTouch(View v, MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { v.setAlpha(.75f); host.back(); h.postDelayed(this, 380); }
            else if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) { v.setAlpha(1); h.removeCallbacks(this); }
            return true;
        }
    }

    void open() {
        List<String> r = groups.get(0); r.clear();
        String s = sp.getString("recent", ""); if (s.length() > 0) r.addAll(Arrays.asList(s.split(" ")));
        show(r.isEmpty() ? Math.max(1, tab) : 0);
    }

    private void remember(String e) {
        ArrayList<String> r = new ArrayList<String>(); r.add(e);
        for (String s : sp.getString("recent", "").split(" ")) if (s.length() > 0 && !s.equals(e) && r.size() < 40) r.add(s);
        StringBuilder b = new StringBuilder(); for (String s : r) b.append(b.length() > 0 ? " " : "").append(s);
        sp.edit().putString("recent", b.toString()).apply();
    }

    private void show(int n) {
        if (n >= groups.size()) return;
        tab = n;
        if (n > 0 && !checked[n]) {                                 // drop emoji this phone cannot draw
            checked[n] = true; Paint p = new Paint(); ArrayList<String> ok = new ArrayList<String>();
            for (String s : groups.get(n)) if (p.hasGlyph(s)) ok.add(s);
            if (!ok.isEmpty()) groups.set(n, ok);
        }
        shown = groups.get(n); adapter.notifyDataSetChanged(); grid.setSelection(0);
        for (int i = 0; i < tabs.length; i++) tabs[i].setAlpha(i == n ? 1f : .42f);
    }
}
