package com.saimvibecoder.typewriterkeyboard;

import android.content.Context;
import android.content.Intent;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.text.InputType;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodSubtype;
import android.widget.FrameLayout;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;

/** The keyboard itself. No network permission, nothing leaves the phone. */
public final class TypewriterService extends InputMethodService implements KeyboardView.Host, Editor.Sink {
    static final String LEARNED = "learned.txt";
    static volatile boolean forget;                      // set by Settings when the owner clears learned words

    private final Suggester words = new Suggester();
    private final Editor editor = new Editor(this, words);
    private Prefs prefs; private Feel feel;
    private KeyboardView board; private EmojiPanel emoji; private FrameLayout root;
    private int page = Keys.PAGE_ABC, shift, theme = -1;
    private long shiftAt;
    private boolean shiftByHand; private String lastText = "";
    private EditorInfo field = new EditorInfo();
    private boolean secret, plain, rawKeys, symbolTyped, dirty;
    private char left;

    @Override public void onCreate() {
        super.onCreate();
        prefs = new Prefs(this); feel = new Feel(this);
        new Thread(new Runnable() { public void run() {
            try {
                InputStreamReader r = new InputStreamReader(getAssets().open("words.txt"), "UTF-8");
                try { words.loadWords(r); } finally { r.close(); }
                File f = new File(getFilesDir(), LEARNED);
                if (f.exists()) { r = new InputStreamReader(new FileInputStream(f), "UTF-8"); try { words.restore(r); } finally { r.close(); } }
            } catch (IOException ignored) { }
        } }, "words").start();
    }

    @Override public void onDestroy() { feel.release(); super.onDestroy(); }
    @Override public boolean onEvaluateFullscreenMode() { return false; }

    @Override public View onCreateInputView() {
        root = new FrameLayout(this);
        board = new KeyboardView(this); board.setHost(this);
        root.addView(board, new FrameLayout.LayoutParams(-1, -2));
        emoji = null; theme = -1;
        applyPrefs();
        return root;
    }

    private void applyPrefs() {
        prefs.read();
        if (theme != prefs.theme) {
            theme = prefs.theme; board.setTheme(theme);
            if (emoji != null) { root.removeView(emoji); emoji = null; }
            Window w = getWindow().getWindow();
            if (w != null) {
                w.setNavigationBarColor(Look.THEMES[theme].bgBot);
                View d = w.getDecorView(); int light = 0x10;                 // SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                if (Build.VERSION.SDK_INT >= 26) d.setSystemUiVisibility(Look.THEMES[theme].light ? d.getSystemUiVisibility() | light : d.getSystemUiVisibility() & ~light);
            }
        }
        editor.suggest = prefs.suggest && !secret && !plain;
        editor.autocorrect = prefs.autocorrect && !secret && !plain;
        editor.learn = new FieldRules(field.inputType, field.imeOptions).mayLearn(prefs.learn, prefs.ghost);
        Look.State s = board.state;
        s.ghost = prefs.ghost;
        s.quickNames = new String[]{"Sound", "Vibrate", Look.THEMES[theme].name, "Number row", Prefs.SIZE_NAMES[prefs.size], "Settings"};
        s.quickIcons = new int[]{prefs.sound ? Look.I_SOUND : Look.I_MUTE, Look.I_BUZZ, Look.I_DROP, Look.I_NUM, Look.I_SIZE, Look.I_GEAR};
        s.quickOn = new boolean[]{prefs.sound, prefs.vibrate, false, prefs.numberRow, false, false};
        board.setShape(page, prefs.numberRow, left, Prefs.SCALE[prefs.size]);
        board.invalidate();
    }

    @Override public void onStartInput(EditorInfo info, boolean restarting) { super.onStartInput(info, restarting); field = info; editor.reset(); }

    @Override public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        field = info;
        int cls = info.inputType & InputType.TYPE_MASK_CLASS;
        FieldRules rules = new FieldRules(info.inputType, info.imeOptions);
        secret = rules.secret; rawKeys = rules.raw; plain = rules.plain;
        left = rules.mail ? '@' : rules.url ? '/' : 0;
        if (!restarting) {
            page = cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE || cls == InputType.TYPE_CLASS_DATETIME ? Keys.PAGE_SYM : Keys.PAGE_ABC;
            shift = 0; shiftByHand = false; symbolTyped = false; board.state.panel = false; showEmoji(false); board.cancelAll();
        }
        board.state.enterIcon = enterIcon();
        board.state.showMic = !secret && (info.privateImeOptions == null || !info.privateImeOptions.contains("noMicrophoneKey"));
        if (forget) { forget = false; words.forgetAll(); }
        applyPrefs(); refresh();
    }

    @Override public void onFinishInputView(boolean finishing) {
        super.onFinishInputView(finishing);
        if (board != null) { board.cancelAll(); board.state.ideas = new String[]{"", "", ""}; }
        lastText = ""; editor.reset();                                        // keep nothing from the last text box
        if (dirty) { dirty = false; new Thread(new Runnable() { public void run() { saveWords(); } }, "save").start(); }
    }

    private synchronized void saveWords() {
        if (forget) return;
        File tmp = new File(getFilesDir(), LEARNED + ".tmp");
        try {
            OutputStreamWriter w = new OutputStreamWriter(new FileOutputStream(tmp), "UTF-8");
            try { words.save(w); } finally { w.close(); }
            tmp.renameTo(new File(getFilesDir(), LEARNED));
        } catch (IOException ignored) { }
    }

    @Override public void onUpdateSelection(int a, int b, int c, int d, int e, int f) { super.onUpdateSelection(a, b, c, d, e, f); if (board != null && isInputViewShown()) refresh(); }

    // ------------------------------------------------------------------ keys

    @Override public boolean hideLetters() { return secret; }
    @Override public void onStrike(int code) { feel.strike(code, prefs); }

    @Override public void onKey(int code) {
        InputConnection ic = getCurrentInputConnection();
        switch (code) {
            case Keys.SHIFT: {
                long now = android.os.SystemClock.uptimeMillis();
                shift = shift == 2 ? 0 : shift == 1 ? (now - shiftAt < 350 ? 2 : 0) : now - shiftAt < 350 ? 2 : 1;
                shiftAt = now; shiftByHand = true; board.state.shift = shift; board.invalidate(); return;
            }
            case Keys.SYM: page = Keys.PAGE_SYM; symbolTyped = false; applyPrefs(); return;
            case Keys.SYM2: page = Keys.PAGE_SYM2; applyPrefs(); return;
            case Keys.ABC: page = Keys.PAGE_ABC; applyPrefs(); refresh(); return;
            case Keys.EMOJI: showEmoji(true); return;
            default:
        }
        if (ic == null) return;
        if (code == Keys.BACK) {
            if (rawKeys) keyDelete(); else { ic.beginBatchEdit(); editor.backspace(); ic.endBatchEdit(); }
        } else if (code == Keys.ENTER) { enter(ic); return; }
        else if (code == Keys.SPACE) {
            if (rawKeys) sendKeyChar(' '); else { ic.beginBatchEdit(); editor.space(); ic.endBatchEdit(); dirty |= editor.learn; }
            if (page != Keys.PAGE_ABC && symbolTyped) { page = Keys.PAGE_ABC; applyPrefs(); }
        } else {
            char c = (char) code;
            if (shift > 0 && Character.isLetter(c)) c = Character.toUpperCase(c);
            if (rawKeys) sendKeyChar(c); else { ic.beginBatchEdit(); editor.type(String.valueOf(c)); ic.endBatchEdit(); dirty |= editor.learn; }
            if (page != Keys.PAGE_ABC && !Character.isDigit(c) && editor.suggest) symbolTyped = true; else if (Character.isDigit(c)) symbolTyped = false;
            if (shift == 1 && Character.isLetter(c)) shift = 0;
        }
        refresh();
    }

    private void enter(InputConnection ic) {
        if (rawKeys) { sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER); return; }
        ic.beginBatchEdit(); editor.newline(); ic.endBatchEdit();
        int act = field.imeOptions & EditorInfo.IME_MASK_ACTION;
        if (field.actionLabel != null && field.actionId != 0) ic.performEditorAction(field.actionId);
        else if (enterIcon() != Look.I_RETURN) ic.performEditorAction(act);
        else sendKeyChar('\n');
        refresh();
    }

    private int enterIcon() {
        if ((field.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) return Look.I_RETURN;
        switch (field.imeOptions & EditorInfo.IME_MASK_ACTION) {
            case EditorInfo.IME_ACTION_SEARCH: return Look.I_SEARCH;
            case EditorInfo.IME_ACTION_GO: case EditorInfo.IME_ACTION_NEXT: return Look.I_GO;
            case EditorInfo.IME_ACTION_DONE: return Look.I_DONE;
            case EditorInfo.IME_ACTION_SEND: return Look.I_SEND;
            default: return Look.I_RETURN;
        }
    }

    @Override public void onBackspaceHeld(int repeat) {
        InputConnection ic = getCurrentInputConnection(); if (ic == null) return;
        if (repeat % 2 == 0 || repeat >= 18) feel.strike(Keys.BACK, prefs);
        ic.beginBatchEdit();
        if (rawKeys) keyDelete(); else if (repeat < 18 || hasSelection()) editor.backspace(); else editor.deleteWord();
        ic.endBatchEdit(); refresh();
    }

    @Override public void onCursor(int steps) {
        int k = steps < 0 ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT;
        String b = steps < 0 ? before(1) : after();
        if (b.length() == 0) return;                                          // at the edge: do not jump to another field
        for (int i = 0; i < Math.min(8, Math.abs(steps)); i++) sendDownUpKeyEvents(k);
        editor.reset();
    }
    private String after() { InputConnection ic = getCurrentInputConnection(); CharSequence s = ic == null ? null : ic.getTextAfterCursor(1, 0); return s == null ? "" : s.toString(); }

    @Override public void onSpaceHeld() { ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).showInputMethodPicker(); }

    @Override public void onIdea(int slot) {
        InputConnection ic = getCurrentInputConnection(); if (ic == null || editor.ideas[slot].length() == 0) return;
        feel.strike(Keys.SPACE, prefs);
        ic.beginBatchEdit(); editor.pick(slot); ic.endBatchEdit(); dirty |= editor.learn;
        if (shift == 1) shift = 0;
        refresh();
    }

    @Override public void onStrip(int slot) {
        if (slot == 0) { board.state.panel = !board.state.panel; board.invalidate(); }
        else if (slot == 4) {
            prefs.put("ghost", !prefs.ghost); applyPrefs();
            Toast.makeText(this, prefs.ghost ? "Ghost mode: new words won't be remembered" : "Ghost mode off", Toast.LENGTH_SHORT).show();
        } else if (slot == 5 && board.state.showMic) voice();
    }

    @Override public void onQuick(int item) {
        switch (item) {
            case 0: prefs.put("sound", !prefs.sound); break;
            case 1: prefs.put("vibrate", !prefs.vibrate); break;
            case 2: prefs.put("theme", (prefs.theme + 1) % Look.THEMES.length); break;
            case 3: prefs.put("numberRow", !prefs.numberRow); break;
            case 4: prefs.put("size", (prefs.size + 1) % 3); break;
            case 5: requestHideSelf(0); startActivity(new Intent(this, SettingsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return;
            default: return;
        }
        applyPrefs(); feel.strike('a', prefs);
    }

    /** Hands over to whichever voice typing service the phone already has. */
    private void voice() {
        InputMethodManager m = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        try {
            for (InputMethodInfo i : m.getEnabledInputMethodList()) {
                if (i.getPackageName().equals(getPackageName())) continue;
                for (InputMethodSubtype s : m.getEnabledInputMethodSubtypeList(i, true))
                    if ("voice".equals(s.getMode())) { m.setInputMethodAndSubtype(getWindow().getWindow().getAttributes().token, i.getId(), s); return; }
            }
        } catch (RuntimeException ignored) { }
        Toast.makeText(this, "Turn on Google voice typing in your phone's keyboard settings to use the mic", Toast.LENGTH_LONG).show();
    }

    private void showEmoji(boolean on) {
        if (on && emoji == null) {
            emoji = new EmojiPanel(this, Look.THEMES[theme], new EmojiPanel.Host() {
                public boolean mayRemember() { return new FieldRules(field.inputType, field.imeOptions).mayRememberEmoji(prefs.ghost); }
                public void emoji(String s) { InputConnection ic = getCurrentInputConnection(); if (ic != null) { feel.strike('a', prefs); ic.commitText(s, 1); editor.reset(); } }
                public void back() { feel.strike(Keys.BACK, prefs); onKey(Keys.BACK); }
                public void letters() { feel.strike('a', prefs); showEmoji(false); refresh(); }
            });
            root.addView(emoji);
        }
        if (emoji == null) return;
        if (on) { emoji.setLayoutParams(new FrameLayout.LayoutParams(-1, board.getHeight())); emoji.open(); }
        emoji.setVisibility(on ? View.VISIBLE : View.GONE);
        board.setVisibility(on ? View.INVISIBLE : View.VISIBLE);
    }

    private void refresh() {
        String t = secret ? "" : before(64);                                   // never look at a password
        boolean caps = prefs.autocaps && !secret && field.inputType != 0
            && TextUtils.getCapsMode(t, t.length(), field.inputType & (InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | InputType.TYPE_TEXT_FLAG_CAP_WORDS | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)) != 0;
        if (!t.equals(lastText)) { lastText = t; shiftByHand = false; }           // the owner's own shift press wins until the text changes
        if (shift != 2 && !shiftByHand) shift = caps ? 1 : 0;
        editor.refresh(t, shift > 0);
        Look.State s = board.state; s.shift = shift; s.ideas = editor.ideas; s.boldMiddle = editor.willCorrect;
        board.invalidate();
    }

    // ------------------------------------------------------------------ Editor.Sink

    @Override public String before(int n) { InputConnection ic = getCurrentInputConnection(); CharSequence s = ic == null ? null : ic.getTextBeforeCursor(n, 0); return s == null ? "" : s.toString(); }
    @Override public boolean hasSelection() { InputConnection ic = getCurrentInputConnection(); CharSequence s = ic == null ? null : ic.getSelectedText(0); return s != null && s.length() > 0; }
    @Override public void commit(String s) { getCurrentInputConnection().commitText(s, 1); }
    @Override public void delete(int n) { getCurrentInputConnection().deleteSurroundingText(n, 0); }
    @Override public void keyDelete() { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL); }
}
