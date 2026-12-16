package com.synbios.companion;

import org.json.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Data-only, bounded OBJ subset. No material libraries, textures, external references or code. */
public final class AvatarAssets {
    public static final int MAX_BYTES=131072,MAX_VERTICES=512,MAX_TRIANGLES=384;
    static final int BODY=0,EYES=1,MOUTH=2,TAIL=3,ACCENT=4,TRIM=5;
    private static final String[] GROUPS={"body","eyes","mouth","tail","accent","trim"};
    private static final String[] SLOTS={"companion","familiar"};
    private AvatarAssets(){}
    public static final class Model {
        final float[] vertices;
        final int[] faces;
        private Model(float[] v,int[] f){vertices=v;faces=f;}
        public int vertices(){return vertices.length/3;}
        public int triangles(){return faces.length/4;}
        public int animatedTriangles(){int n=0;for(int i=3;i<faces.length;i+=4)if(faces[i]>=EYES&&faces[i]<=TAIL)n++;return n;}
        private JSONObject json()throws JSONException{
            JSONArray v=new JSONArray(),f=new JSONArray();
            for(float x:vertices)v.put((double)x);
            for(int x:faces)f.put(x);
            return new JSONObject().put("vertices",v).put("faces",f);
        }
    }
    public static final class Pair {
        public final Model companion,familiar;
        private Pair(Model a,Model b){companion=a;familiar=b;}
        public Model at(int slot){validateSlot(slot);return slot==0?companion:familiar;}
        public boolean custom(){return companion!=null||familiar!=null;}
        public String summary(){
            return "Companion: "+describe(companion)+"\nFamiliar: "+describe(familiar);
        }
        private static String describe(Model m){
            return m==null?"Built-in":m.vertices()+" vertices · "+m.triangles()+" triangles · "+m.animatedTriangles()+" animated-group triangles";
        }
    }
    private static void validateSlot(int slot){if(slot<0||slot>=SLOTS.length)throw new IllegalArgumentException("Invalid model slot");}
    public static Pair read(JSONArray record)throws JSONException{
        if(record.length()==0)return new Pair(null,null);
        if(record.length()!=1)throw new JSONException("Invalid asset record.");
        JSONObject row=record.getJSONObject(0);
        Object version=row.get("schema");
        if(!(version instanceof Integer||version instanceof Long)||((Number)version).longValue()!=1||
                row.length()!=3||!row.has("companion")||!row.has("familiar"))throw new JSONException("Invalid asset schema.");
        return new Pair(row.isNull("companion")?null:fromJson(row.getJSONObject("companion")),
            row.isNull("familiar")?null:fromJson(row.getJSONObject("familiar")));
    }
    public static JSONArray replace(JSONArray old,int slot,Model model)throws JSONException{
        validateSlot(slot);Pair pair=read(old);
        Model a=slot==0?model:pair.companion,b=slot==1?model:pair.familiar;
        if(a==null&&b==null)return new JSONArray();
        return new JSONArray().put(new JSONObject().put("schema",1)
            .put("companion",a==null?JSONObject.NULL:a.json()).put("familiar",b==null?JSONObject.NULL:b.json()));
    }
    private static Model fromJson(JSONObject obj)throws JSONException{
        if(obj.length()!=2)throw new JSONException("Invalid model.");
        JSONArray v=obj.getJSONArray("vertices"),f=obj.getJSONArray("faces");
        if(v.length()<9||v.length()%3!=0||v.length()>MAX_VERTICES*3||f.length()<4||f.length()%4!=0||f.length()>MAX_TRIANGLES*4)
            throw new JSONException("Model exceeds limits.");
        float[] vertices=new float[v.length()];int[] faces=new int[f.length()];
        for(int i=0;i<v.length();i++){
            Object x=v.get(i);
            if(!(x instanceof Number))throw new JSONException("Invalid vertex.");
            double d=((Number)x).doubleValue();
            if(Double.isNaN(d)||Double.isInfinite(d)||Math.abs(d)>1.000001)throw new JSONException("Invalid normalized vertex.");
            vertices[i]=(float)d;
        }
        for(int i=0;i<f.length();i++){
            Object x=f.get(i);
            if(!(x instanceof Integer||x instanceof Long))throw new JSONException("Invalid face index.");
            long n=((Number)x).longValue();int max=i%4==3?GROUPS.length-1:vertices.length/3-1;
            if(n<0||n>max)throw new JSONException("Invalid face index.");
            faces[i]=(int)n;
        }
        try{validateGeometry(vertices,faces);}catch(IOException e){throw new JSONException(e.getMessage());}
        return new Model(vertices,faces);
    }
    /** Caller owns the stream. A bounded parse checks cancellation before each read and line. */
    public static Model parse(InputStream input,BooleanSupplier cancelled)throws Exception{
        if(input==null)throw new IOException("Missing OBJ.");
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] buf=new byte[4096];
        while(true){
            if(cancelled.getAsBoolean())throw new InterruptedIOException("Import cancelled.");
            int n=input.read(buf);
            if(n<0)break;
            if(n==0){int b=input.read();if(b<0)break;out.write(b);}
            else out.write(buf,0,n);
            if(out.size()>MAX_BYTES)throw new IOException("OBJ exceeds 128 KiB.");
        }
        String text=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(out.toByteArray())).toString();
        return parseText(text,cancelled);
    }
    private static Model parseText(String text,BooleanSupplier cancelled)throws IOException{
        List<double[]> points=new ArrayList<>();List<int[]> tris=new ArrayList<>();int group=BODY,lines=0;
        for(String raw:text.split("\\r?\\n",-1)){
            if(cancelled.getAsBoolean())throw new InterruptedIOException("Import cancelled.");
            if(++lines>4096||raw.length()>512||raw.indexOf('\0')>=0)throw new IOException("OBJ line limit.");
            int comment=raw.indexOf('#');String line=(comment>=0?raw.substring(0,comment):raw).trim();
            if(line.isEmpty())continue;
            String[] t=line.split("\\s+");String op=t[0];
            if("v".equals(op)){
                if(t.length!=4||points.size()>=MAX_VERTICES)throw new IOException("Use at most 512 XYZ vertices.");
                double[] xyz=new double[3];
                for(int i=0;i<3;i++){
                    if(!t[i+1].matches("[+-]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]+)?"))
                        throw new IOException("Invalid coordinate.");
                    try{xyz[i]=Double.parseDouble(t[i+1]);}catch(NumberFormatException e){throw new IOException("Invalid coordinate.");}
                    if(Double.isNaN(xyz[i])||Double.isInfinite(xyz[i])||Math.abs(xyz[i])>1e6)throw new IOException("Coordinate exceeds range.");
                }
                points.add(xyz);
            }else if("f".equals(op)){
                if(t.length!=4||tris.size()>=MAX_TRIANGLES)throw new IOException("Use at most 384 triangular faces.");
                int[] face=new int[4];face[3]=group;
                for(int i=0;i<3;i++){
                    try{
                        if(!t[i+1].matches("-?[1-9][0-9]*"))throw new NumberFormatException();
                        int index=Integer.parseInt(t[i+1]);face[i]=index>0?index-1:points.size()+index;
                    }catch(NumberFormatException e){throw new IOException("Use vertex-only face indices.");}
                    if(face[i]<0||face[i]>=points.size())throw new IOException("Face references missing vertex.");
                }
                tris.add(face);
            }else if("g".equals(op)){
                if(t.length!=2)throw new IOException("Use a single named group.");
                group=-1;for(int i=0;i<GROUPS.length;i++)if(GROUPS[i].equals(t[1]))group=i;
                if(group<0)throw new IOException("Unknown animation group.");
            }else{
                throw new IOException("Unsupported OBJ record. Only v, f and g are accepted.");
            }
        }
        if(points.size()<3||tris.isEmpty())throw new IOException("OBJ has no mesh.");
        double[] min=points.get(0).clone(),max=min.clone();
        for(double[] p:points)for(int j=0;j<3;j++){min[j]=Math.min(min[j],p[j]);max[j]=Math.max(max[j],p[j]);}
        double radius=Math.max(max[0]-min[0],Math.max(max[1]-min[1],max[2]-min[2]))/2;
        if(radius<1e-8)throw new IOException("Empty geometry.");
        float[] v=new float[points.size()*3];int[] f=new int[tris.size()*4];
        for(int i=0;i<points.size();i++)for(int j=0;j<3;j++)v[i*3+j]=(float)((points.get(i)[j]-(min[j]+max[j])/2)/radius);
        for(int i=0;i<tris.size();i++)System.arraycopy(tris.get(i),0,f,i*4,4);
        validateGeometry(v,f);return new Model(v,f);
    }
    private static void validateGeometry(float[] v,int[] f)throws IOException{
        boolean[] used=new boolean[v.length/3];
        for(int i=0;i<f.length;i+=4){
            int a=f[i]*3,b=f[i+1]*3,c=f[i+2]*3;
            used[f[i]]=used[f[i+1]]=used[f[i+2]]=true;
            float ux=v[b]-v[a],uy=v[b+1]-v[a+1],uz=v[b+2]-v[a+2];
            float wx=v[c]-v[a],wy=v[c+1]-v[a+1],wz=v[c+2]-v[a+2];
            float x=uy*wz-uz*wy,y=uz*wx-ux*wz,z=ux*wy-uy*wx;
            if(x*x+y*y+z*z<1e-10f)throw new IOException("Degenerate triangle.");
        }
        for(boolean value:used)if(!value)throw new IOException("Remove unreferenced vertices.");
    }
}
