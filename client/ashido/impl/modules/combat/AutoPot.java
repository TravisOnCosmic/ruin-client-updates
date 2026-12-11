package client.ashido.impl.modules.combat;

import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.utilities.Timer;
import client.ashido.impl.events.PlayerTickEvent;

import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

public class AutoPot extends BaseModule {

    private static final int HOTBAR_START = 36;
    private static final int FIRST_SINGLE_SLOT = 1;
    private static final int FIRST_STACKED_SLOT = 4;
    private static final int RESERVED_LAST_SLOT = 8;
    private static final float HEALTH = 1f;
    private static final long DELAY_MS = 150L;

    private final Timer timer = new Timer();

    public AutoPot() {
        setName("Refill");
        setType(Type.COMBAT);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        timer.reset();
    }

    @EventImpl
    public void onUpdate(PlayerTickEvent event) {

        if (!event.isPre())
            return;

        if (mc.thePlayer == null || mc.theWorld == null)
            return;

        if (!timer.delay(DELAY_MS))
            return;

        /*
         * Throw potion from hotbar
         */
        int hotbarPotion = findPotion(HOTBAR_START + FIRST_SINGLE_SLOT, HOTBAR_START + RESERVED_LAST_SLOT, false);

        if (mc.thePlayer.getHealth() <= HEALTH
                && hotbarPotion != -1) {

            throwPotion(hotbarPotion - HOTBAR_START);

            timer.reset();
            return;
        }

        /*
         * Move potion from inventory -> hotbar
         */
        int inventoryPotion = findPotion(9, HOTBAR_START, true);

        if (inventoryPotion != -1) {

            int emptySlot = findEmptyHotbarSlot(mc.thePlayer.inventoryContainer.getSlot(inventoryPotion).getStack());

            if (emptySlot != -1) {

                mc.playerController.windowClick(
                        mc.thePlayer.inventoryContainer.windowId,
                        inventoryPotion,
                        emptySlot,
                        2,
                        mc.thePlayer
                );

                timer.reset();
            }
        }
    }

    private int findPotion(int startSlot, int endSlot, boolean requireHotbarSpace) {

        for (int slot = startSlot; slot < endSlot; slot++) {

            ItemStack stack =
                    mc.thePlayer.inventoryContainer
                            .getSlot(slot)
                            .getStack();

            if (stack == null)
                continue;

            if (!(stack.getItem() instanceof ItemPotion))
                continue;

            if (!ItemPotion.isSplash(stack.getItemDamage()))
                continue;

            if (requireHotbarSpace && findEmptyHotbarSlot(stack) == -1)
                continue;

            ItemPotion potion = (ItemPotion) stack.getItem();

            if (potion.getEffects(stack) == null)
                continue;

            for (PotionEffect effect : potion.getEffects(stack)) {

                if (effect.getPotionID() == Potion.heal.id)
                    return slot;

            }
        }

        return -1;
    }

    private int findEmptyHotbarSlot(ItemStack potion) {

        boolean stacked = potion.stackSize > 1;
        int start = stacked ? FIRST_STACKED_SLOT : FIRST_SINGLE_SLOT;
        int end = stacked ? RESERVED_LAST_SLOT : FIRST_STACKED_SLOT;

        for (int i = start; i < end; i++) {

            if (mc.thePlayer.inventory.getStackInSlot(i) == null)
                return i;
        }

        return -1;
    }

    private void throwPotion(int slot) {

        int oldSlot = mc.thePlayer.inventory.currentItem;

        mc.getNetHandler().addToSendQueue(
                new C03PacketPlayer.C05PacketPlayerLook(
                        mc.thePlayer.rotationYaw,
                        90.0F,
                        mc.thePlayer.onGround
                )
        );

        mc.getNetHandler().addToSendQueue(
                new C09PacketHeldItemChange(slot)
        );

        mc.getNetHandler().addToSendQueue(
                new C08PacketPlayerBlockPlacement(
                        mc.thePlayer.inventory.getStackInSlot(slot)
                )
        );

        mc.getNetHandler().addToSendQueue(
                new C09PacketHeldItemChange(oldSlot)
        );

        mc.getNetHandler().addToSendQueue(
                new C03PacketPlayer.C05PacketPlayerLook(
                        mc.thePlayer.rotationYaw,
                        mc.thePlayer.rotationPitch,
                        mc.thePlayer.onGround
                )
        );
    }

}
