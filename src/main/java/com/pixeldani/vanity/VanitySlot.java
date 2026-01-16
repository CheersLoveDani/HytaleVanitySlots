package com.pixeldani.vanity;

/**
 * Represents the different vanity armor slots available.
 * Uses Hytale's armor slot naming convention.
 */
public enum VanitySlot {
    HELM("helm", "Helm", 0),
    CUIRASS("cuirass", "Cuirass", 1),
    GAUNTLET("gauntlet", "Gauntlet", 2),
    GREAVES("greaves", "Greaves", 3);

    private final String id;
    private final String displayName;
    private final int slotIndex;

    VanitySlot(String id, String displayName, int slotIndex) {
        this.id = id;
        this.displayName = displayName;
        this.slotIndex = slotIndex;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getSlotIndex() {
        return slotIndex;
    }

    public static VanitySlot fromId(String id) {
        for (VanitySlot slot : values()) {
            if (slot.id.equalsIgnoreCase(id)) {
                return slot;
            }
        }
        return null;
    }

    public static VanitySlot fromIndex(int index) {
        for (VanitySlot slot : values()) {
            if (slot.slotIndex == index) {
                return slot;
            }
        }
        return null;
    }

    public static VanitySlot fromName(String name) {
        if (name == null) return null;
        try {
            return valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
