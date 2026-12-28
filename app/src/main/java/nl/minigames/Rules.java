package nl.minigames;

import java.util.*;

/** Game rules only, no Android code. Positive pieces belong to player 0, negative to player 1. */
public final class Rules {
  static final int INF = 1 << 30;
  static final int[][] DIAG = {{1,1},{1,-1},{-1,1},{-1,-1}}, ORTH = {{1,0},{-1,0},{0,1},{0,-1}},
      ALL = {{1,0},{-1,0},{0,1},{0,-1},{1,1},{1,-1},{-1,1},{-1,-1}},
      KNIGHT = {{1,2},{2,1},{-1,2},{-2,1},{1,-2},{2,-1},{-1,-2},{-2,-1}};

  static final class State {
    int[] b, hand = {0, 0};
    int t, ep = -1;
    long moved;
    State next() { State n = new State(); n.b = b.clone(); n.hand = hand.clone(); n.t = 1 - t; n.moved = moved; return n; }
    int side() { return t == 0 ? 1 : -1; }
    String save() {
      StringBuilder s = new StringBuilder(t + " " + ep + " " + moved + " " + hand[0] + " " + hand[1]);
      for (int v : b) s.append(' ').append(v);
      return s.toString();
    }
    static State load(String text) {
      String[] a = text.split(" ");
      State s = new State();
      s.t = Integer.parseInt(a[0]); s.ep = Integer.parseInt(a[1]); s.moved = Long.parseLong(a[2]);
      s.hand = new int[] {Integer.parseInt(a[3]), Integer.parseInt(a[4])};
      s.b = new int[a.length - 5];
      for (int i = 0; i < s.b.length; i++) s.b[i] = Integer.parseInt(a[i + 5]);
      return s;
    }
  }

  static final class Move {
    final int[] p; // squares to tap, in order
    final State s;
    Move(State s, int... p) { this.s = s; this.p = p; }
  }

  abstract static class Game {
    final String name; final int size, depth;
    Game(String name, int size, int depth) { this.name = name; this.size = size; this.depth = depth; }
    abstract State init();
    abstract List<Move> moves(State s);
    abstract int score(State s);
    boolean check(State s) { return false; }
    boolean draw(State s) { return false; }
  }

  static int at(int n, int i, int[] d, int k) {
    int r = i / n + d[0] * k, c = i % n + d[1] * k;
    return r < 0 || c < 0 || r >= n || c >= n ? -1 : r * n + c;
  }

  static final class Dammen extends Game {
    Dammen() { super("Dammen", 10, 4); }
    State init() {
      State s = new State(); s.b = new int[100];
      for (int i = 0; i < 100; i++) if ((i / 10 + i % 10) % 2 == 1) s.b[i] = i < 40 ? -1 : i >= 60 ? 1 : 0;
      return s;
    }
    List<Move> moves(State s) {
      List<Move> caps = new ArrayList<>(), quiet = new ArrayList<>();
      for (int from = 0; from < 100; from++) {
        if (Integer.signum(s.b[from]) != s.side()) continue;
        boolean king = Math.abs(s.b[from]) == 2;
        List<Integer> path = new ArrayList<>(); path.add(from);
        jump(s, from, from, path, new ArrayList<>(), king, caps);
        for (int[] d : DIAG) {
          if (!king && d[0] != -s.side()) continue;
          for (int k = 1, to = at(10, from, d, 1); to >= 0 && s.b[to] == 0; to = at(10, from, d, ++k)) {
            quiet.add(done(s, Arrays.asList(from, to), new ArrayList<>()));
            if (!king) break;
          }
        }
      }
      return caps.isEmpty() ? quiet : caps; // capturing is mandatory
    }
    private void jump(State s, int from, int i, List<Integer> path, List<Integer> taken, boolean king, List<Move> caps) {
      boolean more = false;
      for (int[] d : DIAG) {
        int k = 1, j = at(10, i, d, k);
        while (king && j >= 0 && (s.b[j] == 0 || j == from)) j = at(10, i, d, ++k);
        if (j < 0 || Integer.signum(s.b[j]) != -s.side() || taken.contains(j)) continue;
        for (int l = k + 1, to = at(10, i, d, l); to >= 0 && (s.b[to] == 0 || to == from); to = at(10, i, d, ++l)) {
          more = true;
          path.add(to); taken.add(j);
          jump(s, from, to, path, taken, king, caps);
          path.remove(path.size() - 1); taken.remove(taken.size() - 1);
          if (!king) break;
        }
      }
      if (more || taken.isEmpty()) return;
      int best = caps.isEmpty() ? 0 : caps.get(0).p.length - 1; // the longest capture wins
      if (taken.size() < best) return;
      if (taken.size() > best) caps.clear();
      caps.add(done(s, path, taken));
    }
    private Move done(State s, List<Integer> path, List<Integer> taken) {
      State n = s.next();
      int[] p = new int[path.size()];
      for (int i = 0; i < p.length; i++) p[i] = path.get(i);
      int from = p[0], to = p[p.length - 1], v = n.b[from];
      n.b[from] = 0;
      for (int x : taken) n.b[x] = 0;
      n.b[to] = Math.abs(v) == 1 && to / 10 == (s.t == 1 ? 9 : 0) ? v * 2 : v;
      return new Move(n, p);
    }
    int score(State s) {
      int sum = 0;
      for (int v : s.b) sum += Integer.signum(v) * (v == 0 ? 0 : Math.abs(v) == 1 ? 10 : 30);
      return sum;
    }
  }

  /** 1 pawn, 2 knight, 3 bishop, 4 rook, 5 queen, 6 king */
  static final class Chess extends Game {
    Chess() { super("Schaken", 8, 3); }
    State init() {
      State s = new State(); s.b = new int[64];
      int[] back = {4,2,3,5,6,3,2,4};
      for (int i = 0; i < 8; i++) { s.b[i] = -back[i]; s.b[8 + i] = -1; s.b[48 + i] = 1; s.b[56 + i] = back[i]; }
      return s;
    }
    private static boolean is(int[] b, int j, int piece) { return j >= 0 && b[j] == piece; }
    private static boolean attacked(int[] b, int i, int by) {
      for (int c = -1; c <= 1; c += 2) if (is(b, at(8, i, new int[] {by, c}, 1), by)) return true;
      for (int[] d : KNIGHT) if (is(b, at(8, i, d, 1), 2 * by)) return true;
      for (int n = 0; n < 8; n++) {
        if (is(b, at(8, i, ALL[n], 1), 6 * by)) return true;
        int k = 1, j = at(8, i, ALL[n], 1);
        while (j >= 0 && b[j] == 0) j = at(8, i, ALL[n], ++k);
        if (is(b, j, (n < 4 ? 4 : 3) * by) || is(b, j, 5 * by)) return true;
      }
      return false;
    }
    private static int king(int[] b, int me) { int i = 0; while (b[i] != 6 * me) i++; return i; }
    @Override boolean check(State s) { return attacked(s.b, king(s.b, s.side()), -s.side()); }
    @Override boolean draw(State s) { return !check(s); }
    private State put(State s, int f, int to) {
      State n = s.next();
      n.b[to] = n.b[f]; n.b[f] = 0; n.moved |= 1L << f | 1L << to;
      if (Math.abs(n.b[to]) == 1 && (to < 8 || to > 55)) n.b[to] = 5 * s.side();
      return n;
    }
    private void keep(List<Move> out, State n, int me, int f, int to) {
      if (!attacked(n.b, king(n.b, me), -me)) out.add(new Move(n, f, to));
    }
    List<Move> moves(State s) {
      List<Move> out = new ArrayList<>();
      int me = s.side();
      for (int f = 0; f < 64; f++) {
        if (Integer.signum(s.b[f]) != me) continue;
        int a = Math.abs(s.b[f]);
        if (a == 1) {
          int one = f - 8 * me;
          if (s.b[one] == 0) {
            keep(out, put(s, f, one), me, f, one);
            int two = one - 8 * me;
            if (f / 8 == (me > 0 ? 6 : 1) && s.b[two] == 0) { State n = put(s, f, two); n.ep = one; keep(out, n, me, f, two); }
          }
          for (int c = -1; c <= 1; c += 2) {
            int to = at(8, f, new int[] {-me, c}, 1);
            if (to < 0) continue;
            if (Integer.signum(s.b[to]) == -me) keep(out, put(s, f, to), me, f, to);
            else if (to == s.ep) { State n = put(s, f, to); n.b[to + 8 * me] = 0; keep(out, n, me, f, to); }
          }
          continue;
        }
        for (int[] d : a == 2 ? KNIGHT : a == 3 ? DIAG : a == 4 ? ORTH : ALL)
          for (int k = 1, to = at(8, f, d, 1); to >= 0 && Integer.signum(s.b[to]) != me; to = at(8, f, d, ++k)) {
            keep(out, put(s, f, to), me, f, to);
            if (s.b[to] != 0 || a == 2 || a == 6) break;
          }
        if (a == 6 && f == (me > 0 ? 60 : 4) && (s.moved >> f & 1) == 0 && !attacked(s.b, f, -me))
          for (int dir = -1; dir <= 1; dir += 2) { // castling
            int len = dir > 0 ? 3 : 4, rook = f + dir * len;
            boolean ok = s.b[rook] == 4 * me && (s.moved >> rook & 1) == 0;
            for (int k = 1; k < len; k++) ok &= s.b[f + dir * k] == 0;
            if (!ok || attacked(s.b, f + dir, -me)) continue;
            State n = put(s, f, f + 2 * dir);
            n.b[f + dir] = n.b[rook]; n.b[rook] = 0;
            keep(out, n, me, f, f + 2 * dir);
          }
      }
      return out;
    }
    int score(State s) {
      int[] value = {0, 100, 300, 320, 500, 900, 0};
      int sum = 0;
      for (int i = 0; i < 64; i++) if (s.b[i] != 0)
        sum += Integer.signum(s.b[i]) * (value[Math.abs(s.b[i])] + 12 - Math.abs(7 - 2 * (i / 8)) - Math.abs(7 - 2 * (i % 8)));
      return sum;
    }
  }

  static final class Dokuz extends Game {
    static final int[] PT = {0,3,6,8,10,12,16,17,18,21,22,23,25,26,27,30,31,32,36,38,40,42,45,48};
    static final int[][] MILLS = {{0,1,2},{3,4,5},{6,7,8},{9,10,11},{12,13,14},{15,16,17},{18,19,20},{21,22,23},
        {0,9,21},{3,10,18},{6,11,15},{1,4,7},{16,19,22},{8,12,17},{5,13,20},{2,14,23}};
    Dokuz() { super("Dokuz Ta\u015f", 7, 4); }
    State init() { State s = new State(); s.b = new int[49]; s.hand = new int[] {9, 9}; return s; }
    private static boolean adjacent(int x, int y) {
      for (int[] m : MILLS) for (int k = 0; k < 2; k++)
        if (PT[m[k]] == x && PT[m[k + 1]] == y || PT[m[k]] == y && PT[m[k + 1]] == x) return true;
      return false;
    }
    private static boolean inMill(int[] b, int i) {
      for (int[] m : MILLS) {
        int x = PT[m[0]], y = PT[m[1]], z = PT[m[2]];
        if ((i == x || i == y || i == z) && b[x] == b[i] && b[y] == b[i] && b[z] == b[i]) return true;
      }
      return false;
    }
    List<Move> moves(State s) {
      List<Move> out = new ArrayList<>();
      int me = s.side(), mine = 0;
      for (int i : PT) if (s.b[i] == me) mine++;
      boolean placing = s.hand[s.t] > 0;
      if (!placing && mine < 3) return out;
      for (int to : PT) {
        if (s.b[to] != 0) continue;
        if (placing) add(out, s, -1, to);
        else for (int f : PT) if (s.b[f] == me && (mine == 3 || adjacent(f, to))) add(out, s, f, to);
      }
      return out;
    }
    private void add(List<Move> out, State s, int f, int to) {
      State n = s.next();
      if (f < 0) n.hand[s.t]--; else n.b[f] = 0;
      n.b[to] = s.side();
      List<Integer> foe = new ArrayList<>(), free = new ArrayList<>();
      for (int i : PT) if (n.b[i] == -s.side()) { foe.add(i); if (!inMill(n.b, i)) free.add(i); }
      if (inMill(n.b, to) && !foe.isEmpty()) {
        for (int x : free.isEmpty() ? foe : free) {
          State c = s.next(); c.b = n.b.clone(); c.hand = n.hand; c.b[x] = 0;
          out.add(f < 0 ? new Move(c, to, x) : new Move(c, f, to, x));
        }
      } else out.add(f < 0 ? new Move(n, to) : new Move(n, f, to));
    }
    int score(State s) {
      int sum = 10 * (s.hand[0] - s.hand[1]);
      for (int i : PT) sum += 10 * s.b[i];
      return sum;
    }
  }

  /** 1 spy, 2 scout, 3 miner, 4-10, 11 bomb, 12 flag; 100 is added once revealed. ep >= 0 while setting up. */
  static final class Flags extends Game {
    Flags() { super("Flag Battle", 10, 0); }
    static int rank(int v) { return Math.abs(v) % 100; }
    static boolean lake(int i) { return i / 10 >= 4 && i / 10 <= 5 && (i % 10 == 2 || i % 10 == 3 || i % 10 == 6 || i % 10 == 7); }
    State init() {
      State s = new State(); s.b = new int[100]; s.ep = 0;
      int[] count = {0, 1, 8, 5, 4, 4, 4, 3, 2, 1, 1, 6};
      for (int side = 1; side >= -1; side -= 2) {
        List<Integer> army = new ArrayList<>();
        for (int r = 1; r < 12; r++) for (int k = 0; k < count[r]; k++) army.add(r);
        Collections.shuffle(army);
        army.add(30 + new Random().nextInt(10), 12);
        for (int i = 0; i < 40; i++) s.b[side > 0 ? 60 + i : 39 - i] = side * army.get(i);
      }
      return s;
    }
    static int fight(int a, int d) { return d == 12 ? 1 : d == 11 ? (a == 3 ? 1 : -1) : a == 1 && d == 10 ? 1 : Integer.signum(a - d); }
    State ready(State s, boolean cpu) {
      State n = s.next();
      if (s.ep == 0 && !cpu) { n.ep = 1; n.t = 1; } else n.t = 0;
      return n;
    }
    List<Move> moves(State s) {
      List<Move> out = new ArrayList<>();
      int me = s.side();
      if (s.ep >= 0) {
        for (int f = 0; f < 100; f++) for (int to = 0; to < 100; to++)
          if (f != to && Integer.signum(s.b[f]) == me && Integer.signum(s.b[to]) == me) {
            State n = s.next(); n.t = s.t; n.ep = s.ep; n.b[f] = s.b[to]; n.b[to] = s.b[f];
            out.add(new Move(n, f, to));
          }
        return out;
      }
      boolean flag = false;
      for (int v : s.b) flag |= Integer.signum(v) == me && rank(v) == 12;
      if (!flag) return out;
      for (int f = 0; f < 100; f++) {
        int v = s.b[f], a = rank(v);
        if (Integer.signum(v) != me || a > 10) continue;
        for (int[] d : ORTH)
          for (int k = 1, to = at(10, f, d, 1); to >= 0 && !lake(to) && Integer.signum(s.b[to]) != me; to = at(10, f, d, ++k)) {
            State n = s.next();
            int x = s.b[to];
            n.b[f] = 0;
            if (x == 0) n.b[to] = v;
            else { int r = fight(a, rank(x)); n.b[to] = r > 0 ? me * (a + 100) : r < 0 ? -me * (rank(x) + 100) : 0; }
            out.add(new Move(n, f, to));
            if (x != 0 || a != 2) break;
          }
      }
      return out;
    }
    State cpu(State s) {
      Random r = new Random();
      double top = -1e9; State pick = null;
      for (Move m : moves(s)) {
        int f = m.p[0], to = m.p[1], x = s.b[to];
        double v = r.nextDouble() * 4 + to / 10 - f / 10;
        if (x != 0) v += Math.abs(x) > 100 ? fight(rank(s.b[f]), rank(x)) * 20 + 2 : rank(s.b[f]) < 6 ? 6 : -rank(s.b[f]);
        if (v > top) { top = v; pick = m.s; }
      }
      return pick;
    }
    int score(State s) { return 0; }
  }

  static final Game[] GAMES = {new Dammen(), new Chess(), new Dokuz(), new Flags()};

  private static int search(Game g, State s, int d, int a, int b) {
    List<Move> moves = g.moves(s);
    if (moves.isEmpty()) return g.draw(s) ? 0 : (s.t == 1 ? 1 : -1) * (1000000 + d);
    if (d == 0) return g.score(s);
    for (Move m : moves) {
      int v = search(g, m.s, d - 1, a, b);
      if (s.t == 1) b = Math.min(b, v); else a = Math.max(a, v);
      if (a >= b) break;
    }
    return s.t == 1 ? b : a;
  }

  static State best(Game g, State s, int depth) {
    if (g instanceof Flags) return ((Flags) g).cpu(s);
    int sign = s.t == 1 ? 1 : -1, low = INF;
    List<State> pick = new ArrayList<>();
    for (Move m : g.moves(s)) {
      int v = sign * search(g, m.s, depth - 1, sign > 0 ? -INF : -(low + 1), sign > 0 ? low + 1 : INF);
      if (v < low) { low = v; pick.clear(); }
      if (v == low) pick.add(m.s);
    }
    return pick.get(new Random().nextInt(pick.size()));
  }
}
