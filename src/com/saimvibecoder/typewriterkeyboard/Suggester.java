package com.saimvibecoder.typewriterkeyboard;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Offline word prediction. Ranks a frequency list, learns the owner's words, fixes one-slip typos. */
final class Suggester {
    private static final int MAX_LEARNED = 4000, MAX_PAIRS = 6000;
    private static final String[] ROWS = {"qwertyuiop", "asdfghjkl", "zxcvbnm"};
    private static final String[][] NEXT = {
        {"", "I'm", "I", "The"}, {"i", "am", "have", "will"}, {"i'm", "not", "going", "so"},
        {"how", "are", "is", "much"}, {"are", "you", "we", "they"}, {"you", "are", "can", "have"},
        {"thank", "you", "God", "them"}, {"thanks", "for", "so", "a"}, {"good", "morning", "night", "to"},
        {"what", "is", "are", "do"}, {"the", "same", "first", "best"}, {"can", "you", "I", "we"},
        {"will", "be", "have", "not"}, {"on", "the", "my", "it"}, {"in", "the", "a", "my"},
        {"to", "the", "be", "do"}, {"of", "the", "a", "my"}, {"let", "me", "us", "it"},
        {"see", "you", "the", "it"}, {"it", "is", "was", "will"}, {"is", "the", "it", "a"},
        {"we", "are", "can", "have"}, {"kya", "hai", "kar", "hua"}, {"nahi", "hai", "hota", "kar"},
        {"kar", "raha", "rahe", "do"}, {"kaise", "ho", "hai", "kar"}, {"please", "let", "send", "check"},
    };

    private static final String[] SLIPS = ("teh=the,definately=definitely,recieve=receive,recieved=received,seperate=separate,occured=occurred,"
        + "untill=until,wich=which,becuase=because,beacuse=because,thier=their,freind=friend,beleive=believe,tommorow=tomorrow,"
        + "tommorrow=tomorrow,alot=a lot,wierd=weird,goverment=government,enviroment=environment,neccessary=necessary,adress=address,"
        + "calender=calendar,acheive=achieve,arguement=argument,begining=beginning,concious=conscious,embarass=embarrass,existance=existence,"
        + "finaly=finally,foward=forward,gaurd=guard,happend=happened,immediatly=immediately,independant=independent,knowlege=knowledge,"
        + "liason=liaison,maintainance=maintenance,occassion=occasion,publically=publicly,realy=really,refered=referred,succesful=successful,"
        + "suprise=surprise,truely=truly,usefull=useful,writting=writing,taht=that,waht=what,adn=and,yuo=you,jsut=just,thnaks=thanks,thansk=thanks").split(",");

    private String[] sorted = new String[0];      // lower-case, sorted
    private int[] rank = new int[0];              // rank of sorted[i]
    private String[] shown = new String[0];       // display form of sorted[i]
    private HashMap<String, Integer> index = new HashMap<String, Integer>();
    private final HashMap<String, Integer> learned = new HashMap<String, Integer>();   // display word -> uses
    private final HashMap<String, Integer> pairs = new HashMap<String, Integer>();     // "a b" -> uses
    private HashMap<String, String> contractions = new HashMap<String, String>();

    /** Builds everything aside and swaps it in, so typing never waits for the dictionary. */
    void loadWords(Reader in) throws IOException {
        String[] sorted, shown; int[] rank;
        HashMap<String, Integer> index = new HashMap<String, Integer>(90000);
        HashMap<String, String> contractions = new HashMap<String, String>();
        BufferedReader r = new BufferedReader(in, 1 << 16);
        final ArrayList<String> list = new ArrayList<String>(42000);
        for (String s; (s = r.readLine()) != null; ) if (s.length() > 0) list.add(s);
        final String[] low = new String[list.size()];
        Integer[] order = new Integer[list.size()];
        for (int i = 0; i < low.length; i++) { low[i] = list.get(i).toLowerCase(Locale.ENGLISH); order[i] = i; }
        Arrays.sort(order, new Comparator<Integer>() {
            public int compare(Integer a, Integer b) { return low[a].compareTo(low[b]); }
        });
        sorted = new String[low.length]; rank = new int[low.length]; shown = new String[low.length];
        for (int i = 0; i < order.length; i++) {
            sorted[i] = low[order[i]]; rank[i] = order[i]; shown[i] = list.get(order[i]);
            index.put(sorted[i], order[i]);
        }
        for (String slip : SLIPS) contractions.put(slip.substring(0, slip.indexOf('=')), slip.substring(slip.indexOf('=') + 1));
        for (int i = 0; i < sorted.length; i++) {
            int q = sorted[i].indexOf('\'');
            if (q < 0) continue;
            String bare = sorted[i].replace("'", "");
            if (!index.containsKey(bare) || rank[i] * 4 < index.get(bare)) {
                String had = contractions.get(bare);
                Integer hr = had == null ? null : index.get(had.toLowerCase(Locale.ENGLISH));
                if (hr == null || hr > rank[i]) contractions.put(bare, shown[i]);
            }
        }
        synchronized (this) { this.sorted = sorted; this.rank = rank; this.shown = shown; this.index = index; this.contractions = contractions; }
    }

    synchronized boolean known(String w) {
        String l = w.toLowerCase(Locale.ENGLISH);
        if (index.containsKey(l)) return true;
        Integer n = learned.get(w); if (n == null) n = learned.get(l);
        return n != null && n >= 2;
    }

    /** Up to three ideas, best first. */
    synchronized List<String> suggest(String prefix, String previous) {
        ArrayList<String> out = new ArrayList<String>(3);
        if (prefix.length() == 0) return next(previous);
        String p = prefix.toLowerCase(Locale.ENGLISH);
        String c = contractions.get(p);
        if (c != null) push(out, c);

        ArrayList<Scored> found = new ArrayList<Scored>();
        int i = Arrays.binarySearch(sorted, p);
        if (i < 0) i = -i - 1;
        for (; i < sorted.length && sorted[i].startsWith(p); i++) {
            double s = rank[i];
            if (c != null && sorted[i].equals(p)) continue;
            if (sorted[i].length() == p.length()) s *= .15;       // the word as typed is a strong guess
            offer(found, shown[i], boost(s, previous, sorted[i]));
        }
        for (Map.Entry<String, Integer> e : learned.entrySet()) {
            String l = e.getKey().toLowerCase(Locale.ENGLISH);
            if (e.getValue() >= 2 && l.startsWith(p)) offer(found, e.getKey(), boost(900.0 / e.getValue(), previous, l));
        }
        Collections.sort(found, Scored.ORDER);
        for (int k = 0; k < found.size() && out.size() < 3; k++) push(out, found.get(k).w);
        if (out.size() < 3 && p.length() > 2) {
            String fix = correction(prefix);
            if (fix != null) { if (found.isEmpty()) out.add(0, fix); else push(out, fix); }
        }
        for (int k = 0; k < out.size(); k++) out.set(k, matchCase(prefix, out.get(k)));
        while (out.size() > 3) out.remove(3);
        return out;
    }

    private double boost(double s, String prev, String w) {
        Integer n = prev.length() == 0 ? null : pairs.get(prev.toLowerCase(Locale.ENGLISH) + " " + w);
        return n == null ? s : s / (10.0 * n);
    }

    private List<String> next(String previous) {
        ArrayList<String> out = new ArrayList<String>(3);
        String p = previous.toLowerCase(Locale.ENGLISH);
        if (p.length() > 0) {
            ArrayList<Scored> f = new ArrayList<Scored>();
            for (Map.Entry<String, Integer> e : pairs.entrySet())
                if (e.getValue() >= 2 && e.getKey().startsWith(p + " ")) offer(f, e.getKey().substring(p.length() + 1), -e.getValue());
            Collections.sort(f, Scored.ORDER);
            for (int k = 0; k < f.size() && k < 3; k++) push(out, display(f.get(k).w));
        }
        for (String[] n : NEXT) if (n[0].equals(p)) for (int k = 1; k < 4 && out.size() < 3; k++) push(out, n[k]);
        String[] filler = {"the", "and", "to"};
        for (int k = 0; k < 3 && out.size() < 3; k++) if (!filler[k].equals(p)) push(out, filler[k]);
        return out;
    }

    private String display(String low) {
        int i = Arrays.binarySearch(sorted, low);
        if (i >= 0) return shown[i];
        for (String s : learned.keySet()) if (s.equalsIgnoreCase(low)) return s;
        return low;
    }

    /** The likeliest word one slip away, or null when the word is fine or nothing fits. */
    synchronized String correction(String typed) {
        String w = typed.toLowerCase(Locale.ENGLISH);
        String c = contractions.get(w);
        if (c != null) return matchCase(typed, c);
        if (w.length() < 3 || known(typed)) return null;
        for (int i = 0; i < w.length(); i++) if (!Character.isLetter(w.charAt(i)) && w.charAt(i) != '\'') return null;
        String best = null; double bs = Double.MAX_VALUE;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i <= w.length(); i++) {
            if (i < w.length()) {
                b.setLength(0); b.append(w).deleteCharAt(i);
                double k = i > 0 && w.charAt(i) == w.charAt(i - 1) ? .5 : 2;
                Double s = score(b, k); if (s != null && s < bs) { bs = s; best = b.toString(); }
            }
            if (i + 1 < w.length()) {
                b.setLength(0); b.append(w); b.setCharAt(i, w.charAt(i + 1)); b.setCharAt(i + 1, w.charAt(i));
                Double s = score(b, .5); if (s != null && s < bs) { bs = s; best = b.toString(); }
            }
            for (char ch = 'a'; ch <= 'z'; ch++) {
                if (i < w.length()) {
                    b.setLength(0); b.append(w); b.setCharAt(i, ch);
                    Double s = score(b, (near(ch, w.charAt(i)) ? 1 : 8) * (i == 0 ? 3 : 1));
                    if (s != null && s < bs) { bs = s; best = b.toString(); }
                }
                b.setLength(0); b.append(w).insert(i, ch);
                boolean twin = i > 0 && w.charAt(i - 1) == ch;
                Double s = score(b, i == 0 ? 6 : twin ? .4 : 1.5); if (s != null && s < bs) { bs = s; best = b.toString(); }
            }
        }
        return best == null ? null : matchCase(typed, display(best));
    }

    private Double score(CharSequence s, double cost) {
        Integer r = index.get(s.toString());
        return r == null || r > 25000 ? null : (r + 300) * cost;
    }

    static boolean near(char a, char b) {
        int ra = -1, rb = -1, ca = 0, cb = 0;
        for (int r = 0; r < 3; r++) {
            int x = ROWS[r].indexOf(a), y = ROWS[r].indexOf(b);
            if (x >= 0) { ra = r; ca = x; }
            if (y >= 0) { rb = r; cb = y; }
        }
        if (ra < 0 || rb < 0) return false;
        return Math.abs(ra - rb) <= 1 && Math.abs((ca + ra * .5f) - (cb + rb * .5f)) <= 1.1f;
    }

    static String matchCase(String typed, String word) {
        if (typed.length() == 0 || word.length() == 0) return word;
        boolean first = Character.isUpperCase(typed.charAt(0));
        if (typed.length() > 1 && first && typed.equals(typed.toUpperCase(Locale.ENGLISH))
                && !typed.equals(typed.toLowerCase(Locale.ENGLISH))) return word.toUpperCase(Locale.ENGLISH);
        return first ? Character.toUpperCase(word.charAt(0)) + word.substring(1) : word;
    }

    synchronized void learn(String word, String previous) {
        if (word.length() < 2 || word.length() > 24) return;
        for (int i = 0; i < word.length(); i++) {
            char ch = word.charAt(i);
            if (!Character.isLetter(ch) && ch != '\'') return;
        }
        String l = word.toLowerCase(Locale.ENGLISH);
        if (!index.containsKey(l)) bump(learned, l, MAX_LEARNED);
        if (previous.length() > 0) bump(pairs, previous.toLowerCase(Locale.ENGLISH) + " " + l, MAX_PAIRS);
    }

    private static void bump(HashMap<String, Integer> m, String k, int cap) {
        Integer n = m.get(k);
        m.put(k, n == null ? 1 : n + 1);
        if (m.size() > cap) {                                    // forget one-offs first
            java.util.Iterator<Map.Entry<String, Integer>> it = m.entrySet().iterator();
            while (it.hasNext()) { Map.Entry<String, Integer> e = it.next(); if (e.getValue() <= 1 && !e.getKey().equals(k)) it.remove(); }
            it = m.entrySet().iterator();
            while (m.size() > cap && it.hasNext()) { it.next(); it.remove(); }
        }
    }

    synchronized void forgetAll() { learned.clear(); pairs.clear(); }

    /** Only what was typed at least twice is written, so one-off phrases never reach storage. */
    synchronized void save(Writer w) throws IOException {
        for (Map.Entry<String, Integer> e : learned.entrySet()) if (e.getValue() >= 2) w.write("w\t" + e.getKey() + "\t" + e.getValue() + "\n");
        for (Map.Entry<String, Integer> e : pairs.entrySet()) if (e.getValue() >= 2) w.write("p\t" + e.getKey() + "\t" + e.getValue() + "\n");
    }

    synchronized void restore(Reader in) throws IOException {
        BufferedReader r = new BufferedReader(in);
        for (String s; (s = r.readLine()) != null; ) {
            String[] f = s.split("\t");
            if (f.length != 3) continue;
            try { (f[0].equals("w") ? learned : pairs).put(f[1], Integer.parseInt(f[2])); } catch (NumberFormatException ignored) { }
        }
    }

    private static void push(List<String> out, String w) {
        for (int i = 0; i < out.size(); i++) if (out.get(i).equalsIgnoreCase(w)) return;
        out.add(w);
    }

    /** Keeps only a handful of the best while scanning. */
    private static void offer(ArrayList<Scored> l, String w, double s) {
        if (l.size() < 8) { l.add(new Scored(w, s)); return; }
        int worst = 0;
        for (int i = 1; i < l.size(); i++) if (l.get(i).s > l.get(worst).s) worst = i;
        if (s < l.get(worst).s) l.set(worst, new Scored(w, s));
    }

    private static final class Scored {
        static final Comparator<Scored> ORDER = new Comparator<Scored>() {
            public int compare(Scored a, Scored b) { return Double.compare(a.s, b.s); }
        };
        final String w; final double s;
        Scored(String w, double s) { this.w = w; this.s = s; }
    }
}
