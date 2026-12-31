package com.saimvibecoder.typewriterkeyboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;

public final class SettingsActivity extends Activity {
    private Prefs prefs; private Feel feel; private LinearLayout col;

    @Override protected void onCreate(Bundle b) { super.onCreate(b); prefs = new Prefs(this); feel = new Feel(this); Ui.bars(this); build(); }
    @Override protected void onDestroy() { feel.release(); super.onDestroy(); }

    private void build() {
        ScrollView sv = new ScrollView(this); sv.setBackgroundColor(Ui.PAPER); sv.setFitsSystemWindows(true); sv.setVerticalScrollBarEnabled(false);
        col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); int p = Ui.dp(this, 24); col.setPadding(p, Ui.dp(this, 30), p, Ui.dp(this, 40)); sv.addView(col);
        TextView t = Ui.text(this, "Settings", 40, Ui.INK); t.setTypeface(Ui.font(this, "head")); col.addView(t);

        head("Colour");
        LinearLayout row = new LinearLayout(this);
        for (int i = 0; i < Look.THEMES.length; i++) row.addView(swatch(i), new LinearLayout.LayoutParams(0, -2, 1));
        col.addView(row);

        head("Feel");
        toggle("sound", "Key sounds", "They follow your phone's system volume and stay quiet on silent", prefs.sound);
        LinearLayout ms = new LinearLayout(this);
        for (int i = 0; i < Prefs.MACHINES.length; i++) {
            final int m = i;
            TextView b = Ui.pill(this, Prefs.MACHINES[i], i == prefs.machine, new View.OnClickListener() { public void onClick(View v) { prefs.put("machine", m); build(); feel.strike('a', prefs); } });
            b.setPadding(0, 0, 0, 0); b.setTextSize(14);
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, Ui.dp(this, 48), 1); bl.setMargins(Ui.dp(this, 3), Ui.dp(this, 6), Ui.dp(this, 3), Ui.dp(this, 6)); ms.addView(b, bl);
        }
        col.addView(ms);
        SeekBar s = new SeekBar(this); s.setMax(100); s.setProgress(prefs.volume); s.setProgressTintList(ColorStateList.valueOf(Ui.INK)); s.setThumbTintList(ColorStateList.valueOf(Ui.INK)); s.setContentDescription("Sound volume");
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int v, boolean u) { } public void onStartTrackingTouch(SeekBar b) { }
            public void onStopTrackingTouch(SeekBar b) { prefs.put("volume", b.getProgress()); feel.strike('a', prefs); } });
        col.addView(s, new LinearLayout.LayoutParams(-1, Ui.dp(this, 44)));
        toggle("vibrate", "Vibrate on keypress", null, prefs.vibrate);
        toggle("numberRow", "Number row", "Or hold Q to P for 1 to 0", prefs.numberRow);

        head("Typing");
        toggle("suggest", "Word suggestions", null, prefs.suggest);
        toggle("autocorrect", "Auto-correct", "Off by default, so Hinglish is left alone. Backspace undoes a fix", prefs.autocorrect);
        toggle("autocaps", "Capitalise sentences", null, prefs.autocaps);
        toggle("learn", "Remember new words", "Kept on this phone only", prefs.learn);
        TextView clear = Ui.pill(this, "Forget words and emoji", false, new View.OnClickListener() { public void onClick(View v) {
            new AlertDialog.Builder(SettingsActivity.this).setTitle("Forget words and emoji?").setMessage("The keyboard will lose the names, words and recent emoji it picked up from you.").setNegativeButton("Keep", null)
                .setPositiveButton("Forget", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int i) {
                    TypewriterService.forget = true; new File(getFilesDir(), TypewriterService.LEARNED).delete(); new File(getFilesDir(), TypewriterService.LEARNED + ".tmp").delete(); prefs.sp.edit().remove("recent").apply(); Toast.makeText(SettingsActivity.this, "Forgotten", Toast.LENGTH_SHORT).show(); } }).show(); } });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 50)); lp.topMargin = Ui.dp(this, 10); col.addView(clear, lp);

        head("Shortcuts");
        note("Slide along the space bar to move the cursor. Hold it to switch keyboards.\n\nHold a letter for its symbol, or the full stop for a comma.\n\nTap space twice for a full stop. Double-tap shift for capitals.");
        head("Privacy");
        note("This one has no internet permission. Your words never leave this phone. The mic button hands over to your phone's own voice typing.");
        head("Credits");
        note("Typewriter recordings, all CC0: Olivetti Lettera 22 by keithpeter, Hermes Precisa 305 by Joseph Sardin, Smith Corona by escritor1. Cut by the Nostos and SoundType projects.\n\nWord list from wordfreq by Robyn Speer (CC BY-SA 4.0), filtered and extended. PT Serif, Courier Prime and Instrument Serif under the SIL Open Font License.");
        setContentView(sv);
    }

    private void head(String s) {
        TextView t = Ui.text(this, s, 24, Ui.INK); t.setTypeface(Ui.font(this, "headi"));
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, -2); l.topMargin = Ui.dp(this, 32); l.bottomMargin = Ui.dp(this, 10); col.addView(t, l);
    }
    private void note(String s) { col.addView(Ui.text(this, s, 14, Ui.SOFT)); }

    private void toggle(final String key, String name, String sub, boolean on) {
        LinearLayout r = new LinearLayout(this); r.setGravity(Gravity.CENTER_VERTICAL); r.setMinimumHeight(Ui.dp(this, 58));
        LinearLayout tx = new LinearLayout(this); tx.setOrientation(LinearLayout.VERTICAL); tx.addView(Ui.text(this, name, 16, Ui.INK)); if (sub != null) tx.addView(Ui.text(this, sub, 13, Ui.SOFT));
        tx.setPadding(0, Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8)); r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        final Switch s = new Switch(this); s.setChecked(on); s.setContentDescription(name);
        int[][] st = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new ColorStateList(st, new int[]{Ui.INK, 0xFFFFFFFF})); s.setTrackTintList(new ColorStateList(st, new int[]{0xFF8E9099, 0xFFC9C8C5}));
        s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { public void onCheckedChanged(CompoundButton b, boolean v) { prefs.put(key, v); if (v && (key.equals("sound") || key.equals("vibrate"))) feel.strike('a', prefs); } });
        r.addView(s); r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { s.toggle(); } });
        col.addView(r);
    }

    private View swatch(final int i) {
        Look.Theme th = Look.THEMES[i]; LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView k = Ui.text(this, "A", 26, th.letter); k.setTypeface(Ui.font(this, "key")); k.setGravity(Gravity.CENTER); k.setIncludeFontPadding(false);
        GradientDrawable cap = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{th.capTop, th.capBot}); cap.setShape(GradientDrawable.OVAL); cap.setStroke(Ui.dp(this, 2), th.rimLo); k.setBackground(cap);
        android.widget.FrameLayout f = new android.widget.FrameLayout(this); GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{th.bgTop, th.bgBot}); g.setCornerRadius(Ui.dp(this, 18));
        g.setStroke(Ui.dp(this, i == prefs.theme ? 3 : 1), i == prefs.theme ? Ui.RED : Ui.LINE); f.setBackground(g);
        int d = Ui.dp(this, 52); f.addView(k, new android.widget.FrameLayout.LayoutParams(d, d, Gravity.CENTER));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 92)); lp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), Ui.dp(this, 8)); l.addView(f, lp);
        TextView n = Ui.text(this, th.name, 14, Ui.INK); l.addView(n); l.setContentDescription(th.name);
        l.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { prefs.put("theme", i); build(); } });
        return l;
    }
}
