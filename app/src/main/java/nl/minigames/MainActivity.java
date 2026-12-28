package nl.minigames;

import android.app.*;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
  private int BG, CARD, TEXT, LINE, MUTED; // set by colours()
  private boolean light;
  private static final int ORANGE = 0xFFE69F00, BLUE = 0xFF0072B2, DARK = 0xFF1C1D22;
  private SharedPreferences prefs;
  private Rules.Game game;
  private int screen, kind; // screen: 0 home, 1 game menu, 2 playing
  private static final String[] EXTRA = {"Okey", "Bullet Estates", "Paddle Ball"};
  private static final String[] HELP = {
      "Finish with sets or runs of 3 or more, or 7 pairs. Each turn draw or take one tile and discard one. Tap a tile, then the discard spot. The okey is wild.",
      "Roll and buy. Others pay rent. Own both streets of a letter to build houses. Last player wins, or the richest after 120 turns.",
      "Drag your paddle. First to 7 wins."};

  @Override protected void onCreate(Bundle saved) {
    super.onCreate(saved);
    prefs = getSharedPreferences("games", MODE_PRIVATE);
    int night = getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
    light = prefs.getBoolean("light", night != android.content.res.Configuration.UI_MODE_NIGHT_YES); // follow the phone at first
    colours();
    home();
  }

  private void colours() {
    BG = light ? 0xFFF4F1EA : 0xFF15161A;
    CARD = light ? 0xFFFFFFFF : 0xFF2A2D35;
    TEXT = light ? 0xFF1C1D22 : 0xFFF1EDE4;
    LINE = light ? 0xFFC9C4B8 : 0xFF4A4E59;
    MUTED = light ? 0xFF5F5C55 : 0xFFA9A69E;
    getWindow().setStatusBarColor(BG);
    getWindow().getDecorView().setSystemUiVisibility(light ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0);
  }

  private TextView themeSwitch() {
    TextView t = text(light ? "\u263E\uFE0E" : "\u2600\uFE0E", 28, TEXT);
    t.setContentDescription(light ? "Dark mode" : "Light mode");
    t.setPadding(dp(14), 0, dp(4), 0);
    t.setOnClickListener(v -> {
      light = !light;
      prefs.edit().putBoolean("light", light).apply();
      colours();
      redraw();
    });
    return t;
  }

  private void redraw() { // rebuild the current screen; a running game reloads from its save
    if (screen == 0) home();
    else if (screen == 1) { if (game == null) extraMenu(kind); else menu(game); }
    else if (game == null) extraPlay(kind);
    else play();
  }

  private AlertDialog.Builder dialog() {
    return new AlertDialog.Builder(this, light ? android.R.style.Theme_Material_Light_Dialog_Alert : android.R.style.Theme_Material_Dialog_Alert);
  }

  private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

  private GradientDrawable box(int color, int radius, int stroke) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color); d.setCornerRadius(dp(radius));
    if (stroke != 0) d.setStroke(dp(2), stroke);
    return d;
  }

  private TextView text(String s, int size, int color) {
    TextView t = new TextView(this);
    t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setGravity(Gravity.CENTER);
    return t;
  }

  private LinearLayout.LayoutParams lp(int w, int h, int top) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
    p.topMargin = dp(top);
    return p;
  }

  private LinearLayout row() {
    LinearLayout r = new LinearLayout(this);
    r.setGravity(Gravity.CENTER_VERTICAL);
    return r;
  }

  private void clickable(View v, int color, int radius, Runnable action) {
    v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55808080), box(color, radius, LINE), null));
    v.setOnClickListener(x -> action.run());
  }

  private View card(LinearLayout parent, View icon, String title, String sub, int color, int fg, Runnable action) {
    LinearLayout r = row();
    r.setPadding(dp(18), dp(14), dp(18), dp(14));
    clickable(r, color, 18, action);
    r.addView(icon);
    LinearLayout words = new LinearLayout(this);
    words.setOrientation(LinearLayout.VERTICAL); words.setPadding(dp(16), 0, 0, 0);
    TextView a = text(title, 18, fg);
    a.setTypeface(Typeface.DEFAULT_BOLD); a.setGravity(Gravity.START);
    words.addView(a);
    if (sub != null) {
      TextView b = text(sub, 13, fg);
      b.setAlpha(.75f); b.setGravity(Gravity.START);
      words.addView(b);
    }
    r.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
    parent.addView(r, lp(-1, -2, 12));
    return r;
  }

  private TextView icon(String s, int color) {
    TextView t = text(s, 24, color);
    t.setMinWidth(dp(40));
    return t;
  }

  private View logo(Rules.Game g, int size) {
    BoardView v = new BoardView(this, g);
    v.logo = true;
    return framed(v, size);
  }

  private View framed(View v, int size) {
    LinearLayout frame = new LinearLayout(this);
    frame.setPadding(dp(6), dp(6), dp(6), dp(6));
    frame.setBackground(box(0xFFF5EDDC, 16, 0));
    frame.addView(v, new LinearLayout.LayoutParams(dp(size), dp(size)));
    return frame;
  }

  private LinearLayout page() {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL); l.setGravity(Gravity.CENTER_HORIZONTAL);
    l.setPadding(dp(16), dp(16), dp(16), dp(24));
    ScrollView scroll = new ScrollView(this);
    scroll.setFillViewport(true); scroll.setBackgroundColor(BG);
    scroll.addView(l); setContentView(scroll);
    return l;
  }

  private void header(LinearLayout l, String title) {
    LinearLayout r = row();
    TextView back = text("\u2039", 36, TEXT);
    back.setPadding(dp(4), 0, dp(18), dp(6));
    back.setOnClickListener(v -> onBackPressed());
    r.addView(back);
    TextView t = text(title, 22, TEXT);
    t.setGravity(Gravity.START); t.setTypeface(Typeface.DEFAULT_BOLD);
    r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    if (!(game instanceof Rules.Dammen)) {
      TextView info = text("\u24D8", 28, TEXT);
      info.setPadding(dp(12), 0, dp(4), 0);
      info.setOnClickListener(v -> rules());
      r.addView(info);
    }
    r.addView(themeSwitch());
    l.addView(r, lp(-1, -2, 0));
  }

  private void rules() {
    String rules = game == null ? HELP[kind]
        : game instanceof Rules.Flags ? "Capture the flag. Lower number wins; S beats 1 when attacking. 9 moves any distance, 8 clears bombs."
        : game instanceof Rules.Dokuz
        ? "Place 9 stones, then move along the lines. Three in a row removes an enemy stone. With 3 stones you may jump. You lose with fewer than 3 stones or no move."
        : "Checkmate the enemy king. Orange moves first. Castling and en passant are supported; pawns promote to a queen.";
    dialog().setTitle("Rules").setMessage(rules).setPositiveButton("Close", null).show();
  }

  private void confirm(String message, Runnable yes) {
    dialog().setMessage(message).setPositiveButton("Yes", (d, w) -> yes.run()).setNegativeButton("No", null).show();
  }

  private void home() {
    screen = 0;
    LinearLayout l = page();
    LinearLayout bar = row();
    bar.setGravity(Gravity.END);
    bar.addView(themeSwitch());
    l.addView(bar, lp(-1, -2, 0));
    ImageView app = new ImageView(this);
    app.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));
    l.addView(app, lp(dp(96), dp(96), 8));
    TextView title = text("BulletGame", 30, TEXT);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    l.addView(title);
    l.addView(text("Choose a game", 15, MUTED), lp(-2, -2, 2));
    for (Rules.Game g : Rules.GAMES)
      card(l, logo(g, 72), g.name, prefs.contains(g.name) ? "Game in progress" : "New game", CARD, TEXT, () -> menu(g));
    for (int k = 0; k < EXTRA.length; k++) {
      final int n = k;
      card(l, extraLogo(k, 72), EXTRA[k], prefs.contains(EXTRA[k]) ? "Game in progress" : "New game", CARD, TEXT, () -> extraMenu(n));
    }
  }

  private Play make(int k) { return k == 0 ? new OkeyView(this) : k == 1 ? new EstateView(this) : new PongView(this); }

  private View extraLogo(int k, int size) { Play v = make(k); v.logo = true; return framed(v, size); }

  private void extraMenu(int k) {
    game = null; kind = k; screen = 1;
    String key = EXTRA[k];
    LinearLayout l = page();
    header(l, "");
    l.addView(extraLogo(k, 150), lp(-2, -2, 4));
    l.addView(text(key, 26, TEXT), lp(-2, -2, 8));
    if (prefs.contains(key)) card(l, icon("\u25B6\uFE0E", TEXT), "Continue saved game", null, CARD, TEXT, () -> extraPlay(k));
    for (int i = 1; i <= (k == 2 ? 2 : 4); i++) {
      final int n = i;
      card(l, icon("" + i, i == 1 ? 0xFFFFFFFF : TEXT), i == 1 ? "Play against computer" : i + " players", "On this device", i == 1 ? BLUE : CARD, i == 1 ? 0xFFFFFFFF : TEXT, () -> {
        Runnable go = () -> { prefs.edit().putInt(key + "h", n).remove(key).apply(); extraPlay(k); };
        if (prefs.contains(key)) confirm("Discard the saved game?", go); else go.run();
      });
    }
  }

  private void extraPlay(int k) {
    screen = 2;
    String key = EXTRA[k];
    LinearLayout l = page();
    header(l, key);
    TextView status = text("", 16, TEXT);
    l.addView(status, lp(-2, -2, 8));
    Play v = make(k);
    v.humans = prefs.getInt(key + "h", 1);
    v.changed = () -> { status.setText(v.status()); prefs.edit().putString(key, v.save()).apply(); };
    l.addView(v, lp(-1, -2, 8));
    card(l, icon("\u21BB", TEXT), "New game", null, CARD, TEXT, () -> confirm("Discard the current game?", () -> v.start(null)));
    v.start(prefs.getString(key, null));
  }

  private void menu(Rules.Game g) {
    game = g; screen = 1;
    LinearLayout l = page();
    header(l, "");
    l.addView(logo(g, 150), lp(-2, -2, 4));
    TextView name = text(g.name, 26, TEXT);
    name.setTypeface(Typeface.DEFAULT_BOLD);
    l.addView(name, lp(-2, -2, 8));
    if (prefs.contains(g.name)) card(l, icon("\u25B6\uFE0E", TEXT), "Continue saved game", null, CARD, TEXT, this::play);
    card(l, icon("\u265F\uFE0E", 0xFFFFFFFF), "Play against computer", null, BLUE, 0xFFFFFFFF, () -> start(true));
    card(l, icon("\u263A\uFE0E\u263A\uFE0E", DARK), "Two players", "On this device", ORANGE, DARK, () -> start(false));
    if (g instanceof Rules.Flags) return;
    l.addView(text("Computer level", 14, TEXT), lp(-2, -2, 20));
    LinearLayout chips = row();
    int level = prefs.getInt(g.name + "level", 2);
    String[] levels = {"Easy", "Normal", "Hard"};
    for (int i = 1; i <= 3; i++) {
      final int chosen = i;
      TextView chip = text((i == level ? "\u2713 " : "") + levels[i - 1], 15, i == level ? 0xFFFFFFFF : TEXT);
      chip.setPadding(0, dp(12), 0, dp(12));
      clickable(chip, i == level ? BLUE : CARD, 30, () -> { prefs.edit().putInt(g.name + "level", chosen).apply(); menu(g); });
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
      p.setMargins(dp(4), 0, dp(4), 0);
      chips.addView(chip, p);
    }
    l.addView(chips, lp(-1, -2, 8));
  }

  private void start(boolean cpu) {
    Runnable go = () -> { prefs.edit().putBoolean(game.name + "cpu", cpu).remove(game.name).apply(); play(); };
    if (prefs.contains(game.name)) confirm("Discard the saved game?", go); else go.run();
  }

  private void play() {
    screen = 2;
    LinearLayout l = page();
    header(l, game.name);
    TextView status = text("", 17, TEXT);
    status.setPadding(dp(22), dp(10), dp(22), dp(10));
    status.setBackground(box(CARD, 30, LINE));
    l.addView(status, lp(-2, -2, 16));
    BoardView board = new BoardView(this, game);
    board.cpu = prefs.getBoolean(game.name + "cpu", true);
    board.level = prefs.getInt(game.name + "level", 2);
    View[] ready = new View[1];
    board.changed = () -> {
      ready[0].setVisibility(board.state.ep >= 0 && game instanceof Rules.Flags ? View.VISIBLE : View.GONE);
      status.setText(board.status());
      prefs.edit().putString(game.name, board.state.save()).apply();
    };
    LinearLayout frame = new LinearLayout(this);
    frame.setPadding(dp(8), dp(8), dp(8), dp(8));
    frame.setBackground(box(game instanceof Rules.Dokuz ? 0xFFFFFFFF : 0xFF5C2B0C, 14, 0xFF8A5524));
    frame.addView(board, new LinearLayout.LayoutParams(-1, -2));
    l.addView(frame, lp(-1, -2, 16));
    ready[0] = card(l, icon("\u2713", DARK), "Ready", null, ORANGE, DARK, () -> board.set(((Rules.Flags) game).ready(board.state, board.cpu)));
    card(l, icon("\u21BB", TEXT), "New game", null, CARD, TEXT, () -> confirm("Discard the current game?", () -> { board.shownFor = -1; board.set(game.init()); }));
    String saved = prefs.getString(game.name, null);
    board.set(saved == null ? game.init() : Rules.State.load(saved));
  }

  @Override public void onBackPressed() {
    if (screen == 2) { if (game == null) extraMenu(kind); else menu(game); } else if (screen == 1) home(); else super.onBackPressed();
  }
}
