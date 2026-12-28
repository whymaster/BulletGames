package nl.minigames;

import android.content.Context;
import android.graphics.*;
import java.util.Random;

/** d: 0 position, 4 cash, 8 owner, 40 houses, 72 skip, 76 out, 80 turn, 81 rolled, 82 winner, 83 turns. */
class EstateView extends Play {
  private static final String[] CITY = "Mill Lock Tulip Cheese Canal Dike Gull Market Castle Abbey Museum Park Garden Bridge Crown Palace".split(" ");
  private static final String[] NAME = new String[32];
  private static final int[] PRICE = new int[32], GROUP = new int[32], PC = {0xFFD55E00, 0xFF0072B2, 0xFF009E73, 0xFFA0308A};
  static {
    for (int i = 0, x = 0; i < 32; i++) {
      int k = i % 8;
      GROUP[i] = -1;
      if (k == 0) NAME[i] = new String[] {"Start", "Jail", "Rest", "Arrest"}[i / 8];
      else if (k == 4) { NAME[i] = "Port"; PRICE[i] = 200; }
      else if (k == 3 || k == 7) NAME[i] = k == 7 && i / 8 % 2 == 1 ? "Tax" : "Luck";
      else { NAME[i] = CITY[x]; GROUP[i] = x / 2; PRICE[i] = 60 + 40 * (x / 2); x++; }
    }
  }
  private int[] d = new int[84];
  private String log = "";
  private int sel, moves;
  EstateView(Context c) { super(c); }
  private boolean human(int p) { return p < humans; }
  void start(String s) {
    d = new int[84]; log = "";
    if (s != null) { String[] p = s.split(","); for (int i = 0; i < 84; i++) d[i] = Integer.parseInt(p[i]); }
    else for (int i = 0; i < 84; i++) d[i] = i >= 4 && i < 8 ? 1500 : i >= 8 && i < 40 || i == 82 ? -1 : 0;
    next();
  }
  String save() { StringBuilder s = new StringBuilder(); for (int v : d) s.append(v).append(','); return s.toString(); }
  String status() { return d[82] >= 0 ? "Player " + (d[82] + 1) + " wins" : "Player " + (d[80] + 1) + (log.isEmpty() ? "\u2019s turn" : " \u00b7 " + log); }
  private void next() {
    done();
    final int now = ++moves;
    if (d[82] < 0 && !human(d[80])) postDelayed(() -> { if (now == moves && isAttachedToWindow()) computer(); }, 900);
  }
  private boolean owns(int i, int p) { for (int j = 0; j < 32; j++) if (GROUP[j] == GROUP[i] && d[8 + j] != p) return false; return true; }
  private int rent(int i) {
    int o = d[8 + i];
    if (GROUP[i] < 0) { int n = 0; for (int j = 4; j < 32; j += 8) if (d[8 + j] == o) n++; return 25 << Math.max(0, n - 1); }
    return PRICE[i] / 10 * (d[40 + i] > 0 ? new int[] {5, 10, 18}[d[40 + i] - 1] : o >= 0 && owns(i, o) ? 2 : 1);
  }
  private boolean canBuy() { int i = d[d[80]]; return d[81] == 1 && PRICE[i] > 0 && d[8 + i] < 0 && d[4 + d[80]] >= PRICE[i]; }
  private boolean canBuild(int i) { return GROUP[i] >= 0 && d[8 + i] == d[80] && owns(i, d[80]) && d[40 + i] < 3 && d[4 + d[80]] >= PRICE[i] / 2; }
  private void pay(int p, int sum, int to) {
    d[4 + p] -= sum;
    if (to >= 0) d[4 + to] += sum;
    for (int i = 0; i < 32 && d[4 + p] < 0; i++) if (d[8 + i] == p) { d[4 + p] += PRICE[i] / 2 + d[40 + i] * PRICE[i] / 4; d[8 + i] = -1; d[40 + i] = 0; }
    if (d[4 + p] < 0) d[76 + p] = 1;
  }
  private void roll() {
    Random r = new Random();
    int p = d[80], a = 1 + r.nextInt(6), b = 1 + r.nextInt(6), i = d[p] + a + b;
    if (i >= 32) { i -= 32; d[4 + p] += 200; }
    d[p] = i; d[81] = 1; log = a + "+" + b + " " + NAME[i];
    if (PRICE[i] > 0) { int o = d[8 + i]; if (o >= 0 && o != p) { log += ", rent " + rent(i); pay(p, rent(i), o); } }
    else if (NAME[i].equals("Tax")) pay(p, 100, -1);
    else if (NAME[i].equals("Luck")) { int x = new int[] {-100, -50, 50, 100, 150}[r.nextInt(5)]; log += " " + x; if (x < 0) pay(p, -x, -1); else d[4 + p] += x; }
    else if (NAME[i].equals("Arrest")) { d[p] = 8; d[72 + p] = 1; }
    if (d[76 + p] == 1) end(); else next();
  }
  private int worth(int p) { int v = d[4 + p]; for (int i = 0; i < 32; i++) if (d[8 + i] == p) v += PRICE[i] * (2 + d[40 + i]) / 2; return d[76 + p] == 1 ? -1 : v; }
  private void end() {
    int alive = 0, best = 0;
    for (int p = 0; p < 4; p++) { if (d[76 + p] == 0) alive++; if (worth(p) > worth(best)) best = p; }
    if (alive == 1 || ++d[83] >= 120) d[82] = best;
    d[81] = 0;
    while (true) {
      d[80] = (d[80] + 1) % 4;
      if (d[76 + d[80]] == 1) continue;
      if (d[72 + d[80]] == 0) break;
      d[72 + d[80]] = 0;
    }
    next();
  }
  private void buy() { int i = d[d[80]]; d[4 + d[80]] -= PRICE[i]; d[8 + i] = d[80]; next(); }
  private void build(int i) { d[4 + d[80]] -= PRICE[i] / 2; d[40 + i]++; next(); }
  private void computer() {
    if (d[81] == 0) { roll(); return; }
    if (canBuy() && d[4 + d[80]] - PRICE[d[d[80]]] >= 150) { buy(); return; }
    for (int i = 0; i < 32; i++) if (canBuild(i) && d[4 + d[80]] > PRICE[i] / 2 + 300) { build(i); return; }
    end();
  }
  private float sx(int i) { return 100f / 9 * (i < 8 ? 8 - i : i < 16 ? 0 : i < 24 ? i - 16 : 8); }
  private float sy(int i) { return 100f / 9 * (i < 8 ? 8 : i < 16 ? 16 - i : i < 24 ? 0 : i - 24); }
  void show(Canvas c) {
    if (logo) { box(c, 0, 0, 100, 100, 0xFF5A3418); box(c, 22, 45, 56, 40, 0xFF009E73); box(c, 35, 20, 30, 30, 0xFFD55E00); return; }
    box(c, 0, 0, 100, 100, 0xFFDCEFDC);
    int[] gc = {0xFF8B4513, 0xFF2B8CC4, 0xFFCC79A7, 0xFFC77700, 0xFFD55E00, 0xFF777777, 0xFF009E73, 0xFF0072B2};
    for (int i = 0; i < 32; i++) {
      float x = sx(i), y = sy(i);
      box(c, x + .2f, y + .2f, 10.7f, 10.7f, i == sel ? 0xFFFFF7A8 : Color.WHITE);
      if (GROUP[i] >= 0) { box(c, x + .2f, y + .2f, 10.7f, 2.6f, gc[GROUP[i]]); text(c, "ABCDEFGH".substring(GROUP[i], GROUP[i] + 1), x + 5.5f, y + 2.5f, 2.4f, Color.WHITE); }
      text(c, NAME[i], x + 5.5f, y + 5.3f, 2.5f, Color.BLACK);
      int o = d[8 + i];
      if (PRICE[i] > 0) text(c, o < 0 ? "" + PRICE[i] : "P" + (o + 1) + " " + "\u25AE\u25AE\u25AE".substring(0, d[40 + i]), x + 5.5f, y + 7.8f, 2.4f, o < 0 ? Color.DKGRAY : PC[o]);
      for (int p = 0; p < 4; p++) if (d[p] == i && d[76 + p] == 0) { paint.setColor(PC[p]); c.drawCircle(x + 2 + p * 2.4f, y + 9.4f, 1.5f, paint); text(c, "" + (p + 1), x + 2 + p * 2.4f, y + 10.2f, 2.2f, Color.WHITE); }
    }
    text(c, "BULLET ESTATES", 50, 40, 6, 0xFF0072B2);
    if (PRICE[sel] > 0) text(c, NAME[sel] + ": price " + PRICE[sel] + ", rent " + rent(sel), 50, 52, 3.5f, Color.BLACK);
    for (int p = 0; p < 4; p++) { box(c, p * 25 + 1, 103, 23, 10, PC[p]); text(c, "P" + (p + 1) + ": " + (d[76 + p] == 1 ? "out" : "" + d[4 + p]), p * 25 + 12.5f, 109.5f, 4, Color.WHITE); }
    String[] b = {"Roll", "Buy", "Build", "End turn"};
    boolean mine = d[82] < 0 && human(d[80]);
    boolean[] on = {mine && d[81] == 0, mine && canBuy(), mine && canBuild(sel), mine && d[81] == 1};
    for (int k = 0; k < 4; k++) { box(c, k * 25 + 1, 116, 23, 12, on[k] ? 0xFF0072B2 : 0xFF666666); text(c, b[k], k * 25 + 12.5f, 123.5f, 4.5f, on[k] ? Color.WHITE : 0xFFBBBBBB); }
  }
  void tap(float x, float y) {
    for (int i = 0; i < 32; i++) if (in(x, y, sx(i), sy(i), 11.1f, 11.1f)) { sel = i; invalidate(); return; }
    if (d[82] >= 0 || !human(d[80]) || y < 116 || y > 128) return;
    int k = (int) (x / 25);
    if (k == 0 && d[81] == 0) roll();
    else if (k == 1 && canBuy()) buy();
    else if (k == 2 && canBuild(sel)) build(sel);
    else if (k == 3 && d[81] == 1) end();
  }
}
