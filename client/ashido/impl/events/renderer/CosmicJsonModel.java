package client.ashido.impl.events.renderer;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Light-weight geometry reader for bundled vanilla 1.8 Blockbench item model JSON. */
final class CosmicJsonModel {
    private static final class Face {
        final String texture;
        final int side;
        final float[] uv;
        final int rotation;
        Face(String texture, int side, float[] uv, int rotation) { this.texture = texture; this.side = side; this.uv = uv; this.rotation = rotation; }
    }
    private static final class Cube {
        float[] from, to, origin;
        float angle;
        String axis;
        boolean rescale;
        List<Face> faces = new ArrayList<Face>();
    }
    private final List<Cube> cubes = new ArrayList<Cube>();
    private final java.util.Map<String,String> textures = new java.util.HashMap<String,String>();
    private final boolean valid;
    private final String loadError;
    private float[] headTranslate = {0f,0f,0f};
    private float[] headRotate = {0f,0f,0f};
    private float[] headScale = {1f,1f,1f};
    private boolean hasHeadTransform;
    private float[] bodyTranslate = {0f,0f,0f};
    private float[] bodyRotate = {0f,0f,0f};
    private float[] bodyScale = {1f,1f,1f};
    private boolean hasBodyTransform;

    private CosmicJsonModel(String modelPath) {
        boolean loaded = false;
        String error = null;
        InputStream input = null;
        try {
            input = Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation("models/item/" + modelPath + ".json")).getInputStream();
            JsonObject root = new JsonParser().parse(new InputStreamReader(input, "UTF-8")).getAsJsonObject();
            if (root.has("textures")) for (java.util.Map.Entry<String,JsonElement> entry : root.getAsJsonObject("textures").entrySet()) {
                textures.put(entry.getKey(), entry.getValue().getAsString());
            }
            if (root.has("display") && root.getAsJsonObject("display").has("head")) {
                JsonObject display = root.getAsJsonObject("display").getAsJsonObject("head");
                if (display.has("rotation")) headRotate = vec(display.getAsJsonArray("rotation"));
                if (display.has("translation")) headTranslate = vec(display.getAsJsonArray("translation"));
                if (display.has("scale")) headScale = vec(display.getAsJsonArray("scale"));
                hasHeadTransform = true;
            }
            if (root.has("display")) {
                JsonObject transforms=root.getAsJsonObject("display");
                String bodyKey=transforms.has("thirdperson")?"thirdperson":
                    (transforms.has("thirdperson_righthand")?"thirdperson_righthand":null);
                if(bodyKey!=null) {
                    JsonObject body=transforms.getAsJsonObject(bodyKey);
                    if(body.has("rotation"))bodyRotate=vec(body.getAsJsonArray("rotation"));
                    if(body.has("translation"))bodyTranslate=vec(body.getAsJsonArray("translation"));
                    if(body.has("scale"))bodyScale=vec(body.getAsJsonArray("scale"));
                    hasBodyTransform=true;
                }
            }
            if (root.has("elements")) for (JsonElement e : root.getAsJsonArray("elements")) {
                JsonObject item = e.getAsJsonObject();
                Cube cube = new Cube();
                cube.from = vec(item.getAsJsonArray("from"));
                cube.to = vec(item.getAsJsonArray("to"));
                if (item.has("rotation")) {
                    JsonObject rotation = item.getAsJsonObject("rotation");
                    cube.angle = rotation.get("angle").getAsFloat();
                    cube.axis = rotation.get("axis").getAsString();
                    cube.origin = vec(rotation.getAsJsonArray("origin"));
                    cube.rescale = rotation.has("rescale") && rotation.get("rescale").getAsBoolean();
                }
                if (item.has("faces")) for (java.util.Map.Entry<String,JsonElement> face : item.getAsJsonObject("faces").entrySet()) {
                    int side = side(face.getKey());
                    JsonObject faceData = face.getValue().getAsJsonObject();
                    if (side >= 0 && faceData.has("texture")) {
                        float[] uv = faceData.has("uv") ? uv(faceData.getAsJsonArray("uv")) : new float[]{0,0,16,16};
                        cube.faces.add(new Face(faceData.get("texture").getAsString(), side, uv,
                                faceData.has("rotation") ? faceData.get("rotation").getAsInt() : 0));
                    }
                }
                cubes.add(cube);
            }
            loaded = !cubes.isEmpty();
        } catch (Exception ex) {
            error = ex.getClass().getSimpleName() + ": " + ex.getMessage();
        }
        finally { if (input != null) try { input.close(); } catch (Exception ignored) {} }
        valid = loaded;
        loadError = loaded ? null : (error == null ? "Model has no renderable elements" : error);
    }

    static CosmicJsonModel load(String modelPath) { return new CosmicJsonModel(modelPath); }
    boolean isValid() { return valid; }
    String getLoadError() { return loadError; }
    private static float[] vec(JsonArray array) { return new float[]{array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat()}; }
    private static float[] uv(JsonArray array) { return new float[]{array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat(), array.get(3).getAsFloat()}; }
    private static int side(String s) {
        String[] faces = {"north","south","east","west","up","down"};
        for (int i=0;i<faces.length;i++) if(faces[i].equals(s)) return i;
        return -1;
    }
    private String texture(String key) {
        for (int i=0;i<5 && key.startsWith("#");i++) {
            String next = textures.get(key.substring(1));
            if(next == null) return null;
            key = next;
        }
        if(key.startsWith("#") || key.contains("..")) return null;
        return key.indexOf(':') >= 0 ? key : "minecraft:" + key;
    }
    private static float[] transform(float x,float y,float z,Cube c) {
        if(c.origin == null || c.angle == 0) return new float[]{x,y,z};
        double a = Math.toRadians(c.angle), sn = Math.sin(a), cs = Math.cos(a);
        x -= c.origin[0]; y -= c.origin[1]; z -= c.origin[2];
        // Blockbench element rotations use the named axis and a local origin.
        float tx=x,ty=y,tz=z;
        if ("x".equals(c.axis)) {ty=(float)(y*cs-z*sn);tz=(float)(y*sn+z*cs);}
        if ("y".equals(c.axis)) {tx=(float)(x*cs+z*sn);tz=(float)(-x*sn+z*cs);}
        if ("z".equals(c.axis)) {tx=(float)(x*cs-y*sn);ty=(float)(x*sn+y*cs);}
        if(c.rescale) {
            float factor = (float)(1.0 / Math.cos(a));
            if(!"x".equals(c.axis)) tx*=factor;
            if(!"y".equals(c.axis)) ty*=factor;
            if(!"z".equals(c.axis)) tz*=factor;
        }
        return new float[]{tx+c.origin[0],ty+c.origin[1],tz+c.origin[2]};
    }
    private static final int[][] VERTS = {
        {1,0,3,2}, // north
        {4,5,6,7}, // south
        {5,1,2,6}, // east
        {0,4,7,3}, // west
        {3,7,6,2}, // up
        {0,1,5,4}  // down
    };
    private static final float[][] NORMALS = {{0,0,-1},{0,0,1},{1,0,0},{-1,0,0},{0,1,0},{0,-1,0}};
    void render(boolean headPose) {
        if (!valid) return;
        GL11.glPushMatrix();
        try {
            // Use the source model's actual per-slot display transform rather than
            // treating every wearable as an untransformed vanilla cube.
            boolean hasTransform=headPose?hasHeadTransform:hasBodyTransform;
            if(hasTransform) {
                float[] t=headPose?headTranslate:bodyTranslate;
                float[] r=headPose?headRotate:bodyRotate;
                float[] sc=headPose?headScale:bodyScale;
                GL11.glTranslatef(t[0]/16f,-t[1]/16f,t[2]/16f);
                GL11.glRotatef(-r[2],0f,0f,1f);
                GL11.glRotatef(-r[1],0f,1f,0f);
                GL11.glRotatef(-r[0],1f,0f,0f);
                GL11.glScalef(sc[0],sc[1],sc[2]);
            }
            String currentTexture = null;
        for (Cube c : cubes) {
            float x0=c.from[0],x1=c.to[0],y0=c.from[1],y1=c.to[1],z0=c.from[2],z1=c.to[2];
            float[][] v = {
                {x0,y0,z0},{x1,y0,z0},{x1,y1,z0},{x0,y1,z0},
                {x0,y0,z1},{x1,y0,z1},{x1,y1,z1},{x0,y1,z1}
            };
            for (Face face:c.faces) {
                String texture = texture(face.texture);
                if(texture == null) continue;
                if(!texture.equals(currentTexture)) {
                    currentTexture = texture;
                    String[] parts = texture.split(":",2);
                    Minecraft.getMinecraft().getTextureManager().bindTexture(new ResourceLocation(parts[0],"textures/"+parts[1]+".png"));
                }
                float u0=face.uv[0]/16f,v0=face.uv[1]/16f,u1=face.uv[2]/16f,v1=face.uv[3]/16f;
                float[][] coords = {{u0,v1},{u1,v1},{u1,v0},{u0,v0}};
                float[][] quad=new float[4][];
                for(int k=0;k<4;k++) {
                    int index=VERTS[face.side][k];
                    float[] p=transform(v[index][0],v[index][1],v[index][2],c);
                    quad[k]=new float[]{(p[0]-8f)/16f,-(p[1]-8f)/16f,(p[2]-8f)/16f};
                }
                // Normals must follow Blockbench element rotation. Static axis normals
                // caused tilted/cursed-wings faces to light incorrectly.
                float[] a=quad[0],b=quad[1],cc=quad[2];
                float ax=b[0]-a[0],ay=b[1]-a[1],az=b[2]-a[2];
                float bx=cc[0]-a[0],by=cc[1]-a[1],bz=cc[2]-a[2];
                float nx=ay*bz-az*by,ny=az*bx-ax*bz,nz=ax*by-ay*bx;
                float len=(float)Math.sqrt(nx*nx+ny*ny+nz*nz);
                GL11.glBegin(GL11.GL_QUADS);
                if(len>1.e-7f)GL11.glNormal3f(nx/len,ny/len,nz/len);
                for(int k=0;k<4;k++) {
                    float[] p=quad[k];
                    float[] tex=coords[(((k+(face.rotation/90))%4)+4)%4];
                    GL11.glTexCoord2f(tex[0],tex[1]);
                    GL11.glVertex3f(p[0],p[1],p[2]);
                }
                GL11.glEnd();
            }
        }
        } finally {
            GL11.glPopMatrix();
        }
    }
}
