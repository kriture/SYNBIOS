package com.synbios.companion;
public final class AvatarState {
 public enum Mood { IDLE, THINKING, LISTENING, SPEAKING, HAPPY, CONCERNED }
 private Mood mood=Mood.IDLE;
 public synchronized void set(Mood value){if(value==null)throw new IllegalArgumentException("Mood");mood=value;}
 public synchronized Mood get(){return mood;}
 public static float attention(long now,long touched){
  if(now<touched)return 0;
  float decay=Math.max(0f,Math.min(1f,(now-touched-500)/1300f));
  return 1-decay*decay*(3-2*decay);
 }
 public static float blink(long elapsed){long t=Math.floorMod(elapsed,4000L);return t<180?Math.max(.1f,Math.abs(t-90)/90f):1f;}
 public static float mouth(Mood mood,long elapsed){return mood==Mood.SPEAKING?.3f+.7f*(float)Math.abs(Math.sin(elapsed/100.0)):mood==Mood.HAPPY?.5f:.1f;}
}
