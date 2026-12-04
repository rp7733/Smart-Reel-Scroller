package in.smartscroll.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.widget.*;
import android.graphics.Color;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        SharedPreferences prefs=getSharedPreferences("controls",MODE_PRIVATE);
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(22),dp(45),dp(22),dp(24));panel.setBackgroundColor(0xfff5f8f7);
        ScrollView sv=new ScrollView(this);sv.setFillViewport(true);sv.addView(panel);setContentView(sv);
        TextView title=new TextView(this);title.setText("Smart Reel Scroller V3");title.setTextSize(28);title.setTextColor(0xff123d34);panel.addView(title);
        label(panel,"Choose scroll mode (applies on next Start)");
        RadioGroup modes=new RadioGroup(this);modes.setOrientation(RadioGroup.VERTICAL);
        String[] names={"Smart — playback + visible progress line","Fixed timer — manual interval","Smart + timer fallback"};
        for(int i=0;i<names.length;i++){RadioButton b=new RadioButton(this);b.setId(100+i);b.setText(names[i]);modes.addView(b);}panel.addView(modes);modes.check(100+Math.max(0,Math.min(2,prefs.getInt("mode",0))));
        modes.setOnCheckedChangeListener((g,id)->prefs.edit().putInt("mode",id-100).apply());
        TextView value=label(panel,"Timer: "+prefs.getInt("seconds",30)+" sec");
        SeekBar timer=new SeekBar(this);timer.setMax(299);timer.setProgress(prefs.getInt("seconds",30)-1);panel.addView(timer);
        timer.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){value.setText("Timer: "+(p+1)+" sec");prefs.edit().putInt("seconds",p+1).apply();} public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}});
        Switch ad=new Switch(this);ad.setText("Automatically dismiss recognized video ads");ad.setChecked(prefs.getBoolean("ads",true));panel.addView(ad);ad.setOnCheckedChangeListener((b,c)->prefs.edit().putBoolean("ads",c).apply());
        label(panel,"Permissions & launch");
        Button enable=new Button(this);enable.setText("Enable accessibility / floating controls");panel.addView(enable);enable.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        Button media=new Button(this);media.setText("Optional playback access");panel.addView(media);media.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        label(panel,"Open your reel app, then tap Start on the floating controller. Status shows detected progress or timer. Pause and Next are available. Switching apps pauses automation.");
        label(panel,"Smart mode will not use a timer. Visual detection is experimental: Android 11+, visible bright progress line, compatible screen only. Hidden or protected controls may require manual action. Timer modes can skip a reel early.");
        label(panel,"Privacy: visible screen images are processed in memory only, never saved or sent. Accessibility can read UI and perform gestures. This app has no internet permission. Use only for personal viewing; never to generate ad impressions or revenue.");
    }
    TextView label(LinearLayout p,String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(15);t.setPadding(0,dp(12),0,dp(8));p.addView(t);return t;}
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
