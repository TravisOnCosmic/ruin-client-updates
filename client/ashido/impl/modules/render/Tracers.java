package client.ashido.impl.modules.render;

import org.lwjgl.opengl.GL11;

import client.ashido.base.event.EventImpl;
import client.ashido.base.render.ui.clickgui.VisualColors;
import client.ashido.base.module.BaseModule;
import client.ashido.base.utilities.RenderUtils;
import client.ashido.base.value.types.OptionValue;
import client.ashido.impl.events.BobWorldEvent;
import client.ashido.impl.events.RenderEvent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.player.EntityPlayer;

/** Color-customizable tracers for enabled target types. */
public class Tracers extends BaseModule {

    private static final OptionValue bats = new OptionValue("Bats", false);
    public static final OptionValue players = new OptionValue("Players", true);
    // Includes both animals and hostile mobs, previously separate options.
    public static final OptionValue disguises = new OptionValue("Disguises", false);

    public Tracers() {
        setType(Type.RENDER);
        addValue(players);
        addValue(disguises);
        addValue(bats);
    }

    @EventImpl(4)
    public void onBobbing(final BobWorldEvent event) {
        event.setCancelled(true);
    }

    @EventImpl
    public void onRender(final RenderEvent.RenderWorldEvent event) {
        if (mc.theWorld == null || mc.thePlayer == null) {
            return;
        }

        final float partialTicks = event.getPartialTicks();
        for (final Object obj : mc.theWorld.loadedEntityList) {
            if (!(obj instanceof Entity)) {
                continue;
            }
            final Entity entity = (Entity) obj;
            if (entity == mc.thePlayer || !validEntity(entity)) {
                continue;
            }

            final double x = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTicks
                    - mc.getRenderManager().renderPosX;
            final double y = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTicks
                    + entity.height * 0.5D - mc.getRenderManager().renderPosY;
            final double z = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTicks
                    - mc.getRenderManager().renderPosZ;

            RenderUtils.start3DGLConstants();
            GL11.glEnable(GL11.GL_LINE_SMOOTH);
            GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);
            GL11.glLineWidth(2.0F);

            final int color = VisualColors.color("Tracers");
            GL11.glColor4f(((color >> 16) & 255) / 255f,
                    ((color >> 8) & 255) / 255f, (color & 255) / 255f, .7f);

            GL11.glBegin(GL11.GL_LINES);
            GL11.glVertex3d(0.0D, mc.thePlayer.getEyeHeight(), 0.0D);
            GL11.glVertex3d(x, y, z);
            GL11.glEnd();

            GL11.glDisable(GL11.GL_LINE_SMOOTH);
            RenderUtils.finish3DGLConstants();
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    public static boolean validEntity(final Entity entity) {
        return (players.getValue() && entity instanceof EntityPlayer)
                || (bats.getValue() && entity instanceof EntityBat)
                || (disguises.getValue() && (entity instanceof EntityMob || entity instanceof EntityAnimal));
    }
}
