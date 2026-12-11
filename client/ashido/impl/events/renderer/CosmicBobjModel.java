package client.ashido.impl.events.renderer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Blockbuster OBJ (BOBJ) reader based on eK in the supplied CosmicClient input.jar.
 *
 * These are *animated player/emote* meshes, not the JSON item skins. Geometry, UVs,
 * normals, armature rest transforms, per-vertex bone weights and action keyframes
 * are retained. Does not depend on OpenGL and can be tested without Minecraft.
 */
public final class CosmicBobjModel {
    public static final class Weight {
        public final String bone;
        public final float amount;
        Weight(String bone, float amount) { this.bone = bone; this.amount = amount; }
    }
    public static final class Vertex {
        public final float x, y, z;
        public final List<Weight> weights = new ArrayList<Weight>(2);
        Vertex(float x, float y, float z) { this.x=x; this.y=y; this.z=z; }
    }
    public static final class Face {
        public final int[] vertices = new int[3], uv = new int[3], normals = new int[3];
        Face(String[] parts) throws IOException {
            if (parts.length < 4) throw new IOException("BOBJ triangle has fewer than three corners");
            for (int i=0;i<3;i++) {
                String[] triple=parts[i+1].split("/",-1);
                vertices[i] = index(triple[0]);
                uv[i] = triple.length > 1 && !triple[1].isEmpty() ? index(triple[1]) : -1;
                normals[i] = triple.length > 2 && !triple[2].isEmpty() ? index(triple[2]) : -1;
            }
        }
        private static int index(String token) throws IOException {
            int n;
            try { n = Integer.parseInt(token); } catch (NumberFormatException e) { throw new IOException("Invalid BOBJ index: "+token,e); }
            if (n <= 0) throw new IOException("Expected 1-based positive index, got: "+n);
            return n-1;
        }
    }
    public static final class Mesh {
        public final String name;
        public String armature;
        public final List<Face> faces = new ArrayList<Face>();
        Mesh(String name) { this.name=name; }
    }
    public static final class Bone {
        public final String name, parent;
        public final float[] head = new float[3];
        /** Blender BOBJ's 4x4 rest transform, row-major in the export. */
        public final float[] rest = new float[16];
        Bone(String[] s) throws IOException {
            if (s.length < 22) throw new IOException("Invalid arm_bone declaration");
            name=s[1]; parent=s[2].isEmpty()?null:s[2];
            for(int j=0;j<3;j++) head[j]=parseFloat(s[j+3]);
            for(int j=0;j<16;j++) rest[j]=parseFloat(s[j+6]);
        }
    }
    public static final class Keyframe {
        public final float frame, value, leftFrame, leftValue, rightFrame, rightValue;
        public final String interpolation;
        Keyframe(String[] s) throws IOException {
            if (s.length<4) throw new IOException("Invalid BOBJ keyframe");
            frame=parseFloat(s[1]);value=parseFloat(s[2]); interpolation=s[3];
            leftFrame=s.length>4?parseFloat(s[4]):frame;
            leftValue=s.length>5?parseFloat(s[5]):value;
            rightFrame=s.length>6?parseFloat(s[6]):frame;
            rightValue=s.length>7?parseFloat(s[7]):value;
        }
    }
    public static final class Channel {
        public final String property;
        public final int axis;
        public final List<Keyframe> frames = new ArrayList<Keyframe>();
        Channel(String property,int axis) {this.property=property;this.axis=axis;}
        /** Evaluate a Blender action F-curve. BEZIER handles use their actual time coordinates. */
        public float sample(float frame) {
            if (frames.isEmpty()) return "scale".equals(property)?1f:0f;
            if (frame<=frames.get(0).frame) return frames.get(0).value;
            for(int i=1;i<frames.size();i++) {
                Keyframe r=frames.get(i), l=frames.get(i-1);
                if (frame>r.frame) continue;
                float span=r.frame-l.frame;
                if (span<=0) return r.value;
                if("CONSTANT".equals(l.interpolation)) return l.value;
                float t=(frame-l.frame)/span;
                if (!"BEZIER".equals(l.interpolation)) return l.value+(r.value-l.value)*t;
                // Invert cubic x(t) by bisection (handles can be off-grid).
                float low=0,high=1;
                for(int k=0;k<17;k++) {
                    float mid=(low+high)*0.5f;
                    if(bezier(l.frame,l.rightFrame,r.leftFrame,r.frame,mid)<frame) low=mid;
                    else high=mid;
                }
                return bezier(l.value,l.rightValue,r.leftValue,r.value,(low+high)*0.5f);
            }
            return frames.get(frames.size()-1).value;
        }
        private static float bezier(float a,float b,float c,float d,float t) {
            float u=1-t;
            return u*u*u*a+3*u*u*t*b+3*u*t*t*c+t*t*t*d;
        }
    }
    public static final class Action {
        public final String name;
        public final Map<String,List<Channel>> bones = new LinkedHashMap<String,List<Channel>>();
        public float lastFrame;
        Action(String name) {this.name=name;}
        void add(String bone,Channel channel) {
            List<Channel> channels=bones.get(bone);
            if(channels==null){channels=new ArrayList<Channel>();bones.put(bone,channels);}
            channels.add(channel);
        }
    }
    public static final class Pose {
        public final String action;
        public final float frame;
        private final Map<String,float[]> matrices;
        Pose(String action,float frame,Map<String,float[]> matrices) {
            this.action=action;this.frame=frame;this.matrices=matrices;
        }
        public float[] transform(String bone,float x,float y,float z) {
            float[] m=matrices.get(bone);
            if(m==null)return new float[]{x,y,z};
            return new float[]{m[0]*x+m[1]*y+m[2]*z+m[3],
                m[4]*x+m[5]*y+m[6]*z+m[7],m[8]*x+m[9]*y+m[10]*z+m[11]};
        }
    }

    public final List<Vertex> vertices=new ArrayList<Vertex>();
    public final List<float[]> texCoords=new ArrayList<float[]>();
    public final List<float[]> normals=new ArrayList<float[]>();
    public final Map<String,Mesh> meshes=new LinkedHashMap<String,Mesh>();
    public final Map<String,Bone> bones=new LinkedHashMap<String,Bone>();
    public final Map<String,Action> actions=new LinkedHashMap<String,Action>();
    public String armatureName,defaultAction;

    private CosmicBobjModel() {}
    public static CosmicBobjModel parse(InputStream input) throws IOException {
        if(input==null) throw new IOException("Missing BOBJ resource");
        CosmicBobjModel model=new CosmicBobjModel();
        model.read(input);
        return model;
    }
    /** Adds the action library (actions.bobj) to a previously read player mesh. */
    public void addAnimations(InputStream input) throws IOException {
        if(input==null) throw new IOException("Missing BOBJ action library");
        read(input);
    }
    /** BOBJ files in the original JAR use the classpath assets/minecraft prefix. */
    public static CosmicBobjModel loadBundled(String variant) throws IOException {
        if(!("default".equals(variant)||"slim".equals(variant)||
             "default_simple".equals(variant)||"slim_simple".equals(variant)))
            throw new IOException("Unknown Cosmic emote model variant: "+variant);
        String root="/assets/minecraft/emoticons/models/entity/";
        InputStream mesh=CosmicBobjModel.class.getResourceAsStream(root+variant+".bobj");
        CosmicBobjModel m=parse(mesh);
        InputStream anim=CosmicBobjModel.class.getResourceAsStream(root+"actions.bobj");
        m.addAnimations(anim);
        return m;
    }
    private void read(InputStream input) throws IOException {
        BufferedReader reader=new BufferedReader(new InputStreamReader(input,"UTF-8"));
        Mesh activeMesh=null;
        Vertex activeVertex=null;
        Action action=null;
        String bone=null;
        Channel channel=null;
        try {
            String line;
            while((line=reader.readLine())!=null) {
                line=line.trim();
                if(line.length()==0||line.charAt(0)=='#')continue;
                // arm_bone lines contain a deliberately blank parent for the root.
                String[] s=line.split("\\s+");
                switch(s[0]) {
                    case "o":
                        if(s.length<2)throw new IOException("Empty mesh name");
                        activeMesh=new Mesh(s[1]);meshes.put(activeMesh.name,activeMesh);break;
                    case "o_arm":
                        if(activeMesh!=null && s.length>1)activeMesh.armature=s[1];break;
                    case "v":
                        activeVertex=new Vertex(number(s,1),number(s,2),number(s,3));
                        vertices.add(activeVertex);break;
                    case "vw":
                        if(activeVertex!=null&&s.length>=3)activeVertex.weights.add(new Weight(s[1],number(s,2)));break;
                    case "vt": texCoords.add(new float[]{number(s,1),number(s,2)});break;
                    case "vn": normals.add(new float[]{number(s,1),number(s,2),number(s,3)});break;
                    case "f":
                        if(activeMesh==null)throw new IOException("Face without mesh");
                        activeMesh.faces.add(new Face(s));break;
                    case "arm_name": if(s.length>1)armatureName=s[1];break;
                    case "arm_action": if(s.length>1)defaultAction=s[1];break;
                    case "arm_bone":
                        // Root line uses two literal spaces for empty parent; split needs a placeholder.
                        if(line.matches("arm_bone\\s+[^\\s]+\\s{2,}.*")) {
                            String remainder=line.substring("arm_bone".length()).trim();
                            String[] all=remainder.split("\\s+");
                            String[] expanded=new String[all.length+2];expanded[0]="arm_bone";
                            expanded[1]=all[0];expanded[2]="";
                            System.arraycopy(all,1,expanded,3,all.length-1);s=expanded;
                        }
                        Bone b=new Bone(s);bones.put(b.name,b);break;
                    case "an":
                        if(s.length<2)throw new IOException("Empty action name");
                        action=new Action(s[1]);actions.put(action.name,action);break;
                    case "ao":
                        if(action!=null&&s.length>1)bone=s[1];break;
                    case "ag":
                        if(action!=null&&bone!=null&&s.length>=3) {
                            channel=new Channel(s[1],Integer.parseInt(s[2]));
                            action.add(bone,channel);
                        }
                        break;
                    case "kf":
                        if(channel!=null){
                            Keyframe k=new Keyframe(s);channel.frames.add(k);
                            if(action!=null && k.frame>action.lastFrame)action.lastFrame=k.frame;
                        }
                        break;
                    default: // Future BOBJ extensions do not break an otherwise usable model.
                }
            }
        } finally {reader.close();}
        for(Mesh mesh:meshes.values())for(Face face:mesh.faces)for(int i=0;i<3;i++) {
            if(face.vertices[i]>=vertices.size()||face.uv[i]>=texCoords.size()||face.normals[i]>=normals.size())
                throw new IOException("Invalid face index in mesh: "+mesh.name);
        }
    }
    private static float number(String[]s,int i) throws IOException {
        if(i>=s.length)throw new IOException("Incomplete BOBJ numeric field");
        return parseFloat(s[i]);
    }
    private static float parseFloat(String s) throws IOException {
        try{return Float.parseFloat(s);}catch(NumberFormatException e){throw new IOException("Invalid BOBJ float: "+s,e);}
    }
    public Pose pose(String actionName,float frame) {
        Action action=actions.get(actionName);
        if(action==null)return new Pose(actionName,frame,Collections.<String,float[]>emptyMap());
        Map<String,float[]> transform=new LinkedHashMap<String,float[]>();
        for(Bone b:bones.values()) boneMatrix(b,action,frame,transform,0);
        return new Pose(actionName,frame,transform);
    }
    private float[] boneMatrix(Bone bone,Action action,float frame,Map<String,float[]> computed,int depth) {
        float[] previous=computed.get(bone.name);
        if(previous!=null)return previous;
        if(depth>32)return identity();
        float[] parent=identity();
        Bone parentBone=bones.get(bone.parent);
        if(parentBone!=null && parentBone!=bone)parent=boneMatrix(parentBone,action,frame,computed,depth+1);
        float[] t={0,0,0},r={0,0,0},s={1,1,1};
        List<Channel> channels=action.bones.get(bone.name);
        if(channels!=null)for(Channel c:channels)if(c.axis>=0 && c.axis<3) {
            if("location".equals(c.property))t[c.axis]=c.sample(frame);
            else if("rotation".equals(c.property))r[c.axis]=c.sample(frame);
            else if("scale".equals(c.property))s[c.axis]=c.sample(frame);
        }
        float[] local=mul(translation(t[0],t[1],t[2]),mul(rotZ(r[2]),mul(rotY(r[1]),mul(rotX(r[0]),scale(s[0],s[1],s[2])))));
        float[] bind=bone.rest,inv=invertRigid(bind);
        float[] combined=mul(parent,mul(bind,mul(local,inv)));
        computed.put(bone.name,combined);
        return combined;
    }
    public float[] skinnedVertex(Vertex vertex,Pose pose) {
        if(vertex.weights.isEmpty())return new float[]{vertex.x,vertex.y,vertex.z};
        float x=0,y=0,z=0,total=0;
        for(Weight w:vertex.weights) {
            if(w.amount<=0||!bones.containsKey(w.bone))continue;
            float[] p=pose.transform(w.bone,vertex.x,vertex.y,vertex.z);
            x+=w.amount*p[0];y+=w.amount*p[1];z+=w.amount*p[2];total+=w.amount;
        }
        return total>0?new float[]{x/total,y/total,z/total}:new float[]{vertex.x,vertex.y,vertex.z};
    }
    private static float[] identity() {return new float[]{1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1};}
    private static float[] mul(float[]a,float[]b) {
        float[]o=new float[16];
        for(int r=0;r<4;r++)for(int c=0;c<4;c++)for(int k=0;k<4;k++)o[4*r+c]+=a[4*r+k]*b[4*k+c];
        return o;
    }
    private static float[] translation(float x,float y,float z) {float[]m=identity();m[3]=x;m[7]=y;m[11]=z;return m;}
    private static float[] scale(float x,float y,float z) {float[]m=identity();m[0]=x;m[5]=y;m[10]=z;return m;}
    private static float[] rotX(float a) {float[]m=identity();float c=(float)Math.cos(a),s=(float)Math.sin(a);m[5]=c;m[6]=-s;m[9]=s;m[10]=c;return m;}
    private static float[] rotY(float a) {float[]m=identity();float c=(float)Math.cos(a),s=(float)Math.sin(a);m[0]=c;m[2]=s;m[8]=-s;m[10]=c;return m;}
    private static float[] rotZ(float a) {float[]m=identity();float c=(float)Math.cos(a),s=(float)Math.sin(a);m[0]=c;m[1]=-s;m[4]=s;m[5]=c;return m;}
    /** Invert affine bind transforms, including a non-uniform axis scale. */
    private static float[] invertRigid(float[]a) {
        float det=a[0]*(a[5]*a[10]-a[6]*a[9])-a[1]*(a[4]*a[10]-a[6]*a[8])+a[2]*(a[4]*a[9]-a[5]*a[8]);
        if(Math.abs(det)<1.0e-7f)return identity();
        float d=1/det;
        float[]o=identity();
        o[0]=(a[5]*a[10]-a[6]*a[9])*d;o[1]=(a[2]*a[9]-a[1]*a[10])*d;o[2]=(a[1]*a[6]-a[2]*a[5])*d;
        o[4]=(a[6]*a[8]-a[4]*a[10])*d;o[5]=(a[0]*a[10]-a[2]*a[8])*d;o[6]=(a[2]*a[4]-a[0]*a[6])*d;
        o[8]=(a[4]*a[9]-a[5]*a[8])*d;o[9]=(a[1]*a[8]-a[0]*a[9])*d;o[10]=(a[0]*a[5]-a[1]*a[4])*d;
        o[3]=-(o[0]*a[3]+o[1]*a[7]+o[2]*a[11]);
        o[7]=-(o[4]*a[3]+o[5]*a[7]+o[6]*a[11]);
        o[11]=-(o[8]*a[3]+o[9]*a[7]+o[10]*a[11]);
        return o;
    }
}
