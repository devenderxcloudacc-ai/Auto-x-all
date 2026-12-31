package com.my.hotdot;
import android.app.*;
import android.content.*;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.*;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.view.*;
import java.util.*;
import java.util.concurrent.*;
public class DotService extends Service {
    final Handler handler = new Handler(Looper.getMainLooper());
    final ExecutorService worker = Executors.newSingleThreadExecutor();
    View dot;
    final Runnable dataCheck = new Runnable() {
        @Override public void run() {
            TelephonyManager t = getSystemService(TelephonyManager.class);
            if (!t.isDataEnabled()) worker.execute(() -> Shell.run("svc data enable"));
            handler.postDelayed(this, 60000);
        }
    };
    final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            int state = i.getIntExtra("wifi_state", 0);
            if (state == 13) hotspotOn();
            else if (state == 11) hotspotOff();
        }
    };
    @Override public void onCreate() {
        super.onCreate();
        NotificationManager n = getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel("s", "HotDot", NotificationManager.IMPORTANCE_MIN));
        startForeground(1, new Notification.Builder(this, "s")
                .setSmallIcon(android.R.drawable.presence_online)
                .setContentTitle("HotDot chal raha hai").build());
        IntentFilter f = new IntentFilter("android.net.wifi.WIFI_AP_STATE_CHANGED");
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, f, Context.RECEIVER_EXPORTED);
        else registerReceiver(receiver, f);
        worker.execute(() -> setIconHidden(true));
        handler.post(dataCheck);
    }
    void hotspotOn() {
        if (dot == null && Settings.canDrawOverlays(this)) {
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(0xFFFFFFFF);
            dot = new View(this);
            dot.setBackground(g);
            int size = (int) (8 * getResources().getDisplayMetrics().density);
            WindowManager.LayoutParams p = new WindowManager.LayoutParams(size, size,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            p.gravity = Gravity.TOP | Gravity.END;
            p.x = size * 14;
            p.y = (int) (size * 1.75);
            getSystemService(WindowManager.class).addView(dot, p);
        }
        NotificationManager n = getSystemService(NotificationManager.class);
        AudioManager a = getSystemService(AudioManager.class);
        SharedPreferences s = getSharedPreferences("s", 0);
        if (n.isNotificationPolicyAccessGranted() && !s.contains("old")) {
            s.edit().putInt("old", a.getRingerMode()).apply();
            a.setRingerMode(AudioManager.RINGER_MODE_SILENT);
        }
    }
    void hotspotOff() {
        if (dot != null) {
            getSystemService(WindowManager.class).removeView(dot);
            dot = null;
        }
        SharedPreferences s = getSharedPreferences("s", 0);
        if (s.contains("old")) {
            getSystemService(AudioManager.class).setRingerMode(s.getInt("old", AudioManager.RINGER_MODE_NORMAL));
            s.edit().remove("old").apply();
        }
    }
    void setIconHidden(boolean hide) {
        String old = Shell.run("settings get secure icon_blacklist");
        List<String> items = new ArrayList<>();
        for (String x : old.split(",")) if (!x.isEmpty() && !x.equals("null") && !x.equals("hotspot")) items.add(x);
        if (hide) items.add("hotspot");
        if (items.isEmpty()) Shell.run("settings delete secure icon_blacklist");
        else Shell.run("settings put secure icon_blacklist '" + String.join(",", items) + "'");
    }
    @Override public int onStartCommand(Intent i, int flags, int id) { return START_STICKY; }
    @Override public void onDestroy() {
        handler.removeCallbacks(dataCheck);
        unregisterReceiver(receiver);
        hotspotOff();
        worker.execute(() -> setIconHidden(false));
        worker.shutdown();
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent i) { return null; }
}
