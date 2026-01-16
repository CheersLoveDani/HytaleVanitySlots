package com.pixeldani.vanity;

import com.hypixel.hytale.logger.HytaleLogger;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages vanity armor slots for all players.
 * Stores which cosmetic items should visually override equipped armor.
 */
public class VanityManager {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    // Map of player UUID to their vanity loadout
    private final Map<UUID, VanityLoadout> playerVanity = new ConcurrentHashMap<>();

    public VanityManager() {
        LOGGER.atInfo().log("VanityManager initialized");
    }

    /**
     * Gets or creates a vanity loadout for a player.
     */
    public VanityLoadout getLoadout(UUID playerId) {
        return playerVanity.computeIfAbsent(playerId, id -> new VanityLoadout());
    }

    /**
     * Sets a vanity item for a specific slot.
     * @param playerId The player's UUID
     * @param slot The vanity slot to set
     * @param itemId The item identifier to use as vanity (null to clear)
     */
    public void setVanityItem(UUID playerId, VanitySlot slot, String itemId) {
        VanityLoadout loadout = getLoadout(playerId);
        loadout.setItem(slot, itemId);
        LOGGER.atInfo().log("Set vanity " + slot.getDisplayName() + " for player " + playerId + " to: " + itemId);
    }

    /**
     * Gets the vanity item for a specific slot.
     * @param playerId The player's UUID
     * @param slot The vanity slot to check
     * @return The item identifier, or null if no vanity is set
     */
    public String getVanityItem(UUID playerId, VanitySlot slot) {
        VanityLoadout loadout = playerVanity.get(playerId);
        if (loadout == null) {
            return null;
        }
        return loadout.getItem(slot);
    }

    /**
     * Clears all vanity items for a player.
     */
    public void clearVanity(UUID playerId) {
        playerVanity.remove(playerId);
        LOGGER.atInfo().log("Cleared all vanity items for player " + playerId);
    }

    /**
     * Clears a specific vanity slot for a player.
     */
    public void clearVanitySlot(UUID playerId, VanitySlot slot) {
        VanityLoadout loadout = playerVanity.get(playerId);
        if (loadout != null) {
            loadout.setItem(slot, null);
            LOGGER.atInfo().log("Cleared vanity " + slot.getDisplayName() + " for player " + playerId);
        }
    }

    /**
     * Alias for clearVanitySlot.
     */
    public void clearVanityItem(UUID playerId, VanitySlot slot) {
        clearVanitySlot(playerId, slot);
    }

    /**
     * Checks if a player has any vanity items equipped.
     */
    public boolean hasAnyVanity(UUID playerId) {
        VanityLoadout loadout = playerVanity.get(playerId);
        return loadout != null && loadout.hasAnyItems();
    }

    /**
     * Represents a player's complete vanity loadout.
     */
    public static class VanityLoadout {
        private final Map<VanitySlot, String> items = new EnumMap<>(VanitySlot.class);

        public void setItem(VanitySlot slot, String itemId) {
            if (itemId == null) {
                items.remove(slot);
            } else {
                items.put(slot, itemId);
            }
        }

        public String getItem(VanitySlot slot) {
            return items.get(slot);
        }

        public boolean hasAnyItems() {
            return !items.isEmpty();
        }

        public Map<VanitySlot, String> getAllItems() {
            return new EnumMap<>(items);
        }
    }
}
