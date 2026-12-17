package client.ashido.impl.modules.combat;

import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.target.Focus;
import client.ashido.base.target.Targets;
import client.ashido.base.utilities.AngleUtils;
import client.ashido.base.utilities.Timer;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.impl.events.BobWorldEvent;
import client.ashido.impl.events.PlayerTickEvent;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemSword;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C02PacketUseEntity;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C0DPacketCloseWindow;
import net.minecraft.network.play.client.C16PacketClientStatus;
import net.minecraft.potion.Potion;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;

public class KillAura extends BaseModule {
	private boolean isBlocking;
	public static volatile boolean autoSetBlazesOnly;
	private static Timer KAtimer = new Timer();
	private static Timer angleTimer = new Timer();
	private int duraHits;
	private byte tick;
	public static EntityLivingBase entity;
	private EntityLivingBase lastRotationTarget;
	private float serverYaw, serverPitch, viewYaw, viewPitch;
	private boolean hasServerRotation;

	public static ModeValue mode = new ModeValue("Mode", new String[] { "Cosmic", "Dura", "Double Hit" }, "Cosmic");

	public static SliderValue fov = new SliderValue("FOV", 360, 0, 360, 10f);
	public static SliderValue swingRange = new SliderValue("Swing Range", 3.5f, 3.5f, 8, .1f);
	public static SliderValue cps = new SliderValue("CPS", 7, 0, 20, 0.5f);
	public static SliderValue range = new SliderValue("Range", 3.6f, 3, 8, .1f);
	
	public static OptionValue focus = new OptionValue("Focus", false);

	public static OptionValue silent = new OptionValue("Silent", true);
	public static OptionValue rayTrace = new OptionValue("RayTrace", true);
	public static OptionValue invisibles = new OptionValue("Invisibles", false);
	public static OptionValue players = new OptionValue("Players", true);
	public static OptionValue mobs = new OptionValue("Mobs", false);
	private static final OptionValue bats = new OptionValue("Bats", false);
	public static OptionValue animals = new OptionValue("Animals", false);
	public static OptionValue autoblock = new OptionValue("AutoBlock", true);
	public static OptionValue shiva = new OptionValue("Shiva", false);
	public static OptionValue dead = new OptionValue("Dead", false);
	private String focusName = "";
	public KillAura() {
		
		setType(Type.COMBAT);

		addValue(mode);

		addValue(fov);
		addValue(cps);
		addValue(range);

		addValue(silent);
		addValue(rayTrace);
		addValue(invisibles);
		addValue(focus);
		addValue(players);
		addValue(mobs);
		addValue(animals);
		addValue(bats);
		addValue(autoblock);
		addValue(shiva);
		addValue(dead);
		addValue(swingRange);
	}

	@Override
	public void onEnable() {
		super.onEnable();
		tick = 0;
		angleTimer.reset();
		hasServerRotation = false;
		lastRotationTarget = null;
	}

	@Override
	public void onDisable() {
		this.unblock();
		entity = null;
		hasServerRotation = false;
		lastRotationTarget = null;
		super.onDisable();
	}

	@EventImpl(4)
	public void setupViewBobbing(final BobWorldEvent event) {
		event.setCancelled(true);
	}

	@EventImpl
	public void onUpdate(PlayerTickEvent e) {
		if (e.isPre()) {
            if (autoSetBlazesOnly && (mc.currentScreen != null || client.ashido.impl.modules.player.AutoSet.rageLevel(mc.thePlayer.getHeldItem()) == 0)) { entity = null; return; }
			setSuffix(mode.getMode());
			if (mc.thePlayer.isDead)
				toggle();
			EntityLivingBase previousTarget = entity;
			entity = null;
			List entities = (List) mc.theWorld.loadedEntityList.stream()
					.filter(EntityLivingBase.class::isInstance).map(EntityLivingBase.class::cast).filter(this::isValid)
					.sorted((e1, e2) -> {

					    boolean e1Focused = e1 instanceof EntityPlayer
					            && Focus.isFocused(e1.getName());

					    boolean e2Focused = e2 instanceof EntityPlayer
					            && Focus.isFocused(e2.getName());

					    if (e1Focused && !e2Focused) {
					        return -1;
					    }

					    if (!e1Focused && e2Focused) {
					        return 1;
					    }

					    return Double.compare(AngleUtils.getFOVTo(e1), AngleUtils.getFOVTo(e2));
					})
					.collect(Collectors.toList());
			if (previousTarget != null && isValid(previousTarget) && entities.contains(previousTarget)) {
				entity = previousTarget;
			} else if (!entities.isEmpty()) {
				entity = (EntityLivingBase) entities.get(0);
			}

			if (entity != null) {
				float currentViewYaw = e.getYaw();
				float currentViewPitch = e.getPitch();
				if (hasServerRotation && lastRotationTarget == entity) {
					e.setYaw(serverYaw + net.minecraft.util.MathHelper.wrapAngleTo180_float(currentViewYaw - viewYaw));
					e.setPitch(net.minecraft.util.MathHelper.clamp_float(
							serverPitch + currentViewPitch - viewPitch, -90.0f, 90.0f));
				}
				boolean aligned = AngleUtils.faceTarget(entity, 35.0f, e);
				serverYaw = e.getYaw();
				serverPitch = e.getPitch();
				viewYaw = currentViewYaw;
				viewPitch = currentViewPitch;
				hasServerRotation = true;
				lastRotationTarget = entity;

				if (entity.hurtTime > 3 && mc.thePlayer.getCurrentEquippedItem() != null && mc.thePlayer.isSwingInProgress
						&& mc.thePlayer.getCurrentEquippedItem().getItem() instanceof ItemSword
						&& autoblock.getValue()) {
					mc.thePlayer.setItemInUse(mc.thePlayer.getHeldItem(),
							mc.thePlayer.getHeldItem().getMaxItemUseDuration());
					block();
					
				}

				if (aligned && (!rayTrace.getValue() || isAimedAt(entity, e.getYaw(), e.getPitch()))
						&& angleTimer.delay(125.0D) && mc.currentScreen == null
						&& KAtimer.delay((double) ((float) (1000.0D / this.random())))) {
					if (mc.thePlayer.isBlocking() && autoblock.getValue()) {
					}

					switch (mode.getMode()) {
					
					case "Cosmic":
						if (mc.thePlayer.onGround && entity.hurtTime < 3 && !mc.thePlayer.isInWater()) {
						//	mc.thePlayer.sendQueue.addToSendQueue(new C03PacketPlayer.C04PacketPlayerPosition(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, false));
							}
						mc.thePlayer.swingItem();
					
						mc.playerController.attackEntity(mc.thePlayer, entity);
						
						KAtimer.reset();
						
						if (mc.thePlayer.isBlocking() && autoblock.getValue()) {
						unblock();
						}
						break;
					case "Dura":
						if (mc.thePlayer.onGround && entity.hurtTime < 3 && !mc.thePlayer.isInWater()) {
							mc.thePlayer.sendQueue.addToSendQueue(new C03PacketPlayer.C04PacketPlayerPosition(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, false));
							}
						mc.thePlayer.sendQueue.addToSendQueue(new C16PacketClientStatus(C16PacketClientStatus.EnumState.OPEN_INVENTORY_ACHIEVEMENT));
						swap(9, mc.thePlayer.inventory.currentItem);
						mc.thePlayer.sendQueue.addToSendQueue(new C0DPacketCloseWindow());
						
							
						
						mc.thePlayer.swingItem();
						mc.playerController.attackEntity(mc.thePlayer, entity);
						

						mc.thePlayer.sendQueue.addToSendQueue(new C16PacketClientStatus(C16PacketClientStatus.EnumState.OPEN_INVENTORY_ACHIEVEMENT));
						swap(9, mc.thePlayer.inventory.currentItem);
						mc.thePlayer.sendQueue.addToSendQueue(new C0DPacketCloseWindow());
						
						mc.thePlayer.swingItem();
						mc.playerController.attackEntity(mc.thePlayer, entity);
						KAtimer.reset();
						break;
					case "Double Hit":
						this.attack((EntityLivingBase) entity, false);
						this.attack((EntityLivingBase) entity, false);
						KAtimer.reset();

						break;

					}
				}
			} else {
				angleTimer.reset();
				hasServerRotation = false;
				lastRotationTarget = null;
			}
		} else if (e.isPost()) {
			
			if (KAtimer.delay((double) ((float) (1000.0D / this.random())))) {
				if (mc.thePlayer.isBlocking() && autoblock.getValue()) {

				}
			}
		}

	}

	public double random() {
		return Math.random() * (double) (cps.getValue() + 2.5F) + (double) (cps.getValue() - 2.5F);
	}

	static void swap(int slot, int hotbar) {
		mc.playerController.windowClick(mc.thePlayer.inventoryContainer.windowId, slot, hotbar, 2, mc.thePlayer);
	}

	private void crit() {
	}

    public boolean isValid(EntityLivingBase entity) {
        if (mc.thePlayer == null || mc.theWorld == null || !mc.thePlayer.isEntityAlive()
                || entity == mc.thePlayer || !entity.isEntityAlive()
                || (autoSetBlazesOnly && !(entity instanceof EntityBlaze))
                || AngleUtils.getFOVTo(entity) > fov.getValue()
				|| mc.thePlayer.getDistanceToEntity(entity) > range.getValue()) return false;

        if (entity instanceof EntityPlayer) return players.getValue() && !Targets.isFriend(entity.getName());
        if (entity instanceof EntityBat) return bats.getValue();
        return (mobs.getValue() && entity instanceof EntityMob)
                || (animals.getValue() && entity instanceof EntityAnimal);
    }

	private boolean isAimedAt(EntityLivingBase target, float yaw, float pitch) {
		Vec3 eyes = new Vec3(mc.thePlayer.posX,
				mc.thePlayer.posY + mc.thePlayer.getEyeHeight(), mc.thePlayer.posZ);
		double yawRadians = Math.toRadians(yaw);
		double pitchRadians = Math.toRadians(pitch);
		double horizontal = Math.cos(pitchRadians);
		double reach = range.getValue() + 1.0D;
		Vec3 end = eyes.addVector(-Math.sin(yawRadians) * horizontal * reach,
				-Math.sin(pitchRadians) * reach,
				Math.cos(yawRadians) * horizontal * reach);
		return target.getEntityBoundingBox().expand(0.1D, 0.1D, 0.1D).isVecInside(eyes)
				|| target.getEntityBoundingBox().expand(0.1D, 0.1D, 0.1D).calculateIntercept(eyes, end) != null;
	}
	public static void sendPacket(Packet packet) {
        mc.getNetHandler().getNetworkManager().sendPacket(packet);
    }
	private void attack(final EntityLivingBase ent, final boolean crit) {
		mc.thePlayer.swingItem();
		if (crit && mc.thePlayer.onGround && !mc.thePlayer.isInWater() && mc.thePlayer.onGround) {
			crit();
		}
		final float sharpLevel = EnchantmentHelper.func_152377_a(mc.thePlayer.getHeldItem(),
				ent.getCreatureAttribute());
		boolean b = true;
		final boolean vanillaCrit;
		b = (vanillaCrit = (mc.thePlayer.fallDistance > 0.0f && !mc.thePlayer.onGround && !mc.thePlayer.isOnLadder()
				&& !mc.thePlayer.isInWater() && !mc.thePlayer.isPotionActive(Potion.blindness)
				&& mc.thePlayer.ridingEntity == null));
		mc.thePlayer.sendQueue.addToSendQueue(new C02PacketUseEntity(ent, C02PacketUseEntity.Action.ATTACK));
		if (crit || vanillaCrit) {
			mc.thePlayer.onCriticalHit(ent);
		}
		if (sharpLevel > 0.0f) {
			mc.thePlayer.onEnchantmentCritical(ent);
		}
	}

	private void unblock() {

		if (isBlocking) {
			mc.playerController.syncCurrentPlayItem();
			mc.getNetHandler().addToSendQueueSilent(new C07PacketPlayerDigging(
					C07PacketPlayerDigging.Action.RELEASE_USE_ITEM, BlockPos.ORIGIN, EnumFacing.DOWN));
			isBlocking = false;
		}
	}
	public void setFocus(String name) {
	    if (name == null || name.trim().isEmpty()) {
	        clearFocus();
	        return;
	    }

	    this.focusName = name.trim();
	}

	public void clearFocus() {
	    this.focusName = "";
	}

	public String getFocusName() {
	    return focusName;
	}

	private boolean isFocused(EntityLivingBase target) {
	    if (!focus.getValue() || focusName.isEmpty()) {
	        return false;
	    }

	    return target instanceof EntityPlayer
	            && target.getName().equalsIgnoreCase(focusName);
	}
	private void tAttack(final EntityLivingBase ent, final boolean crit) {
		if (KillAura.mc.thePlayer.motionY > 0.42 || KillAura.mc.thePlayer.inventory.getStackInSlot(27) == null
				|| KillAura.mc.thePlayer.getHeldItem() == null) {
			this.attack(ent, crit);
			return;
		}
		KillAura.mc.thePlayer.swingItem();
		if (KillAura.mc.thePlayer.isBlocking() && KillAura.autoblock.getValue()) {
			KillAura.mc.getNetHandler().getNetworkManager().sendPacket(new C07PacketPlayerDigging(
					C07PacketPlayerDigging.Action.RELEASE_USE_ITEM, BlockPos.ORIGIN, EnumFacing.DOWN));
		}
		KillAura.mc.thePlayer.sendQueue
				.addToSendQueue(new C16PacketClientStatus(C16PacketClientStatus.EnumState.OPEN_INVENTORY_ACHIEVEMENT));
		swap(27, KillAura.mc.thePlayer.inventory.currentItem);
		KillAura.mc.playerController.attackEntity(KillAura.mc.thePlayer, ent);
		KillAura.mc.thePlayer.sendQueue
				.addToSendQueue(new C16PacketClientStatus(C16PacketClientStatus.EnumState.OPEN_INVENTORY_ACHIEVEMENT));
		swap(27, KillAura.mc.thePlayer.inventory.currentItem);
		KillAura.mc.playerController.attackEntity(KillAura.mc.thePlayer, ent);
	}

	private void block() {

		if (!isBlocking) {
			mc.playerController.syncCurrentPlayItem();
			mc.getNetHandler().addToSendQueueSilent(new C08PacketPlayerBlockPlacement(new BlockPos(-1, -1, -1), 255,
					mc.thePlayer.inventory.getCurrentItem(), 0.0f, 0.0f, 0.0f));
			isBlocking = true;
		}
	}

	private int randomdelay() {
		Random randy = new Random();
		int randyInt = randy.nextInt(2000) + 2000;
		return randyInt;
	}
}
