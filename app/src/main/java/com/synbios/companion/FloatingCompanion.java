package com.synbios.companion;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.app.KeyguardManager;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import com.synbios.companion.mobile.R;
import java.util.function.BooleanSupplier;

/** Visible, user-dismissible launcher; no screen capture, input injection or private identity text.
 *  The Activity owns it: no foreground service, background start, boot restore or hidden process. */
final class FloatingCompanion {
    private final Activity activity;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private WindowManager manager;
    private WindowManager.LayoutParams params;
    private LinearLayout panel;
    private BooleanSupplier ownerAllowed;
    private boolean active;
    private final Runnable guard=new Runnable(){
        @Override public void run(){
            if(!eligible()){stop();return;}
            handler.postDelayed(this,1000);
        }
    };
    FloatingCompanion(Activity activity){this.activity=activity;}
    static boolean interactive(Context c){
        PowerManager power=c.getSystemService(PowerManager.class);
        return power!=null&&power.isInteractive();
    }
    static boolean locked(Context c){
        KeyguardManager lock=c.getSystemService(KeyguardManager.class);
        return lock==null||lock.isKeyguardLocked();
    }
    private boolean eligible(){
        try{return active&&!activity.isDestroyed()&&ownerAllowed!=null&&ownerAllowed.getAsBoolean()
            &&Settings.canDrawOverlays(activity)&&interactive(activity)&&!locked(activity);}
        catch(RuntimeException e){return false;}
    }
    boolean isActive(){return active;}
    private static int dp(Context c,int n){return Math.round(c.getResources().getDisplayMetrics().density*n);}
    @SuppressLint("RtlHardcoded") // Drag positions use physical screen coordinates.
    boolean show(BooleanSupplier allowed){
        stop();
        ownerAllowed=allowed;active=true;
        if(!eligible()){stop();return false;}
        try{
            Context context=activity.getApplicationContext();
            if(Build.VERSION.SDK_INT>=30)context=activity.createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,null);
            manager=context.getSystemService(WindowManager.class);
            if(manager==null){stop();return false;}
            panel=new LinearLayout(context);panel.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable background=new GradientDrawable();background.setColor(0xff181b33);
            background.setCornerRadius(dp(context,14));panel.setBackground(background);
            CompanionView face=new CompanionView(context);
            // Deliberately generic: no persona, memory, transcript or current identity name outside SYNBIOS.
            face.configure("SYNBIOS","Nyx",0xffb58aff,0,0,true,false);
            face.setContentDescription(context.getString(R.string.overlay_drag));
            panel.addView(face,new LinearLayout.LayoutParams(-1,dp(context,95)));
            LinearLayout controls=new LinearLayout(context);controls.setOrientation(LinearLayout.HORIZONTAL);
            Button open=new Button(context),close=new Button(context);
            open.setText(R.string.overlay_open);close.setText(R.string.overlay_close);
            controls.addView(open,new LinearLayout.LayoutParams(0,dp(context,48),1));
            controls.addView(close,new LinearLayout.LayoutParams(0,dp(context,48),1));
            panel.addView(controls);
            params=new WindowManager.LayoutParams(dp(context,172),dp(context,143),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
            params.gravity=Gravity.TOP|Gravity.LEFT;
            params.x=OverlayRules.clamp(dp(context,18),context.getResources().getDisplayMetrics().widthPixels,params.width);
            params.y=OverlayRules.clamp(dp(context,96),context.getResources().getDisplayMetrics().heightPixels,params.height);
            panel.setContentDescription(context.getString(R.string.overlay_panel));
            final Context metricsContext=context;
            face.setOnTouchListener(new View.OnTouchListener(){
                float x,y;int left,top;boolean moved;
                @Override public boolean onTouch(View v,MotionEvent event){
                    if(!eligible()){stop();return true;}
                    switch(event.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:x=event.getRawX();y=event.getRawY();left=params.x;top=params.y;moved=false;return true;
                    case MotionEvent.ACTION_MOVE:
                        if(Math.abs(event.getRawX()-x)+Math.abs(event.getRawY()-y)>=dp(metricsContext,8))moved=true;
                        if(!moved)return true;
                        params.x=OverlayRules.clamp(left+Math.round(event.getRawX()-x),metricsContext.getResources().getDisplayMetrics().widthPixels,params.width);
                        params.y=OverlayRules.clamp(top+Math.round(event.getRawY()-y),metricsContext.getResources().getDisplayMetrics().heightPixels,params.height);
                        try{manager.updateViewLayout(panel,params);}catch(RuntimeException gone){stop();}
                        return true;
                    case MotionEvent.ACTION_UP:if(!moved)v.performClick();return true;
                    case MotionEvent.ACTION_CANCEL:return true;
                    default:return true;
                    }
                }
            });
            open.setOnClickListener(v->{
                if(!eligible()){stop();return;}
                stop();
                try{activity.startActivity(new Intent(activity,MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));}
                catch(RuntimeException ignored){/* User can always open SYNBIOS from the launcher. */}
            });
            face.setOnClickListener(v->open.performClick());
            close.setOnClickListener(v->stop());
            manager.addView(panel,params);handler.postDelayed(guard,1000);return true;
        }catch(RuntimeException e){stop();return false;}
    }
    void stop(){
        active=false;handler.removeCallbacks(guard);
        LinearLayout old=panel;WindowManager wm=manager;
        panel=null;params=null;manager=null;ownerAllowed=null;
        if(old!=null&&wm!=null)try{wm.removeViewImmediate(old);}catch(RuntimeException ignored){}
    }
}
