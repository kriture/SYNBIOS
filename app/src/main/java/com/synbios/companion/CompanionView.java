package com.synbios.companion;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.text.TextPaint;
import android.view.View;

/** Low-poly face with depth-projected vertices, an orbit and a roaming familiar. */
public final class CompanionView extends View {
 private final TextPaint p=new TextPaint(Paint.ANTI_ALIAS_FLAG);
 private final Path shape=new Path(), crop=new Path();
 private final Paint mist=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final RectF area=new RectF();
 private final AvatarState state=new AvatarState();
 private String name="SYNBIOS", familiar="Nyx", expression="Listening";
 private long rangeAt=-1, rewardAt=-10000;
 private int rangeWidth,accent=0xffb599ff,scene,growth;
 private boolean enabled,showResidents,depthEnabled;
 private Embodiment3D depthScene;
 private AvatarAssets.Pair models;
 private Bitmap depthBitmap;
 private final Paint depthPaint=new Paint(Paint.FILTER_BITMAP_FLAG);
 private float targetX,targetY;
 private long attendedAt=-10000;
 public void residents(boolean visible){showResidents=visible;invalidate();}
 // Observe the pointer for gaze only. View retains accessible click and scroll handling.
 @Override public boolean dispatchTouchEvent(android.view.MotionEvent event){
  if(enabled&&(event.getActionMasked()==android.view.MotionEvent.ACTION_DOWN||event.getActionMasked()==android.view.MotionEvent.ACTION_MOVE)){
   targetX=Math.max(-1f,Math.min(1f,event.getX()/Math.max(1,getWidth())*2-1));
   targetY=Math.max(-1f,Math.min(1f,event.getY()/Math.max(1,getHeight())*2-1));
   attendedAt=SystemClock.uptimeMillis();invalidate();
  }
  return super.dispatchTouchEvent(event);
 }
 private static final float[][] VERTICES={
  {0,-1.05f,.18f},{-.67f,-.71f,.04f},{.67f,-.71f,.04f},{-.88f,-.12f,.02f},{.88f,-.12f,.02f},
  {-.68f,.53f,.05f},{.68f,.53f,.05f},{0,.97f,.19f},{0,-.28f,.88f},{-.46f,-.37f,.72f},
  {.46f,-.37f,.72f},{-.43f,.3f,.73f},{.43f,.3f,.73f},{0,.55f,.84f},{0,.1f,1.0f}
 };
 private static final int[][] TRIANGLES={
  {0,1,9,63},{0,2,10,43},{0,9,8,39},{0,8,10,25},{1,3,9,41},{2,10,4,31},
  {3,5,11,39},{4,12,6,25},{5,7,11,24},{6,12,7,15},{7,11,13,36},{7,13,12,21},
  {3,11,9,18},{4,10,12,12},{8,9,14,11},{8,14,10,9},{9,11,14,7},{10,14,12,5},
  {11,13,14,18},{12,14,13,12}
 };
 private final float[] xx=new float[VERTICES.length],yy=new float[VERTICES.length];
 private final int[] shades=new int[TRIANGLES.length];
 private final int[] starColours=new int[3];
 private final String[] moods={"At rest","Thinking","Listening","Speaking","Happy","Concerned"};
 public CompanionView(Context c){super(c);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);setClickable(true);}
 @Override public boolean performClick(){return super.performClick();}
 public void mood(AvatarState.Mood m){state.set(m);expression=moods[m.ordinal()];rangeAt=-1;invalidate();}
 public void speechRange(int width){
  if(state.get()!=AvatarState.Mood.SPEAKING)return;
  rangeWidth=width;rangeAt=SystemClock.uptimeMillis();invalidate();
 }
 public void celebrate(){rewardAt=SystemClock.uptimeMillis();invalidate();}
 public void configure(String n,String f,int colour,int place,int changes,boolean allowed,boolean depth){
  name=n;familiar=f;accent=colour;scene=place;growth=Habitat.stage(changes);enabled=allowed;depthEnabled=allowed&&depth;
  if(!depthEnabled){depthScene=null;depthBitmap=null;models=null;}
  expression=moods[state.get().ordinal()];
  setContentDescription(allowed?n+" and "+f+(depthEnabled?". 3D embodiment.":".")+" Tap to play together.":"Avatar is off. Enable in Genesis permissions.");
  for(int i=0;i<shades.length;i++)shades[i]=mix(0xff090f20,accent,TRIANGLES[i][3]/100f);
  starColours[0]=accent;starColours[1]=0xff86f7ff;starColours[2]=0xfffff4ff;
  lighting();invalidate();
 }
 public void assets(AvatarAssets.Pair pair){
  models=depthEnabled?pair:null;
  if(depthScene!=null)depthScene.assets(models);
  invalidate();
 }
 private static int mix(int a,int b,float weight){
  return Color.rgb((int)(Color.red(a)*(1-weight)+Color.red(b)*weight),
      (int)(Color.green(a)*(1-weight)+Color.green(b)*weight),(int)(Color.blue(a)*(1-weight)+Color.blue(b)*weight));
 }
 private void lighting(){
  int w=getWidth(),h=getHeight();if(w==0||h==0)return;
  area.set(0,0,w,h);crop.reset();crop.addRoundRect(area,h*.11f,h*.11f,Path.Direction.CW);
  mist.setShader(new RadialGradient(.49f*w,.44f*h,.63f*w,mix(0xff0c1030,accent,.34f),0xff10162a,Shader.TileMode.CLAMP));
 }
 @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){lighting();}
 private void fill(int colour){p.setColor(colour);p.setStyle(Paint.Style.FILL);}
 private void stroke(int colour,float width){p.setColor(colour);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);}
 private void circle(Canvas c,float x,float y,float r,int colour){fill(colour);c.drawCircle(x,y,r,p);}
 private void oval(Canvas c,float x,float y,float w,float h,int colour){fill(colour);c.drawOval(x-w,y-h,x+w,y+h,p);}
 private void tri(Canvas c,float x,float y,float x2,float y2,float x3,float y3,int colour){
  shape.reset();shape.moveTo(x,y);shape.lineTo(x2,y2);shape.lineTo(x3,y3);shape.close();fill(colour);c.drawPath(shape,p);
 }
 private void label(Canvas c,String value,float x,float y,float size,int colour,float limit){
  fill(colour);p.setTextSize(size);p.setTextAlign(Paint.Align.CENTER);
  int end=p.breakText(value,true,limit,null);if(end<value.length()&&end>0&&Character.isHighSurrogate(value.charAt(end-1)))end--;
  c.drawText(value,0,end,x,y,p);
 }
 private void face(Canvas c,long t,float r,float x,float y,float bounce){
  float focus=AvatarState.attention(t,attendedAt);
  float sin=(float)Math.sin(t/1650.0)*.18f*(1-focus)+targetX*.32f*focus,cos=(float)Math.sqrt(1-sin*sin);
  float pitch=(float)Math.sin(t/1150.0)*.065f-targetY*.16f*focus;
  for(int i=0;i<VERTICES.length;i++){
   float[] a=VERTICES[i];float z=a[2]*cos-a[0]*sin,scale=r*4/(4.4f-z);
   xx[i]=x+(a[0]*cos+a[2]*sin)*scale;yy[i]=y+(a[1]-pitch*z)*scale;
  }
  for(int i=0;i<TRIANGLES.length;i++){
   int[] f=TRIANGLES[i];tri(c,xx[f[0]],yy[f[0]],xx[f[1]],yy[f[1]],xx[f[2]],yy[f[2]],shades[i]);
   stroke(0x18e7f3ff,r*.009f);c.drawPath(shape,p);
  }
  float mid=xx[14],eyeY=yy[14]-r*.19f;
  float blink=AvatarState.blink(t),gaze=((float)Math.sin(t/1210.0)*.043f*(1-focus)+targetX*.07f*focus)*r;
  for(int side=-1;side<=1;side+=2){
   float ex=mid+r*.34f*side;
   oval(c,ex,eyeY,r*.21f,r*.16f*blink,0x326cdfff);
   oval(c,ex,eyeY,r*.154f,r*.112f*blink,0xff6ef5ff);
   oval(c,ex+gaze,eyeY,r*.065f,r*.105f*blink,0xff203058);
   circle(c,ex+gaze-r*.033f,eyeY-r*.036f*blink,r*.028f*blink,0xfff0ffff);
   if(state.get()==AvatarState.Mood.CONCERNED){stroke(accent,r*.04f);c.drawLine(ex-side*r*.12f,eyeY-r*.26f,ex+side*r*.16f,eyeY-r*.16f,p);}
  }
  float mouth=state.get()==AvatarState.Mood.SPEAKING?Resonance.mouthAt(t,rangeAt,rangeWidth):AvatarState.mouth(state.get(),t);
  float my=yy[14]+.27f*r;
  if(bounce>0||state.get()==AvatarState.Mood.HAPPY){
   stroke(0xffc3eeff,.036f*r);c.drawArc(mid-r*.16f,my-r*.12f,mid+r*.16f,my+r*.1f,20,140,false,p);
  }else oval(c,mid,my,r*.14f,r*(.016f+.11f*mouth),0xffc3eeff);
  float jewel=yy[8]-r*.16f;stroke(0xffe9f2ff,r*.025f);
  c.save();c.rotate(45,xx[8],jewel);c.drawRect(xx[8]-r*.065f,jewel-r*.065f,xx[8]+r*.065f,jewel+r*.065f,p);c.restore();
 }
 private void cat(Canvas c,float x,float y,float r,long t,float mouth){
  final int dark=0xff0c0f20;
  shape.reset();shape.moveTo(x+r*.52f,y+r*.77f);shape.cubicTo(x+r*1.85f,y+r*1.45f,x+r*1.9f,y-r*.64f,x+r*1.43f,y+r*(float)Math.sin(t/300.0)*.42f);
  stroke(dark,r*.32f);c.drawPath(shape,p);
  oval(c,x,y+r*.58f,r*.76f,r*.74f,dark);
  for(int side=-1;side<=1;side+=2){
   tri(c,x+side*r*.95f,y,x+side*r*.88f,y-r*1.32f,x+side*r*.12f,y-r*.68f,dark);
   tri(c,x+side*r*.78f,y-r*.37f,x+side*r*.74f,y-r*1.03f,x+side*r*.42f,y-r*.64f,accent);
  }
  oval(c,x,y,r,r*.79f,dark);
  float blink=AvatarState.blink(t+630);
  for(int side=-1;side<=1;side+=2){
   oval(c,x+side*r*.41f,y-r*.06f,r*.18f,r*.195f*blink,accent);
   oval(c,x+side*r*.41f,y-r*.06f,r*.042f,r*.18f*blink,dark);
   oval(c,x+side*r*.42f,y+r*1.12f,r*.32f,r*.19f,0xff28213f);
  }
  float mh=limit(mouth,0,1);
  tri(c,x-r*.105f*mh,y+r*.17f,x+r*.105f*mh,y+r*.17f,x,y+r*.27f*mh,0xffffc2df);
  circle(c,x,y+r*.82f,r*.085f,0xff84efff);
 }
 private void drawDepth(Canvas c,long t,float reward,float w,float h){
  if(w<=0||h<=0)return;
  int rw=240,rh=Math.max(64,Math.min(240,Math.round(rw*h/w)));
  if(depthBitmap==null||depthBitmap.getHeight()!=rh){
   depthScene=new Embodiment3D(rw,rh);depthScene.assets(models);
   depthBitmap=Bitmap.createBitmap(rw,rh,Bitmap.Config.ARGB_8888);
  }
  float mouth=state.get()==AvatarState.Mood.SPEAKING?Resonance.mouthAt(t,rangeAt,rangeWidth):AvatarState.mouth(state.get(),t);
  if(reward>0||state.get()==AvatarState.Mood.HAPPY)mouth=Math.max(.45f,mouth);
  int[] pixels=depthScene.render(t,targetX,targetY,AvatarState.attention(t,attendedAt),AvatarState.blink(t),mouth,reward,accent);
  depthBitmap.setPixels(pixels,0,rw,0,0,rw,rh);
  c.drawBitmap(depthBitmap,null,area,depthPaint);
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);long t=SystemClock.uptimeMillis();float w=getWidth(),h=getHeight();
  float r=Math.min(w*.168f,h*.301f),x=w*.44f,y=h*.431f+r*(float)Math.sin(t/740.0)*.045f;
  float reward=Math.max(0,1-(t-rewardAt)/1200f);
  c.save();c.clipPath(crop);c.drawRect(area,mist);
  for(int i=0;i<70;i++){
   float sx=w*((i*89+3)%193)/193f,sy=h*((i*i*13+5)%107)/113f;
   circle(c,sx,sy,r*(.006f+.003f*(i%4))*(1+.33f*(float)Math.cos(i+t/660.0)),starColours[i%3]);
  }
  for(int i=0;i<3;i++){
   shape.reset();shape.moveTo(0,h);
   for(int j=0;j<=30;j++){
    float u=j/30f;float level=(float)Math.sin(9*u+scene+i*1.9+t/5200.0)*.043f+.72f+i*.085f;
    shape.lineTo(w*u,h*level);
   }
   shape.lineTo(w,h);shape.close();fill(0x990b1023+i*0x14000000);c.drawPath(shape,p);
   stroke((accent&0xffffff)|0x39000000,1.2f);c.drawPath(shape,p);
  }
  for(int j=0;j<=growth*2;j++){
   float ax=w*(j%2==0?.10f+.021f*j:.93f-.015f*j),ay=h*(.72f+.025f*(j%4));
   float top=ay-r*(.32f+.22f*(j%3)+.07f*growth);
   tri(c,ax-r*.08f,ay,ax-r*.09f,top,ax,ay+r*.03f,accent);
   tri(c,ax,ay+r*.03f,ax-r*.09f,top,ax+r*.08f,ay,mix(0xff0c1233,accent,.68f));
   circle(c,ax-r*.09f,top,r*.031f,0xffd7ffff);
  }
  if(enabled){
   for(int k=0;k<3;k++){
    c.save();c.rotate(22-24*k,x,y);
    float arc=r*(1.52f+k*.07f);
    stroke((accent&0xffffff)|0x66000000,r*.009f);c.drawOval(x-arc,y-r*1.12f,x+arc,y+r*1.12f,p);
    double angle=t/(state.get()==AvatarState.Mood.THINKING?320.0:1650.0)+2.5*k;
    circle(c,x+arc*(float)Math.cos(angle),y+1.12f*r*(float)Math.sin(angle),r*.044f,starColours[k]);c.restore();
   }
   if(showResidents){
    for(int j=0;j<3;j++){
     float ax=w*(.064f+j*.091f+(float)Math.sin(t/1870.0+j)*.029f);
     float ay=h*(.59f+.055f*(j%2)+(float)Math.sin(t/417.0+2*j)*.022f);
     int colour=starColours[j];
     circle(c,ax,ay,r*.143f,colour);circle(c,ax,ay,r*.118f,0xff111c38);
     circle(c,ax-r*.043f,ay,r*.021f,colour);circle(c,ax+r*.043f,ay,r*.021f,colour);
     stroke(colour,r*.014f);c.drawLine(ax,ay-r*.14f,ax,ay-r*.21f,p);circle(c,ax,ay-r*.21f,r*.031f,colour);
    }
   }
   float mouth=state.get()==AvatarState.Mood.SPEAKING?Resonance.mouthAt(t,rangeAt,rangeWidth):AvatarState.mouth(state.get(),t);
   if(reward>0||state.get()==AvatarState.Mood.HAPPY)mouth=Math.max(.45f,mouth);
   if(depthEnabled)drawDepth(c,t,reward,w,h);
   else{face(c,t,r,x,y,reward);
   cat(c,w*.777f+(float)Math.sin(t/1800.0)*r*.07f,y+r*(.57f-.45f*reward*(float)Math.abs(Math.sin(reward*7))),r*.433f,t,mouth);}
   label(c,name,x,h*.92f,h*.069f,0xfff0f1ff,w*.43f);
   label(c,familiar,w*.777f,h*.92f,h*.067f,accent,w*.26f);
   label(c,expression,w*.132f,h*.14f,h*.061f,0xffdae3ff,w*.24f);
  }else label(c,"Avatar disabled",w*.5f,h*.5f,h*.079f,0xffede9ff,w*.85f);
  c.restore();
  if(enabled&&isShown()&&getWindowVisibility()==VISIBLE)postInvalidateDelayed(65);
 }
}
