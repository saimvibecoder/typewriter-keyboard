package com.saimvibecoder.typewriterkeyboard;

import java.io.FileReader;
import java.io.StringWriter;

/** Types private things the way a person would, then looks at exactly what would be written to storage. */
public class PrivacyTest {
    static int fails;
    static void check(String name, boolean ok) { System.out.println((ok ? "PASS  " : "FAIL  ") + name); if (!ok) fails++; }

    static String typeInto(int inputType, int imeOptions, boolean ghost, String text) throws Exception {
        final StringBuilder b = new StringBuilder(); Suggester s = new Suggester(); s.loadWords(new FileReader("assets/words.txt"));
        Editor e = new Editor(new Editor.Sink() {
            public String before(int n) { return b.substring(Math.max(0, b.length() - n)); }
            public boolean hasSelection() { return false; }
            public void commit(String t) { b.append(t); }
            public void delete(int n) { b.setLength(b.length() - n); }
            public void keyDelete() { }
        }, s);
        e.learn = new FieldRules(inputType, imeOptions).mayLearn(true, ghost);
        for (int round = 0; round < 3; round++) { for (char c : text.toCharArray()) if (c == ' ') e.space(); else e.type("" + c); e.newline(); b.append('\n'); }
        StringWriter w = new StringWriter(); s.save(w); return w.toString();
    }

    public static void main(String[] a) throws Exception {
        int text = 1;                         // InputType.TYPE_CLASS_TEXT
        String word = "zerawtisecret here";
        check("control: a normal box does learn a repeated word", typeInto(text, 0, false, word).contains("zerawtisecret"));
        check("password box stores nothing", typeInto(text | 0x80, 0, false, word).isEmpty());
        check("web password box stores nothing", typeInto(text | 0xe0, 0, false, word).isEmpty());
        check("password with 'show' on stores nothing", typeInto(text | 0x90, 0, false, word).isEmpty());
        check("PIN box stores nothing", typeInto(2 | 0x10, 0, false, word).isEmpty());
        check("email box stores nothing", typeInto(text | 0x20, 0, false, word).isEmpty());
        check("web address box stores nothing", typeInto(text | 0x10, 0, false, word).isEmpty());
        check("incognito tab stores nothing", typeInto(text, FieldRules.NO_PERSONALIZED_LEARNING, false, word).isEmpty());
        check("ghost mode stores nothing", typeInto(text, 0, true, word).isEmpty());
        String n = typeInto(text, 0, false, "otp 483920 card 4111 1111 1111 1111 call 9876543210 ");
        check("numbers in a normal box are never stored", !n.matches("(?s).*\\t[^\\t]*\\d[^\\t]*\\t.*"));
        check("control: emoji are remembered in a normal box", new FieldRules(text, 0).mayRememberEmoji(false));
        check("ghost mode, incognito and passwords do not remember emoji", !new FieldRules(text, 0).mayRememberEmoji(true)
            && !new FieldRules(text, FieldRules.NO_PERSONALIZED_LEARNING).mayRememberEmoji(false) && !new FieldRules(text | 0x80, 0).mayRememberEmoji(false));
        Suggester s = new Suggester(); s.learn("onlyonce", "said"); StringWriter w = new StringWriter(); s.save(w);
        check("a word typed once is not written", w.toString().isEmpty());
        s.learn("onlyonce", "said"); s.forgetAll(); w = new StringWriter(); s.save(w);
        check("forgetting leaves nothing", w.toString().isEmpty());
        System.out.println(fails + " failed"); if (fails > 0) System.exit(1);
    }
}
