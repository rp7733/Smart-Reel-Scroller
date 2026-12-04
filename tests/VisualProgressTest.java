package in.smartscroll.overlay;
import java.util.Arrays;
public class VisualProgressTest {
 static VisualProgress.Line frame(double fraction,int preferred){int w=300,h=600,y=510;int[] p=new int[w*h];Arrays.fill(p,0xff202020);for(int x=0;x<w;x++)p[y*w+x]=x<w*fraction?0xffeeeeee:0xff696969;return VisualProgress.find(p,w,h,preferred);}
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){VisualProgress v=new VisualProgress();check(frame(.3,-1)!=null);check(frame(1,-1)==null);check(v.observe(frame(.2,-1),100)==null);check(v.observe(frame(.4,v.preferredY()),600)==null);check(v.observe(frame(.6,v.preferredY()),1100)==null);ReelDetector.Sample s=v.observe(frame(.8,v.preferredY()),1600);check(s!=null&&!s.ended);s=v.observe(frame(1,v.preferredY()),2100);check(s!=null&&s.ended);v.reset();for(int i=0;i<10;i++)check(v.observe(frame(.4,v.preferredY()),100+i*500)==null);System.out.println("17 visual checks passed");}
}
