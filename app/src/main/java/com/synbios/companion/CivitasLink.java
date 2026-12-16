package com.synbios.companion;

import org.json.*;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/** One exchange per randomly keyed invite. Not peer identity authentication or a remote control channel. */
public final class CivitasLink {
    private CivitasLink(){}
    static final int MAX_FRAME=8192;
    private static final SecureRandom RANDOM=new SecureRandom();
    private static InetAddress address(String ip)throws IOException{
        if(ip==null||!ip.matches("(0|[1-9][0-9]{0,2})(\\.(0|[1-9][0-9]{0,2})){3}"))throw new IOException("Use a literal private IPv4.");
        String[] parts=ip.split("\\.");byte[] b=new byte[4];int[] n=new int[4];
        for(int i=0;i<4;i++){n[i]=Integer.parseInt(parts[i]);if(n[i]>255)throw new IOException("Invalid IPv4.");b[i]=(byte)n[i];}
        if(!(n[0]==127||n[0]==10||(n[0]==172&&n[1]>=16&&n[1]<=31)||(n[0]==192&&n[1]==168)))
            throw new IOException("Private IPv4 or loopback only.");
        if(n[3]==0||n[3]==255)throw new IOException("Use a device address, not a network or broadcast address.");
        return InetAddress.getByAddress(b);
    }
    public static void validateEndpoint(String ip,int port)throws IOException{
        address(ip);if(port<1||port>65535)throw new IOException("Invalid port.");
    }
    private static byte[] key(String code)throws IOException{
        try{
            if(code==null||!code.matches("[A-Za-z0-9_-]{43}"))throw new IllegalArgumentException();
            byte[] b=Base64.getUrlDecoder().decode(code);
            if(b.length!=32||!Base64.getUrlEncoder().withoutPadding().encodeToString(b).equals(code))throw new IllegalArgumentException();
            return b;
        }catch(IllegalArgumentException e){throw new IOException("Invalid invitation.");}
    }
    static byte[] seal(byte[] key,String direction,String json)throws Exception{
        byte[] plain=json.getBytes(StandardCharsets.UTF_8);
        if(plain.length>MAX_FRAME-28)throw new IOException("Snapshot too large.");
        byte[] nonce=new byte[12];RANDOM.nextBytes(nonce);
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,nonce));
        cipher.updateAAD(("SYNBIOS-CIVITAS-1|"+direction).getBytes(StandardCharsets.UTF_8));
        byte[] encrypted=cipher.doFinal(plain);
        return ByteBuffer.allocate(nonce.length+encrypted.length).put(nonce).put(encrypted).array();
    }
    static JSONObject open(byte[] key,String direction,byte[] frame)throws Exception{
        if(frame.length<28||frame.length>MAX_FRAME)throw new IOException("Invalid frame.");
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,Arrays.copyOf(frame,12)));
        cipher.updateAAD(("SYNBIOS-CIVITAS-1|"+direction).getBytes(StandardCharsets.UTF_8));
        String json=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(cipher.doFinal(frame,12,frame.length-12))).toString();
        // The platform JSON parser is recursive. Bound nesting before handing it authenticated input.
        int depth=0;boolean quoted=false,escape=false;
        for(int i=0;i<json.length();i++){
            char c=json.charAt(i);
            if(quoted){if(escape)escape=false;else if(c=='\\')escape=true;else if(c=='"')quoted=false;}
            else if(c=='"')quoted=true;
            else if(c=='['||c=='{'){if(++depth>4)throw new IOException("Snapshot nesting limit.");}
            else if(c==']'||c=='}'){if(--depth<0)throw new IOException("Invalid JSON.");}
            else if(c=='\''||c=='/'||c=='#')throw new IOException("Invalid JSON.");
        }
        if(quoted||depth!=0)throw new IOException("Invalid JSON.");
        JSONTokener tokener=new JSONTokener(json);Object parsed=tokener.nextValue();
        if(!(parsed instanceof JSONObject)||tokener.nextClean()!=0)throw new IOException("Invalid JSON.");
        return (JSONObject)parsed;
    }
    private static void write(Socket socket,byte[] frame)throws IOException{
        DataOutputStream out=new DataOutputStream(socket.getOutputStream());
        out.writeInt(frame.length);out.write(frame);out.flush();
    }
    // Deadline across all reads, including slowly trickled bytes.
    private static byte[] read(Socket socket,long end)throws IOException{
        InputStream in=socket.getInputStream();byte[] header=take(socket,in,4,end);
        int length=ByteBuffer.wrap(header).getInt();
        if(length<28||length>MAX_FRAME)throw new IOException("Invalid frame length.");
        return take(socket,in,length,end);
    }
    private static byte[] take(Socket socket,InputStream in,int size,long end)throws IOException{
        byte[] bytes=new byte[size];int off=0;
        while(off<size){
            long remaining=TimeUnit.NANOSECONDS.toMillis(end-System.nanoTime());
            if(remaining<=0)throw new SocketTimeoutException("Invitation timed out.");
            socket.setSoTimeout((int)Math.min(remaining,5000));
            int got=in.read(bytes,off,size-off);if(got<0)throw new EOFException();off+=got;
        }
        return bytes;
    }
    public static final class Client implements AutoCloseable{
        private final Socket socket=new Socket(Proxy.NO_PROXY);
        private boolean used;
        public JSONObject exchange(String ip,int port,String code,JSONObject share)throws Exception{
            synchronized(this){if(used||socket.isClosed())throw new IOException("Client closed.");used=true;}
            validateEndpoint(ip,port);Civitas.validate(share);byte[] secret=key(code);
            try{
                socket.connect(new InetSocketAddress(address(ip),port),3000);
                write(socket,seal(secret,"request",share.toString()));
                JSONObject response=open(secret,"response",read(socket,System.nanoTime()+TimeUnit.SECONDS.toNanos(5)));
                if(response.length()!=2||!share.getString("id").equals(response.get("request")))throw new IOException("Response mismatch.");
                JSONObject remote=response.getJSONObject("snapshot");Civitas.validate(remote);return remote;
            }finally{Arrays.fill(secret,(byte)0);close();}
        }
        @Override public void close()throws IOException{socket.close();}
    }
    public static final class Host implements AutoCloseable{
        private final ServerSocket server;
        private final byte[] secret=new byte[32];
        private final JSONObject share;
        private final long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(120);
        private volatile Socket connection;
        private boolean used,closed;
        public Host(String bind,JSONObject share)throws Exception{
            Civitas.validate(share);this.share=new JSONObject(share.toString());RANDOM.nextBytes(secret);
            server=new ServerSocket();
            try{server.bind(new InetSocketAddress(address(bind),0),4);}catch(Exception e){close();throw e;}
        }
        public int port(){return server.getLocalPort();}
        public synchronized String code(){if(closed)throw new IllegalStateException("Invitation closed.");return Base64.getUrlEncoder().withoutPadding().encodeToString(secret);}
        public JSONObject await()throws Exception{
            byte[] local;
            synchronized(this){if(used||closed)throw new IOException("Invitation closed.");used=true;local=secret.clone();}
            try{
                for(int attempts=0;attempts<8;attempts++){
                    long remain=TimeUnit.NANOSECONDS.toMillis(deadline-System.nanoTime());
                    if(remain<=0)throw new SocketTimeoutException("Invitation expired.");
                    server.setSoTimeout((int)remain);
                    try(Socket socket=server.accept()){
                        synchronized(this){if(closed)throw new IOException("Invitation closed.");connection=socket;}
                        JSONObject request;
                        try{
                            address(socket.getInetAddress().getHostAddress());
                            request=open(local,"request",read(socket,Math.min(deadline,System.nanoTime()+TimeUnit.SECONDS.toNanos(4))));
                            Civitas.validate(request);
                        }catch(Exception invalid){continue;}
                        // Consume the invitation once authentication and schema validation succeed,
                        // even if the response cannot reach the peer.
                        JSONObject response=new JSONObject().put("request",request.getString("id")).put("snapshot",share);
                        write(socket,seal(local,"response",response.toString()));
                        return request;
                    }finally{connection=null;}
                }
                throw new IOException("Invitation attempt limit reached.");
            }finally{Arrays.fill(local,(byte)0);close();}
        }
        @Override public synchronized void close()throws IOException{
            if(closed)return;closed=true;Arrays.fill(secret,(byte)0);
            try{server.close();}finally{if(connection!=null)connection.close();}
        }
    }
}
