package client.ashido.impl.modules.movement;

import org.lwjgl.opengl.GL11;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.MoveEvent;
import client.ashido.impl.events.RenderEvent;
import client.ashido.impl.modules.combat.KillAura;
import net.minecraft.entity.EntityLivingBase;

/** Orbits the current KillAura target while the player supplies movement input. */
public final class TargetStrafe extends BaseModule {
    public static final OptionValue Random = new OptionValue("Rand", false);
    public static final OptionValue Render = new OptionValue("Render", false);
    public static final SliderValue Radius = new SliderValue("Radius", 4f, 1f, 6f, .1f);

    private int direction = 1;
    private int lastSwitchTick = -100;
    private EntityLivingBase lastTarget;

    public TargetStrafe() {
        setName("TargetStrafe");
        setType(Type.MOVEMENT);
        addValue(Radius);
        addValue(Render);
        addValue(Random);
    }

    @Override
    public void onEnable() {
        direction = 1;
        lastSwitchTick = -100;
        lastTarget = null;
        super.onEnable();
    }

    @Override
    public void onDisable() {
        lastTarget = null;
        super.onDisable();
    }

    private boolean canStrafe() {
        if (mc.thePlayer == null || mc.theWorld == null || mc.currentScreen != null
                || mc.thePlayer.movementInput == null || KillAura.entity == null
                || !KillAura.entity.isEntityAlive() || KillAura.entity == mc.thePlayer
                || mc.thePlayer.isSneaking() || mc.thePlayer.isInWater()
                || mc.thePlayer.isInLava() || mc.thePlayer.isOnLadder()
                || mc.thePlayer.capabilities.isFlying) {
            return false;
        }
        return mc.thePlayer.movementInput.moveForward != 0f
                || mc.thePlayer.movementInput.moveStrafe != 0f;
    }

    @EventImpl(4)
    public void onMove(final MoveEvent event) {
        if (!canStrafe()) return;

        final EntityLivingBase target = KillAura.entity;
        if (target != lastTarget) {
            lastTarget = target;
            direction = Random.getValue() && mc.thePlayer.getRNG().nextBoolean() ? -1 : 1;
        }

        final boolean left = mc.gameSettings.keyBindLeft.isKeyDown();
        final boolean right = mc.gameSettings.keyBindRight.isKeyDown();
        if (left != right) {
            direction = left ? 1 : -1;
        } else if (mc.thePlayer.isCollidedHorizontally
                && mc.thePlayer.ticksExisted - lastSwitchTick >= 5) {
            direction = -direction;
            lastSwitchTick = mc.thePlayer.ticksExisted;
        }

        final double dx = mc.thePlayer.posX - target.posX;
        final double dz = mc.thePlayer.posZ - target.posZ;
        final double distance = Math.hypot(dx, dz);
        final double radialX;
        final double radialZ;
        if (distance < 0.001d) {
            final double yaw = Math.toRadians(mc.thePlayer.rotationYaw);
            radialX = -Math.sin(yaw);
            radialZ = Math.cos(yaw);
        } else {
            radialX = dx / distance;
            radialZ = dz / distance;
        }

        // Tangent supplies the orbit; a bounded radial correction holds the radius.
        final double radius = Math.max(1d, Radius.getValue());
        final double correction = Math.max(-1d, Math.min(1d, (radius - distance) * .55d));
        final double tangentX = -radialZ * direction;
        final double tangentZ = radialX * direction;
        final double moveX = tangentX + radialX * correction;
        final double moveZ = tangentZ + radialZ * correction;
        final double length = Math.hypot(moveX, moveZ);
        if (length < 0.001d) return;

        double speed = Math.hypot(event.getMotionX(), event.getMotionZ());
        if (speed < 0.001d) speed = mc.thePlayer.getMoveSpeed();
        event.setMotionX(moveX / length * speed);
        event.setMotionZ(moveZ / length * speed);
    }

    @EventImpl
    public void renderWorld(final RenderEvent.RenderWorldEvent event) {
        if (!Render.getValue() || mc.theWorld == null || KillAura.entity == null
                || !KillAura.entity.isEntityAlive()) return;

        final EntityLivingBase target = KillAura.entity;
        final double partial = event.getPartialTicks();
        final double x = target.lastTickPosX + (target.posX - target.lastTickPosX) * partial
                - mc.getRenderManager().renderPosX;
        final double y = target.lastTickPosY + (target.posY - target.lastTickPosY) * partial
                - mc.getRenderManager().renderPosY + .05d;
        final double z = target.lastTickPosZ + (target.posZ - target.lastTickPosZ) * partial
                - mc.getRenderManager().renderPosZ;
        final double radius = Math.max(1d, Radius.getValue());

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LINE_BIT
                | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glLineWidth(1.5f);
            GL11.glColor4f(.60f, .87f, .25f, .80f);
            GL11.glBegin(GL11.GL_LINE_LOOP);
            for (int i = 0; i < 90; i++) {
                final double angle = i * Math.PI * 2d / 90d;
                GL11.glVertex3d(x + Math.cos(angle) * radius, y,
                        z + Math.sin(angle) * radius);
            }
            GL11.glEnd();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
