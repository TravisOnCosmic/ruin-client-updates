package client.ashido.impl.events.renderer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

/**
 * Connection-scoped player cosmetic state sourced from vanilla 1.8.9 equipment packets.
 *
 * CosmicClient's kp item-skin catalog resolves appearance from ItemStack NBT.
 * No additional cosmetic-equip packet format has been established from input.jar.
 * This class does NOT guess cosmetics, query private services, or claim to decode
 * hypothetical server messages. The pending buffer addresses a real S04-before-S0C
 * ordering edge case; packets already applied to players are indexed for rendering.
 *
 * All methods are called on Minecraft's client thread (packet handler/render).
 */
public final class CosmicEquipmentSync {
    private static final int FIRST_ARMOR_SLOT = 1;
    private static final int LAST_ARMOR_SLOT = 4;
    private static final int MAX_PENDING_PLAYERS = 128;
    private static final long PENDING_NANOS = TimeUnit.SECONDS.toNanos(10L);

    private final Map<Integer, PlayerState> players = new HashMap<Integer, PlayerState>();
    private final LinkedHashMap<Integer, PendingPlayer> pending =
        new LinkedHashMap<Integer, PendingPlayer>(16, 0.75f, true) {
            private static final long serialVersionUID = 1L;
            @Override protected boolean removeEldestEntry(Map.Entry<Integer, PendingPlayer> eldest) {
                return size() > MAX_PENDING_PLAYERS;
            }
        };

    /** Invoked AFTER vanilla's setCurrentItemOrArmor for known entities. */
    public void onEquipment(int entityId, int networkSlot, ItemStack stack, Entity entity) {
        if (networkSlot < FIRST_ARMOR_SLOT || networkSlot > LAST_ARMOR_SLOT) return;
        if (entity instanceof AbstractClientPlayer) {
            AbstractClientPlayer player = (AbstractClientPlayer)entity;
            PlayerState state = stateFor(player);
            state.update(networkSlot - 1, stack);
            pending.remove(entityId);
        } else if (entity == null) {
            long now = System.nanoTime();
            removeExpired(now);
            PendingPlayer data = pending.get(entityId);
            if (data == null) {
                data = new PendingPlayer(now);
                pending.put(entityId, data);
            }
            data.items[networkSlot - 1] = stack == null ? null : stack.copy();
            data.received[networkSlot - 1] = true;
        }
    }

    /** Apply valid early equipment when the real player entity becomes available. */
    public void onSpawn(AbstractClientPlayer player) {
        int entityId = player.getEntityId();
        players.remove(entityId); // Entity IDs may be reused after a despawn.
        PlayerState state = stateFor(player);
        PendingPlayer data = pending.remove(entityId);
        if (data != null && System.nanoTime() - data.arrivedAt <= PENDING_NANOS) {
            for (int slot = 0; slot < 4; slot++) {
                if (data.received[slot]) {
                    ItemStack stack = data.items[slot];
                    player.setCurrentItemOrArmor(slot + 1, stack == null ? null : stack.copy());
                }
            }
        }
        state.refresh(player);
    }

    /** Drop entity-scoped state, avoiding artifacts when IDs are reused. */
    public void onDespawn(int entityId) {
        pending.remove(entityId);
        players.remove(entityId);
    }

    /** Called at world join, respawn and disconnect; never retain old-server data. */
    public void clear() {
        pending.clear();
        players.clear();
    }

    /** Only IDs supported by the bundled CosmicClient model registry are returned. */
    public List<String> visibleSkinIds(AbstractClientPlayer player) {
        if (player == null) return Collections.emptyList();
        PlayerState state = stateFor(player);
        state.refresh(player); // Also handles local inventory changes and NBT replacement.
        LinkedHashSet<String> result = new LinkedHashSet<String>();
        for (int i = 3; i >= 0; i--) {
            result.addAll(state.ids[i]);
        }
        return new ArrayList<String>(result);
    }

    public boolean hasBackpack(AbstractClientPlayer player) {
        for (String id : visibleSkinIds(player)) {
            CosmicSkinRegistry.Skin skin = CosmicSkinRegistry.get(id);
            if (skin != null && "BACKPACK".equals(skin.slot)) return true;
        }
        return false;
    }

    private PlayerState stateFor(AbstractClientPlayer player) {
        int id = player.getEntityId();
        UUID uuid = player.getUniqueID();
        PlayerState state = players.get(id);
        if (state == null || !state.uuid.equals(uuid)) {
            state = new PlayerState(uuid);
            players.put(id, state);
        }
        return state;
    }

    private void removeExpired(long now) {
        java.util.Iterator<Map.Entry<Integer, PendingPlayer>> it = pending.entrySet().iterator();
        while (it.hasNext()) {
            if (now - it.next().getValue().arrivedAt > PENDING_NANOS) it.remove();
        }
    }

    private static final class PendingPlayer {
        final long arrivedAt;
        final ItemStack[] items = new ItemStack[4];
        final boolean[] received = new boolean[4];
        PendingPlayer(long now) { arrivedAt = now; }
    }

    private static final class PlayerState {
        final UUID uuid;
        final ItemStack[] snapshots = new ItemStack[4];
        @SuppressWarnings("unchecked")
        final List<String>[] ids = new List[] {
            Collections.<String>emptyList(), Collections.<String>emptyList(),
            Collections.<String>emptyList(), Collections.<String>emptyList()
        };
        PlayerState(UUID uuid) { this.uuid = uuid; }

        void refresh(AbstractClientPlayer player) {
            for (int i = 0; i < 4; i++) update(i, player.getCurrentArmor(i));
        }

        void update(int index, ItemStack stack) {
            if (ItemStack.areItemStacksEqual(snapshots[index], stack)) return;
            snapshots[index] = stack == null ? null : stack.copy();
            if (stack == null) {
                ids[index] = Collections.emptyList();
                return;
            }
            List<String> valid = new ArrayList<String>();
            for (String id : CosmicItemSkinResolver.getSkinIds(stack)) {
                if (CosmicSkinRegistry.get(id) != null && !valid.contains(id)) valid.add(id);
            }
            ids[index] = valid;
        }
    }
}
