package client.ashido.impl.modules.combat;

import java.util.Arrays;
import org.lwjgl.input.Keyboard;
import client.ashido.base.event.EventImpl;
import client.ashido.base.module.BaseModule;
import client.ashido.base.utilities.KeyboardUtils;
import client.ashido.impl.events.GameTickEvent;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C09PacketHeldItemChange;

/** Throws single splash potions while the configured key is held. */
public final class ThrowPot extends BaseModule {
    private static final long THROW_DELAY_MS = 100L;
    private static final long REFILL_DELAY_MS = 250L;
    private static final long REFILL_UPDATE_TIMEOUT_MS = 600L;
    private static final long SINGLE_UPDATE_TIMEOUT_MS = 750L;
    // Hotbar slots 2-4 are indices 1-3 in the player inventory.
    private static final int FIRST_SINGLE_SLOT = 1;
    private static final int AFTER_LAST_SINGLE_SLOT = 4;
    private long lastThrow;
    private long lastRefill;
    private final ItemStack[] pendingSingles = new ItemStack[9];
    private final long[] pendingSince = new long[9];
    private ItemStack pendingRefillStack;
    private int pendingRefillSlot = -1;
    private Object lastWorld;

    public ThrowPot() {
        setName("ThrowPot");
        setType(Type.COMBAT);
        setBind("G");
        setEnabled(true);
    }

    @Override
    public void onDisable() {
        resetPending();
        super.onDisable();
    }

    @EventImpl
    public void onGameTick(GameTickEvent event) {
        String bind = getBind();
        if (bind == null || bind.isEmpty() || "NONE".equalsIgnoreCase(bind)) return;
        int key = KeyboardUtils.stringToKeycode(bind.toUpperCase(java.util.Locale.ROOT));
        if (key > 0 && Keyboard.isKeyDown(key)) onThrowKey();
    }

    public void onThrowKey() {
        if (!isEnabled() || mc.currentScreen != null || mc.thePlayer == null
                || mc.theWorld == null || mc.getNetHandler() == null) return;

        if (lastWorld != mc.theWorld) {
            resetPending();
            lastWorld = mc.theWorld;
        }

        long now = System.currentTimeMillis();
        if (now - lastThrow < FastUse.throwInterval(THROW_DELAY_MS)) return;

        int slot = findSingleSplashPotion(now);
        if (slot < 0) {
            // A stacked potion is only used to refill the dedicated single slots.
            // Holding the key will throw the singles after the server updates them.
            if (singleSlotsEmpty() && now - lastRefill >= REFILL_DELAY_MS) {
                int stackedSlot = findStackedSplashPotion(now);
                if (stackedSlot >= 0) {
                    rightClickStackedPotion(stackedSlot);
                    pendingRefillSlot = stackedSlot;
                    pendingRefillStack = mc.thePlayer.inventory.getStackInSlot(stackedSlot);
                    lastRefill = now;
                }
            }
            return;
        }

        ItemStack potion = mc.thePlayer.inventory.getStackInSlot(slot);
        int previousSlot = mc.thePlayer.inventory.currentItem;
        mc.getNetHandler().addToSendQueue(
                new C03PacketPlayer.C05PacketPlayerLook(mc.thePlayer.rotationYaw,
                        mc.thePlayer.rotationPitch, mc.thePlayer.onGround));
        if (slot != previousSlot) {
            mc.getNetHandler().addToSendQueue(new C09PacketHeldItemChange(slot));
        }
        mc.getNetHandler().addToSendQueue(new C08PacketPlayerBlockPlacement(potion));
        if (slot != previousSlot) {
            mc.getNetHandler().addToSendQueue(new C09PacketHeldItemChange(previousSlot));
        }
        pendingSingles[slot] = potion;
        pendingSince[slot] = now;
        lastThrow = now;
    }

    private int findSingleSplashPotion(long now) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = mc.thePlayer.inventory.getStackInSlot(slot);
            if (stack != pendingSingles[slot]) pendingSingles[slot] = null;
            if (stack != null && stack.stackSize == 1 && isSplashPotion(stack)
                    && (pendingSingles[slot] == null || now - pendingSince[slot] >= SINGLE_UPDATE_TIMEOUT_MS)) {
                return slot;
            }
        }
        return -1;
    }

    private void resetPending() {
        Arrays.fill(pendingSingles, null);
        Arrays.fill(pendingSince, 0L);
        pendingRefillStack = null;
        pendingRefillSlot = -1;
        lastThrow = 0L;
        lastRefill = 0L;
        lastWorld = null;
    }

    private boolean singleSlotsEmpty() {
        for (int slot = FIRST_SINGLE_SLOT; slot < AFTER_LAST_SINGLE_SLOT; slot++) {
            if (mc.thePlayer.inventory.getStackInSlot(slot) != null) return false;
        }
        return true;
    }

    private int findStackedSplashPotion(long now) {
        for (int slot = 0; slot < 9; slot++) {
            if (slot >= FIRST_SINGLE_SLOT && slot < AFTER_LAST_SINGLE_SLOT) continue;
            ItemStack stack = mc.thePlayer.inventory.getStackInSlot(slot);
            if (slot == pendingRefillSlot && stack == pendingRefillStack
                    && now - lastRefill < REFILL_UPDATE_TIMEOUT_MS) continue;
            if (stack != null && stack.stackSize > 1 && isSplashPotion(stack)) return slot;
        }
        return -1;
    }

    private boolean isSplashPotion(ItemStack stack) {
        return stack.getItem() instanceof ItemPotion
                && ItemPotion.isSplash(stack.getItemDamage());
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
