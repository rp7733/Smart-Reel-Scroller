package in.smartscroll.app;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.app.KeyguardManager;
import android.content.ComponentName;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import java.util.ArrayDeque;
import java.util.ArrayList;

public class ScrollService extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private LinearLayout overlay;
    private TextView status;
    private Button toggle;
    private final ReelDetector detector=new ReelDetector();
    private boolean awaitingNew=false;
    private String finishedKey="";
    private double finishedFraction=-1;
    private long settleUntil=0;
    private boolean sawAd=false;
    private final VisualProgress visual=new VisualProgress();
    private ReelDetector.Sample visualSample;
    private long visualAt=0, lastCapture=0, timerStart=0;
    private boolean captureBusy=false, allowAds=true;
    private int mode=0, seconds=30, generation=0;
    private void resetVisual(){visual.reset();visualSample=null;visualAt=0;generation++;}
    private void capture(long now) {
        if(android.os.Build.VERSION.SDK_INT<30||captureBusy||now-lastCapture<450)return;
        lastCapture=now;captureBusy=true;final int token=generation;
        try { takeScreenshot(android.view.Display.DEFAULT_DISPLAY,getMainExecutor(),new TakeScreenshotCallback(){
            @Override public void onSuccess(ScreenshotResult r){
                android.hardware.HardwareBuffer buffer=r.getHardwareBuffer();
                android.graphics.Bitmap hw=null,soft=null;
                try {
                    if(!running||sawAd||token!=generation)return;
                    hw=android.graphics.Bitmap.wrapHardwareBuffer(buffer,r.getColorSpace());
                    if(hw==null)return;
                    soft=hw.copy(android.graphics.Bitmap.Config.ARGB_8888,false);
                    if(soft==null)return;
                    int w=soft.getWidth(),h=soft.getHeight();
                    if(w>h)return;
                    // Read a scaled screen entirely in RAM; no file output.
                    int tw=Math.min(360,w),th=h;
                    android.graphics.Bitmap small=android.graphics.Bitmap.createScaledBitmap(soft,tw,th,false);
                    try {int[] pixels=new int[tw*th];small.getPixels(pixels,0,tw,0,0,tw,th);
                        long t=SystemClock.uptimeMillis();
                        visualSample=visual.observe(VisualProgress.find(pixels,tw,th,visual.preferredY()),t);visualAt=t;
                    } finally {if(small!=soft)small.recycle();}
                } catch(RuntimeException ignored){visualSample=null;}
                finally {if(soft!=null)soft.recycle();if(hw!=null)hw.recycle();buffer.close();captureBusy=false;}
            }
            @Override public void onFailure(int e){captureBusy=false;visualSample=null;}
        }); } catch(RuntimeException e){captureBusy=false;}
    }
    private boolean running = false, gestureBusy = false;
    private String target = "";
    private long lastScroll = 0, lastTap = 0;
    
    private final Runnable loop = new Runnable() { @Override public void run() { try { tick(); } catch (RuntimeException e) { pause("Paused • screen changed"); } finally { handler.postDelayed(this, 250); } } };
    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        if (overlay == null) showOverlay();
        handler.removeCallbacks(loop); handler.post(loop);
    }
    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    private void showOverlay() {
        overlay = new LinearLayout(this); overlay.setOrientation(LinearLayout.VERTICAL); overlay.setPadding(dp(7),dp(5),dp(7),dp(5));
        GradientDrawable bg = new GradientDrawable(); bg.setColor(0xe6203532); bg.setCornerRadius(dp(15)); overlay.setBackground(bg);
        status = new TextView(this); status.setTextColor(Color.WHITE); status.setTextSize(12); status.setText("Ready"); overlay.addView(status);
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); overlay.addView(row);
        toggle = new Button(this); toggle.setText("Start"); toggle.setTextSize(12); toggle.setAllCaps(false); row.addView(toggle); toggle.setOnClickListener(v -> { if (running) pause("Paused"); else start(); });
        Button next = new Button(this); next.setText("Next"); next.setAllCaps(false); next.setTextSize(12); row.addView(next); next.setOnClickListener(v -> manualNext());
        Button hide = new Button(this); hide.setText("×"); hide.setTextSize(14); hide.setMinWidth(dp(36)); hide.setMinimumWidth(dp(36)); row.addView(hide,new LinearLayout.LayoutParams(dp(40),dp(48))); hide.setOnClickListener(v -> { pause("Stopped"); disableSelf(); });
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP|Gravity.END; lp.y=dp(56); wm.addView(overlay,lp);
    }
    private void start() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) { status.setText("Open target app first"); return; }
        String p = AdRules.norm(root.getPackageName()); root.recycle();
        if (AdRules.blockedPackage(p)) { status.setText("Open a supported app"); return; }
        android.content.SharedPreferences prefs=getSharedPreferences("controls",MODE_PRIVATE);
        mode=prefs.getInt("mode",0);seconds=Math.max(1,Math.min(300,prefs.getInt("seconds",30)));allowAds=prefs.getBoolean("ads",true);
        timerStart=SystemClock.uptimeMillis();resetVisual();target=p; running=true; lastScroll=0; lastTap=0; detector.reset(); awaitingNew=false; sawAd=false; settleUntil=0; toggle.setText("Pause"); status.setText("Watching reel");
    }
    private void pause(String why) { running=false; target=""; resetVisual(); detector.reset(); awaitingNew=false; if(toggle!=null) toggle.setText("Start"); if(status!=null) status.setText(why); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        // The loop checks the active root before every action. No event data is stored.
    }
    @Override public void onInterrupt() { pause("Paused"); }
    @Override public void onDestroy() { running=false; handler.removeCallbacks(loop); if(overlay!=null && wm!=null) { try { wm.removeView(overlay); } catch(RuntimeException ignored) {} overlay=null; } super.onDestroy(); }
    private static class Node { AccessibilityNodeInfo n; String text, desc, id; Node(AccessibilityNodeInfo a) { n=a; text=AdRules.norm(a.getText()); desc=AdRules.norm(a.getContentDescription()); id=AdRules.norm(a.getViewIdResourceName()); } }
    private void tick() {
        if(!running || gestureBusy) return;
        KeyguardManager km=(KeyguardManager)getSystemService(KEYGUARD_SERVICE); if(km!=null && km.isKeyguardLocked()) { pause("Paused • locked"); return; }
        AccessibilityNodeInfo root=getRootInActiveWindow(); if(root==null) { status.setText("Waiting for screen"); return; }
        if(!target.equals(AdRules.norm(root.getPackageName()))) { root.recycle(); pause("Paused • app changed"); return; }
        ArrayList<Node> nodes=new ArrayList<>(); ArrayDeque<AccessibilityNodeInfo> queue=new ArrayDeque<>(); queue.add(root);
        boolean ad=false; boolean sponsored=false;
        try {
            int examined=0;
            while(!queue.isEmpty() && examined++<1600) {
                AccessibilityNodeInfo n=queue.removeFirst();
                Node item=new Node(n); nodes.add(item);
                if(n.isVisibleToUser() && (AdRules.marker(item.text)||AdRules.marker(item.desc)||AdRules.explicitSkip(item.text)||AdRules.explicitSkip(item.desc)||AdRules.adId(item.id)||AdRules.closeId(item.id))) ad=true;
                if(n.isVisibleToUser() && (AdRules.sponsored(item.text)||AdRules.sponsored(item.desc))) sponsored=true;
                for(int i=0;i<n.getChildCount();i++) { AccessibilityNodeInfo c=n.getChild(i); if(c!=null) queue.add(c); }
            }
            long now=SystemClock.uptimeMillis();
            if(ad) {
                if(!sawAd) {detector.reset();resetVisual();} sawAd=true; timerStart=now;
                status.setText("Ad • waiting for Skip/Close");
                if(!allowAds || now-lastTap<1600) return;
                Node best=null; int score=0;
                for(Node n:nodes) {
                    if(!n.n.isVisibleToUser()||!n.n.isEnabled()||AdRules.unsafe(n.text)||AdRules.unsafe(n.desc)) continue;
                    int rank=(AdRules.explicitSkip(n.text)||AdRules.explicitSkip(n.desc)||AdRules.closeId(n.id))?3:0;
                    // Generic controls require a nearby ad marker in the same compact subtree.
                    if(rank==0 && (AdRules.contextClose(n.text)||AdRules.contextClose(n.desc)) && nearbyAd(n.n)) rank=1;
                    if(rank>score && clickable(n.n)) { best=n; score=rank; }
                }
                if(best!=null && click(best.n)) { lastTap=now; lastScroll=now; status.setText("Ad • dismissal tapped"); }
                return;
            }
            if(sawAd) { sawAd=false; detector.reset(); resetVisual(); timerStart=now; settleUntil=now+750; }
            if(now<settleUntil || now-lastTap<750) return;
            boolean context=reelContext(nodes);
            if(!context) {resetVisual();detector.reset();timerStart=now;status.setText("Waiting for reel screen");return;}
            boolean paused=false;
            for(Node n:nodes)if(n.n.isVisibleToUser() && (n.text.matches("video paused|reel paused|playback paused|buffering video")||n.desc.matches("video paused|reel paused|playback paused|buffering video")))paused=true;
            if(paused){timerStart=now;resetVisual();detector.reset();status.setText("Playback paused • waiting");return;}
            ReelDetector.Sample sample=mode==1?null:readProgress(nodes);
            if(sample==null && mode!=1){capture(now);if(now-visualAt<1200)sample=visualSample;}
            if(allowAds && sponsored && !awaitingNew){advance(sample,now,"Sponsored reel • skipping");if(mode==1)awaitingNew=false;return;}
            if(mode==1 || (mode==2 && sample==null)){
                if(now-timerStart>=seconds*1000L){timerStart=now;advance(null,now,"Timer • next reel");awaitingNew=false;return;}
                status.setText("Timer • "+Math.max(0,(seconds*1000L-now+timerStart+999)/1000)+" sec");return;
            }
            if(sample!=null)timerStart=now;
            // Sponsored feed cards may be swiped only in a recognizable reel UI.
            
            if(awaitingNew) {
                // Require a new identity or a clear drop in progress before arming again.
                if(sample!=null && ((!sample.key.equals(finishedKey)) || sample.key.startsWith("visual:") || (sample.fraction>=0 && sample.fraction<.25))) {
                    awaitingNew=false; detector.reset();
                } else { status.setText("Waiting for next reel • Next if needed"); return; }
            }
            if(sample==null) { detector.reset(); status.setText("Progress hidden • use Next if needed"); return; }
            if((sample.key.startsWith("visual:") && sample.ended) || detector.observe(sample,now)) { advance(sample,now,"Reel complete • next"); return; }
            status.setText(sample.fraction>=0?(sample.key.startsWith("visual:")?"Line • ":"Playback • ")+Math.min(100,(int)(sample.fraction*100))+"%":"Watching reel");
        } finally { for(Node n:nodes) n.n.recycle(); while(!queue.isEmpty()) queue.removeFirst().recycle(); }
    }
    private boolean reelContext(ArrayList<Node> nodes) {
        for(Node n:nodes) if(n.n.isVisibleToUser() && (n.id.matches(".*(?:reel|shorts|short_video|video_player|video_seek|playback_progress|video_progress).*") || n.text.equals("reels") || n.desc.equals("reels") || n.text.equals("shorts") || n.desc.equals("shorts"))) return true;
        return false;
    }
    private ReelDetector.Sample readProgress(ArrayList<Node> nodes) {
        // Require a specifically named playback control, not download/loading/volume bars.
        if(!reelContext(nodes))return null;
        ReelDetector.Sample found=null;
        boolean ended=false;
        String identity="";
        for(Node n:nodes) {
            if(!n.n.isVisibleToUser())continue;
            if(n.id.matches(".*(?:reel_id|video_title|reel_title|short_title|reel_caption|video_caption)$")) identity += "|"+n.text+"|"+n.desc;
            if(n.text.matches("video ended|reel ended|playback ended|replay video") || n.desc.matches("video ended|reel ended|playback ended|replay video")) ended=true;
        }
        for(Node n:nodes) {
            if(!n.n.isVisibleToUser())continue;
            String label=n.text+" "+n.desc+" "+n.id;
            if(!label.matches(".*(?:playback|video|reel|shorts|seek_bar|seekbar|scrubber|elapsed_time|player_progress).*")) continue;
            if(label.matches(".*(?:volume|brightness|loading|download|buffer|upload).*"))continue;
            double f=ReelDetector.clockFraction(n.text); if(f<0)f=ReelDetector.clockFraction(n.desc);
            if(f<0) {
                AccessibilityNodeInfo.RangeInfo r=n.n.getRangeInfo();
                if(r!=null && r.getMax()>r.getMin() && (label.matches(".*(?:progress|seek|scrub|playback|timeline).*"))) f=(r.getCurrent()-r.getMin())/(double)(r.getMax()-r.getMin());
            }
            if(f>=0&&f<=1) {
                ReelDetector.Sample candidate=new ReelDetector.Sample("ui:"+n.id+identity,f,ended);
                if(found!=null && Math.abs(found.fraction-f)>.08) return null;
                found=candidate;
            }
        }
        if(found!=null)return found;
        if(!reelContext(nodes))return null;
        // Optional media session permission; use a single session belonging to the selected app only.
        try {
            MediaSessionManager manager=(MediaSessionManager)getSystemService(MEDIA_SESSION_SERVICE);
            MediaController active=null;
            for(MediaController c:manager.getActiveSessions(new ComponentName(this,PlaybackListener.class))) {
                if(!target.equals(c.getPackageName()))continue;
                if(active!=null)return null;
                active=c;
            }
            if(active==null)return null;
            MediaMetadata m=active.getMetadata(); PlaybackState p=active.getPlaybackState();
            if(m==null||p==null)return null;
            long duration=m.getLong(MediaMetadata.METADATA_KEY_DURATION), position=p.getPosition();
            if(duration<=0||position<0||position>duration)return null;
            if(p.getState()!=PlaybackState.STATE_PLAYING && p.getState()!=PlaybackState.STATE_PAUSED && p.getState()!=PlaybackState.STATE_STOPPED)return null;
            String key="media:"+active.getSessionToken().hashCode()+":"+m.getString(MediaMetadata.METADATA_KEY_MEDIA_ID)+":"+m.getString(MediaMetadata.METADATA_KEY_TITLE)+":"+duration+identity;
            // No wall-clock extrapolation: stale/buffering positions must not cause early scroll.
            return new ReelDetector.Sample(key,(double)position/duration,ended);
        } catch(SecurityException e) { return null; }
    }
    private void advance(ReelDetector.Sample sample,long now,String message) {
        awaitingNew=true; finishedKey=sample==null?"":sample.key; finishedFraction=sample==null?-1:sample.fraction;
        detector.reset(); resetVisual(); timerStart=now; settleUntil=now+1100; lastScroll=now; status.setText(message); swipe();
    }
    private void manualNext() {
        if(!running||gestureBusy)return;
        AccessibilityNodeInfo root=getRootInActiveWindow(); if(root==null)return;
        boolean same=target.equals(AdRules.norm(root.getPackageName()));root.recycle();
        if(!same){pause("Paused • app changed");return;}
        if(sawAd){status.setText("Ad • dismiss first");return;}
        awaitingNew=false; detector.reset(); resetVisual(); timerStart=SystemClock.uptimeMillis(); settleUntil=timerStart+1100; swipe();
    }
    private boolean nearbyAd(AccessibilityNodeInfo node) {
        AccessibilityNodeInfo parent=node.getParent();
        // At most two ancestor levels and 40 nodes per level; never search the entire app root.
        for(int level=0;level<2 && parent!=null;level++) {
            AccessibilityNodeInfo next=parent.getParent();
            if(next==null) { parent.recycle(); return false; }
            boolean result=containsMarker(parent); parent.recycle();
            if(result) { next.recycle(); return true; } parent=next;
        }
        if(parent!=null) parent.recycle(); return false;
    }
    private boolean containsMarker(AccessibilityNodeInfo parent) {
        ArrayDeque<AccessibilityNodeInfo> q=new ArrayDeque<>(); q.add(AccessibilityNodeInfo.obtain(parent)); boolean found=false; int count=0;
        while(!q.isEmpty() && count++<40) {
            AccessibilityNodeInfo n=q.removeFirst();
            if(n.isVisibleToUser() && (AdRules.marker(AdRules.norm(n.getText()))||AdRules.marker(AdRules.norm(n.getContentDescription()))||AdRules.adId(AdRules.norm(n.getViewIdResourceName())))) found=true;
            if(!found) for(int i=0;i<n.getChildCount();i++) { AccessibilityNodeInfo c=n.getChild(i); if(c!=null) q.add(c); }
            n.recycle(); if(found) break;
        }
        while(!q.isEmpty()) q.removeFirst().recycle(); return found;
    }
    private boolean clickable(AccessibilityNodeInfo node) { AccessibilityNodeInfo n=AccessibilityNodeInfo.obtain(node); for(int i=0;i<3 && n!=null;i++) { boolean c=n.isClickable()&&n.isEnabled(); AccessibilityNodeInfo next=c?null:n.getParent(); n.recycle(); if(c)return true; n=next; } if(n!=null)n.recycle(); return false; }
    private boolean click(AccessibilityNodeInfo node) { AccessibilityNodeInfo n=AccessibilityNodeInfo.obtain(node); for(int i=0;i<3 && n!=null;i++) { if(n.isClickable()&&n.isEnabled()) { boolean ok=n.performAction(AccessibilityNodeInfo.ACTION_CLICK); n.recycle(); return ok; } AccessibilityNodeInfo p=n.getParent(); n.recycle(); n=p; } if(n!=null)n.recycle(); return false; }
    private void swipe() {
        android.util.DisplayMetrics m=new android.util.DisplayMetrics(); wm.getDefaultDisplay().getRealMetrics(m);
        float x=m.widthPixels*0.50f, y1=m.heightPixels*0.77f, y2=m.heightPixels*0.24f;
        Path p=new Path(); p.moveTo(x,y1); p.lineTo(x,y2);
        GestureDescription g=new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,420)).build();
        gestureBusy=true;
        if(!dispatchGesture(g,new GestureResultCallback(){ @Override public void onCompleted(GestureDescription d){gestureBusy=false;} @Override public void onCancelled(GestureDescription d){gestureBusy=false;} },handler)) gestureBusy=false;
    }
}
