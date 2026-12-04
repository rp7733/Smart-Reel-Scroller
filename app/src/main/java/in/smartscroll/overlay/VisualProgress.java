package in.smartscroll.overlay;

/** Conservative detector for a thin, bright played segment and darker remaining track. */
final class VisualProgress {
    static final class Line {
        final int y; final double fraction; final double score;
        Line(int y,double fraction,double score){this.y=y;this.fraction=fraction;this.score=score;}
    }
    static Line find(int[] px,int w,int h,int preferredY) {
        if(w<100||h<100||px.length<w*h)return null;
        Line best=null;
        int left=w/50,right=w-left, n=right-left;
        for(int y=(int)(h*.66);y<(int)(h*.965)-3;y++) {
            if(preferredY>=0 && Math.abs(y-preferredY)>3)continue;
            int bright=0, dark=0, edge=0, errors=0; boolean tail=false;
            for(int x=left;x<right;x++) {
                int v=lum(px[y*w+x]);
                int above=lum(px[(y-3)*w+x]),below=lum(px[(y+3)*w+x]);
                boolean played=v>=165 && v-Math.max(above,below)>=22;
                if(!tail && played)bright++;
                else if(!tail && x-left-bright<3 && !played) { // permit tiny interruptions
                    int q=Math.min(right-1,x+3);
                    if(lum(px[y*w+q])<165)tail=true;
                } else tail=true;
                if(tail) {
                    if(played)errors++;
                    else if(v>=20 && v<=185)dark++;
                }
                if(v-Math.max(above,below)>=8)edge++;
            }
            double f=bright/(double)n;
            if((preferredY<0 && f>=.985)||f<.025||errors>n*.045||edge<n*.55|| (f<.94 && dark<(n-bright)*.70))continue;
            double score=edge/(double)n-errors/(double)n;
            if(best==null||score>best.score)best=new Line(y,f>=.985?1:f,score);
        }
        return best;
    }
    static int lum(int c){return (77*((c>>16)&255)+150*((c>>8)&255)+29*(c&255))>>8;}
    private int y=-1, rises=0; private double last=-1; private long at=0;
    int preferredY(){return y;}
    void reset(){y=-1;rises=0;last=-1;at=0;}
    /** Reject static dividers, sudden jumps and unrelated rows. */
    ReelDetector.Sample observe(Line l,long now){
        if(l==null){if(now-at>1700)reset();return null;}
        if(y<0||Math.abs(l.y-y)>3||now-at>2200){reset();y=l.y;last=l.fraction;at=now;return null;}
        double delta=l.fraction-last;
        boolean loop=last>=.92&&l.fraction<=.13&&rises>=3;
        if(delta>.35|| (delta<-.13&&!loop)){rises=0;}
        else if(delta>.004)rises++;
        boolean complete=rises>=3&&(loop||l.fraction>=1);
        last=l.fraction;at=now;
        if(rises<3)return null;
        return new ReelDetector.Sample("visual:"+y,l.fraction,complete);
    }
}
