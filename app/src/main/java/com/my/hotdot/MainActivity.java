package com.my.hotdot;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import rikka.shizuku.Shizuku;
public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(48, 160, 48, 48);
        add(l, "1. Permission do", () -> {
            if (!Shizuku.pingBinder()) { toast("Pehle Shizuku start karo"); return; }
            if (!Shell.ready()) { Shizuku.requestPermission(1); return; }
            new Thread(() -> {
                String p = getPackageName();
                Shell.run("appops set " + p + " SYSTEM_ALERT_WINDOW allow");
                Shell.run("cmd notification allow_dnd " + p);
                runOnUiThread(() -> toast("Permission ho gayi"));
            }).start();
        });
        add(l, "2. Start", () -> {
            if (!Shell.ready()) { toast("Pehle permission do"); return; }
            startForegroundService(new Intent(this, DotService.class));
        });
        add(l, "Stop / Pause", () -> stopService(new Intent(this, DotService.class)));
        setContentView(l);
        requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2);
    }
    void add(LinearLayout l, String text, Runnable action) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setOnClickListener(v -> action.run());
        l.addView(btn);
    }
    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
