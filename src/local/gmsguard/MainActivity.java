package local.gmsguard;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String r = Guard.apply(this);
        Guard.schedule(this);
        TextView t = new TextView(this);
        t.setPadding(48, 96, 48, 48);
        t.setTextSize(16);
        t.setText("GMS Guard is armed.\n\nIt re-adds " + Guard.GMS + " to " + Guard.KEY
                + " whenever PowerKeeper rewrites it, and every 15 minutes as a backup.\n\nLast check: " + r);
        setContentView(t);
    }
}
