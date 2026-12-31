package com.my.hotdot;
import java.io.*;
import java.lang.reflect.Method;
import android.content.pm.PackageManager;
import rikka.shizuku.Shizuku;
public class Shell {
    static boolean ready() {
        return Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
    }
    static String run(String cmd) {
        if (!ready()) return "";
        try {
            Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
            m.setAccessible(true);
            Process p = (Process) m.invoke(null, new String[]{"sh", "-c", cmd}, null, null);
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line = r.readLine();
            p.waitFor();
            return line == null ? "" : line.trim();
        } catch (Exception e) { return ""; }
    }
}
