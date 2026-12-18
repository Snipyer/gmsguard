package local.gmsguard;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int OK = 0xFF2E9E5B, BAD = 0xFFD93025, UNKNOWN = 0xFF9AA0A6;
    private LinearLayout checks;
    private TextView lastCheck;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(24), dp(24), dp(24));

        TextView intro = text("Keeps " + Guard.GMS + " in " + Guard.KEY
                + " so HyperOS doesn't freeze Play Services and delay notifications.", 14);
        intro.setPadding(0, dp(6), 0, dp(20));
        root.addView(intro);

        checks = new LinearLayout(this);
        checks.setOrientation(LinearLayout.VERTICAL);
        root.addView(checks);

        lastCheck = text("", 13);
        lastCheck.setPadding(0, dp(16), 0, dp(20));
        root.addView(lastCheck);

        root.addView(button("Open app info (Battery saver, Autostart)", () -> startActivity(
                new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())))));
        root.addView(button("Open Modify system settings", () -> startActivity(
                new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName())))));
        root.addView(button("Open Autostart list", this::openAutostart));
        root.addView(button("Check again", this::refresh));

        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        setContentView(sv);
    }

    @Override protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        String r = Guard.apply(this);
        Guard.schedule(this);
        checks.removeAllViews();
        row(Settings.System.canWrite(this), "Modify system settings",
                "Needed to write the list.");
        row(Guard.inNoRestrictList(this, getPackageName()), "Battery saver: No restrictions",
                "Keeps GMS Guard itself from being frozen, so it can react.");
        row(Guard.autostartAllowed(this), "Autostart",
                "Lets GMS Guard re-arm itself after a reboot.");
        row(Guard.inNoRestrictList(this, Guard.GMS), "Play Services protected",
                Guard.GMS + " is in " + Guard.KEY + ".");
        lastCheck.setText("Last check: " + r);
    }

    private void row(Boolean ok, String label, String hint) {
        LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setPadding(0, dp(8), 0, dp(8));
        TextView mark = text(ok == null ? "?" : ok ? "✓" : "✗", 20);
        mark.setTextColor(ok == null ? UNKNOWN : ok ? OK : BAD);
        mark.setGravity(Gravity.CENTER);
        mark.setMinWidth(dp(32));
        line.addView(mark);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(8), 0, 0, 0);
        TextView l = text(label + (ok == null ? " (can't read on this ROM)" : ok ? "" : ": off"), 16);
        col.addView(l);
        TextView h = text(hint, 13);
        h.setAlpha(0.7f);
        col.addView(h);
        line.addView(col);
        checks.addView(line);
    }

    private void openAutostart() {
        Intent i = new Intent().setComponent(new ComponentName("com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity"));
        try {
            startActivity(i);
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
        }
    }

    private TextView text(String s, int sp) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        return t;
    }

    private Button button(String label, Runnable onClick) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setOnClickListener(v -> onClick.run());
        return b;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
