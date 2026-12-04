package in.smartscroll.overlay;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pure Java state machine; never advances on a fixed dwell timer. */
final class ReelDetector {
    static final Pattern CLOCK = Pattern.compile("(\\d{1,3}:\\d{2}(?::\\d{2})?)\\s*(?:/| of | out of )\\s*(\\d{1,3}:\\d{2}(?::\\d{2})?)");
    static final class Sample {
        final String key; final double fraction; final boolean ended;
        Sample(String key, double fraction, boolean ended) { this.key=key; this.fraction=fraction; this.ended=ended; }
    }
    private String key=""; private double previous=-1; private long previousAt=0; private boolean progressed=false, fired=false;
    void reset() { key=""; previous=-1; previousAt=0; progressed=false; fired=false; }
    boolean observe(Sample s,long now) {
        if(s==null) { reset(); return false; }
        if(!s.key.equals(key) || (previousAt!=0 && now-previousAt>1800)) { reset(); key=s.key; }
        if(fired) return false;
        double f=s.fraction;
        boolean valid=Double.isFinite(f)&&f>=0&&f<=1;
        boolean loop=valid && previous>=.94 && f<=.12 && now-previousAt<=1800 && progressed;
        boolean atEnd=valid && f>=.99999 && progressed;
        boolean explicit=s.ended && progressed;
        if(valid && previous>=0 && f>previous+.0001) progressed=true;
        // A seek backward well before the end is not a completion.
        if(valid && previous>=0 && f<previous-.15 && !loop) progressed=false;
        if(valid) previous=f;
        previousAt=now;
        if(loop||atEnd||explicit) { fired=true; return true; }
        return false;
    }
    static double clockFraction(String s) {
        Matcher m=CLOCK.matcher(s); if(!m.matches())return -1;
        long pos=seconds(m.group(1)), duration=seconds(m.group(2));
        return pos>=0 && duration>0 && pos<=duration ? (double)pos/duration : -1;
    }
    static long seconds(String s) {
        String[] parts=s.split(":"); long out=0;
        try { for(int i=0;i<parts.length;i++) { long n=Long.parseLong(parts[i]); if(i>0 && n>=60)return -1; out=60*out+n; } } catch(NumberFormatException e){return -1;}
        return out;
    }
}
