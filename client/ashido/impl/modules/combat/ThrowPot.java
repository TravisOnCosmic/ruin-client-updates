package client.ashido.impl.modules.combat;

import client.ashido.base.module.BaseModule;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

/** Throws one splash healing potion when the configured key is pressed. */
public final class ThrowPot extends BaseModule {
    private static final long THROW_DELAY_MS = 150L;
    private static final long REFILL_DELAY_MS = 750L;
    // Hotbar slots 2-4 are indices 1-3 in the player inventory.
    private static final int FIRST_SINGLE_SLOT = 1;
    private static final int AFTER_LAST_SINGLE_SLOT = 4;
    private long lastThrow;
    private long lastRefill;

    public ThrowPot() {
        setName("ThrowPot");
        setType(Type.COMBAT);
        setBind("G");
        setEnabled(true);
    }

    public void onThrowKey() {
        if (!isEnabled() || mc.currentScreen != null || mc.thePlayer == null
                || mc.theWorld == null || mc.getNetHandler() == null) return;

        long now = System.currentTimeMillis();
        if (now - lastThrow < THROW_DELAY_MS) return;

        int slot = findHealingPotion();
        if (slot < 0) {
            // A stacked potion is only used to refill the dedicated single slots.
            // The next key press throws a single after the server updates them.
            if (singleSlotsEmpty() && now - lastRefill >= REFILL_DELAY_MS) {
                int stackedSlot = findStackedHealingPotion();
                if (stackedSlot >= 0) {
                    rightClickStackedPotion(stackedSlot);
                    lastRefill = now;
                }
            }
            return;
        }

        ItemStack potion = mc.thePlayer.inventory.getStackInSlot(slot);
        int previousSlot = mc.thePlayer.inventory.currentItem;
        float yaw = mc.thePlayer.rotationYaw;
        float pitch = mc.thePlayer.rotationPitch;
        boolean onGround = mc.thePlayer.onGround;

        mc.getNetHandler().addToSendQueue(
                new C03PacketPlayer.C05PacketPlayerLook(yaw, 90.0F, onGround));
        if (slot != previousSlot) {
            mc.getNetHandler().addToSendQueue(new C09PacketHeldItemChange(slot));
        }
        mc.getNetHandler().addToSendQueue(new C08PacketPlayerBlockPlacement(potion));
        if (slot != previousSlot) {
            mc.getNetHandler().addToSendQueue(new C09PacketHeldItemChange(previousSlot));
        }
        mc.getNetHandler().addToSendQueue(
                new C03PacketPlayer.C05PacketPlayerLook(yaw, pitch, onGround));
        lastThrow = now;
    }

    private int findHealingPotion() {
        for (int slot = FIRST_SINGLE_SLOT; slot < AFTER_LAST_SINGLE_SLOT; slot++) {
            ItemStack stack = mc.thePlayer.inventory.getStackInSlot(slot);
            if (stack != null && stack.stackSize == 1 && isSplashHealing(stack)) return slot;
        }
        return -1;
    }

    private boolean singleSlotsEmpty() {
        for (int slot = FIRST_SINGLE_SLOT; slot < AFTER_LAST_SINGLE_SLOT; slot++) {
            if (mc.thePlayer.inventory.getStackInSlot(slot) != null) return false;
        }
        return true;
    }

    private int findStackedHealingPotion() {
        for (int slot = 0; slot < 9; slot++) {
            if (slot >= FIRST_SINGLE_SLOT && slot < AFTER_LAST_SINGLE_SLOT) continue;
            ItemStack stack = mc.thePlayer.inventory.getStackInSlot(slot);
            if (stack != null && stack.stackSize > 1 && isSplashHealing(stack)) return slot;
        }
        return -1;
    }

    private boolean isSplashHealing(ItemStack stack) {
        if (!(stack.getItem() instanceof ItemPotion)
                || !ItemPotion.isSplash(stack.getItemDamage())) return false;
        ItemPotion item = (ItemPotion) stack.getItem();
        if (item.getEffects(stack) == null) return false;
        for (PotionEffect effect : item.getEffects(stack)) {
            if (effect.getPotionID() == Potion.heal.id) return true;
        }
        return false;
    }

    private void rightClickStackedPotion(int slot) {
        int previousSlot = mc.thePlayer.inventory.currentItem;
        if (slot != previousSlot) {
            mc.getNetHandler().addToSendQueue(new C09PacketHeldItemChange(slot));
        }
        mc.getNetHandler().addToSendQueue(new C08PacketPlayerBlockPlacement(
                mc.thePlayer.inventory.getStackInSlot(slot)));
        if (slot != previousSlot) {
            mc.getNetHandler().addToSendQueue(new C09PacketHeldItemChange(previousSlot));
        }
    }
}
