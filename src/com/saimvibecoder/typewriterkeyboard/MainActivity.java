package com.saimvibecoder.typewriterkeyboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.ContentObserver;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.text.InputType;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** First run walks through switching the keyboard on; after that it is a sheet of paper to type on. */
public final class MainActivity extends Activity {
    private FrameLayout root; private PaperText paper; private int shown = -1;
    private InputMethodManager imm;
    private final Handler h = new Handler();
    private final ContentObserver watch = new ContentObserver(h) { @Override public void onChange(boolean self) { update(); } };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        Ui.bars(this);
        root = new FrameLayout(this); root.setBackgroundColor(Ui.PAPER); root.setFitsSystemWindows(true); setContentView(root);
        getContentResolver().registerContentObserver(Settings.Secure.getUriFor(Settings.Secure.DEFAULT_INPUT_METHOD), false, watch);
    }
    @Override protected void onDestroy() { getContentResolver().unregisterContentObserver(watch); super.onDestroy(); }
    @Override protected void onResume() { super.onResume(); update(); }
    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) update(); }
    @Override protected void onPause() { super.onPause(); save(); }

    private void save() { if (paper != null) getSharedPreferences("paper", MODE_PRIVATE).edit().putString("text", paper.getText().toString()).apply(); }

    private boolean enabled() { for (InputMethodInfo i : imm.getEnabledInputMethodList()) if (i.getPackageName().equals(getPackageName())) return true; return false; }
    private boolean chosen() { String s = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD); return s != null && s.startsWith(getPackageName() + "/"); }

    private void update() {
        int step = !enabled() ? 0 : !chosen() ? 1 : 2;
        if (step == shown) return;
        if (shown == 2) save();
        shown = step; root.removeAllViews(); paper = null;
        root.addView(step == 2 ? desk() : setup(step));
        if (step == 2) { paper.requestFocus(); getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE | WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
            h.postDelayed(new Runnable() { public void run() { if (paper != null) imm.showSoftInput(paper, 0); } }, 250); }
    }

    // ------------------------------------------------------------------ setup

    private View setup(final int step) {
        int pad = Ui.dp(this, 26);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(pad, Ui.dp(this, 48), pad, pad);
        TextView a = Ui.text(this, "Type like you", 46, Ui.INK); a.setTypeface(Ui.font(this, "head")); a.setLineSpacing(0, 1); a.setIncludeFontPadding(false); col.addView(a);
        SpannableString s = new SpannableString("mean it."); s.setSpan(new ForegroundColorSpan(Ui.RED), 7, 8, 0);
        TextView b = Ui.text(this, "", 46, Ui.INK); b.setText(s); b.setTypeface(Ui.font(this, "headi")); b.setLineSpacing(0, 1); b.setIncludeFontPadding(false); col.addView(b);
        TextView p = Ui.text(this, "A typewriter keyboard that works in every app on your phone. Two taps to set it up.", 16, Ui.SOFT);
        col.addView(p, at(-1, -2, 14));

        final KeyboardView demo = new KeyboardView(this);
        demo.setShape(Keys.PAGE_ABC, false, (char) 0, 1); demo.state.ideas = new String[]{"I'm", "I", "The"};
        final Prefs prefs = new Prefs(this); final Feel feel = new Feel(this); demo.setTheme(prefs.theme);
        demo.setHost(new Demo(demo, feel, prefs));
        demo.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() { public void onViewAttachedToWindow(View v) { } public void onViewDetachedFromWindow(View v) { feel.release(); } });
        FrameLayout card = new FrameLayout(this); android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(); g.setCornerRadius(Ui.dp(this, 20)); g.setColor(Look.THEMES[prefs.theme].bgTop);
        card.setBackground(g); card.setClipToOutline(true); card.setElevation(Ui.dp(this, 6)); card.addView(demo); col.addView(card, at(-1, -2, 26));
        TextView try_ = Ui.text(this, "Try a few keys. This one is live.", 13, Ui.SOFT); try_.setGravity(Gravity.CENTER); col.addView(try_, at(-1, -2, 12));

        View.OnClickListener on = new View.OnClickListener() { public void onClick(View v) { startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)); } };
        View.OnClickListener pick = new View.OnClickListener() { public void onClick(View v) { imm.showInputMethodPicker(); } };
        col.addView(step == 0 ? Ui.pill(this, "1.  Turn on the keyboard", true, on) : done("The keyboard is turned on"), at(-1, Ui.dp(this, 52), 26));
        TextView two = Ui.pill(this, "2.  Choose it as your keyboard", step == 1, pick); if (step == 0) { two.setAlpha(.45f); two.setEnabled(false); }
        col.addView(two, at(-1, Ui.dp(this, 52), 10));
        col.addView(Ui.text(this, step == 0 ? "Android shows a standard warning about any keyboard you add. This one has no internet permission, so it cannot send what you type anywhere."
            : "Pick Typewriter Keyboard from the list that opens.", 13, Ui.SOFT), at(-1, -2, 16));
        ScrollView sv = new ScrollView(this); sv.setVerticalScrollBarEnabled(false); sv.addView(col); return sv;
    }

    private View done(String s) {
        LinearLayout l = new LinearLayout(this); l.setGravity(Gravity.CENTER);
        l.addView(new Ui.Icon(this, Look.I_DONE, Ui.RED, 15), new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30))); l.addView(Ui.text(this, s, 15, Ui.INK)); return l;
    }
    private LinearLayout.LayoutParams at(int w, int h, int top) { LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(w, h); l.topMargin = Ui.dp(this, top); return l; }

    /** Makes the preview keyboard feel real without typing anywhere. */
    private static final class Demo implements KeyboardView.Host {
        private final KeyboardView v; private final Feel f; private final Prefs p;
        Demo(KeyboardView v, Feel f, Prefs p) { this.v = v; this.f = f; this.p = p; }
        public void onStrike(int c) { f.strike(c, p); }
        public void onKey(int c) { if (c == Keys.SHIFT) v.state.shift = v.state.shift > 0 ? 0 : 1; else if (c == Keys.SYM) v.setShape(Keys.PAGE_SYM, false, (char) 0, 1); else if (c == Keys.SYM2) v.setShape(Keys.PAGE_SYM2, false, (char) 0, 1); else if (c == Keys.ABC) v.setShape(Keys.PAGE_ABC, false, (char) 0, 1); }
        public void onBackspaceHeld(int r) { } public void onCursor(int s) { } public void onSpaceHeld() { } public void onIdea(int s) { } public void onStrip(int s) { } public void onQuick(int i) { }
        public boolean hideLetters() { return false; }
    }

    // ------------------------------------------------------------------ the sheet

    private View desk() {
        LinearLayout row = new LinearLayout(this);
        LinearLayout rail = new LinearLayout(this); rail.setOrientation(LinearLayout.VERTICAL); rail.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        rail.addView(tool(Look.I_GEAR, "Settings", new View.OnClickListener() { public void onClick(View v) { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); } }));
        rail.addView(tool(Look.I_BOARD, "Switch keyboard", new View.OnClickListener() { public void onClick(View v) { imm.showInputMethodPicker(); } }));
        rail.addView(tool(Look.I_SHARE, "Share", new View.OnClickListener() { public void onClick(View v) {
            if (paper.getText().toString().trim().length() == 0) return;
            startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, paper.getText().toString()), "Share this page")); } }));
        rail.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
        rail.addView(tool(Look.I_TRASH, "New sheet", new View.OnClickListener() { public void onClick(View v) {
            if (paper.length() == 0) return;
            new AlertDialog.Builder(MainActivity.this).setTitle("Throw this page away?").setMessage("Everything on it will be erased.").setNegativeButton("Keep", null)
                .setPositiveButton("Throw away", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int i) { paper.setText(""); save(); } }).show(); } }));
        row.addView(rail, new LinearLayout.LayoutParams(Ui.dp(this, 54), -1));
        View line = new View(this); line.setBackgroundColor(0xFFD9D7D3); row.addView(line, new LinearLayout.LayoutParams(Math.max(1, Ui.dp(this, 1)), -1));
        paper = new PaperText(this); paper.setTypeface(Ui.font(this, "type")); paper.setTextSize(19); paper.setTextColor(Ui.INK); paper.setLineSpacing(0, 1.7f); paper.setGravity(Gravity.TOP);
        paper.setHint("Start typing\u2026"); paper.setHintTextColor(0xFFB3B2AF);
        paper.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES); paper.setSingleLine(false);
        paper.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI); int p = Ui.dp(this, 14); paper.setPadding(p, p, p, p);
        paper.setText(getSharedPreferences("paper", MODE_PRIVATE).getString("text", "")); paper.setSelection(paper.length());
        row.addView(paper, new LinearLayout.LayoutParams(0, -1, 1));
        return row;
    }

    private View tool(int icon, String name, View.OnClickListener l) {
        Ui.Icon i = new Ui.Icon(this, icon, 0xFF85868C, 21); i.setContentDescription(name); i.setOnClickListener(l);
        i.setLayoutParams(new LinearLayout.LayoutParams(-1, Ui.dp(this, 52))); return i;
    }
}
