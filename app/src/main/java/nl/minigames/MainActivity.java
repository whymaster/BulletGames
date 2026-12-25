package nl.minigames;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONObject;
public class MainActivity extends Activity {
  private WebView web;
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    web = new WebView(this);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setDomStorageEnabled(true);
    web.setWebChromeClient(new WebChromeClient()); // needed for confirm()
    web.addJavascriptInterface(this, "Lan");
    web.loadUrl("file:///android_asset/index.html");
    setContentView(web);
  }
  // LAN: one TCP connection, one JSON message per line
  private volatile ServerSocket server;
  private volatile Socket sock;
  private volatile int gen;
  private final ExecutorService out = Executors.newSingleThreadExecutor();
  private void js(int g, String call) { web.post(() -> { if (g == gen) web.evaluateJavascript(call, null); }); }
  @JavascriptInterface public String ip() {
    try {
      for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces()))
        for (InetAddress a : Collections.list(n.getInetAddresses()))
          if (a instanceof Inet4Address && a.isSiteLocalAddress()) return a.getHostAddress();
    } catch (SocketException e) { }
    return "unknown";
  }
  @JavascriptInterface public void host() { connect(null); }
  @JavascriptInterface public void join(String ip) { connect(ip); }
  private void connect(String ip) {
    stop();
    final int g = gen;
    new Thread(() -> {
      try {
        Socket s;
        if (ip == null) {
          ServerSocket ss = new ServerSocket(5050);
          server = ss;
          if (g != gen) { ss.close(); return; }
          s = ss.accept();
          ss.close();
        } else {
          s = new Socket();
          s.connect(new InetSocketAddress(ip, 5050), 5000);
        }
        if (g != gen) { s.close(); return; }
        sock = s;
        BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), "UTF-8"));
        js(g, "onLink(true)");
        for (String line; (line = in.readLine()) != null; ) js(g, "onNet(" + JSONObject.quote(line) + ")");
      } catch (IOException e) { }
      js(g, "onLink(false)");
    }).start();
  }
  @JavascriptInterface public void send(String m) {
    final Socket s = sock;
    if (s != null) out.execute(() -> {
      try { s.getOutputStream().write((m + "\n").getBytes("UTF-8")); } catch (IOException e) { }
    });
  }
  @JavascriptInterface public void stop() {
    gen++;
    try { if (server != null) server.close(); if (sock != null) sock.close(); } catch (IOException e) { }
    server = null; sock = null;
  }
  @Override protected void onDestroy() { stop(); super.onDestroy(); }
  @Override public void onBackPressed() {
    web.evaluateJavascript("back()", r -> { if (!"true".equals(r)) finish(); });
  }
}
