package com.synbios.companion;

/** A foreground owner action is required to launch. No automatic restore or background start. */
public final class OverlayRules {
    private OverlayRules(){}
    public static boolean canShow(String owner,String current,boolean avatar,boolean settings,
                                  boolean systemGrant,boolean interactive,boolean locked){
        return owner!=null&&!owner.isEmpty()&&owner.equals(current)&&avatar&&settings&&systemGrant&&interactive&&!locked;
    }
    public static boolean canStart(String owner,String current,boolean avatar,boolean settings,
                                    boolean systemGrant,boolean interactive,boolean locked,boolean foreground,boolean busy){
        return foreground&&!busy&&canShow(owner,current,avatar,settings,systemGrant,interactive,locked);
    }
    public static int clamp(int desired,int display,int size){
        return Math.max(0,Math.min(desired,Math.max(0,display-Math.max(0,size))));
    }
}
