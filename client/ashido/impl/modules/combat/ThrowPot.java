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
    private long lastThrow;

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
        if (slot < 0) return;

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
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = mc.thePlayer.inventory.getStackInSlot(slot);
            if (stack == null || stack.stackSize != 1 || !(stack.getItem() instanceof ItemPotion)
                    || !ItemPotion.isSplash(stack.getItemDamage())) continue;

            ItemPotion item = (ItemPotion) stack.getItem();
            if (item.getEffects(stack) == null) continue;
            for (PotionEffect effect : item.getEffects(stack)) {
                if (effect.getPotionID() == Potion.heal.id) return slot;
            }
        }
        return -1;
    }
}
