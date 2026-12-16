package com.synbios.desktop;
import org.json.JSONObject;
import javax.swing.*;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.Comparator;
import java.util.concurrent.atomic.AtomicReference;
import java.io.IOException;

public final class DesktopPanelTest {
    static int checks;
    static void check(boolean b){if(!b)throw new AssertionError("Desktop UI assertion "+(checks+1));checks++;}
    static void layout(Container c){c.doLayout();for(Component child:c.getComponents())if(child instanceof Container)layout((Container)child);}
    static void idle(DesktopPanel panel)throws Exception{
        long time=System.nanoTime();
        while(true){
            AtomicReference<Boolean> active=new AtomicReference<>();
            SwingUtilities.invokeAndWait(()->active.set(panel.isBusy()));
            if(!active.get())return;
            if(System.nanoTime()-time>150_000_000_000L)throw new AssertionError("Desktop UI operation timed out");
            Thread.sleep(40);
        }
    }
    public static void main(String[] args)throws Exception{
        Path root=Files.createTempDirectory("synbios-ui-test");
        char[] pass="synthetic ui test password".toCharArray();
        Path vault=root.resolve("demo.syd");AtomicReference<DesktopPanel> ref=new AtomicReference<>();
        java.util.concurrent.atomic.AtomicInteger backendCalls=new java.util.concurrent.atomic.AtomicInteger();
        try{
            DesktopVault v=DesktopVault.create(vault,pass,"SYNBIOS");
            SwingUtilities.invokeAndWait(()->{
                DesktopPanel p=new DesktopPanel((route,model,port,owner,messages)->{
                    backendCalls.incrementAndGet();
                    String latest=messages.getJSONObject(messages.length()-1).getString("content");
                    if(latest.equals("deliberate failure"))throw new IOException("Injected failure");
                    return DesktopModel.nativeStarter(new File(System.getenv("CORTEX_HOST")),new File(System.getenv("WORK"),"starter.gguf"),owner,messages);
                },true);
                ref.set(p);check(!p.send.isEnabled()&&!p.addNote.isEnabled());
                p.attach(v);check(p.send.isEnabled()&&p.addNote.isEnabled());
                check(p.tabs.getTabCount()==5&&p.gardenActions[3].isEnabled());
                p.note.setText("Garden flower is Blue Iris");p.addNote.doClick();
                check(p.isBusy()&&!p.send.isEnabled());
            });
            DesktopPanel p=ref.get();idle(p);
            SwingUtilities.invokeAndWait(()->{
                check(p.notes.getText().contains("Blue Iris"));check(p.note.getText().isEmpty());
                check(p.status.getText().equals("Note saved."));
                p.note.setText("Favourite colour = Violet");p.addNote.doClick();
            });
            idle(p);
            SwingUtilities.invokeAndWait(()->{
                p.input.setText("/recall favourite colour");p.send.doClick();
            });
            idle(p);
            SwingUtilities.invokeAndWait(()->{
                check(p.localResult.getText().contains("Violet")&&backendCalls.get()==0&&p.transcript.getText().isEmpty());
                p.recordHypothesis("Garden","Iris blooms");
            });
            idle(p);
            SwingUtilities.invokeAndWait(()->{p.recordEvidence("Iris blooms","Observation one","supports",true);});
            idle(p);
            DesktopVault.Review review=v.previewReview();
            SwingUtilities.invokeAndWait(()->{p.saveReview(review);});
            idle(p);
            SwingUtilities.invokeAndWait(()->{
                p.input.setText("/belief Garden");p.send.doClick();
            });
            idle(p);
            SwingUtilities.invokeAndWait(()->{
                check(p.localResult.getText().contains("SUPPORTED")&&backendCalls.get()==0&&p.transcript.getText().isEmpty());
                p.importAsset(Paths.get("assets/examples/Prism-Companion.obj"),0);check(p.isBusy()&&!p.assetButtons[0].isEnabled());
            });
            idle(p);
            SwingUtilities.invokeAndWait(()->{
                check(p.assetStatus.getText().contains("triangles")&&p.assetStatus.getText().contains("Familiar: Built-in"));
                p.importAsset(Paths.get("assets/examples/Prism-Familiar.obj"),1);
            });
            idle(p);
            SwingUtilities.invokeAndWait(()->{
                check(!p.assetStatus.getText().contains("Built-in"));p.tabs.setSelectedIndex(4);
                if(args.length>0){
                    p.setSize(1250,780);layout(p);BufferedImage image=new BufferedImage(1250,780,BufferedImage.TYPE_INT_RGB);
                    Graphics2D g=image.createGraphics();p.printAll(g);g.dispose();
                    try{ImageIO.write(image,"png",new File(args[0]+".assets.png"));}catch(IOException e){throw new RuntimeException(e);}
                }
                p.resetAsset(1);
            });
            idle(p);
            SwingUtilities.invokeAndWait(()->{
                check(p.assetStatus.getText().contains("Familiar: Built-in")&&p.assetStatus.getText().contains("Companion: "));
                p.tabs.setSelectedIndex(0);p.input.setText("What is the capital of France?");p.send.doClick();check(p.isBusy()&&!p.send.isEnabled());
            });
            idle(p);
            SwingUtilities.invokeAndWait(()->{
                check(p.transcript.getText().contains("capital of France"));check(p.input.getText().isEmpty());
                check(p.status.getText().equals("Reply saved to the encrypted identity."));
                if(args.length>0){
                    p.setSize(1250,780);layout(p);BufferedImage image=new BufferedImage(1250,780,BufferedImage.TYPE_INT_RGB);
                    Graphics2D g=image.createGraphics();p.printAll(g);g.dispose();
                    try{ImageIO.write(image,"png",new File(args[0]));}catch(IOException e){throw new RuntimeException(e);}
                }
                p.tabs.setSelectedIndex(2);p.gardenActions[3].doClick();
            });
            idle(p);
            SwingUtilities.invokeAndWait(()->{
                check(p.garden.getText().contains("Round 1"));
                if(args.length>0){
                    p.setSize(1250,780);layout(p);BufferedImage image=new BufferedImage(1250,780,BufferedImage.TYPE_INT_RGB);
                    Graphics2D g=image.createGraphics();p.printAll(g);g.dispose();
                    try{ImageIO.write(image,"png",new File(args[0]+".eden.png"));}catch(IOException e){throw new RuntimeException(e);}
                }
                p.input.setText("deliberate failure");p.send.doClick();
            });
            idle(p);
            SwingUtilities.invokeAndWait(()->{
                check(p.input.getText().equals("deliberate failure"));
                check(p.status.getText().startsWith("Operation failed."));
                check(!p.transcript.getText().contains("deliberate failure"));
                p.input.setText("");
                check(p.lock());check(p.garden.getText().isEmpty()&&!p.host.isEnabled());check(p.localResult.getText().isEmpty()&&p.beliefStatus.getText().isEmpty());check(p.assetStatus.getText().isEmpty()&&!p.assetButtons[0].isEnabled());check(!p.send.isEnabled()&&p.transcript.getText().isEmpty()&&p.notes.getText().isEmpty());
            });
            try(DesktopVault after=DesktopVault.open(vault,pass)){
                JSONObject a=after.snapshot();check(a.getJSONArray("chat").length()==2);
                check(a.getJSONObject("records").getJSONArray("context").getString(0).contains("Blue Iris"));
                check(a.getJSONObject("records").getJSONArray("cognitive-revisions").length()==1);
                check(a.getJSONObject("records").getJSONArray("habitat").getJSONObject(0).getJSONObject("settlement").getInt("round")==1);
                check(com.synbios.companion.AvatarAssets.read(a.getJSONObject("records").getJSONArray("avatar-assets")).companion!=null);
                check(com.synbios.companion.AvatarAssets.read(a.getJSONObject("records").getJSONArray("avatar-assets")).familiar==null);
            }
            System.out.println(checks+" desktop UI-to-vault and native-model assertions passed (headless Swing interaction).");
        }finally{
            if(ref.get()!=null)SwingUtilities.invokeAndWait(()->ref.get().lock());
            try(java.util.stream.Stream<Path> paths=Files.walk(root)){
                for(Path path:(Iterable<Path>)paths.sorted(Comparator.reverseOrder())::iterator)Files.deleteIfExists(path);
            }
        }
    }
}
