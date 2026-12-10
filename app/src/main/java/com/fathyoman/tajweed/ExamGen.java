package com.fathyoman.tajweed;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * مولّد أسئلة الاختبار التجريبي — كله من فهرس المواضع، صفر محتوى مخترع.
 * عقد الأسئلة في القسم (هـ) من مواصفات الواجهة:
 *   1) الحكم في الكلمة (كلمة متسطّرة، 4 أسماء أحكام)
 *   2) أي كلمة فيها الحكم ده؟ (4 كلمات من آية، واحدة بس عليها الحكم، والتلاتة التانية أحكامهم مؤكدة ومختلفة)
 *   3) صح ولا غلط؟ (الحكم في كلمة (س) هو (ح) — والغلط بحكم من نفس عيلة الحكم بس)
 */
public class ExamGen {

    public static final int RULE_IN_WORD = 1, WHICH_WORD = 2, TRUE_FALSE = 3;

    public static class Q {
        public int type;
        public String stationId = "", stationTitle = "", lessonId = "";
        public int surah, ayah, wordIndex;
        public String rule = "";          // الحكم الصح
        public String ayahText = "";      // نص الآية (نوع 1 و2)
        public int[] underline;           // نوع 1: حدود الكلمة في نص الآية
        public String[] options;          // نوع 1 و2: نصوص الاختيارات؛ نوع 3: {"صح","غلط"}
        public int correct;               // فهرس الإجابة الصح في options
        public String statement = "";     // نوع 3: الجملة كاملة
        public String ref = "";           // «سورة كذا آية كذا» للمراجعة

        public String correctText() {
            return options == null || correct < 0 || correct >= options.length ? "" : options[correct];
        }
    }

    /** المحطة الواحدة في الاختبار: موضوع + دروسه. */
    public static class Station {
        public String id = "", title = "";
        public List<String> lessons = new ArrayList<>();
        public List<String> rules = new ArrayList<>();
        public int inventory = 0;      // عدد الأسئلة اللي تنفع تتولّد
        public boolean enough = false; // >= 4
        public List<Q> questions = new ArrayList<>();
    }

    private static Map<String, List<int[]>> byRule; // rule -> {surah, ayah, wordIndex}

    /* ---------- فهرس المواضع ---------- */

    private static void index() {
        if (byRule != null) return;
        byRule = new HashMap<>();
        for (int s = 1; s <= 114; s++) {
            int n = Content.surahAyat(s);
            for (int a = 1; a <= n; a++) {
                if (Curriculum.isReviewAyah(s, a)) continue;
                JSONArray ps = Content.positions(s, a);
                if (ps == null) continue;
                for (int i = 0; i < ps.length(); i++) {
                    JSONArray e = ps.optJSONArray(i);
                    if (e == null || e.length() < 2) continue;
                    String r = e.optString(0);
                    if (r.length() == 0) continue;
                    List<int[]> l = byRule.get(r);
                    if (l == null) { l = new ArrayList<>(); byRule.put(r, l); }
                    l.add(new int[]{s, a, e.optInt(1)});
                }
            }
        }
    }

    /** عيلة الحكم: الأحكام اللي بتتنافس على نفس الحرف (noon_*, meem_*, lam_jalalah_*, ra_*, madd_*). */
    public static String family(String ruleId) {
        if (ruleId == null) return "";
        int i = ruleId.indexOf('_');
        return i <= 0 ? ruleId : ruleId.substring(0, i);
    }

    /** بدائل آمنة للإجابة الغلط في صح/غلط: من نفس العيلة بس. */
    public static List<String> siblings(String ruleId) {
        List<String> out = new ArrayList<>();
        String fam = family(ruleId);
        for (String id : Content.ruleMap().keySet()) {
            if (!id.equals(ruleId) && family(id).equals(fam)) out.add(id);
        }
        Collections.sort(out);
        return out;
    }

    /* ---------- كلمات الآية ---------- */

    static int[] wordSpan(String a, int index) {
        int n = a.length(), wc = 0, k = 0;
        while (k < n) {
            while (k < n && Character.isWhitespace(a.charAt(k))) k++;
            if (k >= n) break;
            int s = k;
            while (k < n && !Character.isWhitespace(a.charAt(k))) k++;
            if (wc == index) return new int[]{s, k};
            wc++;
        }
        return null;
    }

    private static boolean isWord(String a, int from, int to) {
        if (to - from < 3) return false;
        int letters = 0;
        for (int i = from; i < to; i++) {
            char c = a.charAt(i);
            if (c >= 0x0621 && c <= 0x064A) letters++;
        }
        return letters >= 2;
    }

    private static String ayahText(int s, int a) {
        String text = Content.ayah(s, a);
        if (text == null) return "";
        if (a == 1 && s != 1 && s != 9) {
            String bs = Content.ayah(1, 1);
            if (bs != null && text.startsWith(bs)) text = text.substring(bs.length()).trim();
        }
        return text;
    }

    /** كلمات الآية اللي عليها حكم مسجّل: wordIndex -> rule. */
    private static LinkedHashMap<Integer, String> wordsWithRules(int s, int a) {
        LinkedHashMap<Integer, String> out = new LinkedHashMap<>();
        JSONArray ps = Content.positions(s, a);
        if (ps == null) return out;
        String text = ayahText(s, a);
        for (int i = 0; i < ps.length(); i++) {
            JSONArray e = ps.optJSONArray(i);
            if (e == null || e.length() < 2) continue;
            String r = e.optString(0);
            int wi = e.optInt(1);
            if (r.length() == 0 || out.containsKey(wi)) continue;
            int[] sp = wordSpan(text, wi);
            if (sp == null || !isWord(text, sp[0], sp[1])) continue;
            out.put(wi, r);
        }
        return out;
    }

    /* ---------- المحطات والمخزون ---------- */

    public static List<Station> stations() {
        index();
        List<Station> out = new ArrayList<>();
        JSONArray topics = ExamPath.topics();
        for (int i = 0; i < topics.length(); i++) {
            JSONObject t = topics.optJSONObject(i);
            if (t == null) continue;
            Station st = new Station();
            st.id = t.optString("id");
            st.title = t.optString("title");
            JSONArray ls = t.optJSONArray("lesson_ids");
            if (ls != null) {
                for (int j = 0; j < ls.length(); j++) st.lessons.add(ls.optString(j));
            }
            for (String lesson : st.lessons) {
                for (String r : Curriculum.rulesFor(lesson)) {
                    if (!st.rules.contains(r)) st.rules.add(r);
                }
            }
            st.inventory = inventoryOf(st);
            st.enough = st.inventory >= 4;
            out.add(st);
        }
        return out;
    }

    /**
     * المحطات اللي دخلت الاختبار فعلًا (مولّدت أسئلة).
     * المقدمة والنتيجة بيقروا من هنا، فالرقم اللي في المقدمة هو نفسه عدد كروت النتيجة دايمًا،
     * ومفيش رقم مكتوب بالإيد في أي شاشة.
     */
    public static List<Station> testedStations(List<Station> all) {
        List<Station> out = new ArrayList<>();
        if (all == null) return out;
        for (Station st : all) {
            if (st != null && st.questions != null && !st.questions.isEmpty()) out.add(st);
        }
        return out;
    }

    /** المخزون = كل موضع في دروس المحطة × عدد الأنواع اللي تنفع تتولّد منه. */
    private static int inventoryOf(Station st) {
        int total = 0;
        for (String rule : st.rules) {
            List<int[]> l = byRule.get(rule);
            if (l == null) continue;
            boolean hasSibling = !siblings(rule).isEmpty();
            for (int[] p : l) {
                total++;                                   // نوع 1 دايمًا متاح
                if (canWhichWord(p[0], p[1], p[2])) total++; // نوع 2
                if (hasSibling) total++;                    // نوع 3
            }
        }
        return total;
    }

    private static boolean canWhichWord(int s, int a, int wi) {
        LinkedHashMap<Integer, String> m = wordsWithRules(s, a);
        if (m.size() < 4) return false;
        String mine = m.get(wi);
        if (mine == null) return false;
        java.util.HashSet<String> seen = new java.util.HashSet<>();
        seen.add(mine);
        for (Map.Entry<Integer, String> e : m.entrySet()) {
            if (e.getKey() == wi) continue;
            seen.add(e.getValue());
        }
        return seen.size() >= 4;
    }

    /* ---------- توليد المحاولة ---------- */

    /** 4 أسئلة لكل محطة كافية، من غير تكرار موضع، وبأكتر من نوع في المحاولة. */
    public static List<Station> generate(long seed, String weakStationId, int extraForWeak) {
        List<Station> sts = stations();
        Random rnd = new Random(seed);
        for (Station st : sts) {
            if (!st.enough) continue;
            int want = 4 + (st.id.equals(weakStationId) ? Math.max(0, Math.min(2, extraForWeak)) : 0);
            st.questions = buildStation(st, rnd, want);
        }
        return sts;
    }

    private static List<Q> buildStation(Station st, Random rnd, int want) {
        List<Q> out = new ArrayList<>();
        List<int[]> pool = new ArrayList<>();
        List<String> poolRule = new ArrayList<>();
        for (String rule : st.rules) {
            List<int[]> l = byRule.get(rule);
            if (l == null) continue;
            for (int[] p : l) {
                pool.add(p);
                poolRule.add(rule);
            }
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < pool.size(); i++) order.add(i);
        Collections.shuffle(order, rnd);

        java.util.HashSet<String> usedPos = new java.util.HashSet<>();
        java.util.HashSet<Integer> usedTypes = new java.util.HashSet<>();
        for (int idx : order) {
            if (out.size() >= want) break;
            int[] p = pool.get(idx);
            String rule = poolRule.get(idx);
            String key = p[0] + ":" + p[1] + ":" + p[2];
            if (usedPos.contains(key)) continue;

            // نفضّل نوع لسه ما اتستخدمش، ونحاول التلاتة بالترتيب
            List<Integer> types = new ArrayList<>();
            types.add(TRUE_FALSE);
            types.add(WHICH_WORD);
            types.add(RULE_IN_WORD);
            Collections.shuffle(types, rnd);
            Q q = null;
            for (int type : types) {
                q = make(type, st, p[0], p[1], p[2], rule, rnd);
                if (q != null) break;
            }
            if (q == null) continue;
            usedPos.add(key);
            usedTypes.add(q.type);
            out.add(q);
        }
        return out;
    }

    private static Q make(int type, Station st, int s, int a, int wi, String rule, Random rnd) {
        if (type == WHICH_WORD) return whichWord(st, s, a, wi, rule, rnd);
        if (type == TRUE_FALSE) return trueFalse(st, s, a, wi, rule, rnd);
        return ruleInWord(st, s, a, wi, rule, rnd);
    }

    private static Q base(Station st, int type, int s, int a, int wi, String rule) {
        Q q = new Q();
        q.type = type;
        q.stationId = st.id;
        q.stationTitle = st.title;
        q.surah = s;
        q.ayah = a;
        q.wordIndex = wi;
        q.rule = rule;
        q.ref = "سورة " + Content.surahName(s) + " آية " + ReaderActivity.toArabic(a);
        q.lessonId = lessonOf(st, rule);
        return q;
    }

    private static String lessonOf(Station st, String rule) {
        for (String lesson : st.lessons) {
            if (Curriculum.rulesFor(lesson).contains(rule)) return lesson;
        }
        return st.lessons.isEmpty() ? "" : st.lessons.get(0);
    }

    /** نوع 1: كلمة متسطّرة، اختار الحكم. */
    private static Q ruleInWord(Station st, int s, int a, int wi, String rule, Random rnd) {
        String text = ayahText(s, a);
        int[] sp = wordSpan(text, wi);
        if (sp == null || !isWord(text, sp[0], sp[1])) return null;
        List<String> others = new ArrayList<>();
        for (String id : Content.ruleMap().keySet()) if (!id.equals(rule)) others.add(id);
        if (others.size() < 3) return null;
        Collections.shuffle(others, rnd);
        Q q = base(st, RULE_IN_WORD, s, a, wi, rule);
        q.ayahText = text;
        q.underline = sp;
        q.options = new String[]{rule, others.get(0), others.get(1), others.get(2)};
        List<String> opts = new ArrayList<>();
        for (String o : q.options) opts.add(ReaderActivity.ruleLabel(o));
        Collections.shuffle(opts, rnd);
        q.options = opts.toArray(new String[0]);
        for (int i = 0; i < q.options.length; i++) {
            if (q.options[i].equals(ReaderActivity.ruleLabel(rule))) { q.correct = i; break; }
        }
        return q;
    }

    /** نوع 2: أي كلمة فيها الحكم ده؟ التلاتة التانية أحكامهم مؤكدة ومختلفة. */
    private static Q whichWord(Station st, int s, int a, int wi, String rule, Random rnd) {
        String text = ayahText(s, a);
        LinkedHashMap<Integer, String> m = wordsWithRules(s, a);
        if (m.size() < 4) return null;
        List<Integer> mine = new ArrayList<>();
        List<Integer> rest = new ArrayList<>();
        java.util.HashSet<String> seenRules = new java.util.HashSet<>();
        seenRules.add(rule);
        for (Map.Entry<Integer, String> e : m.entrySet()) {
            if (e.getKey() == wi) continue;
            if (!seenRules.contains(e.getValue())) {
                seenRules.add(e.getValue());
                rest.add(e.getKey());
            }
        }
        if (rest.size() < 3) return null;
        Collections.shuffle(rest, rnd);
        List<Integer> pick = new ArrayList<>();
        pick.add(wi);
        for (int i = 0; i < 3; i++) pick.add(rest.get(i));
        Collections.shuffle(pick, rnd);

        Q q = base(st, WHICH_WORD, s, a, wi, rule);
        q.ayahText = text;
        String[] words = new String[4];
        int correct = 0;
        for (int i = 0; i < 4; i++) {
            int[] sp = wordSpan(text, pick.get(i));
            if (sp == null) return null;
            words[i] = text.substring(sp[0], sp[1]);
            if (pick.get(i) == wi) correct = i;
        }
        q.options = words;
        q.correct = correct;
        return q;
    }

    /** نوع 3: صح/غلط، والإجابة الغلط من نفس عيلة الحكم بس. */
    private static Q trueFalse(Station st, int s, int a, int wi, String rule, Random rnd) {
        List<String> sib = siblings(rule);
        if (sib.isEmpty()) return null;
        String text = ayahText(s, a);
        int[] sp = wordSpan(text, wi);
        if (sp == null || !isWord(text, sp[0], sp[1])) return null;
        String word = text.substring(sp[0], sp[1]);
        boolean truth = rnd.nextBoolean();
        String shown = truth ? rule : sib.get(rnd.nextInt(sib.size()));
        Q q = base(st, TRUE_FALSE, s, a, wi, rule);
        q.statement = "الحكم في كلمة «" + word + "» هو " + ReaderActivity.ruleLabel(shown) + ".";
        q.options = new String[]{"صح", "غلط"};
        q.correct = truth ? 0 : 1;
        return q;
    }
}
