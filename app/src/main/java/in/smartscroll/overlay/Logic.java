package in.smartscroll.overlay;
final class Logic {
 long remaining; double last=-1; int rises=0;
 void reset(int seconds){remaining=seconds*1000L; resetLine();}
 void resetLine(){last=-1;rises=0;}
 boolean timer(long delta){remaining=Math.max(0,remaining-Math.max(0,delta));return remaining==0;}
 boolean line(double f){if(f<0||f>1)return false; boolean loop=last>=.85&&f<=.20&&rises>=2; if(f>last+.005&&last>=0)rises++;else if(f<last-.15&&!loop)rises=0;last=f;return loop||(f>=.995&&rises>=2);}
}
