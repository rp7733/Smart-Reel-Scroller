package in.smartscroll.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.provider.Settings;
import android.widget.*;
import android.view.Gravity;
import android.graphics.Color;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(24),dp(40),dp(24),dp(24));
        panel.setBackgroundColor(Color.rgb(245,248,247));
        ScrollView sv = new ScrollView(this); sv.setFillViewport(true); sv.addView(panel); setContentView(sv);
        TextView title = new TextView(this); title.setText("Smart Auto Scroller"); title.setTextSize(30); title.setTextColor(0xff123d34); panel.addView(title);
        TextView sub = new TextView(this); sub.setText("Watch each reel until completion. Skip recognized ads. No fixed scroll timer."); sub.setTextSize(17); sub.setPadding(0,dp(12),0,dp(22)); panel.addView(sub);
        TextView privacy = new TextView(this); privacy.setText("Permission disclosure\n\nAccessibility access reads visible UI labels and allows screen gestures. This app processes them on-device, does not save screen contents, and has no internet permission. Automation runs only after you tap Start over your chosen app. Do not use it on payment or sensitive screens."); privacy.setTextSize(16); panel.addView(privacy);
        Button enable = new Button(this); enable.setText("Open accessibility settings"); panel.addView(enable); enable.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        Button media = new Button(this); media.setText("Optional: enable playback access"); panel.addView(media); media.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        TextView help = new TextView(this); help.setText("1. Enable Smart Auto Scroller in Accessibility.\n\n2. Open the app you want to scroll.\n\n3. Tap Start on the floating control.\n\n4. Wait for detected reel completion. Next is manual override.\n\n5. Tap Pause anytime. Switching apps pauses automatically.\n\nHidden reel progress and unlabeled ads may need manual intervention. Optional notification access is used only to read media session progress; notifications are not read or saved. No generic Play or X is tapped unless an ad context is recognized."); help.setTextSize(16); help.setPadding(0,dp(20),0,0); panel.addView(help);
    }
    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
}
