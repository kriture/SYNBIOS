package com.synbios.companion;

/** Main-thread utterance cursor. A stale engine event must never advance another queue. */
public final class Resonance {
    public static final class Piece {
        public final String id, text;
        Piece(String id,String text){this.id=id;this.text=text;}
    }
    private String owner="",source="",utterance="";
    private int offset,limit;
    private long serial;
    public boolean active(){return !utterance.isEmpty();}
    public boolean accepts(String who,String event){
        return active() && owner.equals(who) && utterance.equals(event);
    }
    public Piece begin(String who,String text,int max){
        clear();
        if(who==null||who.isEmpty()||text==null||text.trim().isEmpty()||max<2)
            throw new IllegalArgumentException("Speech input");
        owner=who;source=text;limit=Math.min(3500,max);return next();
    }
    public Piece advance(String who,String event){
        if(!accepts(who,event))return null;
        return next();
    }
    private Piece next(){
        if(offset==source.length()){clear();return null;}
        int end=offset+Math.min(limit,source.length()-offset);
        if(end<source.length()){
            int edge=offset+(end-offset)/2;
            for(int i=end;i>edge;i--){
                char c=source.charAt(i-1);
                if(Character.isWhitespace(c)||c=='.'||c=='!'||c=='?'){end=i;break;}
            }
            if(Character.isHighSurrogate(source.charAt(end-1)))end--;
        }
        Piece p=new Piece("synbios-"+(++serial),source.substring(offset,end));
        offset=end;utterance=p.id;return p;
    }
    public void clear(){owner="";source="";utterance="";offset=0;}
    public static float mouthAt(long now,long onset,int width){
        long t=now-onset;
        if(onset<0||t<0)return AvatarState.mouth(AvatarState.Mood.SPEAKING,now);
        long span=100+Math.min(12,Math.max(1,width))*24;
        if(t>=span)return 0.12f;
        return 0.15f+0.85f*(float)Math.sin(Math.PI*t/span);
    }
    public static boolean canAuto(boolean enabled,boolean grant,boolean foreground,boolean saved,boolean sameOwner){
        return enabled && grant && foreground && saved && sameOwner;
    }
}
