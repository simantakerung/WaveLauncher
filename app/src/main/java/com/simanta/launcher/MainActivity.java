package com.simanta.launcher;
import android.app.*; import android.content.*; import android.content.pm.*; import android.graphics.*; import android.graphics.drawable.Drawable;
import android.net.Uri; import android.os.Bundle; import android.provider.*; import android.util.Base64; import android.view.WindowManager; import android.webkit.*;
import android.os.Build; import java.io.*; import org.json.*;
public class MainActivity extends Activity {
  WebView w;
  static final String FB = "https://www.facebook.com/profile.php?id=61596293715184";
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
    w = new WebView(this); w.getSettings().setJavaScriptEnabled(true); w.getSettings().setDomStorageEnabled(true);
    w.addJavascriptInterface(this, "Android");
    setContentView(w);
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2); w.loadUrl("file:///android_asset/index.html");
  }
  @Override protected void onActivityResult(int q, int r, Intent d) {
    if (q != 1 || r != RESULT_OK || d == null || d.getData() == null) return;
    try {
      BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true;
      BitmapFactory.decodeStream(getContentResolver().openInputStream(d.getData()), null, o);
      o.inSampleSize = 1; while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 1600) o.inSampleSize *= 2;
      o.inJustDecodeBounds = false;
      Bitmap m = BitmapFactory.decodeStream(getContentResolver().openInputStream(d.getData()), null, o);
      if (Build.VERSION.SDK_INT >= 24) {
        int t = new android.media.ExifInterface(getContentResolver().openInputStream(d.getData())).getAttributeInt("Orientation", 1);
        int deg = t == 3 ? 180 : t == 6 ? 90 : t == 8 ? 270 : 0;
        if (deg != 0) { Matrix x = new Matrix(); x.postRotate(deg); m = Bitmap.createBitmap(m, 0, 0, m.getWidth(), m.getHeight(), x, true); }
      }
      ByteArrayOutputStream out = new ByteArrayOutputStream(); m.compress(Bitmap.CompressFormat.JPEG, 85, out);
      saveWall("data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP));
      w.loadUrl("file:///android_asset/index.html");
    } catch (Exception e) { toast("Could not use this photo"); }
  }
  @JavascriptInterface public void pickWall() { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), 1); }
  @JavascriptInterface public void saveWall(String s) {
    try (FileOutputStream f = openFileOutput("wall.txt", MODE_PRIVATE)) { f.write(s.getBytes("UTF-8")); } catch (Exception e) { toast("Wallpaper not saved"); } }
  @JavascriptInterface public String loadWall() {
    try (DataInputStream f = new DataInputStream(openFileInput("wall.txt"))) {
      byte[] b = new byte[(int) getFileStreamPath("wall.txt").length()]; f.readFully(b); return new String(b, "UTF-8"); }
    catch (Exception e) { return ""; } }
  @JavascriptInterface public void web(String u) { go(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); }
  @JavascriptInterface public void panel() {
    try { Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(getSystemService("statusbar")); }
    catch (Exception e) { toast("Swipe down from the top of the screen"); } }
  void toast(String s) { runOnUiThread(() -> android.widget.Toast.makeText(this, s, 0).show()); }
  void showAd() {
    NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
    Notification.Builder b;
    if (Build.VERSION.SDK_INT >= 26) {
      nm.createNotificationChannel(new NotificationChannel("ad", "Simanta Digiworks", NotificationManager.IMPORTANCE_LOW));
      b = new Notification.Builder(this, "ad");
    } else b = new Notification.Builder(this).setPriority(Notification.PRIORITY_LOW);
    String text = "WhatsApp 97613975529 for custom launchers
" + FB;
    b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Simanta Kerung Digiworks").setContentText("WhatsApp 97613975529 for custom launchers")
     .setStyle(new Notification.BigTextStyle().bigText(text)).setOnlyAlertOnce(true).setOngoing(true)
     .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(Intent.ACTION_VIEW, Uri.parse(FB)), PendingIntent.FLAG_IMMUTABLE));
    nm.notify(1, b.build());
  }
  @Override protected void onResume() { super.onResume(); showAd(); }
  @Override public void onRequestPermissionsResult(int q, String[] p, int[] r) { showAd(); }
  @Override public void onBackPressed() { w.evaluateJavascript("back(false)", null); }
  @JavascriptInterface public int battery() {
    Intent i = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    return i == null ? 0 : i.getIntExtra("level", 0) * 100 / Math.max(1, i.getIntExtra("scale", 100));
  }
  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); w.evaluateJavascript("close()", null); }
  @JavascriptInterface public String apps() throws Exception {
    PackageManager pm = getPackageManager(); JSONArray list = new JSONArray();
    java.util.List<ResolveInfo> found = pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
    java.util.Collections.sort(found, new ResolveInfo.DisplayNameComparator(pm));
    for (ResolveInfo r : found) {
      if (r.activityInfo.packageName.equals(getPackageName())) continue;
      Drawable d = r.loadIcon(pm); Bitmap m = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
      d.setBounds(0, 0, 96, 96); d.draw(new Canvas(m));
      ByteArrayOutputStream o = new ByteArrayOutputStream(); m.compress(Bitmap.CompressFormat.PNG, 100, o);
      list.put(new JSONObject().put("n", r.loadLabel(pm).toString()).put("p", r.activityInfo.packageName).put("i", Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP)));
    }
    return list.toString();
  }
  @JavascriptInterface public void launch(String p) { go(getPackageManager().getLaunchIntentForPackage(p)); }
  @JavascriptInterface public void copy(String s) { ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("number", s)); }
  @JavascriptInterface public void open(String k) {
    String cat = k.equals("Calendar") ? Intent.CATEGORY_APP_CALENDAR : k.equals("Gallery") ? Intent.CATEGORY_APP_GALLERY : k.equals("Mail") ? Intent.CATEGORY_APP_EMAIL
      : k.equals("Maps") ? Intent.CATEGORY_APP_MAPS : k.equals("Music") ? Intent.CATEGORY_APP_MUSIC : k.equals("Browser") ? Intent.CATEGORY_APP_BROWSER : k.equals("Messages") ? Intent.CATEGORY_APP_MESSAGING : null;
    if (cat != null) go(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, cat));
    else if (k.equals("Phone")) go(new Intent(Intent.ACTION_DIAL));
    else if (k.equals("Camera")) go(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
    else if (k.equals("Video")) go(new Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA));
    else if (k.equals("Clock")) go(new Intent(AlarmClock.ACTION_SHOW_ALARMS));
    else if (k.equals("Vault")) go(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS));
    else go(new Intent(Settings.ACTION_SETTINGS));
  }
  void go(Intent i) { try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception e) { toast("No app found"); } }
}
