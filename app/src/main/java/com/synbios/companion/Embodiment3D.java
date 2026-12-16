package com.synbios.companion;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Original low-poly 3D companion. Perspective-correct depth rasterization on the
 * CPU, optionally using validated data-only imported geometry, with no GPU, network or platform dependencies. */
public final class Embodiment3D {
    private static final int BODY=0, TRIM=1,EYE=2,PUPIL=3,GEM=4,CAT=5,INNER=6,PINK=7;
    private static final int STILL=0,BLINK=1,MOUTH=2,GAZE=3,TAIL=4,CUSTOM_TAIL=5;
    private static final class Mesh {
        final float[] vertices;
        final int[] triangles;
        Mesh(float[] v,int[] t){vertices=v;triangles=t;}
    }
    private static final Mesh SPHERE=sphere(12,8);
    private static final Mesh FACET=sphere(8,5);
    private static final Mesh EAR=new Mesh(new float[]{-.65f,-1,-.45f, .65f,-1,-.45f,
        .65f,-1,.45f, -.65f,-1,.45f, 0,1,0},
        new int[]{0,1,4,1,2,4,2,3,4,3,0,4,0,3,2,0,2,1});
    private static final Mesh DIAMOND=new Mesh(new float[]{0,1,0,1,0,0,0,0,1,-1,0,0,0,0,-1,0,-1,0},
        new int[]{0,2,1,0,3,2,0,4,3,0,1,4,5,1,2,5,2,3,5,3,4,5,4,1});
    private static final class Part {
        final Mesh mesh;final float x,y,z,sx,sy,sz;final int colour,animation;
        Part(Mesh mesh,float x,float y,float z,float sx,float sy,float sz,int colour,int animation){
            this.mesh=mesh;this.x=x;this.y=y;this.z=z;this.sx=sx;this.sy=sy;this.sz=sz;
            this.colour=colour;this.animation=animation;
        }
    }
    private final List<Part> person=new ArrayList<>(),cat=new ArrayList<>();
    private List<Part> customPerson,customCat;
    private final int width,height;
    private final int[] pixels,palette=new int[8];
    private final float[] depth;
    private final float[] px=new float[AvatarAssets.MAX_VERTICES],py=new float[AvatarAssets.MAX_VERTICES],
        invZ=new float[AvatarAssets.MAX_VERTICES],vx=new float[AvatarAssets.MAX_VERTICES],
        vy=new float[AvatarAssets.MAX_VERTICES],vz=new float[AvatarAssets.MAX_VERTICES];
    public Embodiment3D(int width,int height){
        if(width<80||height<64||width>512||height>512)throw new IllegalArgumentException("Raster size out of range");
        this.width=width;this.height=height;pixels=new int[width*height];depth=new float[pixels.length];
        add(person,FACET,0,-.99f,-.10f,.83f,.40f,.39f,BODY,STILL);
        add(person,SPHERE,0,-.69f,0,.29f,.43f,.28f,TRIM,STILL);
        add(person,FACET,0,.10f,0,.82f,.98f,.65f,BODY,STILL);
        add(person,FACET,0,-.08f,.52f,.12f,.22f,.12f,TRIM,STILL);
        for(int side=-1;side<=1;side+=2){
            add(person,SPHERE,.81f*side,.11f,-.03f,.12f,.22f,.14f,TRIM,STILL);
            add(person,SPHERE,.34f*side,.30f,.57f,.23f,.13f,.11f,TRIM,BLINK);
            add(person,SPHERE,.34f*side,.30f,.66f,.17f,.095f,.045f,EYE,BLINK);
            add(person,SPHERE,.34f*side,.30f,.704f,.055f,.084f,.022f,PUPIL,GAZE);
            add(person,SPHERE,.34f*side-.018f,.33f,.725f,.022f,.022f,.015f,GEM,GAZE);
        }
        add(person,DIAMOND,0,.58f,.60f,.115f,.145f,.07f,GEM,STILL);
        add(person,SPHERE,0,-.34f,.59f,.16f,.065f,.055f,EYE,MOUTH);
        add(cat,SPHERE,0,-.64f,-.14f,.67f,.74f,.48f,CAT,STILL);
        add(cat,SPHERE,0,.12f,.17f,.81f,.61f,.60f,CAT,STILL);
        for(int side=-1;side<=1;side+=2){
            add(cat,EAR,.52f*side,.73f,.08f,.37f,.48f,.24f,CAT,STILL);
            add(cat,EAR,.52f*side,.73f,.24f,.24f,.33f,.10f,INNER,STILL);
            add(cat,SPHERE,.31f*side,.19f,.675f,.17f,.14f,.054f,EYE,BLINK);
            add(cat,SPHERE,.31f*side,.19f,.727f,.042f,.115f,.020f,PUPIL,GAZE);
            add(cat,SPHERE,.36f*side,-1.10f,.26f,.29f,.15f,.24f,TRIM,STILL);
        }
        add(cat,DIAMOND,0,-.10f,.73f,.10f,.075f,.08f,PINK,STILL);
        add(cat,DIAMOND,0,-.49f,.42f,.09f,.10f,.08f,GEM,STILL);
        for(int i=0;i<8;i++){
            float t=i/7f,angle=t*2.1f;
            add(cat,SPHERE,.48f+.92f*(float)Math.sin(angle),-.74f+.95f*(1-(float)Math.cos(angle)),
                -.43f,.16f,.16f,.16f,CAT,TAIL);
        }
    }
    private static void add(List<Part> list,Mesh m,float x,float y,float z,float sx,float sy,float sz,int c,int a){
        list.add(new Part(m,x,y,z,sx,sy,sz,c,a));
    }
    private static Mesh sphere(int segments,int rings){
        float[] v=new float[3*(rings+1)*(segments+1)];
        int[] faces=new int[rings*segments*6];int p=0,t=0;
        for(int i=0;i<=rings;i++){
            double phi=Math.PI*i/rings;float y=(float)Math.cos(phi),r=(float)Math.sin(phi);
            for(int j=0;j<=segments;j++){
                double theta=2*Math.PI*j/segments;v[p++]=r*(float)Math.cos(theta);v[p++]=y;v[p++]=r*(float)Math.sin(theta);
            }
        }
        for(int i=0;i<rings;i++)for(int j=0;j<segments;j++){
            int a=i*(segments+1)+j,b=a+segments+1;
            faces[t++]=a;faces[t++]=a+1;faces[t++]=b;
            faces[t++]=a+1;faces[t++]=b+1;faces[t++]=b;
        }
        return new Mesh(v,faces);
    }
    private static float limit(float value,float min,float max){
        return Float.isNaN(value)||Float.isInfinite(value)?min:Math.max(min,Math.min(max,value));
    }
    private static int blend(int a,int b,float weight){
        int r=(int)(((a>>16)&255)*(1-weight)+((b>>16)&255)*weight);
        int g=(int)(((a>>8)&255)*(1-weight)+((b>>8)&255)*weight);
        int blue=(int)((a&255)*(1-weight)+(b&255)*weight);
        return 0xff000000|r<<16|g<<8|blue;
    }
    /** Replace both slots together. Null resets both to the built-in geometry. */
    public void assets(AvatarAssets.Pair pair){
        customPerson=pair==null||pair.companion==null?null:parts(pair.companion,false);
        customCat=pair==null||pair.familiar==null?null:parts(pair.familiar,true);
    }
    private static List<Part> parts(AvatarAssets.Model model,boolean familiar){
        List<Part> result=new ArrayList<>();
        for(int group=0;group<=AvatarAssets.TRIM;group++){
            int count=0;boolean[] used=new boolean[model.vertices()];
            for(int i=0;i<model.faces.length;i+=4)if(model.faces[i+3]==group){
                count+=3;for(int j=0;j<3;j++)used[model.faces[i+j]]=true;
            }
            if(count==0)continue;
            float[] min={2,2,2},max={-2,-2,-2};
            for(int i=0;i<used.length;i++)if(used[i])for(int j=0;j<3;j++){
                float v=model.vertices[3*i+j];min[j]=Math.min(min[j],v);max[j]=Math.max(max[j],v);
            }
            float x=(min[0]+max[0])/2,y=(min[1]+max[1])/2,z=(min[2]+max[2])/2;
            float[] vertices=model.vertices.clone();
            for(int i=0;i<vertices.length;i+=3){vertices[i]-=x;vertices[i+1]-=y;vertices[i+2]-=z;}
            int[] faces=new int[count];int at=0;
            for(int i=0;i<model.faces.length;i+=4)if(model.faces[i+3]==group)
                for(int j=0;j<3;j++)faces[at++]=model.faces[i+j];
            int colour=familiar?CAT:BODY,animation=STILL;
            if(group==AvatarAssets.EYES){colour=EYE;animation=BLINK;}
            else if(group==AvatarAssets.MOUTH){colour=EYE;animation=MOUTH;}
            else if(group==AvatarAssets.TAIL){animation=CUSTOM_TAIL;}
            else if(group==AvatarAssets.ACCENT){colour=GEM;}
            else if(group==AvatarAssets.TRIM){colour=TRIM;}
            add(result,new Mesh(vertices,faces),x,y,z,1,1,1,colour,animation);
        }
        return result;
    }
    public int triangleCount(){
        int count=0;for(Part p:customPerson==null?person:customPerson)count+=p.mesh.triangles.length/3;for(Part p:customCat==null?cat:customCat)count+=p.mesh.triangles.length/3;return count;
    }

    /** Returned frame is reused; consumers must copy it if they keep the frame. */
    public int[] render(long time,float gazeX,float gazeY,float focus,float blink,float mouth,float reward,int accent){
        Arrays.fill(pixels,0);Arrays.fill(depth,0);
        palette[BODY]=blend(0xff17122d,accent,.56f);palette[TRIM]=blend(0xff120e24,accent,.72f);
        palette[EYE]=0xff84f4ff;palette[PUPIL]=0xff111b39;palette[GEM]=0xffe7fcff;
        palette[CAT]=blend(0xff111020,accent,.12f);palette[INNER]=blend(0xff7c507e,accent,.45f);palette[PINK]=0xffffc3da;
        focus=limit(focus,0,1);gazeX=limit(gazeX,-1,1);gazeY=limit(gazeY,-1,1);
        blink=limit(blink,.08f,1);mouth=limit(mouth,0,1);reward=limit(reward,0,1);
        float angle=.23f*(float)Math.sin(time/1650.0)*(1-focus)+gazeX*.43f*focus;
        float pitch=.09f*(float)Math.sin(time/1150.0)*(1-focus)-gazeY*.20f*focus;
        float radius=Math.min(width*.168f,height*.301f);
        float y=height*.431f+radius*.045f*(float)Math.sin(time/740.0);
        renderParts(customPerson==null?person:customPerson,width*.44f,y,radius,angle,pitch,blink,mouth,gazeX*focus,time);
        float catY=y+radius*(.57f-.45f*reward*Math.abs((float)Math.sin(reward*7)));
        renderParts(customCat==null?cat:customCat,width*.777f+radius*.07f*(float)Math.sin(time/1800.0),catY,radius*.433f,
            -.20f*(float)Math.sin(time/2050.0)+(customCat==null?0:gazeX*.20f*focus),0,AvatarState.blink(time+630),customCat==null?0:mouth,0,time);
        return pixels;
    }
    private void renderParts(List<Part> parts,float cx,float cy,float radius,float yaw,float pitch,float blink,float mouth,float gaze,long time){
        float cos=(float)Math.cos(yaw),sin=(float)Math.sin(yaw),pc=(float)Math.cos(pitch),ps=(float)Math.sin(pitch);
        for(Part part:parts){
            int color=palette[part.colour];float sy=part.sy;
            if(part.animation==BLINK||part.animation==GAZE)sy*=blink;
            if(part.animation==MOUTH)sy*=.28f+1.9f*mouth;
            float tx=part.x+(part.animation==GAZE?.055f*gaze:0);
            float tz=part.z+(part.animation==TAIL?.16f*(float)Math.sin(time/350.0+part.y):0);
            float[] v=part.mesh.vertices;int[] tri=part.mesh.triangles;
            float wag=part.animation==CUSTOM_TAIL?.42f*(float)Math.sin(time/350.0):0;
            float wc=(float)Math.cos(wag),ws=(float)Math.sin(wag);
            for(int i=0,j=0;i<v.length;i+=3,j++){
                float localX=part.sx*v[i],localZ=part.sz*v[i+2];
                float x=tx+wc*localX+ws*localZ,yy=part.y+sy*v[i+1],z=tz+wc*localZ-ws*localX;
                float rx=cos*x+sin*z,rz=cos*z-sin*x,ry=pc*yy-ps*rz;rz=pc*rz+ps*yy;
                float inv=1f/(4.4f-rz);
                vx[j]=rx;vy[j]=ry;vz[j]=rz;invZ[j]=inv;
                px[j]=cx+rx*radius*4.1f*inv;py[j]=cy-ry*radius*4.1f*inv;
            }
            for(int i=0;i<tri.length;i+=3){
                int a=tri[i],b=tri[i+1],c=tri[i+2];
                float ux=vx[b]-vx[a],uy=vy[b]-vy[a],uz=vz[b]-vz[a];
                float wx=vx[c]-vx[a],wy=vy[c]-vy[a],wz=vz[c]-vz[a];
                float nx=uy*wz-uz*wy,ny=uz*wx-ux*wz,nz=ux*wy-uy*wx;
                float mag=(float)Math.sqrt(nx*nx+ny*ny+nz*nz);
                float light=mag<.000001f?0:Math.abs((-.35f*nx+.55f*ny+.76f*nz)/mag);
                float shade=part.colour==EYE||part.colour==GEM?0.9f+.1f*light:.43f+.57f*light;
                raster(a,b,c,blend(0xff000000,color,shade));
            }
        }
    }
    private static float edge(float ax,float ay,float bx,float by,float x,float y){return (x-ax)*(by-ay)-(y-ay)*(bx-ax);}
    private void raster(int a,int b,int c,int color){
        float ax=px[a],ay=py[a],bx=px[b],by=py[b],cx=px[c],cy=py[c];
        float area=edge(ax,ay,bx,by,cx,cy);if(Math.abs(area)<.0001f)return;
        int x0=Math.max(0,(int)Math.floor(Math.min(ax,Math.min(bx,cx))));
        int x1=Math.min(width-1,(int)Math.ceil(Math.max(ax,Math.max(bx,cx))));
        int y0=Math.max(0,(int)Math.floor(Math.min(ay,Math.min(by,cy))));
        int y1=Math.min(height-1,(int)Math.ceil(Math.max(ay,Math.max(by,cy))));
        float reciprocal=1f/area;
        for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){
            float u=edge(bx,by,cx,cy,x+.5f,y+.5f)*reciprocal;
            float v=edge(cx,cy,ax,ay,x+.5f,y+.5f)*reciprocal;
            float w=1-u-v;
            if(u<0||v<0||w<0)continue;
            float q=u*invZ[a]+v*invZ[b]+w*invZ[c];int index=y*width+x;
            if(q>depth[index]){depth[index]=q;pixels[index]=color;}
        }
    }
}
