package com.synbios.verification;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.concurrent.atomic.AtomicReference;
import org.json.*;

/**
 * Separate same-certificate instrumentation for a disposable emulator profile only.
 * Uses real activity controls and the platform Keystore. The picker result is supplied
 * by this test, bypassing the external DocumentsUI, and all input data is synthetic.
 */
public final class DeviceFlow extends Instrumentation {
    private String phase;
    private Activity activity;
    private UiAutomation windows;
    private final StringBuilder results=new StringBuilder();
    private SharedPreferences settings;
    private String owner;
    private int checks;
    @Override public void onCreate(Bundle args){
        super.onCreate(args);
        phase=args.getString("phase","first");start();
    }
    private void pass(String message){
        ++checks;results.append("PASS ").append(message).append("\n");android.util.Log.i("SynbiosTest",message);
    }
    private void check(boolean ok,String message){if(!ok)throw new AssertionError(message);pass(message);}
    private Object field(String name)throws Exception{
        Field f=activity.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(activity);
    }
    private Object invoke(String name,Class<?>[] types,Object...values)throws Exception{
        Method m=activity.getClass().getDeclaredMethod(name,types);m.setAccessible(true);
        return m.invoke(activity,values);
    }
    private interface Job {void run() throws Exception;}
    private void main(Job job)throws Exception{
        AtomicReference<Throwable> failure=new AtomicReference<>();
        runOnMainSync(()->{try{job.run();}catch(Throwable t){failure.set(t);}});
        if(failure.get()!=null)throw new Exception(failure.get());
    }
    private View find(View root,String label){
        if(!root.isShown())return null;
        if(root instanceof TextView&&label.contentEquals(((TextView)root).getText()))return root;
        if(label.contentEquals(String.valueOf(root.getContentDescription())))return root;
        if(root instanceof ViewGroup){
            ViewGroup g=(ViewGroup)root;
            for(int i=0;i<g.getChildCount();i++){View v=find(g.getChildAt(i),label);if(v!=null)return v;}
        }
        return null;
    }
    private void click(String label)throws Exception{
        main(()->{
            View v=find(activity.getWindow().getDecorView(),label);
            if(v==null)throw new AssertionError("Control missing "+label);
            while(!v.isClickable()&&v.getParent() instanceof View)v=(View)v.getParent();
            if(!v.isEnabled()||!v.performClick())throw new AssertionError("Control disabled "+label);
        });
        SystemClock.sleep(150);
    }
    private AccessibilityNodeInfo node(AccessibilityNodeInfo root,String text,boolean field,int[] index){
        if(root==null)return null;
        if(field&&root.isEditable()&&index[0]--==0)return root;
        if(!field&&root.getText()!=null&&root.getText().toString().toLowerCase(java.util.Locale.ROOT)
            .contains(text.toLowerCase(java.util.Locale.ROOT)))return root;
        for(int i=0;i<root.getChildCount();i++){
            AccessibilityNodeInfo r=node(root.getChild(i),text,field,index);if(r!=null)return r;
        }
        return null;
    }
    private AccessibilityNodeInfo await(String text,int editor){
        long end=SystemClock.elapsedRealtime()+18000;
        do{
            AccessibilityNodeInfo n=node(windows.getRootInActiveWindow(),text,editor>=0,new int[]{editor});
            if(n!=null)return n;
            SystemClock.sleep(180);
        }while(SystemClock.elapsedRealtime()<end);
        throw new AssertionError("Dialog missing "+text+" field "+editor);
    }
    private AccessibilityNodeInfo exact(AccessibilityNodeInfo root,String label) {
        if(root==null)return null;
        if(root.getText()!=null&&label.equalsIgnoreCase(root.getText().toString()))return root;
        for(int i=0;i<root.getChildCount();i++){
            AccessibilityNodeInfo found=exact(root.getChild(i),label);if(found!=null)return found;
        }
        return null;
    }
    private void dialog(String text){
        AccessibilityNodeInfo n=await(text,-1);
        AccessibilityNodeInfo button=exact(windows.getRootInActiveWindow(),text);
        if(button!=null)n=button;
        while(n!=null&&!n.isClickable())n=n.getParent();
        if(n==null||!n.performAction(AccessibilityNodeInfo.ACTION_CLICK))throw new AssertionError("Dialog action "+text);
        SystemClock.sleep(640);
        runOnMainSync(()->{});
        waitForIdleSync();
    }
    private void edit(int index,String value){
        AccessibilityNodeInfo n=await("",index);Bundle b=new Bundle();
        b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,value);
        if(!n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,b))throw new AssertionError("Editor "+index);
        runOnMainSync(()->{});SystemClock.sleep(175);
    }
    private void idle()throws Exception{
        long end=SystemClock.elapsedRealtime()+450000;
        while(Boolean.TRUE.equals(field("busy"))&&SystemClock.elapsedRealtime()<end)SystemClock.sleep(170);
        if(Boolean.TRUE.equals(field("busy")))throw new AssertionError("Timed out: "+((TextView)field("status")).getText());
        main(()->{});SystemClock.sleep(190);
    }
    private String key(String kind){return "engine:"+kind+":"+owner.length()+":"+owner;}
    private JSONArray data(String kind)throws Exception{
        return new JSONArray((String)invoke("read",new Class<?>[]{String.class},kind.equals("chat")?owner:key(kind)));
    }
    private void checkComposer(String after)throws Exception{
        main(()->{
            EditText entry=(EditText)field("input");
            Button send=(Button)field("send");
            android.graphics.Rect visible=new android.graphics.Rect();
            check(entry.isShown() && entry.isEnabled() && entry.getGlobalVisibleRect(visible)
                && visible.width()>10 && visible.height()>10 && send.isShown() && send.isEnabled(),
                "editable VITA message field and Send visible after "+after);
        });
    }
    private void send(String text)throws Exception{
        checkComposer("return to chat");
        edit(0,text);
        main(()->{if(!text.contentEquals(((EditText)field("input")).getText()))throw new AssertionError("Visible editor did not accept input");});
        click("Send");idle();
    }
    private void recall()throws Exception{
        int prior=data("chat").length();click("VITA");send("/recall garden flower");await("Blue Iris",-1);dialog("Close");
        check(data("chat").length()==prior,"exact lookup returned the stored value without a model or chat write");
    }
    private void update()throws Exception{
        check(owner.equals(settings.getString("test.owner","")),"in-place reinstall kept selected identity");
        check(data("chat").length()>=2&&data("context").getString(0).contains("Blue Iris"),"encrypted history and notes survived reinstall");
        check(data("habitat").getJSONObject(0).getInt("growth")==2&&data("cognitive-revisions").length()==2,"reviews and habitat survived reinstall");
        check(new File(activity.getFilesDir(),"local.gguf").isFile()&&settings.getString("model.sha256","").length()==64,"installed model and digest survived reinstall");
        recall();
    }
    private void starter() throws Exception{
        check(!new File(activity.getFilesDir(),"local.gguf").exists(),"fresh profile has no imported model");
        JSONArray context=new JSONArray().put(new JSONObject().put("role","system").put("content","Be brief."))
            .put(new JSONObject().put("role","user").put("content","What is 2 + 2?"));
        StringBuilder report=new StringBuilder();
        String reply=(String)invoke("local",new Class<?>[]{JSONArray.class,int.class,StringBuilder.class,String.class},context,4,report,null);
        check(settings.getString("model.sha256","").equals("2e8040ceae7815abe0dcb3540b9995eaa1fa0d2ca9e797d0a635ae4433c68c2d"),"built-in model copied on demand and verified");
        check(!reply.trim().isEmpty()&&!reply.contains("<|im_"),"on-device generation using real bundled weights");
        results.append(report).append("Bundled model returned ").append(reply.trim()).append("\n");
        check(data("chat").length()==0,"diagnostic request left chat empty");
    }
    private void worlds()throws Exception{
        String parent=owner;
        byte[] bytes;
        try(InputStream in=getContext().getAssets().open("worlds.sv1");ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buffer=new byte[4096];int n;
            while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
            bytes=out.toByteArray();
        }
        String blob=new String(bytes,"UTF-8");
        check(blob.startsWith("SV1:")&&!blob.contains("Ocean"),"loaded synthetic encrypted export created in installed v2.2.1 Worlds");
        click("GENESIS");click("Encrypted backup");dialog("Restore from pasted backup");
        edit(0,"WorldsTestOnly23");edit(1,blob);dialog("Restore");idle();
        owner=(String)field("selectedId");
        check(!owner.equals(parent)&&data("evolution").getJSONObject(0).getJSONArray("grants").length()==0,
            "Worlds restored as a separate identity with permissions off");
        check("Migration marker = Ocean".equals(data("context").getString(0)),"exact synthetic note restored from Worlds");
        check(data("semantic-choice").length()==0&&data("backend").length()==0,"no inherited semantic consent or endpoint");
        click("GENESIS");click("Permissions");dialog("Disabled: chat");dialog("Approve");
        click("VITA");send("/find sea");await("Migration marker",-1);dialog("Close");
        check(data("chat").length()==0,"semantic recall works on restored notes after explicit chat approval");
        main(()->invoke("selectIdentity",new Class<?>[]{String.class},parent));owner=parent;
        check(!data("context").toString().contains("Migration marker"),"original owner unchanged by Worlds import");
        click("GENESIS");click("Encrypted backup");dialog("Restore from pasted backup");
        edit(0,"WorldsTestOnly23");edit(1,blob);dialog("Restore");idle();
        check(parent.equals((String)field("selectedId")),"duplicate restore leaves selected identity unchanged");
        check(((TextView)field("status")).getText().toString().contains("already imported"),"duplicate restore reports rejection");
        Class<?> vault=activity.getClassLoader().loadClass("com.synbios.companion.PortableVault");
        char[] secret="WorldsTestOnly23".toCharArray();
        String plaintext=(String)vault.getMethod("open",String.class,char[].class).invoke(null,blob,secret);
        String reformatted=new JSONObject(plaintext).toString(2);
        check(!plaintext.equals(reformatted),"reformatted JSON differs in bytes");
        String resealed=(String)vault.getMethod("seal",String.class,char[].class).invoke(null,reformatted,secret);
        click("GENESIS");click("Encrypted backup");dialog("Restore from pasted backup");
        edit(0,"WorldsTestOnly23");edit(1,resealed);dialog("Restore");idle();
        check(parent.equals((String)field("selectedId")),"reformatted backup leaves selected identity unchanged");
        check(((TextView)field("status")).getText().toString().contains("already imported"),"canonical replay reports rejection");

    }
    private void map()throws Exception{
        int earlier=data("chat").length();
        click("NOESIS");click("Context notes");dialog("Add contextual note");edit(0,"The sea is calm");dialog("Save");
        check(data("context").toString().contains("sea is calm"),"second fact stored for semantic search");
        check(data("semantic-choice").length()==0,"LOCAL semantic context off by default");
        click("Memory map");dialog("Enable for LOCAL");await("Disable for LOCAL",-1);dialog("Close");
        check(data("semantic-choice").getBoolean(0),"owner enabled this identity’s semantic context");
        click("NEXUS");main(()->((Spinner)field("mode")).setSelection(2));
        click("VITA");send("/find ocean");await("Similar words",-1);dialog("sea is calm");
        dialog("Add link");dialog("Garden flower");dialog("Supports");
        JSONArray links=data("memory-links");
        check(links.length()==1&&links.getJSONObject(0).getString("relation").equals("supports"),"created a typed link between two notes");
        check(!settings.getString(key("memory-links"),"").contains("supports"),"relationship metadata encrypted");
        send("/find ocean");await("Linked to",-1);dialog("Close");
        check(data("chat").length()==earlier,"semantic lookup stayed local with LINK selected and no valid endpoint");
        click("NEXUS");main(()->((Spinner)field("mode")).setSelection(0));click("VITA");
        send("/find ocean");dialog("sea is calm");dialog("Links");dialog("supports");dialog("Unlink");
        check(data("memory-links").length()==0,"removed a relationship in the map");
        send("/find ocean");dialog("sea is calm");dialog("Add link");dialog("Garden flower");dialog("Related");
        check(data("memory-links").length()==1,"relinked the records for migration testing");
        click("EDEN");click("Garden residents");dialog("Manage");dialog("Advance one round");
        await("Round 1",-1);dialog("Manage");dialog("Start clock");await("Active",-1);dialog("Close");
        JSONObject s=data("habitat").getJSONObject(0).getJSONObject("settlement");
        check(s.getInt("round")==1&&s.getBoolean("active")&&s.getJSONArray("journal").length()==1,"resident activity and clock saved");
    }
    private void review()throws Exception{
        click("VITA");click("Review reply");await("Earlier exchanges",-1);dialog("Give feedback");dialog("Exclude this exchange");
        check(data("chat").getJSONObject(1).optString("rating").equals("excluded"),"user feedback excludes the exchange without erasing it");
        click("Excluded · Review");dialog("Give feedback");dialog("Shorter replies");
        check(data("anima").getJSONObject(0).getInt("detail")==-1,"user feedback changed this identity’s reply preference");
        click("Excluded · Review");dialog("Give feedback");dialog("Helpful");
        check(data("chat").getJSONObject(1).optString("rating").equals("helpful"),"exchange restored to eligible history");
    }
    private void privacy()throws Exception{
        check(data("memory-links").length()==1&&data("semantic-choice").getBoolean(0),"semantic relationships and choice survived reinstall");
        click("NOESIS");click("Context notes");dialog("sea is calm");dialog("Edit");edit(0,"The coast is quiet");dialog("Save changes");
        check(data("memory-links").length()==0&&data("context").toString().contains("coast is quiet"),"editing a linked fact removed the obsolete connection");
        click("GENESIS");click("Permissions");dialog("Enabled: chat");dialog("Approve");
        check(!data("semantic-choice").getBoolean(0),"revocation cleared semantic context consent");
        click("Permissions");dialog("Disabled: chat");dialog("Approve");
        check(!data("semantic-choice").getBoolean(0),"granting chat again did not reactivate semantic context");
    }
    private void first()throws Exception{
        click("NOESIS");click("Context notes");dialog("Add contextual note");edit(0,"Garden flower = Blue Iris");dialog("Save");
        long until=SystemClock.elapsedRealtime()+5000;
        while(data("context").length()==0&&SystemClock.elapsedRealtime()<until)SystemClock.sleep(120);
        if(data("context").length()==0)throw new AssertionError("Note write: "+((TextView)field("status")).getText());
        check("Garden flower = Blue Iris".equals(data("context").getString(0)),"saved a fact through the NOESIS screen");
        String raw=settings.getString(key("context"),"");
        check(raw.startsWith("I2:")&&!raw.contains("Blue Iris"),"stored identity ciphertext excludes the plaintext");
        recall();
        click("NOESIS");click("Hypotheses");dialog("New hypothesis");edit(0,"Garden");edit(1,"Iris blooms");dialog("Save");
        check(data("hypotheses").length()==1,"added a hypothesis");
        click("HERETIC evidence");dialog("Record new evidence");edit(0,"Iris blooms");edit(1,"Observation one");
        dialog("I reviewed this evidence");dialog("Record");
        check(data("evidence").getJSONObject(0).getBoolean("reviewed"),"reviewed a source with the evidence control");
        click("Review beliefs");await("SUPPORTED",-1);dialog("Save revision");
        check("SUPPORTED".equals(data("cognitive-revisions").getJSONObject(0).getJSONArray("beliefs").getJSONObject(0).getString("state")),"saved a supported review");
        click("Local learning");dialog("Enable for LOCAL");check(data("learning-choice").getBoolean(0),"owner enabled LOCAL review context");
        click("VITA");send("/belief garden");await("Observation one".toLowerCase(java.util.Locale.ROOT),-1);dialog("Close");
        check(data("chat").length()==0,"belief lookup stayed on device");
        click("EDEN");click("Tend");click("Play");click("Choose habitat");dialog("Tidal reef");
        check(data("habitat").getJSONObject(0).getInt("growth")==2&&data("habitat").getJSONObject(0).getInt("scene")==1,"garden grew and the selected scene persisted");
        check(data("anima").getJSONObject(0).getInt("visits")==1,"play updated familiar visits");
        click("GENESIS");click("Avatar and familiar");dialog("Live 3D avatar and familiar");dialog("Save");
        check(data("avatar").getBoolean(2),"owner enabled the optional depth renderer");
        click("VITA");main(()->{
            View v=(View)field("avatar");
            check(v.isShown()&&v.getContentDescription().toString().contains("3D embodiment"),"VITA exposes the selected 3D embodiment");
            android.graphics.Bitmap image=android.graphics.Bitmap.createBitmap(v.getWidth(),v.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
            v.draw(new android.graphics.Canvas(image));image.recycle();
            pass("VITA drew a depth-enabled frame");
        });
        click("GENESIS");click("Permissions");dialog("Enabled: tasks");dialog("Approve");
        check(!data("evolution").getJSONObject(1).getJSONArray("grants").toString().contains("tasks"),"permission revocation recorded");
        click("NEXUS");click("Save model settings");
        check("AUTO".equals(data("backend").getString(2)),"model settings saved in identity scope");
        check(!android.provider.Settings.canDrawOverlays(activity),"fresh test app has no Android overlay grant");
        click("Device controls");dialog("Floating companion");await("Allow floating companion",-1);dialog("Cancel");
        check(field("floating")==null,"overlay remains off without explicit Android and owner approval");
        settings.edit().putString("test.owner",owner).commit();
    }
    private void deliverAvatar(File file,String requestedOwner,int slot)throws Exception{
        main(()->{
            // The external DocumentsUI is bypassed; the actual result, parser, encryption and views execute.
            Field pending=activity.getClass().getDeclaredField("avatarPickerOwner");pending.setAccessible(true);pending.set(activity,requestedOwner);
            Field which=activity.getClass().getDeclaredField("avatarPickerSlot");which.setAccessible(true);which.setInt(activity,slot);
            invoke("onActivityResult",new Class<?>[]{int.class,int.class,Intent.class},63,Activity.RESULT_OK,new Intent().setData(Uri.fromFile(file)));
        });idle();
    }
    private void avatar()throws Exception{
        File companion=new File(activity.getCacheDir(),"Prism-Companion.obj"),familiar=new File(activity.getCacheDir(),"Prism-Familiar.obj"),
            invalid=new File(activity.getCacheDir(),"invalid.obj");
        try{
            for(File file:new File[]{companion,familiar})try(InputStream in=getContext().getAssets().open(file.getName());FileOutputStream out=new FileOutputStream(file)){
                byte[] bytes=new byte[4096];int n;while((n=in.read(bytes))!=-1)out.write(bytes,0,n);
            }
            try(FileOutputStream out=new FileOutputStream(invalid)){out.write("mtllib outside.mtl".getBytes(java.nio.charset.StandardCharsets.UTF_8));}
            deliverAvatar(companion,owner,0);deliverAvatar(familiar,owner,1);
            JSONObject row=data("avatar-assets").getJSONObject(0);
            check(!row.isNull("companion")&&!row.isNull("familiar")&&data("avatar").getBoolean(2),"both selected original meshes stored with 3D enabled");
            check(settings.getString(key("avatar-assets"),"").startsWith("I2:")&&!settings.getString(key("avatar-assets"),"").contains("vertices"),"mesh record encrypted to selected identity");
            final String previous=data("avatar-assets").toString();
            deliverAvatar(invalid,owner,0);
            check(data("avatar-assets").toString().equals(previous),"invalid OBJ leaves existing models untouched");
            deliverAvatar(companion,java.util.UUID.randomUUID().toString(),1);
            check(data("avatar-assets").toString().equals(previous),"wrong picker owner cannot replace the selected model");
            click("VITA");
            main(()->{
                View v=(View)field("avatar");
                Field models=v.getClass().getDeclaredField("models");models.setAccessible(true);
                check(models.get(v)!=null&&v.getContentDescription().toString().contains("3D embodiment"),"VITA uses imported geometry");
                android.graphics.Bitmap frame=android.graphics.Bitmap.createBitmap(v.getWidth(),v.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
                v.draw(new android.graphics.Canvas(frame));frame.recycle();pass("VITA drew custom mesh pair");
            });
            click("EDEN");
            main(()->{
                Object shell=field("ui");
                Field garden=shell.getClass().getDeclaredField("garden");garden.setAccessible(true);
                View v=(View)garden.get(shell);
                Field models=v.getClass().getDeclaredField("models");models.setAccessible(true);
                check(models.get(v)!=null,"EDEN uses the same selected identity geometry");
                android.graphics.Bitmap frame=android.graphics.Bitmap.createBitmap(v.getWidth(),v.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
                v.draw(new android.graphics.Canvas(frame));frame.recycle();pass("EDEN drew custom mesh pair");
            });
            click("GENESIS");click("Avatar and familiar");dialog("Custom models");dialog("Manage");dialog("Reset familiar model");dialog("Reset");
            JSONObject reset=data("avatar-assets").getJSONObject(0);
            check(!reset.isNull("companion")&&reset.isNull("familiar"),"reset replaces only the selected familiar slot");
        }finally{companion.delete();familiar.delete();invalid.delete();}
    }
    private void restart()throws Exception{
        check(owner.equals(settings.getString("test.owner","")),"same selected identity after separate process start");
        check(data("habitat").getJSONObject(0).getInt("growth")==2,"habitat survived process restart");
        check(data("avatar").getBoolean(2),"3D mode survived process restart");
        check(!data("avatar-assets").getJSONObject(0).isNull("companion"),"imported companion survived process restart");
        check(data("cognitive-revisions").length()==1,"belief ledger survived process restart");
        recall();
        click("NOESIS");click("HERETIC evidence");dialog("Reviewed · supports");dialog("Retract");
        click("Review beliefs");await("NEITHER",-1);dialog("Save revision");
        JSONArray rows=data("cognitive-revisions");
        check(rows.length()==2&&rows.getJSONObject(0).toString().contains("SUPPORTED")
           &&rows.getJSONObject(1).toString().contains("NEITHER"),"retracting a source preserved the prior review");
    }
    private void generation()throws Exception{
        click("NEXUS");
        File fixture=new File(activity.getCacheDir(),"tiny.gguf");
        try(InputStream in=getContext().getAssets().open("small.gguf");FileOutputStream out=new FileOutputStream(fixture)){
            byte[] buf=new byte[16384];int count;while((count=in.read(buf))!=-1)out.write(buf,0,count);
        }
        main(()->invoke("onActivityResult",new Class<?>[]{int.class,int.class,Intent.class},41,Activity.RESULT_OK,new Intent().setData(Uri.fromFile(fixture))));
        idle();fixture.delete();
        check(settings.getString("model.sha256","").equals("270cba1bd5109f42d03350f60406024560464db173c0e387d91f0426d3bd256d"),"real model import via injected picker result and SHA-256");
        click("VITA");checkComposer("GGUF import");click("NEXUS");
        click("Device checks");dialog("Run local suite");idle();
        String report=data("awakening-report").getString(0);
        if(report.contains("FAIL "))throw new AssertionError(report);
        results.append(report).append("\n");
        check(report.contains("PASS same loaded worker")&&report.contains("PASS fresh worker"),"Android native generation, worker reuse, injected cancellation and recovery");
        dialog("Close");click("VITA");
        checkComposer("device diagnostics");
        int initial=data("chat").length();send("Once upon a time in the garden");
        JSONArray after=data("chat");
        if(after.length()!=initial+2)throw new AssertionError("No saved reply: "+((TextView)field("status")).getText());
        check(after.getJSONObject(initial+1).getString("content").length()>0&&
          "LOCAL".equals(after.getJSONObject(initial+1).getString("route")),"VITA Send used AUTO to produce a real encrypted LOCAL conversation");
        main(()->{
            ((EditText)field("input")).setText("Keep this unsent message");
            ((Button)field("send")).performClick();((Button)field("cancel")).performClick();
        });idle();
        check(data("chat").length()==initial+2&&data("generation").getJSONObject(0).getString("state").equals("cancelled"),"Cancel stopped a new request before commit");
        check("Keep this unsent message".contentEquals(((EditText)field("input")).getText()),"cancel retained the draft");
    }
    private void vault()throws Exception{
        String parent=owner,pass=java.util.UUID.randomUUID().toString();
        File file=new File(activity.getCacheDir(),"test-export.sv1");Uri uri=Uri.fromFile(file);
        int prior=data("cognitive-revisions").length();
        int relationships=data("memory-links").length();
        String expectedAssets=data("avatar-assets").toString();
        boolean residents=data("habitat").getJSONObject(0).has("settlement");
        click("GENESIS");
        main(()->invoke("askVault",new Class<?>[]{String.class,boolean.class,Uri.class},owner,false,uri));
        edit(0,pass);dialog("Encrypt");idle();
        if(!file.isFile())throw new AssertionError("No encrypted backup "+((TextView)field("status")).getText());
        byte[] payload=java.nio.file.Files.readAllBytes(file.toPath());String blob=new String(payload,"UTF-8");
        check(blob.startsWith("SV1:")&&!blob.contains("Blue Iris"),"file export produced encrypted content");
        main(()->invoke("askVault",new Class<?>[]{String.class,boolean.class,Uri.class},parent,true,uri));
        edit(0,pass);dialog("Restore");idle();file.delete();
        owner=(String)field("selectedId");
        check(!parent.equals(owner),"file restore created another identity");
        check(data("evolution").getJSONObject(0).getJSONArray("grants").length()==0,"restored identity default deny");
        check(data("cognitive-revisions").length()==prior&&data("context").getString(0).contains("Blue Iris"),"restored reviews and facts");
        check(data("habitat").getJSONObject(0).getInt("growth")==2&&data("backend").length()==0,"habitat restored without backend");
        check(data("memory-links").length()==relationships&&data("semantic-choice").length()==0,"restored links without chat consent");
        check(data("avatar-assets").toString().equals(expectedAssets),"restored geometry without inherited avatar permissions");
        if(residents)check(!data("habitat").getJSONObject(0).getJSONObject("settlement").getBoolean("active"),"garden clock restored paused");
        int messages=data("chat").length();click("VITA");checkComposer("vault restore");send("test blocked");
        check(data("chat").length()==messages&&((TextView)field("status")).getText().toString().contains("disabled"),"restored identity cannot chat without a grant");
        main(()->invoke("selectIdentity",new Class<?>[]{String.class},parent));owner=parent;
    }
    private JSONArray shares()throws Exception{return (JSONArray)invoke("shares",new Class<?>[]{});}
    private void sharing()throws Exception{
        String parent=owner;
        click("GENESIS");click("Choose or create identity");dialog("Create independent identity");edit(0,"North");dialog("Create");
        String child=(String)field("selectedId");owner=child;
        check(!parent.equals(child)&&data("context").length()==0&&data("chat").length()==0,"created identity has no parent chat or notes");
        main(()->invoke("selectIdentity",new Class<?>[]{String.class},parent));owner=parent;
        click("EDEN");click("SYMBIOSIS");dialog("Offer knowledge");dialog("North · "+child.substring(0,8));edit(0,"A synthetic question");dialog("Share");
        int at=shares().length()-1;
        check(at>=0&&!shares().getJSONObject(at).getBoolean("accepted"),"new share is pending");
        main(()->invoke("selectIdentity",new Class<?>[]{String.class},child));owner=child;
        click("SYMBIOSIS");dialog("Received offers");dialog("pending");dialog("Accept");
        check(shares().getJSONObject(at).getBoolean("accepted"),"recipient explicitly accepted");
        click("SYMBIOSIS");dialog("Received offers");dialog("accepted");await("A synthetic question",-1);dialog("Close");
        main(()->invoke("selectIdentity",new Class<?>[]{String.class},parent));owner=parent;
        click("SYMBIOSIS");dialog("Sent messages");dialog("accepted");dialog("Revoke");
        check(shares().getJSONObject(at).getBoolean("revoked"),"sender revoked access");
        main(()->invoke("selectIdentity",new Class<?>[]{String.class},child));owner=child;
        click("SYMBIOSIS");dialog("Received offers");dialog("revoked");
        check(((TextView)field("status")).getText().toString().contains("revoked"),"revoked offer no longer opens");
        main(()->invoke("selectIdentity",new Class<?>[]{String.class},parent));owner=parent;
    }
    private void legacy()throws Exception{
        // The original RC v2.1.0 exporter omitted the schema field and used exactly these 11 arrays.
        String parent=owner,secret=java.util.UUID.randomUUID().toString();
        JSONObject records=new JSONObject();
        for(String k:new String[]{"profile","avatar","context","experiences","memory-links","memory-archive",
                "research-journal","hypotheses","evidence","tasks","anima"})records.put(k,new JSONArray());
        records.getJSONArray("context").put("Garden flower = Blue Iris");
        JSONArray messages=new JSONArray().put(new JSONObject().put("role","user").put("content","Hello"))
            .put(new JSONObject().put("role","assistant").put("content","Hello again"));
        JSONObject legacy=new JSONObject().put("name","Legacy").put("records",records).put("chat",messages);
        Class<?> vault=activity.getClassLoader().loadClass("com.synbios.companion.PortableVault");
        String encrypted=(String)vault.getMethod("seal",String.class,char[].class)
            .invoke(null,legacy.toString(),secret.toCharArray());
        check(encrypted.startsWith("SV1:")&&!encrypted.contains("Blue Iris"),"encrypted synthetic RC-format archive");
        click("GENESIS");click("Encrypted backup");dialog("Restore from pasted backup");
        edit(0,secret);edit(1,encrypted);dialog("Restore");idle();
        owner=(String)field("selectedId");
        check(!owner.equals(parent),"legacy paste restored into a fresh identity");
        check(data("context").getString(0).contains("Blue Iris")&&data("chat").length()==2,
            "legacy note and complete conversation imported");
        check(data("evolution").getJSONObject(0).getJSONArray("grants").length()==0&&
            data("backend").length()==0&&data("cognitive-revisions").length()==0,
            "legacy export gained no grants, endpoint or invented reviews");
        click("VITA");checkComposer("legacy restore");
        main(()->invoke("selectIdentity",new Class<?>[]{String.class},parent));owner=parent;
    }
    private void link()throws Exception{
        click("NEXUS");
        main(()->{((EditText)field("endpoint")).setText("http://127.0.0.1:11434");((EditText)field("model")).setText("test-local");((Spinner)field("mode")).setSelection(2);});
        click("Save model settings");int count=data("chat").length();send("Once upon a time");
        if(data("chat").length()!=count+2)throw new AssertionError("LINK "+((TextView)field("status")).getText());
        JSONObject answer=data("chat").getJSONObject(count+1);
        check(answer.getString("route").equals("LINK")&&!answer.getString("content").trim().isEmpty(),"LINK Send and encrypted response over loopback");
        click("NEXUS");main(()->{((EditText)field("endpoint")).setText("");((Spinner)field("mode")).setSelection(0);});click("Save model settings");
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            if(!"ranchu".equals(android.os.Build.HARDWARE)&&!"goldfish".equals(android.os.Build.HARDWARE))
                throw new AssertionError("Use a disposable emulator profile");
            windows=getUiAutomation();
            String pkg=getTargetContext().getPackageName();
            Intent intent=new Intent().setClassName(pkg,"com.synbios.companion.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity=startActivitySync(intent);waitForIdleSync();SystemClock.sleep(400);
            settings=activity.getSharedPreferences("synbios",Context.MODE_PRIVATE);
            owner=(String)field("selectedId");check(owner!=null&&!owner.isEmpty(),"activity launch with an encrypted identity");
            if("first".equals(phase)&&!settings.getString("test.owner","").isEmpty())throw new AssertionError("Use fresh test data");
            switch(phase){
                case "starter":starter();break;
                case "worlds":worlds();break;
                case "map":map();break;
                case "review":review();break;
                case "privacy":privacy();break;
                case "first":first();break;
                case "avatar":avatar();break;
                case "update":update();break;
                case "restart":restart();break;
                case "generation":generation();break;
                case "vault":vault();break;
                case "sharing":sharing();break;
                case "legacy":legacy();break;
                case "link":link();break;
                default:throw new AssertionError("Unknown phase");
            }
            result.putString("stream","\n"+results+"PASS "+phase+" ("+checks+" checks)\n");
            finish(Activity.RESULT_OK,result);
        }catch(Throwable failure){
            result.putString("stream","\n"+results+"FAIL "+phase+" "+android.util.Log.getStackTraceString(failure));finish(Activity.RESULT_CANCELED,result);
        }
    }
}
