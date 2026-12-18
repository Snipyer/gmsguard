package local.gmsguard;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Single screen in Material Design 3 style, built from plain views (no libraries in this project). */
public class MainActivity extends Activity {
    private M3 c;
    private LinearLayout hero, checks;
    private TextView heroTitle, heroBody, heroIcon, lastCheck;

    @Override protected void onCreate(Bundle b) {
        if (Build.VERSION.SDK_INT >= 29) setTheme(android.R.style.Theme_DeviceDefault_DayNight);
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        c = new M3(this);
        getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
                | android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().setStatusBarColor(c.surface);
        getWindow().setNavigationBarColor(c.surface);
        if (!c.dark) getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | (Build.VERSION.SDK_INT >= 26 ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(24), dp(16), dp(24));
        root.setBackgroundColor(c.surface);

        // Large top app bar
        TextView title = text("GMS Guard", 32, c.onSurface);
        title.setPadding(dp(8), dp(24), dp(8), dp(4));
        root.addView(title);
        TextView sub = text("Keeps Google Play Services out of the HyperOS freezer, so notifications arrive while the phone is locked.", 14, c.onSurfaceVariant);
        sub.setPadding(dp(8), 0, dp(8), dp(20));
        root.addView(sub);

        // Status hero card
        hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.HORIZONTAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setPadding(dp(20), dp(20), dp(20), dp(20));
        heroIcon = circleIcon("", dp(48), 24);
        hero.addView(heroIcon);
        LinearLayout heroText = new LinearLayout(this);
        heroText.setOrientation(LinearLayout.VERTICAL);
        heroText.setPadding(dp(16), 0, 0, 0);
        heroTitle = text("", 22, c.onSurface);
        heroBody = text("", 14, c.onSurface);
        heroText.addView(heroTitle);
        heroText.addView(heroBody);
        hero.addView(heroText, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(hero, margins(0, 0, 0, dp(24)));

        // Section header + checks card
        TextView sec = text("Setup", 14, c.primary);
        sec.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        sec.setPadding(dp(8), 0, 0, dp(8));
        root.addView(sec);
        checks = new LinearLayout(this);
        checks.setOrientation(LinearLayout.VERTICAL);
        checks.setBackground(rounded(c.surfaceContainer, dp(16)));
        checks.setPadding(0, dp(8), 0, dp(8));
        root.addView(checks, margins(0, 0, 0, dp(12)));

        lastCheck = text("", 12, c.onSurfaceVariant);
        lastCheck.setPadding(dp(8), 0, dp(8), dp(24));
        root.addView(lastCheck);

        // Actions
        root.addView(filledButton("Open app info", this::openAppInfo), margins(0, 0, 0, dp(8)));
        LinearLayout tonalRow = new LinearLayout(this);
        tonalRow.setOrientation(LinearLayout.HORIZONTAL);
        tonalRow.addView(tonalButton("Settings access", this::openWriteSettings), weighted(0, dp(4)));
        tonalRow.addView(tonalButton("Autostart list", this::openAutostart), weighted(dp(4), 0));
        root.addView(tonalRow, margins(0, 0, 0, dp(8)));
        root.addView(textButton("Check again", this::refresh));

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(c.surface);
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
        Boolean write = Settings.System.canWrite(this);
        Boolean noRestrict = Guard.inNoRestrictList(this, getPackageName());
        Boolean autostart = Guard.autostartAllowed(this);
        Boolean gms = Guard.inNoRestrictList(this, Guard.GMS);

        checks.removeAllViews();
        item(write, "Modify system settings", "Lets GMS Guard write the exemption list");
        item(noRestrict, "Battery saver: No restrictions", "Stops HyperOS from freezing GMS Guard itself");
        item(autostart, "Autostart", "Re-arms GMS Guard after a reboot");
        item(gms, "Play Services protected", "Exempt from the freezer right now");

        boolean allOk = isTrue(write) && isTrue(noRestrict) && isTrue(gms) && autostart != Boolean.FALSE;
        hero.setBackground(rounded(allOk ? c.primaryContainer : c.errorContainer, dp(28)));
        int on = allOk ? c.onPrimaryContainer : c.onErrorContainer;
        heroTitle.setTextColor(on);
        heroBody.setTextColor(on);
        heroTitle.setText(allOk ? "Protected" : "Action needed");
        heroBody.setText(allOk ? "Play Services stays unfrozen and notifications arrive on time."
                : "Turn on the items marked below. Notifications may be delayed until then.");
        heroIcon.setText(allOk ? "✓" : "!");
        heroIcon.setTextColor(allOk ? c.onPrimary : c.onError);
        heroIcon.setBackground(oval(allOk ? c.primary : c.error));
        long readd = Guard.lastReadd(this);
        lastCheck.setText("Last check: " + when(System.currentTimeMillis()) + " · " + r
                + "\nLast re-added: " + (readd == 0 ? "never" : when(readd)));
    }

    private static boolean isTrue(Boolean b) { return b != null && b; }

    private String when(long t) {
        return android.text.format.DateUtils.formatDateTime(this, t,
                android.text.format.DateUtils.FORMAT_SHOW_DATE | android.text.format.DateUtils.FORMAT_SHOW_TIME
                        | android.text.format.DateUtils.FORMAT_SHOW_WEEKDAY | android.text.format.DateUtils.FORMAT_ABBREV_ALL);
    }

    /** MD3 list item: leading status icon, headline + supporting text. */
    private void item(Boolean ok, String headline, String supporting) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        TextView icon = circleIcon(ok == null ? "?" : ok ? "✓" : "✕", dp(40), 18);
        icon.setTextColor(ok == null ? c.onSurfaceVariant : ok ? c.onPrimaryContainer : c.onErrorContainer);
        icon.setBackground(oval(ok == null ? c.surfaceVariant : ok ? c.primaryContainer : c.errorContainer));
        row.addView(icon);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), 0, 0, 0);
        col.addView(text(headline, 16, c.onSurface));
        String sup = ok == null ? "Can't be read on this ROM" : ok ? supporting : "Off: " + lower(supporting);
        col.addView(text(sup, 14, ok != null && !ok ? c.error : c.onSurfaceVariant));
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        checks.addView(row);
    }

    private static String lower(String s) { return Character.toLowerCase(s.charAt(0)) + s.substring(1); }

    // ---- actions ----
    private void openAppInfo() {
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
    }
    private void openWriteSettings() {
        startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName())));
    }
    private void openAutostart() {
        try {
            startActivity(new Intent().setComponent(new ComponentName("com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity")));
        } catch (Exception e) {
            openAppInfo();
        }
    }

    // ---- MD3 building blocks ----
    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        return t;
    }

    private TextView circleIcon(String glyph, int size, int sp) {
        TextView t = text(glyph, sp, c.onSurface);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        return t;
    }

    private TextView button(String label, Runnable onClick, int bg, int fg) {
        TextView b = text(label, 14, fg);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(48));
        b.setPadding(dp(24), dp(10), dp(24), dp(10));
        GradientDrawable shape = rounded(bg, dp(24));
        GradientDrawable mask = rounded(Color.WHITE, dp(24));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf((fg & 0x00FFFFFF) | 0x1F000000), shape, mask));
        b.setClickable(true);
        b.setOnClickListener(v -> onClick.run());
        return b;
    }
    private TextView filledButton(String l, Runnable r) { return button(l, r, c.primary, c.onPrimary); }
    private TextView tonalButton(String l, Runnable r) { return button(l, r, c.secondaryContainer, c.onSecondaryContainer); }
    private TextView textButton(String l, Runnable r) { return button(l, r, Color.TRANSPARENT, c.primary); }

    private static GradientDrawable rounded(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        return g;
    }
    private static GradientDrawable oval(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }
    private LinearLayout.LayoutParams margins(int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(l, t, r, b);
        return p;
    }
    private LinearLayout.LayoutParams weighted(int l, int r) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.setMargins(l, 0, r, 0);
        return p;
    }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    /** MD3 colour roles: Material You dynamic colours on Android 12+, baseline MD3 palette otherwise. */
    static final class M3 {
        final boolean dark;
        int primary, onPrimary, primaryContainer, onPrimaryContainer, secondaryContainer, onSecondaryContainer,
            error, onError, errorContainer, onErrorContainer, surface, surfaceContainer, surfaceVariant,
            onSurface, onSurfaceVariant;

        M3(Activity a) {
            dark = (a.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                    == Configuration.UI_MODE_NIGHT_YES;
            if (dark) { error = 0xFFF2B8B5; onError = 0xFF601410; errorContainer = 0xFF8C1D18; onErrorContainer = 0xFFF9DEDC; }
            else { error = 0xFFB3261E; onError = 0xFFFFFFFF; errorContainer = 0xFFF9DEDC; onErrorContainer = 0xFF410E0B; }
            if (Build.VERSION.SDK_INT >= 31) {
                if (dark) {
                    primary = col(a, android.R.color.system_accent1_200); onPrimary = col(a, android.R.color.system_accent1_800);
                    primaryContainer = col(a, android.R.color.system_accent1_700); onPrimaryContainer = col(a, android.R.color.system_accent1_100);
                    secondaryContainer = col(a, android.R.color.system_accent2_700); onSecondaryContainer = col(a, android.R.color.system_accent2_100);
                    surface = col(a, android.R.color.system_neutral1_900); surfaceContainer = col(a, android.R.color.system_neutral1_800);
                    surfaceVariant = col(a, android.R.color.system_neutral2_700);
                    onSurface = col(a, android.R.color.system_neutral1_100); onSurfaceVariant = col(a, android.R.color.system_neutral2_200);
                } else {
                    primary = col(a, android.R.color.system_accent1_600); onPrimary = col(a, android.R.color.system_accent1_0);
                    primaryContainer = col(a, android.R.color.system_accent1_100); onPrimaryContainer = col(a, android.R.color.system_accent1_900);
                    secondaryContainer = col(a, android.R.color.system_accent2_100); onSecondaryContainer = col(a, android.R.color.system_accent2_900);
                    surface = col(a, android.R.color.system_neutral1_10); surfaceContainer = col(a, android.R.color.system_neutral1_50);
                    surfaceVariant = col(a, android.R.color.system_neutral2_100);
                    onSurface = col(a, android.R.color.system_neutral1_900); onSurfaceVariant = col(a, android.R.color.system_neutral2_700);
                }
            } else if (dark) {
                primary = 0xFFD0BCFF; onPrimary = 0xFF381E72; primaryContainer = 0xFF4F378B; onPrimaryContainer = 0xFFEADDFF;
                secondaryContainer = 0xFF4A4458; onSecondaryContainer = 0xFFE8DEF8;
                surface = 0xFF141218; surfaceContainer = 0xFF211F26; surfaceVariant = 0xFF49454F;
                onSurface = 0xFFE6E0E9; onSurfaceVariant = 0xFFCAC4D0;
            } else {
                primary = 0xFF6750A4; onPrimary = 0xFFFFFFFF; primaryContainer = 0xFFEADDFF; onPrimaryContainer = 0xFF21005D;
                secondaryContainer = 0xFFE8DEF8; onSecondaryContainer = 0xFF1D192B;
                surface = 0xFFFEF7FF; surfaceContainer = 0xFFF3EDF7; surfaceVariant = 0xFFE7E0EC;
                onSurface = 0xFF1D1B20; onSurfaceVariant = 0xFF49454F;
            }
        }

        private static int col(Activity a, int id) { return a.getColor(id); }
    }
}
