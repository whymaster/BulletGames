package nl.minigames;

import android.content.Context;
import android.graphics.*;
import android.view.*;

/** Base for games drawn on a canvas that is 100 units wide. */
abstract class Play extends View {
  final Paint paint = new Paint(1);
  Runnable changed = () -> {};
  int humans = 1, seen = -1;
  boolean logo;
  Play(Context c) { super(c); }
  abstract void start(String saved);
  abstract String save();
  abstract String status();
  abstract void show(Canvas c);
  abstract void tap(float x, float y);
  void box(Canvas c, float x, float y, float w, float h, int color) { paint.setColor(color); c.drawRoundRect(x, y, x + w, y + h, 1.5f, 1.5f, paint); }
  void text(Canvas c, String s, float x, float y, float size, int color) {
    paint.setColor(color); paint.setTextSize(size); paint.setTextAlign(Paint.Align.CENTER); c.drawText(s, x, y, paint);
  }
  static boolean in(float px, float py, float x, float y, float w, float h) { return px >= x && px < x + w && py >= y && py < y + h; }
  void done() { invalidate(); changed.run(); }
  @Override protected void onMeasure(int w, int h) { int s = MeasureSpec.getSize(w); setMeasuredDimension(s, logo ? s : s * 13 / 10); }
  @Override protected void onDraw(Canvas c) { c.scale(getWidth() / 100f, getWidth() / 100f); show(c); }
  @Override public boolean onTouchEvent(MotionEvent e) {
    if (logo) return false;
    if (e.getAction() == MotionEvent.ACTION_DOWN) tap(e.getX() * 100 / getWidth(), e.getY() * 100 / getWidth());
    return true;
  }
  @Override protected void onDetachedFromWindow() { if (!logo) changed.run(); super.onDetachedFromWindow(); }
}
