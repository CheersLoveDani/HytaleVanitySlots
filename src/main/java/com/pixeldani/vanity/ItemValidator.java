package com.pixeldani.vanity;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.asset.type.item.config.ItemArmor;

import javax.annotation.Nullable;

/**
 * Utility class for validating items for vanity slots.
 */
public class ItemValidator {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    /**
     * Result of item validation.
     */
    public record ValidationResult(boolean valid, String message, @Nullable Item item) {
        public static ValidationResult success(Item item) {
            return new ValidationResult(true, "Valid", item);
        }

        public static ValidationResult failure(String message) {
            return new ValidationResult(false, message, null);
        }
    }

    /**
     * Validates that an item exists and is armor suitable for the given slot.
     *
     * @param itemId The item identifier to validate
     * @param slot   The vanity slot to validate against
     * @return ValidationResult indicating success or failure with a message
     */
    public static ValidationResult validateForSlot(String itemId, VanitySlot slot) {
        // Try to get the item from the asset registry
        Item item = getItem(itemId);

        if (item == null) {
            return ValidationResult.failure("Item not found: " + itemId);
        }

        // Check if the item is armor
        ItemArmor armor = item.getArmor();
        if (armor == null) {
            return ValidationResult.failure("Item is not armor: " + itemId);
        }

        // TODO: Once we know the exact API, validate that the armor type matches the slot
        // For now, we accept any armor item and trust the user to pick the right type
        // In the future, we could check armor.getSlotType() or similar

        LOGGER.atInfo().log("Validated item " + itemId + " for slot " + slot.getDisplayName());
        return ValidationResult.success(item);
    }

    /**
     * Checks if an item exists in the game registry.
     *
     * @param itemId The item identifier
     * @return true if the item exists
     */
    public static boolean itemExists(String itemId) {
        return getItem(itemId) != null;
    }

    /**
     * Checks if an item is any type of armor.
     *
     * @param itemId The item identifier
     * @return true if the item is armor
     */
    public static boolean isArmor(String itemId) {
        Item item = getItem(itemId);
        return item != null && item.getArmor() != null;
    }

    /**
     * Validates that an item exists and is any type of armor.
     *
     * @param itemId The item identifier
     * @return ValidationResult indicating success or failure
     */
    public static ValidationResult validateArmorItem(String itemId) {
        Item item = getItem(itemId);

        if (item == null) {
            return ValidationResult.failure("Item not found: " + itemId);
        }

        ItemArmor armor = item.getArmor();
        if (armor == null) {
            return ValidationResult.failure("Item is not armor: " + itemId);
        }

        return ValidationResult.success(item);
    }

    /**
     * Gets an Item from the asset registry.
     *
     * @param itemId The item identifier
     * @return The Item, or null if not found
     */
    @Nullable
    public static Item getItem(String itemId) {
        try {
            return (Item) Item.getAssetMap().getAsset(itemId);
        } catch (Exception e) {
            LOGGER.atWarning().log("Failed to get item: " + itemId + " - " + e.getMessage());
            return null;
        }
    }
}
