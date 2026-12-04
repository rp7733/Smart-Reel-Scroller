package in.smartscroll.app;
public class ReelDetectorTest {
    static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    static ReelDetector.Sample s(String key,double f){return new ReelDetector.Sample(key,f,false);}
    public static void main(String[] args){
        ReelDetector d=new ReelDetector();
        check(!d.observe(s("a",.1),100),"initial");
        check(!d.observe(s("a",.5),350),"mid reel");
        check(!d.observe(s("a",.5),600),"paused");
        check(!d.observe(s("a",.95),850),"not finished");
        check(d.observe(s("a",1),1100),"actual end");
        check(!d.observe(s("a",1),1350),"no duplicate");
        d.reset();d.observe(s("a",.5),100);d.observe(s("a",.97),350);
        check(d.observe(s("a",.03),600),"loop boundary");
        d.reset();d.observe(s("a",.3),100);d.observe(s("a",.5),350);
        check(!d.observe(s("a",.01),600),"early reset not end");
        d.reset();d.observe(s("a",.8),100);d.observe(s("a",.95),350);
        check(!d.observe(s("b",.01),600),"new identity not end");
        d.reset();d.observe(s("a",.8),100);d.observe(s("a",.98),350);
        check(!d.observe(s("a",.01),4000),"stale gap");
        d.reset(); check(!d.observe(s("a",1),100),"initial stale end");
        check(ReelDetector.clockFraction("0:15 / 0:30")==.5,"clock parser");
        check(ReelDetector.clockFraction("0:35 / 0:30")==-1,"invalid duration");
        check(AdRules.explicitSkip("skip ad") && !AdRules.explicitSkip("install"),"ad controls");
        check(AdRules.sponsored("sponsored") && !AdRules.sponsored("not sponsored"),"sponsored labels");
        System.out.println("14 checks passed");
    }
}
