package com.saimvibecoder.typewriterkeyboard;

import java.util.List;

/** What each key does to the text. Talks to the app through {@link Sink}, so it can be tested off-device. */
final class Editor {
    interface Sink {
        String before(int n);                 // text left of the cursor
        boolean hasSelection();
        void commit(String s);
        void delete(int chars);               // remove chars left of the cursor
        void keyDelete();                     // plain DEL key event
    }

    private final Sink out; private final Suggester words;
    boolean suggest, autocorrect, learn;       // set per field
    String[] ideas = {"", "", ""};
    boolean willCorrect;
    private boolean autoSpaced;
    private String fixedFrom, fixedTo;         // last auto-correction, for undo

    Editor(Sink out, Suggester words) { this.out = out; this.words = words; }

    static boolean letter(char c) { return Character.isLetter(c) || c == '\'' || c == '\u2019'; }

    static String wordAtEnd(String t) {
        int i = t.length(); while (i > 0 && letter(t.charAt(i - 1))) i--;
        while (i < t.length() && !Character.isLetter(t.charAt(i))) i++;     // skip an opening quote
        return t.substring(i);
    }
    static String wordBefore(String t) {
        String w = wordAtEnd(t); int e = t.length() - w.length();
        while (e > 0 && t.charAt(e - 1) == ' ') e--;
        return e == t.length() - w.length() && w.length() > 0 ? "" : wordAtEnd(t.substring(0, e));
    }

    void reset() { autoSpaced = false; fixedFrom = fixedTo = null; }

    void type(String s) {
        char c = s.charAt(0);
        boolean stop = ".,!?:;)".indexOf(c) >= 0;
        fixedFrom = fixedTo = null;
        if (!letter(c)) {
            if (stop && autoSpaced && out.before(1).equals(" ")) { out.delete(1); out.commit(s + (c == ')' ? "" : " ")); autoSpaced = c != ')'; return; }
            if (stop) finishWord(false);
        }
        autoSpaced = false;
        out.commit(s);
    }

    void space() {
        String t = out.before(3);
        if (!autoSpaced && t.length() == 3 && t.endsWith("  ") ) { out.commit(" "); return; }
        if (t.length() >= 2 && t.endsWith(" ") && (Character.isLetterOrDigit(t.charAt(t.length() - 2)) || ")\"'".indexOf(t.charAt(t.length() - 2)) >= 0) && !autoSpaced && suggestable()) {
            out.delete(1); out.commit(". "); fixedFrom = fixedTo = null; return;
        }
        if (autoSpaced && t.endsWith(" ")) { autoSpaced = false; return; }     // the suggestion already added it
        autoSpaced = false; fixedFrom = fixedTo = null;
        finishWord(true);
        out.commit(" ");
    }
    private boolean suggestable() { return suggest || autocorrect; }

    void newline() { fixedFrom = fixedTo = null; autoSpaced = false; finishWord(false); }

    private void finishWord(boolean mayUndo) {
        String t = out.before(64), w = wordAtEnd(t);
        if (w.length() == 0) return;
        if (autocorrect && !t.endsWith("@" + w)) {
            String fix = w.equals("i") ? "I" : words.correction(w);
            if (fix != null && !fix.equals(w)) {
                out.delete(w.length()); out.commit(fix);
                if (mayUndo) { fixedFrom = w; fixedTo = fix; }
                w = fix;
            }
        }
        if (learn) words.learn(w, wordBefore(t));
    }

    void backspace() {
        autoSpaced = false;
        if (out.hasSelection()) { out.commit(""); fixedFrom = null; return; }
        String t = out.before(64);
        if (fixedFrom != null && t.endsWith(fixedTo + " ")) {                  // undo the correction
            out.delete(fixedTo.length() + 1); out.commit(fixedFrom + " "); fixedFrom = fixedTo = null; return;
        }
        fixedFrom = fixedTo = null;
        if (t.length() == 0) { out.keyDelete(); return; }
        java.text.BreakIterator b = java.text.BreakIterator.getCharacterInstance();
        b.setText(t); b.last(); int p = b.previous();
        out.delete(p == java.text.BreakIterator.DONE ? 1 : t.length() - p);
    }

    void deleteWord() {
        String t = out.before(64); if (t.length() == 0) { out.keyDelete(); return; }
        int i = t.length(); while (i > 0 && Character.isWhitespace(t.charAt(i - 1))) i--;
        while (i > 0 && !Character.isWhitespace(t.charAt(i - 1))) i--;
        out.delete(Math.max(1, t.length() - i));
    }

    void pick(int slot) {
        String w = ideas[slot]; if (w == null || w.length() == 0) return;
        String t = out.before(64), typed = wordAtEnd(t);
        if (typed.length() > 0) out.delete(typed.length());
        out.commit(w + " "); autoSpaced = true; fixedFrom = fixedTo = null;
        if (learn) { words.learn(w, wordBefore(t)); if (w.equals(typed)) words.learn(w, ""); }
    }

    /** Fills the strip: best guess in the middle, or the typed word on the left when it is new. */
    void refresh(String t, boolean capital) {
        ideas = new String[]{"", "", ""}; willCorrect = false;
        if (!suggest) return;
        String w = wordAtEnd(t), prev = wordBefore(t);
        List<String> l = words.suggest(w, prev);
        if (w.length() == 0) {
            for (int i = 0; i < l.size(); i++) ideas[i] = capital ? cap(l.get(i)) : l.get(i);
            return;
        }
        String fix = autocorrect ? (w.equals("i") ? "I" : words.correction(w)) : null;
        if (fix != null && !fix.equals(w)) { l.remove(fix); l.add(0, fix); willCorrect = true; }
        boolean fresh = !words.known(w) || willCorrect;
        if (fresh) l.remove(w);
        int[] order = fresh ? new int[]{1, 2} : new int[]{1, 0, 2};
        if (fresh) ideas[0] = w;
        for (int i = 0; i < order.length && i < l.size(); i++) ideas[order[i]] = l.get(i);
    }
    private static String cap(String s) { return s.length() == 0 ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }
}
