package nl.minigames;

import android.content.Context;
import android.graphics.*;
import android.view.*;

class PongView extends Play {
  private float x = 50, y = 65, vx = .6f, vy = .8f, a = 50, b = 50;
  private int sa, sb;
  PongView(Context c) { super(c); }
  void start(String s) {
    x = 50; y = 65; sa = sb = 0;
    if (s != null) { String[] p = s.split(" "); sa = Integer.parseInt(p[0]); sb = Integer.parseInt(p[1]); }
    done();
  }
  String save() { return sa + " " + sb; }
  String status() { return Math.max(sa, sb) >= 7 ? (sa > sb ? "Orange" : "Blue") + " wins" : "Orange " + sa + " : " + sb + " Blue"; }
  void show(Canvas c) {
    box(c, 0, 0, 100, logo ? 100 : 130, 0xFF10243A);
    float low = logo ? 85 : 122;
    box(c, a - 11, low, 22, 3, 0xFFE69F00); box(c, b - 11, logo ? 12 : 5, 22, 3, 0xFF56B4E9);
    paint.setColor(Color.WHITE); c.drawCircle(x, logo ? 50 : y, logo ? 7 : 2.5f, paint);
    if (logo || Math.max(sa, sb) >= 7) return;
    x += vx; y += vy;
    if (x < 3 || x > 97) vx = -vx;
    if (humans < 2) b += Math.max(-.7f, Math.min(.7f, x - b));
    if (vy > 0 && Math.abs(y - 121) < 2 && Math.abs(x - a) < 13) { vy = -Math.min(2, vy * 1.05f); vx = (x - a) / 12; }
    if (vy < 0 && Math.abs(y - 9) < 2 && Math.abs(x - b) < 13) { vy = Math.min(2, -vy * 1.05f); vx = (x - b) / 12; }
    if (y < 0 || y > 130) {
      if (y < 0) sa++; else sb++;
      vy = y < 0 ? .8f : -.8f; x = 50; y = 65; changed.run();
    }
    postInvalidateOnAnimation();
  }
  void tap(float px, float py) {}
  @Override public boolean onTouchEvent(MotionEvent e) {
    if (logo) return false;
    getParent().requestDisallowInterceptTouchEvent(true);
    for (int i = 0; i < e.getPointerCount(); i++) {
      float px = e.getX(i) * 100 / getWidth();
      if (e.getY(i) > getHeight() / 2) a = px; else if (humans > 1) b = px;
    }
    return true;
  }
}
