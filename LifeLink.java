import java.util.*;

/** LifeLink - Smart Blood Bank Inventory Management (DSA prototype in Java). */
public class LifeLink {
    static final String[] GROUPS = {"O-", "O+", "A-", "A+", "B-", "B+", "AB-", "AB+"};
    static final Map<String, List<String>> COMPAT = new HashMap<>();
    static {
        COMPAT.put("O-",  List.of("O-"));
        COMPAT.put("O+",  List.of("O-", "O+"));
        COMPAT.put("A-",  List.of("O-", "A-"));
        COMPAT.put("A+",  List.of("O-", "O+", "A-", "A+"));
        COMPAT.put("B-",  List.of("O-", "B-"));
        COMPAT.put("B+",  List.of("O-", "O+", "B-", "B+"));
        COMPAT.put("AB-", List.of("O-", "A-", "B-", "AB-"));
        COMPAT.put("AB+", Arrays.asList(GROUPS));
    }
    static final Random RND = new Random(7);

    record Unit(int id, String group, int ml, int expiry) {}

    static List<Unit> makeUnits(int n) {
        int[] sizes = {250, 350, 450};
        List<Unit> list = new ArrayList<>();
        for (int i = 0; i < n; i++)
            list.add(new Unit(i, GROUPS[RND.nextInt(8)], sizes[RND.nextInt(3)], 1 + RND.nextInt(42)));
        return list;
    }

    // ---- 1. Counting & hashing -------------------------------------------
    static int stockBrute(List<Unit> units, String g) {          // O(n) per query
        int c = 0;
        for (Unit u : units) if (u.group().equals(g)) c++;
        return c;
    }
    static Map<String, Integer> buildStock(List<Unit> units) {   // O(n) once, O(1) per query
        Map<String, Integer> m = new HashMap<>();
        for (Unit u : units) m.merge(u.group(), 1, Integer::sum);
        return m;
    }

    // ---- 2. Prefix sums ----------------------------------------------------
    static int rangeBrute(int[] daily, int a, int b) {           // O(b-a) per query
        int s = 0;
        for (int i = a; i <= b; i++) s += daily[i];
        return s;
    }
    static int[] buildPrefix(int[] daily) {                      // O(n) once, O(1) per query
        int[] p = new int[daily.length + 1];
        for (int i = 0; i < daily.length; i++) p[i + 1] = p[i] + daily[i];
        return p;
    }

    // ---- 3. Sliding window -------------------------------------------------
    static int windowBrute(int[] d, int k) {                     // O(n*k)
        int best = Integer.MIN_VALUE;
        for (int i = 0; i + k <= d.length; i++) {
            int s = 0;
            for (int j = i; j < i + k; j++) s += d[j];
            best = Math.max(best, s);
        }
        return best;
    }
    static int windowFast(int[] d, int k) {                      // O(n)
        int cur = 0;
        for (int i = 0; i < k; i++) cur += d[i];
        int best = cur;
        for (int i = k; i < d.length; i++) {
            cur += d[i] - d[i - k];
            best = Math.max(best, cur);
        }
        return best;
    }

    // ---- 4. Two pointers ---------------------------------------------------
    static int[] pairBrute(int[] v, int target) {                // O(n^2)
        for (int i = 0; i < v.length; i++)
            for (int j = i + 1; j < v.length; j++)
                if (v[i] + v[j] == target) return new int[]{v[i], v[j]};
        return null;
    }
    static int[] pairFast(int[] sorted, int target) {            // O(n), array must be sorted
        int i = 0, j = sorted.length - 1;
        while (i < j) {
            int s = sorted[i] + sorted[j];
            if (s == target) return new int[]{sorted[i], sorted[j]};
            if (s < target) i++; else j--;
        }
        return null;
    }

    // ---- 5. Recursion / backtracking / memoisation -------------------------
    static long calls = 0;
    static boolean subsetNaive(int[] v, int i, int rem) {        // O(2^n)
        calls++;
        if (rem == 0) return true;
        if (i == v.length || rem < 0) return false;
        return subsetNaive(v, i + 1, rem - v[i]) || subsetNaive(v, i + 1, rem);
    }
    static boolean subsetMemo(int[] v, int i, int rem, Map<Long, Boolean> memo) {  // O(n*V)
        calls++;
        if (rem == 0) return true;
        if (i == v.length || rem < 0) return false;
        long key = (long) i * 1_000_000L + rem;
        Boolean hit = memo.get(key);
        if (hit != null) return hit;
        boolean ans = subsetMemo(v, i + 1, rem - v[i], memo) || subsetMemo(v, i + 1, rem, memo);
        memo.put(key, ans);
        return ans;
    }

    public static void main(String[] args) {
        List<Unit> units = makeUnits(5000);
        System.out.println("=== LifeLink: Smart Blood Bank Inventory Management ===");
        System.out.println("Inventory loaded: " + units.size() + " blood units, 8 groups\n");

        Map<String, Integer> stock = buildStock(units);
        System.out.println("[1] Hashing - stock by group (hash map counter)");
        StringBuilder sb = new StringBuilder("    ");
        for (String g : GROUPS) sb.append(g).append(':').append(stock.getOrDefault(g, 0)).append("  ");
        System.out.println(sb);
        System.out.println("    Query O-: brute count = " + stockBrute(units, "O-") + " | hash lookup = " + stock.get("O-"));
        int need = 0;
        for (String g : COMPAT.get("AB-")) need += stock.getOrDefault(g, 0);
        System.out.println("    Request for AB-: compatible stock = " + need + " units\n");

        int[] daily = new int[365], demand = new int[365];
        for (int i = 0; i < 365; i++) daily[i] = 5 + RND.nextInt(36);
        for (int i = 0; i < 365; i++) demand[i] = 10 + RND.nextInt(51);
        int[] pre = buildPrefix(daily);
        int a = 30, b = 120;
        if (rangeBrute(daily, a, b) != pre[b + 1] - pre[a]) throw new AssertionError();
        System.out.println("[2] Prefix sums - units collected, day 30 to day 120");
        System.out.println("    Answer = " + (pre[b + 1] - pre[a]) + " units (brute O(n) vs prefix O(1))\n");

        if (windowBrute(demand, 7) != windowFast(demand, 7)) throw new AssertionError();
        System.out.println("[3] Sliding window - busiest 7-day demand of the year");
        System.out.println("    Peak = " + windowFast(demand, 7) + " units (O(n*k) -> O(n))\n");

        int[] vols = units.subList(0, 2000).stream().mapToInt(Unit::ml).sorted().toArray();
        int[] p = pairFast(vols, 800);
        System.out.println("[4] Two pointers - two bags that exactly fill a 800 ml order");
        System.out.println("    Pair found = (" + p[0] + ", " + p[1] + ") (O(n^2) -> O(n))\n");

        int[] bags = new int[22];
        int[] sizes = {250, 350, 450};
        int total = 0;
        for (int i = 0; i < 22; i++) { bags[i] = sizes[RND.nextInt(3)]; total += bags[i]; }
        int target = total + 1;                                  // unreachable: worst case
        calls = 0; boolean r1 = subsetNaive(bags, 0, target); long c1 = calls;
        calls = 0; boolean r2 = subsetMemo(bags, 0, target, new HashMap<>()); long c2 = calls;
        System.out.println("[5] Backtracking + memoisation - can 22 bags make an exact order?");
        System.out.printf("    Naive recursion: %,d calls -> %b%n", c1, r1);
        System.out.printf("    With memoisation: %,d calls -> %b%n", c2, r2);
    }
}
