package client.ashido.impl.modules.combat;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.target.Focus;
import client.ashido.base.target.Targets;
import client.ashido.base.utilities.RotationSteps;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.RenderEvent.MouseLookEvent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityGolem;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

public class AimAssist extends BaseModule {
    private final ModeValue mode = new ModeValue("Mode", new String[]{"Simple", "Adaptive"}, "Adaptive");
    private final ModeValue priority = new ModeValue("Target Priority", new String[]{"FOV", "Distance", "Health"}, "FOV");
    private final ModeValue targetArea = new ModeValue("Target Area", new String[]{"Center", "Upper Body", "Closest Point"}, "Center");
    private final SliderValue horizontalSpeed = new SliderValue("speed", 7, 0, 60, 0.5F);
    private final SliderValue verticalSpeed = new SliderValue("Vertical Speed", 7, 0, 60, 0.5F);
    private final SliderValue fov = new SliderValue("FOV", 360, 0, 360, 10);
    private final SliderValue minRange = new SliderValue("Minimum Range", 0, 0, 6, 0.1F);
    private final SliderValue range = new SliderValue("Range", 3.5F, 0, 6, 0.1F);
    private final OptionValue clickAim = new OptionValue("Click Aim", true);
    private final OptionValue breakBlocks = new OptionValue("Break Blocks", true);
    private final OptionValue aimOnTarget = new OptionValue("Aim on Target", false);
    private final OptionValue weaponOnly = new OptionValue("Weapons Only", false);
    private final OptionValue teams = new OptionValue("Teams", false);
    private final OptionValue invisibles = new OptionValue("Invisibles", true);
    private final OptionValue walls = new OptionValue("Walls", false);
    private final OptionValue players = new OptionValue("Players", false);
    private final OptionValue mobs = new OptionValue("Mobs", false);
    private final OptionValue passive = new OptionValue("Passive", false);
    private final OptionValue bats = new OptionValue("Bats", false);
    private final OptionValue targetHud = new OptionValue("Target HUD", false);

    private EntityLivingBase trackedTarget;
    private long lastFrameTime;

    public AimAssist() {
        setName("AimAssist");
        setType(Type.COMBAT);
        //addValue(mode);
        addValue(priority);
        addValue(targetArea);
        addValue(horizontalSpeed);
        addValue(verticalSpeed);
        addValue(fov);
        addValue(minRange);
        addValue(range);
        addValue(clickAim);
        addValue(breakBlocks);
        addValue(aimOnTarget);
        addValue(weaponOnly);
        //addValue(teams);
       // addValue(invisibles);
        addValue(walls);
        addValue(players);
       // addValue(mobs);
       // addValue(passive);
       // addValue(bats);
        addValue(targetHud);
    }

    public EntityLivingBase getHudTarget() {
        if (!isEnabled() || !targetHud.getValue() || trackedTarget == null
                || mc.theWorld == null || !trackedTarget.isEntityAlive()
                || trackedTarget.worldObj != mc.theWorld
                || mc.theWorld.getEntityByID(trackedTarget.getEntityId()) != trackedTarget) return null;
        return trackedTarget;
    }

    @Override
    public void onDisable() {
        trackedTarget = null;
        lastFrameTime = 0;
        super.onDisable();
    }

    @EventImpl
    public void onMouseLook(MouseLookEvent event) {
        long now = System.nanoTime();
        float frameSeconds = lastFrameTime == 0 ? 0 : Math.min((now - lastFrameTime) * 1.0E-9F, 0.05F);
        lastFrameTime = now;
        boolean attacking = mc.gameSettings.keyBindAttack.isKeyDown();
        if (mc.thePlayer == null || mc.theWorld == null || mc.playerController == null
                || mc.getRenderViewEntity() != mc.thePlayer || !mc.thePlayer.isEntityAlive()
                || mc.thePlayer.isSpectator() || mc.currentScreen != null || !mc.inGameHasFocus
                || !org.lwjgl.opengl.Display.isActive() || (clickAim.getValue() && !attacking)
                || (weaponOnly.getValue() && !holdingWeapon())) {
            trackedTarget = null;
            return;
        }
        // Let KillAura own rotations while it has a target.
        if (KillAura.entity != null) {
            trackedTarget = null;
            return;
        }
        if (breakBlocks.getValue() && attacking && mc.playerController.func_181040_m()) {
            trackedTarget = null;
            return;
        }

        float partialTicks = event.getPartialTicks();
        Vec3 eyes = mc.thePlayer.getPositionEyes(partialTicks);
        Vec3 look = mc.thePlayer.getLook(1.0F);
        double minimum = Math.min(minRange.getValue(), range.getValue());
        double maximum = Math.max(minRange.getValue(), range.getValue());

        AimPoint aim = trackedTarget != null
                && mc.theWorld.getEntityByID(trackedTarget.getEntityId()) == trackedTarget
                ? aimAt(trackedTarget, eyes, look, partialTicks, minimum, maximum) : null;
        if (aim == null) {
            trackedTarget = null;
            boolean bestFocused = false;
            double bestScore = Double.POSITIVE_INFINITY;
            for (Entity entity : mc.theWorld.loadedEntityList) {
                if (!(entity instanceof EntityLivingBase)) continue;
                EntityLivingBase candidate = (EntityLivingBase) entity;
                AimPoint point = aimAt(candidate, eyes, look, partialTicks, minimum, maximum);
                if (point == null) continue;
                boolean focused = candidate instanceof EntityPlayer && Focus.isFocused(candidate.getName());
                double score = score(candidate, point.distance, point.yaw, point.pitch);
                if (aim != null && (focused == bestFocused ? score >= bestScore : !focused)) continue;
                trackedTarget = candidate;
                aim = point;
                bestFocused = focused;
                bestScore = score;
            }
        }

        if (aim == null || frameSeconds <= 0) return;
        if (!aimOnTarget.getValue()
                && (aim.hitbox.isVecInside(eyes) || aim.hitbox.calculateIntercept(eyes,
                eyes.addVector(look.xCoord * maximum, look.yCoord * maximum, look.zCoord * maximum)) != null)) return;

        float yaw = RotationSteps.snap(step(aim.yaw, horizontalSpeed.getValue(), frameSeconds));
        float pitch = RotationSteps.snap(step(aim.pitch, verticalSpeed.getValue(), frameSeconds));
        // Apply through the same angle update as mouse input so camera interpolation stays aligned.
        if (yaw != 0.0F || pitch != 0.0F)
            mc.thePlayer.setAngles(yaw / 0.15F, -pitch / 0.15F);
    }

    private AimPoint aimAt(EntityLivingBase target, Vec3 eyes, Vec3 look, float partialTicks,
            double minimum, double maximum) {
        if (!validTarget(target)) return null;
        AxisAlignedBB box = target.getEntityBoundingBox().offset(
                (target.prevPosX - target.posX) * (1.0F - partialTicks),
                (target.prevPosY - target.posY) * (1.0F - partialTicks),
                (target.prevPosZ - target.posZ) * (1.0F - partialTicks));
        float border = target.getCollisionBorderSize();
        AxisAlignedBB hitbox = box.expand(border, border, border);
        double dx = MathHelper.clamp_double(eyes.xCoord, hitbox.minX, hitbox.maxX) - eyes.xCoord;
        double dy = MathHelper.clamp_double(eyes.yCoord, hitbox.minY, hitbox.maxY) - eyes.yCoord;
        double dz = MathHelper.clamp_double(eyes.zCoord, hitbox.minZ, hitbox.maxZ) - eyes.zCoord;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance < minimum || distance > maximum) return null;

        double x = (box.minX + box.maxX) * 0.5D - eyes.xCoord;
        double y = (box.minY + box.maxY) * 0.5D - eyes.yCoord;
        double z = (box.minZ + box.maxZ) * 0.5D - eyes.zCoord;
        switch (targetArea.getMode()) {
            case "Upper Body":
                y = box.minY + (box.maxY - box.minY) * 0.75D - eyes.yCoord;
                break;
            case "Closest Point":
                double depth = Math.max(0, x * look.xCoord + y * look.yCoord + z * look.zCoord);
                x = MathHelper.clamp_double(eyes.xCoord + look.xCoord * depth, box.minX, box.maxX) - eyes.xCoord;
                y = MathHelper.clamp_double(eyes.yCoord + look.yCoord * depth, box.minY, box.maxY) - eyes.yCoord;
                z = MathHelper.clamp_double(eyes.zCoord + look.zCoord * depth, box.minZ, box.maxZ) - eyes.zCoord;
                break;
            default:
                break;
        }
        double horizontal = Math.hypot(x, z);
        float yaw = horizontal < 1.0E-6D ? 0 : MathHelper.wrapAngleTo180_float(
                (float) Math.toDegrees(Math.atan2(z, x)) - 90.0F - mc.thePlayer.rotationYaw);
        if (Math.abs(yaw) > fov.getValue() * 0.5F
                || (!walls.getValue() && !mc.thePlayer.canEntityBeSeen(target))) return null;
        float pitch = horizontal < 1.0E-6D && Math.abs(y) < 1.0E-6D ? 0
                : (float) -Math.toDegrees(Math.atan2(y, horizontal)) - mc.thePlayer.rotationPitch;
        return new AimPoint(hitbox, distance, yaw, pitch);
    }

    private static final class AimPoint {
        final AxisAlignedBB hitbox;
        final double distance;
        final float yaw;
        final float pitch;

        AimPoint(AxisAlignedBB hitbox, double distance, float yaw, float pitch) {
            this.hitbox = hitbox;
            this.distance = distance;
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }

    private boolean validTarget(EntityLivingBase target) {
        if (target == mc.thePlayer || !target.isEntityAlive()
                || (!invisibles.getValue() && target.isInvisible())) return false;
        if (target instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) target;
            return players.getValue() && !player.isSpectator() && !Targets.isFriend(player.getName())
                    && (!teams.getValue() || !mc.thePlayer.isOnSameTeam(player));
        }
        if (target instanceof EntityBat) return bats.getValue();
        return (mobs.getValue() && (target instanceof EntityMob || target instanceof EntitySlime || target instanceof EntityGolem))
                || (passive.getValue() && (target instanceof EntityAnimal || target instanceof EntitySquid
                || target instanceof EntityVillager));
    }

    private double score(EntityLivingBase target, double distance, float yaw, float pitch) {
        switch (priority.getMode()) {
            case "Distance": return distance;
            case "Health": return target.getHealth();
            default: return Math.hypot(yaw, pitch);
        }
    }

    private float step(float error, float speed, float frameSeconds) {
        speed = MathHelper.clamp_float(speed, 0, 10);
        float limit = 20.0F * speed * frameSeconds;
        if ("Adaptive".equals(mode.getMode())) {
            error *= (float) -Math.expm1(-1.5D * speed * frameSeconds);
        }
        return MathHelper.clamp_float(error, -limit, limit);
    }

    private boolean holdingWeapon() {
        ItemStack held = mc.thePlayer.getHeldItem();
        return held != null && (held.getItem() instanceof ItemSword || held.getItem() instanceof ItemAxe
                || held.getItem() instanceof ItemBow);
    }
}
