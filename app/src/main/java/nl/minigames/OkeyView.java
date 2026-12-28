package nl.minigames;

import android.content.Context;
import android.graphics.*;
import java.util.*;

/** Tiles 0..51 = colour * 13 + number - 1; 52 is the false joker. Lists: 0-3 hands, 4-7 discards, 8 stock, 9 meta. */
class OkeyView extends Play {
  private final List<List<Integer>> l = new ArrayList<>();
  private int sel = -1, moves;
  OkeyView(Context c) { super(c); }
  private int m(int i) { return l.get(9).get(i); } // 0 indicator, 1 turn, 2 has drawn, 3 winner
  private void m(int i, int v) { l.get(9).set(i, v); }
  private int okey() { return m(0) / 13 * 13 + (m(0) % 13 + 1) % 13; }
  private boolean human(int p) { return new int[] {0, 2, 1, 3}[p] < humans; }

  void start(String s) {
    l.clear(); sel = -1; seen = -1;
    for (int i = 0; i < 10; i++) l.add(new ArrayList<>());
    if (s != null) {
      String[] parts = s.split(";", -1);
      for (int i = 0; i < 10; i++) for (String v : parts[i].split(",")) if (!v.isEmpty()) l.get(i).add(Integer.parseInt(v));
    } else {
      List<Integer> d = l.get(8);
      for (int i = 0; i < 106; i++) d.add(i < 104 ? i % 52 : 52);
      Collections.shuffle(d);
      int ind = 0;
      while (d.get(ind) == 52) ind++;
      l.get(9).addAll(Arrays.asList(d.remove(ind), 0, 1, -9));
      for (int p = 0; p < 4; p++) for (int i = 0; i < (p == 0 ? 15 : 14); i++) l.get(p).add(d.remove(0));
    }
    next();
  }
  String save() {
    StringBuilder s = new StringBuilder();
    for (List<Integer> list : l) { for (int v : list) s.append(v).append(','); s.append(';'); }
    return s.toString();
  }
  String status() {
    if (m(3) != -9) return m(3) < 0 ? "Draw: stock is empty" : "Player " + (m(3) + 1) + " wins";
    return "Player " + (m(1) + 1) + (m(2) == 1 ? ": discard a tile" : ": draw or take");
  }
  private void next() {
    done();
    final int now = ++moves;
    if (m(3) == -9 && !human(m(1))) postDelayed(() -> { if (now == moves && isAttachedToWindow()) computer(); }, 600);
  }
  private void take(boolean left) {
    List<Integer> from = l.get(left ? 4 + (m(1) + 3) % 4 : 8);
    if (m(2) == 1 || left && from.isEmpty()) return;
    if (from.isEmpty()) m(3, -1); else { l.get(m(1)).add(from.remove(from.size() - 1)); m(2, 1); }
    next();
  }
  private void discard(int i) {
    List<Integer> h = l.get(m(1));
    if (m(2) == 0 || i < 0 || i >= h.size()) return;
    l.get(4 + m(1)).add(h.remove(i));
    if (winning(h, okey())) m(3, m(1)); else { m(1, (m(1) + 1) % 4); m(2, 0); }
    sel = -1; next();
  }
  private void computer() {
    List<Integer> h = l.get(m(1)), pile = l.get(4 + (m(1) + 3) % 4);
    if (m(2) == 0) {
      boolean left = false;
      if (!pile.isEmpty()) {
        List<Integer> all = new ArrayList<>(h); all.add(pile.get(pile.size() - 1));
        left = worth(all, h.size()) >= 6;
      }
      take(left); return;
    }
    int weakest = 0;
    for (int i = 0; i < h.size(); i++) {
      List<Integer> rest = new ArrayList<>(h); rest.remove(i);
      if (winning(rest, okey())) { discard(i); return; }
      if (worth(h, i) < worth(h, weakest)) weakest = i;
    }
    discard(weakest);
  }
  private int worth(List<Integer> h, int i) {
    int ok = okey(), t = h.get(i) == 52 ? ok : h.get(i), sum = 0;
    if (h.get(i) == ok) return 99;
    for (int j = 0; j < h.size(); j++) {
      int u = h.get(j) == 52 ? ok : h.get(j), d = Math.abs(u % 13 - t % 13);
      if (j == i) continue;
      if (u == t) sum += 1; else if (u / 13 == t / 13) sum += d == 1 ? 4 : d == 2 ? 2 : 0; else if (d == 0) sum += 3;
    }
    return sum;
  }
  static boolean winning(List<Integer> h, int ok) {
    int[] n = new int[52];
    int wild = 0, odd = 0;
    for (int t : h) if (t == ok) wild++; else n[t == 52 ? ok : t]++;
    for (int v : n) odd += v % 2;
    return odd <= wild || groups(n, wild); // seven pairs, or sets and runs
  }
  private static boolean groups(int[] n, int wild) {
    int i = -1;
    for (int k = 0; k < 52 && i < 0; k++) if (n[k % 4 * 13 + k / 4] > 0) i = k % 4 * 13 + k / 4;
    if (i < 0) return wild == 0;
    for (int m = 0; m < 16; m++) {
      if (Integer.bitCount(m) < 3 || (m >> i / 13 & 1) == 0) continue;
      int[] g = new int[Integer.bitCount(m)];
      for (int c = 0, k = 0; c < 4; c++) if ((m >> c & 1) == 1) g[k++] = c * 13 + i % 13;
      if (fits(n, wild, i, g)) return true;
    }
    for (int a = 0; a < 12; a++) for (int len = 3; len <= 5 && a + len <= 14; len++) {
      int[] g = new int[len];
      for (int p = 0; p < len; p++) g[p] = i / 13 * 13 + (a + p) % 13;
      if (fits(n, wild, i, g)) return true;
    }
    return false;
  }
  private static boolean fits(int[] n, int wild, int need, int[] g) {
    int[] copy = n.clone();
    boolean has = false;
    for (int t : g) if (copy[t] > 0) { copy[t]--; has |= t == need; } else wild--;
    return wild >= 0 && has && groups(copy, wild);
  }
  private void tile(Canvas c, int t, float x, float y, boolean on) {
    box(c, x, y + .8f, 11, 15, 0xFF8D836C); box(c, x, y, 11, 15, on ? 0xFF9BE0C4 : 0xFFFBF8EF);
    if (t < 0) return;
    int col = t == 52 ? 0xFF00875A : new int[] {0xFF111111, 0xFF1565C0, 0xFFB56A00, 0xFFB0327A}[t / 13];
    text(c, t == 52 ? "\u2606" : "" + (t % 13 + 1), x + 5.5f, y + 8, 7, col);
    if (t < 52) text(c, "\u25CF\u25B2\u25A0\u25C6".substring(t / 13, t / 13 + 1) + (t == okey() ? "\u2605" : ""), x + 5.5f, y + 13, 4, col);
  }
  private int top(int p) { List<Integer> d = l.get(4 + p); return d.isEmpty() ? -1 : d.get(d.size() - 1); }
  private int viewer() { return humans > 1 && human(m(1)) ? m(1) : 0; }
  private boolean covered() { return humans > 1 && m(3) == -9 && human(m(1)) && seen != m(1); }
  void show(Canvas c) {
    if (logo) { box(c, 0, 0, 100, 100, 0xFF17607F); for (int i = 0; i < 3; i++) { box(c, 10 + i * 28, 25, 24, 50, 0xFFFBF8EF); text(c, "" + (i + 7), 22 + i * 28, 58, 22, 0xFF1565C0); } return; }
    box(c, 0, 0, 100, 130, 0xFF8A5524); box(c, 2, 2, 96, 126, 0xFF17607F);
    if (covered()) { text(c, "Pass to player " + (m(1) + 1) + " and tap", 50, 60, 6, Color.WHITE); return; }
    int me = viewer();
    for (int k = 1; k < 4; k++) {
      int p = (me + k) % 4;
      float x = k == 1 ? 82 : k == 2 ? 50 : 18, y = k == 2 ? 12 : 36;
      text(c, "P" + (p + 1) + ": " + l.get(p).size() + " tiles", x, y, 4.5f, p == m(1) ? 0xFFFFE08A : Color.WHITE);
    }
    tile(c, top((me + 2) % 4), 6, 8, false); tile(c, top((me + 1) % 4), 83, 8, false);
    tile(c, -1, 34, 42, false); text(c, "" + l.get(8).size(), 39.5f, 52, 6, 0xFF17607F);
    tile(c, m(0), 55, 42, false);
    tile(c, top((me + 3) % 4), 6, 60, false); tile(c, top(me), 83, 60, false);
    text(c, "take", 11.5f, 80, 4, Color.WHITE); text(c, "discard", 88.5f, 80, 4, Color.WHITE);
    box(c, 3, 84, 94, 34, 0xFFC98B45);
    List<Integer> h = l.get(m(3) >= 0 ? m(3) : me);
    for (int i = 0; i < h.size(); i++) tile(c, h.get(i), 4 + i % 8 * 11.6f, 85 + i / 8 * 16.5f, i == sel);
    box(c, 38, 119, 24, 8, 0xFF2A2D35); text(c, "Sort", 50, 125, 5, Color.WHITE);
  }
  void tap(float x, float y) {
    if (covered()) { seen = m(1); sel = -1; invalidate(); return; }
    int me = viewer();
    boolean mine = m(3) == -9 && m(1) == me;
    List<Integer> h = l.get(me);
    if (mine && in(x, y, 34, 42, 11, 15)) take(false);
    else if (mine && in(x, y, 6, 60, 11, 15)) take(true);
    else if (mine && in(x, y, 83, 60, 11, 15)) discard(sel);
    else if (in(x, y, 38, 119, 24, 8)) { Collections.sort(h); sel = -1; done(); }
    else for (int i = 0; i < h.size(); i++) if (in(x, y, 4 + i % 8 * 11.6f, 85 + i / 8 * 16.5f, 11, 15)) {
      if (sel < 0 || sel == i) sel = sel == i ? -1 : i; else { Collections.swap(h, i, sel); sel = -1; }
      done();
    }
  }
}
