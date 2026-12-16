package com.synbios.companion;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.concurrent.*;
import java.util.Base64;

public final class CivitasTest {
    private static int n;
    interface Attempt {void run()throws Exception;}
    static void check(boolean good){if(!good)throw new AssertionError("Assertion "+n);n++;}
    static void reject(Attempt a)throws Exception{boolean rejected=false;try{a.run();}catch(Exception e){rejected=true;}check(rejected);}
    public static void main(String[] args)throws Exception{
        JSONObject settlement=Settlement.create(0);settlement.put("water",23);
        JSONObject habitat=Habitat.read(new JSONArray()).put("settlement",settlement);
        JSONObject a=Civitas.snapshot(new JSONArray().put(habitat),"Twilight Garden");
        JSONObject b=Civitas.snapshot(new JSONArray(),"Riverside");
        check(a.getInt("water")==23);check(a.length()==9);check(!a.has("journal"));check(!a.getString("id").equals(b.getString("id")));
        reject(()->Civitas.snapshot(new JSONArray(),"<html>"));
        reject(()->Civitas.validate(new JSONObject(a.toString()).put("privateNote","secret")));
        reject(()->Civitas.validate(new JSONObject(a.toString()).put("water","23")));
        reject(()->Civitas.validate(new JSONObject(a.toString()).put("round",1.5)));
        reject(()->Civitas.validate(new JSONObject(a.toString()).put("fruit",100)));
        reject(()->Civitas.validate(new JSONObject(a.toString()).put("id","1-1-1-1-1")));
        JSONArray ledger=Civitas.receive(new JSONArray(),a);
        check(ledger.length()==1);reject(()->Civitas.receive(ledger,a));check(ledger.length()==1);
        check(Civitas.history(ledger).contains("Twilight Garden"));
        JSONArray cap=new JSONArray();for(int i=0;i<Civitas.LIMIT;i++)cap.put(Civitas.snapshot(new JSONArray(),"Garden"));
        Civitas.validateLedger(cap);reject(()->Civitas.receive(cap,b));
        JSONObject records=new JSONObject();for(String k:Archive.kinds())records.put(k,new JSONArray());
        records.remove("civitas");
        JSONObject old=Archive.pack("Old",new JSONArray(),records);
        check(Archive.restore(old.toString()).getJSONObject("records").getJSONArray("civitas").length()==0);
        records.put("civitas",ledger);
        check(Archive.restore(Archive.pack("New",new JSONArray(),records).toString()).getJSONObject("records").getJSONArray("civitas").length()==1);
        records.put("civitas",new JSONArray().put(a).put(a));
        reject(()->Archive.restore(Archive.pack("Bad",new JSONArray(),records).toString()));
        for(String ip:new String[]{"8.8.8.8","localhost","::1","0.0.0.0","192.168.1.255","192.168.001.2","172.32.0.1","169.254.1.2"})
            reject(()->CivitasLink.validateEndpoint(ip,9000));
        for(String ip:new String[]{"127.0.0.1","192.168.1.33","172.16.2.3","10.1.2.3"}){CivitasLink.validateEndpoint(ip,9000);check(true);}
        reject(()->CivitasLink.validateEndpoint("127.0.0.1",0));
        byte[] key=new byte[32],frame=CivitasLink.seal(key,"request",a.toString());
        check(CivitasLink.open(key,"request",frame).getString("id").equals(a.getString("id")));
        reject(()->CivitasLink.open(key,"response",frame));
        byte[] tampered=frame.clone();tampered[15]^=1;reject(()->CivitasLink.open(key,"request",tampered));
        reject(()->CivitasLink.open(key,"request",new byte[8193]));
        byte[] deep=CivitasLink.seal(key,"request","{\"a\":[[[[[0]]]]]}");
        reject(()->CivitasLink.open(key,"request",deep));
        ExecutorService worker=Executors.newSingleThreadExecutor();
        try(CivitasLink.Host host=new CivitasLink.Host("127.0.0.1",a)){
            int port=host.port();String code=host.code();
            Future<JSONObject> incoming=worker.submit(host::await);
            try(Socket invalid=new Socket("127.0.0.1",port);DataOutputStream out=new DataOutputStream(invalid.getOutputStream())){out.writeInt(999999);}
            try(CivitasLink.Client invalid=new CivitasLink.Client()){
                reject(()->invalid.exchange("127.0.0.1",port,Base64.getUrlEncoder().withoutPadding().encodeToString(key),b));
            }
            try(CivitasLink.Client client=new CivitasLink.Client()){
                check(client.exchange("127.0.0.1",port,code,b).getString("id").equals(a.getString("id")));
                reject(()->client.exchange("127.0.0.1",port,code,b));
            }
            check(incoming.get(6,TimeUnit.SECONDS).getString("id").equals(b.getString("id")));
            reject(host::await);
            try(CivitasLink.Client replay=new CivitasLink.Client()){reject(()->replay.exchange("127.0.0.1",port,code,b));}
        }finally{worker.shutdownNow();}
        try(CivitasLink.Client client=new CivitasLink.Client()){
            client.close();reject(()->client.exchange("127.0.0.1",1234,"bad",b));
        }
        ExecutorService cancel=Executors.newSingleThreadExecutor();
        try(CivitasLink.Host host=new CivitasLink.Host("127.0.0.1",a)){
            Future<JSONObject> pending=cancel.submit(host::await);host.close();
            reject(()->pending.get(2,TimeUnit.SECONDS));
        }finally{cancel.shutdownNow();}
        System.out.println(n+" CIVITAS strict schema, migration, authenticated loopback and cancellation assertions passed.");
    }
}
