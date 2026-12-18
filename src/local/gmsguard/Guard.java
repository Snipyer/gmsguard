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

    /** Returns a short status line. Adds GMS to the list if PowerKeeper dropped it. */
    static String apply(Context c) {
        try {
            String v = Settings.System.getString(c.getContentResolver(), KEY);
            if (v == null) v = "";
            for (String p : v.split(",")) if (p.trim().equals(GMS)) return "OK: already present";
            String nv = v.trim().isEmpty() ? GMS : v.trim() + ", " + GMS;
            boolean ok = Settings.System.putString(c.getContentResolver(), KEY, nv);
            String r = (ok ? "RE-ADDED: " : "WRITE FAILED: ") + nv;
            Log.i(TAG, r);
            return r;
        } catch (Throwable t) {
            Log.e(TAG, "apply failed", t);
            return "ERROR: " + t;
        }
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
