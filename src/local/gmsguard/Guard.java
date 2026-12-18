package local.gmsguard;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.net.Uri;
import android.provider.Settings;
import android.util.Log;

final class Guard {
    static final String TAG = "GmsGuard";
    static final String KEY = "MILLET_NO_RESTRICT_APP";
    static final String GMS = "com.google.android.gms";
    static final Uri URI = Settings.System.getUriFor(KEY);
    static final int JOB_TRIGGER = 1, JOB_PERIODIC = 2;

    static final String PREFS = "guard", LAST_CHECK = "last_check", LAST_RESULT = "last_result",
            LAST_READD = "last_readd";

    /** Returns a short status line. Adds GMS to the list if PowerKeeper dropped it. Records when it ran. */
    static String apply(Context c) {
        String r;
        boolean readded = false;
        try {
            String v = Settings.System.getString(c.getContentResolver(), KEY);
            if (v == null) v = "";
            boolean present = false;
            for (String p : v.split(",")) if (p.trim().equals(GMS)) present = true;
            if (present) {
                r = "Play Services already on the list";
            } else {
                String nv = v.trim().isEmpty() ? GMS : v.trim() + ", " + GMS;
                boolean ok = Settings.System.putString(c.getContentResolver(), KEY, nv);
                readded = ok;
                r = ok ? "Play Services re-added" : "Write failed";
                Log.i(TAG, (ok ? "RE-ADDED: " : "WRITE FAILED: ") + nv);
            }
        } catch (Throwable t) {
            Log.e(TAG, "apply failed", t);
            r = "Error: " + t.getClass().getSimpleName();
        }
        long now = System.currentTimeMillis();
        android.content.SharedPreferences.Editor e = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong(LAST_CHECK, now).putString(LAST_RESULT, r);
        if (readded) e.putLong(LAST_READD, now);
        e.apply();
        return r;
    }

    /** Time of the last re-add (by the background job or the app), or 0 if never. */
    static long lastReadd(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(LAST_READD, 0);
    }

    /** True if pkg is in MILLET_NO_RESTRICT_APP, i.e. PowerKeeper treats it as "No restrictions". */
    static boolean inNoRestrictList(Context c, String pkg) {
        String v = Settings.System.getString(c.getContentResolver(), KEY);
        if (v == null) return false;
        for (String p : v.split(",")) if (p.trim().equals(pkg)) return true;
        return false;
    }

    /** MIUI/HyperOS Autostart is app op 10008. Returns null if the op can't be read on this ROM. */
    static Boolean autostartAllowed(Context c) {
        try {
            android.app.AppOpsManager ops = c.getSystemService(android.app.AppOpsManager.class);
            java.lang.reflect.Method m = android.app.AppOpsManager.class.getMethod(
                    "checkOpNoThrow", int.class, int.class, String.class);
            int mode = (Integer) m.invoke(ops, 10008, android.os.Process.myUid(), c.getPackageName());
            return mode == android.app.AppOpsManager.MODE_ALLOWED;
        } catch (Throwable t) {
            Log.w(TAG, "autostart check failed", t);
            return null;
        }
    }

    static void schedule(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        ComponentName cn = new ComponentName(c, GuardJob.class);
        js.schedule(new JobInfo.Builder(JOB_TRIGGER, cn)
                .addTriggerContentUri(new JobInfo.TriggerContentUri(URI, 0))
                .setTriggerContentUpdateDelay(500)
                .setTriggerContentMaxDelay(2000)
                .build());
        js.schedule(new JobInfo.Builder(JOB_PERIODIC, cn)
                .setPeriodic(15 * 60 * 1000L)
                .setPersisted(true)
                .build());
    }
}
