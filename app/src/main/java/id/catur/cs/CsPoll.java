package id.catur.cs;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

// Tiap ~15 menit cek chat user yang belum dibaca.
public class CsPoll extends BroadcastReceiver {
    static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = PendingIntent.getBroadcast(c, 1, new Intent(c, CsPoll.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 15 * 60 * 1000L, AlarmManager.INTERVAL_FIFTEEN_MINUTES, pi);
    }

    @Override
    public void onReceive(Context c, Intent i) {
        final PendingResult pr = goAsync();
        final Context app = c.getApplicationContext();
        new Thread(() -> {
            try { poll(app); } catch (Exception e) { }
            finally { pr.finish(); }
        }).start();
    }

    static void poll(Context app) throws Exception {
        SharedPreferences sp = app.getSharedPreferences("cs", Context.MODE_PRIVATE);
        String key = sp.getString("key", "");
        if (key.isEmpty()) return;
        HttpURLConnection c = (HttpURLConnection) new URL(MainActivity.BASE + "/api/admin/cs").openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        c.setRequestProperty("x-cs-key", key);
        if (c.getResponseCode() != 200) return;
        BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String ln;
        while ((ln = br.readLine()) != null) sb.append(ln);
        br.close();
        JSONArray t = new JSONObject(sb.toString()).optJSONArray("threads");
        if (t == null) return;
        long last = sp.getLong("last", 0), max = last;
        int n = 0;
        for (int k = 0; k < t.length(); k++) {
            JSONObject o = t.getJSONObject(k);
            long upd = o.optLong("upd", 0);
            if (o.optInt("ua", 0) > 0 && upd > last) { n++; if (upd > max) max = upd; }
        }
        if (n == 0) return;
        sp.edit().putLong("last", max).apply();
        NotificationManager nm = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(new NotificationChannel("cs", "Pesan CS", NotificationManager.IMPORTANCE_HIGH));
        PendingIntent pi = PendingIntent.getActivity(app, 0, new Intent(app, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(app, "cs") : new Notification.Builder(app);
        b.setSmallIcon(R.drawable.ic_notif).setContentTitle("Catur CS").setContentText(n + " user menunggu balasan").setContentIntent(pi).setAutoCancel(true);
        nm.notify(1, b.build());
    }
}
