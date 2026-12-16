package com.synbios.desktop;

import com.synbios.companion.Archive;
import com.synbios.companion.AvatarAssets;
import com.synbios.companion.Learning;
import com.synbios.companion.Civitas;
import com.synbios.companion.Habitat;
import com.synbios.companion.Settlement;
import com.synbios.companion.IdentityRules;
import com.synbios.companion.PortableVault;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Arrays;

/** One explicitly selected encrypted identity. Not a live sync or Android data editor. */
public final class DesktopVault implements AutoCloseable {
    private static final int MAX=16_000_000;
    private final Path file;
    private final char[] password;
    private final FileChannel lockChannel;
    private final FileLock lock;
    private JSONObject data;
    private String revision;
    private boolean closed;

    private DesktopVault(Path target,char[] secret) throws Exception {
        if(secret==null||secret.length<12)throw new IllegalArgumentException("Use at least 12 characters.");
        file=target.toAbsolutePath().normalize();
        if(Files.isSymbolicLink(file)||!Files.isDirectory(file.getParent()))throw new IOException("Choose an ordinary file in an existing folder.");
        Path marker=file.resolveSibling(file.getFileName()+".lock");
        if(Files.isSymbolicLink(marker))throw new IOException("Lock must not be a symbolic link.");
        FileChannel ch=FileChannel.open(marker,StandardOpenOption.CREATE,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS);
        FileLock held=null;
        try {
            held=ch.tryLock();
            if(held==null)throw new IOException("Identity is already open.");
        }catch(Exception failure){ch.close();throw new IOException("Identity is already open or cannot be locked.",failure);}
        lockChannel=ch;lock=held;password=secret.clone();
    }
    private static JSONObject empty(String name)throws Exception{
        JSONObject records=new JSONObject();
        for(String kind:Archive.kinds())records.put(kind,new JSONArray());
        return Archive.pack(name,new JSONArray(),records);
    }
    private static JSONObject wrapper(JSONObject archive)throws Exception{
        return new JSONObject().put("desktopSchema",1).put("identityId",IdentityRules.newId()).put("archive",archive);
    }
    public static DesktopVault create(Path file,char[] secret,String name)throws Exception{
        return newVault(file,secret,empty(name));
    }
    /** Restore a portable copy only, never write the source backup. */
    public static DesktopVault importMobile(Path source,char[] oldSecret,Path target,char[] newSecret)throws Exception{
        if(source.toAbsolutePath().normalize().equals(target.toAbsolutePath().normalize())||Files.exists(target))
            throw new IOException("Import requires a new desktop vault file.");
        JSONObject restored=Archive.restore(PortableVault.open(read(source),oldSecret));
        return newVault(target,newSecret,restored);
    }
    private static DesktopVault newVault(Path file,char[] secret,JSONObject archive)throws Exception{
        DesktopVault v=new DesktopVault(file,secret);
        try{v.commit(wrapper(archive),true);return v;}catch(Exception e){v.close();throw e;}
    }
    public static DesktopVault open(Path file,char[] secret)throws Exception{
        DesktopVault v=new DesktopVault(file,secret);
        try{
            String ciphertext=read(v.file);
            JSONObject doc=new JSONObject(PortableVault.open(ciphertext,v.password));
            if(doc.getInt("desktopSchema")!=1||PortableVault.owner(doc.getString("identityId"))==null)
                throw new IOException("Not a SYNBIOS desktop vault.");
            JSONObject archive=doc.getJSONObject("archive");
            // Validate through the Android schema; do not replace stored module IDs on every open.
            Archive.restore(archive.toString());
            if(!archive.getJSONObject("records").has("civitas"))archive.getJSONObject("records").put("civitas",new JSONArray());
            if(!archive.getJSONObject("records").has("avatar-assets"))archive.getJSONObject("records").put("avatar-assets",new JSONArray());
            v.data=doc;v.revision=Archive.fingerprint(ciphertext);
            return v;
        }catch(Exception e){v.close();throw e;}
    }
    private static String read(Path path)throws Exception{
        if(Files.isSymbolicLink(path)||!Files.isRegularFile(path)||Files.size(path)>MAX)
            throw new IOException("Invalid or oversized vault.");
        try(java.io.InputStream in=Files.newInputStream(path)){
            byte[] bytes=in.readNBytes(MAX+1);
            if(bytes.length>MAX)throw new IOException("Vault exceeds limit.");
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        }
    }
    private static void write(Path target,String ciphertext,boolean fresh)throws Exception{
        byte[] bytes=ciphertext.getBytes(StandardCharsets.UTF_8);
        if(bytes.length>MAX)throw new IOException("Vault exceeds limit; export and archive old history first.");
        Path temp=Files.createTempFile(target.getParent(),".synbios-",".tmp");
        try{
            try(FileChannel out=FileChannel.open(temp,StandardOpenOption.WRITE)){
                ByteBuffer b=ByteBuffer.wrap(bytes);while(b.hasRemaining())out.write(b);out.force(true);
            }
            if(fresh){
                // Non-replacing move: an existing destination is an error.
                Files.move(temp,target);
            }else{
                // Fail safely rather than write in place on a filesystem without atomic replacement.
                Files.move(temp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            }
        }finally{Files.deleteIfExists(temp);}
    }
    private synchronized void commit(JSONObject next,boolean fresh)throws Exception{
        ensureOpen();
        if(fresh&&Files.exists(file,LinkOption.NOFOLLOW_LINKS))throw new FileAlreadyExistsException(file.toString());
        if(!fresh&&!Archive.fingerprint(read(file)).equals(revision))
            throw new IOException("Vault changed outside this session; reopen it before saving.");
        String ciphertext=PortableVault.seal(next.toString(),password);
        write(file,ciphertext,fresh);
        data=next;revision=Archive.fingerprint(ciphertext);
    }
    private void ensureOpen()throws IOException{if(closed)throw new IOException("Vault is locked.");}
    public synchronized JSONObject snapshot()throws Exception{
        ensureOpen();return new JSONObject(data.getJSONObject("archive").toString());
    }
    public synchronized String identityId()throws Exception{ensureOpen();return data.getString("identityId");}
    public synchronized void exchange(String user,String reply)throws Exception{
        validateText(user,4000);validateText(reply,16000);
        ensureOpen();JSONObject next=new JSONObject(data.toString());
        next.getJSONObject("archive").getJSONArray("chat")
            .put(new JSONObject().put("role","user").put("content",user))
            .put(new JSONObject().put("role","assistant").put("content",reply));
        commit(next,false);
    }
    public synchronized void addNote(String note)throws Exception{
        validateText(note,4000);ensureOpen();JSONObject next=new JSONObject(data.toString());
        next.getJSONObject("archive").getJSONObject("records").getJSONArray("context").put(note);
        commit(next,false);
    }
    public synchronized void garden(int scene,int action,long now)throws Exception{
        ensureOpen();
        if(now<0||scene < -1||scene>=Habitat.SCENES.length||action < -1||action>4)
            throw new IllegalArgumentException("Invalid garden action.");
        JSONObject next=new JSONObject(data.toString()),records=next.getJSONObject("archive").getJSONObject("records");
        JSONObject h=Habitat.read(records.getJSONArray("habitat"));
        JSONObject residents=h.has("settlement")?h.getJSONObject("settlement"):Settlement.create(now);
        h.put("settlement",residents);
        Settlement.catchUp(residents,now);
        if(scene>=0)h.put("scene",scene);
        if(action>=0&&action<3)h=Habitat.act(h,action,now);
        else if(action==3)Settlement.tick(residents);
        else if(action==4)Settlement.toggle(residents,now);
        records.put("habitat",new JSONArray().put(h));commit(next,false);
    }
    public synchronized JSONObject publicSnapshot(String alias)throws Exception{
        return Civitas.snapshot(snapshot().getJSONObject("records").getJSONArray("habitat"),alias);
    }
    public synchronized void receiveSnapshot(JSONObject remote)throws Exception{
        ensureOpen();JSONObject next=new JSONObject(data.toString()),records=next.getJSONObject("archive").getJSONObject("records");
        JSONArray existing=records.optJSONArray("civitas");
        records.put("civitas",Civitas.receive(existing==null?new JSONArray():existing,remote));commit(next,false);
    }
    public synchronized void setAvatarAsset(int slot,AvatarAssets.Model model)throws Exception{
        ensureOpen();JSONObject next=new JSONObject(data.toString()),records=next.getJSONObject("archive").getJSONObject("records");
        JSONArray existing=records.optJSONArray("avatar-assets");
        records.put("avatar-assets",AvatarAssets.replace(existing==null?new JSONArray():existing,slot,model));commit(next,false);
    }
    public synchronized void addHypothesis(String topic,String claim)throws Exception{
        validateText(topic,200);validateText(claim,2000);ensureOpen();
        JSONObject next=new JSONObject(data.toString()),r=next.getJSONObject("archive").getJSONObject("records");
        JSONArray hypotheses=r.getJSONArray("hypotheses");
        if(hypotheses.length()>=500)throw new IOException("Hypothesis limit reached.");
        hypotheses.put(new JSONObject().put("id",IdentityRules.newId()).put("topic",topic.trim()).put("claim",claim.trim()).put("revisions",new JSONArray()));
        commit(next,false);
    }
    public synchronized void recordEvidence(String claim,String source,String stance,boolean reviewed)throws Exception{
        validateText(claim,2000);validateText(source,1000);ensureOpen();
        if(!"supports".equals(stance)&&!"opposes".equals(stance))throw new IllegalArgumentException("Invalid stance.");
        JSONObject next=new JSONObject(data.toString()),r=next.getJSONObject("archive").getJSONObject("records");
        JSONArray evidence=r.getJSONArray("evidence");
        if(evidence.length()>=1000)throw new IOException("Evidence limit reached.");
        evidence.put(new JSONObject().put("claim",claim.trim()).put("source",source.trim()).put("stance",stance).put("reviewed",reviewed));
        commit(next,false);
    }
    public synchronized void retractEvidence(int index)throws Exception{
        ensureOpen();JSONObject next=new JSONObject(data.toString()),r=next.getJSONObject("archive").getJSONObject("records");
        JSONObject evidence=r.getJSONArray("evidence").getJSONObject(index);
        if(evidence.optBoolean("retracted"))throw new IOException("Evidence already retracted.");
        evidence.put("retracted",true);commit(next,false);
    }
    public static final class Review {
        public final String report;
        private final String owner,revision;
        private Review(String report,String owner,String revision){this.report=report;this.owner=owner;this.revision=revision;}
    }
    private static String reviewRevision(JSONObject r)throws Exception{
        return Archive.fingerprint(new JSONArray().put(r.getJSONArray("hypotheses")).put(r.getJSONArray("evidence")).put(r.getJSONArray("cognitive-revisions")).toString());
    }
    public synchronized Review previewReview()throws Exception{
        JSONObject r=snapshot().getJSONObject("records");String owner=identityId();
        if(r.getJSONArray("hypotheses").length()==0)throw new IOException("Add a hypothesis first.");
        JSONArray beliefs=Learning.review(owner,r.getJSONArray("hypotheses"),r.getJSONArray("evidence"));
        return new Review(Learning.report(beliefs,Learning.latest(r.getJSONArray("cognitive-revisions")),""),owner,reviewRevision(r));
    }
    public synchronized void saveReview(Review approved)throws Exception{
        ensureOpen();JSONObject next=new JSONObject(data.toString()),r=next.getJSONObject("archive").getJSONObject("records");
        if(approved==null||!identityId().equals(approved.owner)||!reviewRevision(r).equals(approved.revision))throw new IOException("Review data changed. Preview again.");
        JSONArray ledger=r.getJSONArray("cognitive-revisions");
        if(ledger.length()>=100)throw new IOException("Review limit reached.");
        ledger.put(new JSONObject().put("time",System.currentTimeMillis())
            .put("beliefs",Learning.review(identityId(),r.getJSONArray("hypotheses"),r.getJSONArray("evidence"))));
        commit(next,false);
    }
    public static void validateText(String value,int limit){
        if(value==null||value.trim().isEmpty()||value.codePointCount(0,value.length())>limit)
            throw new IllegalArgumentException("Enter 1–"+limit+" characters.");
    }
    public synchronized void exportMobile(Path target,char[] exportSecret)throws Exception{
        ensureOpen();Path dest=target.toAbsolutePath().normalize();
        if(Files.exists(dest,LinkOption.NOFOLLOW_LINKS)||!Files.isDirectory(dest.getParent()))
            throw new IOException("Choose a new backup file.");
        // Exactly the allowlisted Android archive; desktop identity ID and lock never leave this vault.
        JSONObject portable=Archive.restore(snapshot().toString());
        write(dest,PortableVault.seal(portable.toString(),exportSecret),true);
    }
    @Override public synchronized void close()throws IOException{
        if(closed)return;
        closed=true;data=null;Arrays.fill(password,'\0');
        try{lock.release();}finally{lockChannel.close();}
    }
}
