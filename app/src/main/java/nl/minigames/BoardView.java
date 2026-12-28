package nl.minigames;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.*;

/** Draws one board game and handles taps and the computer player. */
class BoardView extends View {
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final List<Integer> taps = new ArrayList<>();
  private List<Rules.Move> legal = new ArrayList<>();
  final Rules.Game game;
  Rules.State state;
  boolean cpu, logo;
  int level = 2, shownFor = -1;
  Runnable changed;

  BoardView(Context c, Rules.Game game) { super(c); this.game = game; state = game.init(); }

  void set(Rules.State s) {
    state = s; taps.clear(); legal = game.moves(s); invalidate();
    if (changed != null) changed.run();
    if (cpu && s.t == 1 && !legal.isEmpty()) {
      final int depth = game.depth + level - 2;
      new Thread(() -> {
        Rules.State n = Rules.best(game, s, depth);
        postDelayed(() -> { if (state == s && isAttachedToWindow()) set(n); }, 300);
      }).start();
    }
  }

  private boolean war() { return game instanceof Rules.Flags; }
  private boolean covered() { return war() && !cpu && !logo && !legal.isEmpty() && shownFor != state.t; }

  String status() {
    String[] names = game instanceof Rules.Dammen ? new String[] {"White", "Black"} : war() ? new String[] {"Red", "Blue"} : new String[] {"Orange", "Blue"};
    if (legal.isEmpty()) return game.draw(state) ? "Draw by stalemate" : names[1 - state.t] + " wins";
    if (war() && state.ep >= 0) return names[state.t] + ": swap pieces, then Ready";
    String text = names[state.t] + " to move" + (game.check(state) ? ", check" : "");
    return game instanceof Rules.Dokuz ? text + " (in hand " + state.hand[0] + " / " + state.hand[1] + ")" : text;
  }

  @Override protected void onMeasure(int w, int h) {
    int width = MeasureSpec.getSize(w), height = MeasureSpec.getSize(h);
    int side = height == 0 ? width : Math.min(width, height);
    setMeasuredDimension(side, side);
  }

  private List<Rules.Move> matches() {
    List<Rules.Move> out = new ArrayList<>();
    for (Rules.Move m : legal) {
      boolean ok = m.p.length >= taps.size();
      for (int i = 0; ok && i < taps.size(); i++) ok = m.p[i] == taps.get(i);
      if (ok) out.add(m);
    }
    return out;
  }

  private void dot(Canvas c, float x, float y, float r, int color, boolean square) {
    paint.setStyle(Paint.Style.FILL); paint.setColor(color);
    if (square) c.drawRoundRect(x - r, y - r, x + r, y + r, r / 3, r / 3, paint); else c.drawCircle(x, y, r, paint);
    paint.setStyle(Paint.Style.STROKE); paint.setColor(Color.BLACK); paint.setStrokeWidth(r / 10);
    if (square) c.drawRoundRect(x - r, y - r, x + r, y + r, r / 3, r / 3, paint); else c.drawCircle(x, y, r, paint);
    paint.setStyle(Paint.Style.FILL);
  }

  private void shape(Canvas c, float x, float y, float r, boolean square) {
    if (square) c.drawRoundRect(x - r, y - r, x + r, y + r, r / 3, r / 3, paint); else c.drawCircle(x, y, r, paint);
  }

  /** A piece with a drop shadow, a soft highlight and an inner ring. */
  private void piece(Canvas c, float x, float y, float r, int color, boolean square) {
    paint.setStyle(Paint.Style.FILL); paint.setColor(0x66000000);
    shape(c, x, y + r * .18f, r, square);
    int light = Color.rgb((2 * Color.red(color) + 255) / 3, (2 * Color.green(color) + 255) / 3, (2 * Color.blue(color) + 255) / 3);
    paint.setColor(Color.BLACK);
    paint.setShader(new RadialGradient(x - r / 3, y - r / 3, r * 1.6f, light, color, Shader.TileMode.CLAMP));
    shape(c, x, y, r, square);
    paint.setShader(null);
    paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(r / 12); paint.setColor(0x55000000);
    shape(c, x, y, r * .76f, square);
    paint.setColor(Color.BLACK);
    shape(c, x, y, r, square);
    paint.setStyle(Paint.Style.FILL);
  }

  @Override protected void onDraw(Canvas canvas) {
    int n = game.size;
    float c = getWidth() / (float) n;
    boolean dam = game instanceof Rules.Dammen, dok = game instanceof Rules.Dokuz;
    canvas.drawColor(war() ? 0xFF8A9A55 : dok ? Color.WHITE : dam ? 0xFFE6BD80 : 0xFFE8E4D8);
    if (dok) {
      paint.setColor(Color.BLACK); paint.setStrokeWidth(c / 14);
      for (int[] m : Rules.Dokuz.MILLS) {
        int a = Rules.Dokuz.PT[m[0]], b = Rules.Dokuz.PT[m[2]];
        canvas.drawLine((a % n + .5f) * c, (a / n + .5f) * c, (b % n + .5f) * c, (b / n + .5f) * c, paint);
      }
      for (int i : Rules.Dokuz.PT) dot(canvas, (i % n + .5f) * c, (i / n + .5f) * c, c * .25f, Color.WHITE, false);
    } else if (war()) {
      paint.setStyle(Paint.Style.FILL);
      for (int i = 0; i < 100; i++) {
        paint.setColor(Rules.Flags.lake(i) ? 0xFF4668C8 : (i / 10 + i) % 2 == 0 ? 0x14000000 : 0);
        canvas.drawRect(i % n * c, i / n * c, (i % n + 1) * c, (i / n + 1) * c, paint);
      }
    } else {
      paint.setStyle(Paint.Style.FILL); paint.setColor(dam ? 0xFF6B3410 : 0xFF8A8F98);
      for (int i = 0; i < n * n; i++)
        if ((i / n + i % n) % 2 == 1) canvas.drawRect(i % n * c, i / n * c, (i % n + 1) * c, (i / n + 1) * c, paint);
    }
    if (dam) { // wood grain
      paint.setColor(0x1A000000); paint.setStrokeWidth(c / 30);
      for (int k = 1; k < n * 6; k++) canvas.drawLine(k * c / 6, 0, k * c / 6 + (k % 3 - 1) * c / 8, getHeight(), paint);
    }
    for (int i : taps) dot(canvas, (i % n + .5f) * c, (i / n + .5f) * c, c * .48f, 0xFF6F9E45, !dok);
    int[] b = state.b;
    if (dok) { // show the stone on its new point while choosing which stone to remove
      int to = state.hand[state.t] > 0 ? 0 : 1;
      if (taps.size() > to) {
        b = b.clone();
        if (to == 1) b[taps.get(0)] = 0;
        b[taps.get(to)] = state.side();
      }
    }
    if (logo && dok) { // a few stones, so the logo is recognisable
      b = b.clone(); b[0] = b[3] = 1; b[24 - 14] = b[30] = -1;
    }
    paint.setTextAlign(Paint.Align.CENTER); paint.setTextSize(c * .55f);
    for (int i = 0; i < b.length; i++) {
      int v = b[i], a = Math.abs(v);
      if (v == 0) continue;
      float x = (i % n + .5f) * c, y = (i / n + .5f) * c;
      if (war()) {
        boolean open = logo || !covered() && (Integer.signum(v) == (cpu ? 1 : state.side()) || a > 100 || legal.isEmpty());
        int team = v > 0 ? 0xFFC01818 : 0xFF1038C0, r = a % 100;
        piece(canvas, x, y, c * .41f, open ? Color.WHITE : team, true);
        paint.setColor(open ? team : Color.WHITE);
        canvas.drawText(!open ? (v > 0 ? "\u2261" : "|||") : r == 12 ? "\u2691\uFE0E" : r == 11 ? "\u25CF" : r == 1 ? "S" : "" + (11 - r), x, y + c * .2f, paint);
        continue;
      }
      piece(canvas, x, y, c * .38f, dam ? (v > 0 ? 0xFFF7E6BD : 0xFF222222) : v > 0 ? 0xFFE69F00 : 0xFF0072B2, !dam && v < 0);
      String label = dam ? (a == 2 ? "\u265B\uFE0E" : "\u2605") : dok ? "" : "\u265F\u265E\u265D\u265C\u265B\u265A".substring(a - 1, a) + "\uFE0E";
      paint.setColor(dam ? (v > 0 ? 0xFF8A5A00 : 0xFFCCCCCC) : v > 0 ? Color.BLACK : Color.WHITE);
      canvas.drawText(label, x, y + c * .2f, paint);
    }
    for (Rules.Move m : matches()) if (!logo && !(war() && state.ep >= 0) && m.p.length > taps.size()) {
      int i = m.p[taps.size()];
      dot(canvas, (i % n + .5f) * c, (i / n + .5f) * c, c * .12f, 0xFF009E73, false);
    }
  }

  @Override public boolean onTouchEvent(MotionEvent e) {
    if (logo) return false;
    if (e.getAction() != MotionEvent.ACTION_DOWN || legal.isEmpty() || cpu && state.t == 1) return true;
    if (covered()) { shownFor = state.t; invalidate(); return true; }
    int n = game.size, col = (int) (e.getX() * n / getWidth()), row = (int) (e.getY() * n / getHeight());
    if (col < 0 || row < 0 || col >= n || row >= n) return true;
    taps.add(row * n + col);
    if (matches().isEmpty()) {
      taps.clear(); taps.add(row * n + col);
      if (matches().isEmpty()) taps.clear();
    }
    for (Rules.Move m : matches()) if (m.p.length == taps.size()) { set(m.s); return true; }
    invalidate();
    return true;
  }
}
