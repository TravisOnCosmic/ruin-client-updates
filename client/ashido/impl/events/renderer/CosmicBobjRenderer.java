package client.ashido.impl.events.renderer;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.entity.AbstractClientPlayer;
import org.lwjgl.opengl.GL11;

/**
 * GPU-facing animated mesh renderer. Call only from the Minecraft render thread,
 * after binding the player's skin texture and establishing player model transforms.
 *
 * The BOBJ "body" geometry is a replacement player mesh, not a wearable layer.
 * In particular, drawing this on top of ModelPlayer causes depth fighting.
 */
public final class CosmicBobjRenderer {
    private static final Map<String,CosmicBobjModel> CACHE = new HashMap<String,CosmicBobjModel>();
    private static final Map<String,Boolean> FAILED = new HashMap<String,Boolean>();
    private CosmicBobjRenderer() {}

    public static CosmicBobjModel load(String variant) {
        if(CACHE.containsKey(variant))return CACHE.get(variant);
        if(FAILED.containsKey(variant))return null;
        try {
            CosmicBobjModel model=CosmicBobjModel.loadBundled(variant);
            CACHE.put(variant,model);return model;
        } catch(IOException ex) {
            FAILED.put(variant,true);
            System.err.println("[Ruin Cosmic] BOBJ model unavailable: "+variant+" ("+ex.getMessage()+")");
            return null;
        }
    }
    /** Must be called from render thread after resource changes. */
    public static void clearCache(){CACHE.clear();FAILED.clear();}

    /**
     * Draw animated Steve/Alex mesh in the active skin. The original Cosmos
     * client applies additional full-body/hand IK; those are not modeled here.
     * @return true iff we replaced the ordinary ModelPlayer body.
     */
    public static boolean drawPreview(AbstractClientPlayer player,String action,float frame) {
        if(player==null || player.isInvisible())return false;
        String variant="slim".equals(player.getSkinType())?"slim_simple":"default_simple";
        CosmicBobjModel model=load(variant);
        if(model==null || !model.actions.containsKey(action))return false;
        CosmicBobjModel.Mesh mesh=model.meshes.get("body");
        if(mesh==null)return false;
        CosmicBobjModel.Pose pose=model.pose(action,frame);
        draw(model,mesh,pose);
        return true;
    }

    /** Render a single BOBJ mesh with texture already bound by caller. */
    public static void draw(CosmicBobjModel model,CosmicBobjModel.Mesh mesh,CosmicBobjModel.Pose pose) {
        float[][] positions=new float[model.vertices.size()][];
        GL11.glPushMatrix();
        try {
            // Ruin's RendererLivingEntity translates by -1.5078125 and flips Y.
            // BOBJ coordinates originate at feet and grow upward: map to the
            // vanilla biped model's down-positive coordinates.
            GL11.glBegin(GL11.GL_TRIANGLES);
            for(CosmicBobjModel.Face face:mesh.faces) {
                float[][] tri=new float[3][];
                for(int k=0;k<3;k++) {
                    int index=face.vertices[k];
                    float[] v=positions[index];
                    if(v==null){v=model.skinnedVertex(model.vertices.get(index),pose);positions[index]=v;}
                    tri[k]=new float[]{v[0],1.5f-v[1],v[2]};
                }
                float ax=tri[1][0]-tri[0][0],ay=tri[1][1]-tri[0][1],az=tri[1][2]-tri[0][2];
                float bx=tri[2][0]-tri[0][0],by=tri[2][1]-tri[0][1],bz=tri[2][2]-tri[0][2];
                float nx=ay*bz-az*by,ny=az*bx-ax*bz,nz=ax*by-ay*bx;
                float length=(float)Math.sqrt(nx*nx+ny*ny+nz*nz);
                if(length>1e-7f)GL11.glNormal3f(nx/length,ny/length,nz/length);
                for(int k=0;k<3;k++) {
                    int uv=face.uv[k];
                    if(uv>=0) {
                        float[] t=model.texCoords.get(uv);
                        GL11.glTexCoord2f(t[0],1f-t[1]);
                    }
                    GL11.glVertex3f(tri[k][0],tri[k][1],tri[k][2]);
                }
            }
            GL11.glEnd();
        } finally {GL11.glPopMatrix();}
    }
}
