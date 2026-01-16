package com.pixeldani.vanity;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.ComponentUpdate;
import com.hypixel.hytale.protocol.EntityUpdate;
import com.hypixel.hytale.protocol.Equipment;
import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.packets.entities.EntityUpdates;
import com.hypixel.hytale.server.core.receiver.IPacketReceiver;

import java.util.UUID;

/**
 * Packet receiver wrapper that intercepts equipment updates and replaces
 * armor visuals with vanity items.
 */
public class VanityPacketReceiver implements IPacketReceiver {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final IPacketReceiver delegate;
    private final UUID playerUuid;
    private final int selfNetworkId;
    private final VanityManager vanityManager;

    public VanityPacketReceiver(IPacketReceiver delegate, UUID playerUuid, int selfNetworkId, VanityManager vanityManager) {
        this.delegate = delegate;
        this.playerUuid = playerUuid;
        this.selfNetworkId = selfNetworkId;
        this.vanityManager = vanityManager;
    }

    @Override
    public void write(Packet packet) {
        delegate.write(maybeModify(packet));
    }

    @Override
    public void writeNoCache(Packet packet) {
        delegate.writeNoCache(maybeModify(packet));
    }

    private Packet maybeModify(Packet packet) {
        // Only process if player has vanity items
        if (!vanityManager.hasAnyVanity(playerUuid)) {
            return packet;
        }

        // Only intercept EntityUpdates packets
        if (!(packet instanceof EntityUpdates updates)) {
            return packet;
        }

        EntityUpdate[] entityUpdates = updates.updates;
        if (entityUpdates == null || entityUpdates.length == 0) {
            return packet;
        }

        EntityUpdate[] modifiedUpdates = null;

        for (int i = 0; i < entityUpdates.length; i++) {
            EntityUpdate entityUpdate = entityUpdates[i];

            // Only modify updates for our own entity
            if (entityUpdate.networkId != selfNetworkId) {
                continue;
            }

            ComponentUpdate[] componentUpdates = entityUpdate.updates;
            if (componentUpdates == null) {
                continue;
            }

            for (int j = 0; j < componentUpdates.length; j++) {
                ComponentUpdate component = componentUpdates[j];

                // Look for Equipment component updates
                if (component.equipment == null) {
                    continue;
                }

                // Apply vanity overrides
                Equipment modifiedEquipment = applyVanityOverrides(component.equipment);
                if (modifiedEquipment == component.equipment) {
                    continue; // No changes needed
                }

                // Lazy clone the arrays
                if (modifiedUpdates == null) {
                    modifiedUpdates = entityUpdates.clone();
                }

                // Clone the entity update if not already
                if (modifiedUpdates[i] == entityUpdates[i]) {
                    modifiedUpdates[i] = new EntityUpdate(entityUpdate);
                }

                // Clone the component updates array if not already
                if (modifiedUpdates[i].updates == componentUpdates) {
                    modifiedUpdates[i].updates = componentUpdates.clone();
                }

                // Clone the component and replace equipment
                ComponentUpdate modifiedComponent = new ComponentUpdate(component);
                modifiedComponent.equipment = modifiedEquipment;
                modifiedUpdates[i].updates[j] = modifiedComponent;
            }
        }

        if (modifiedUpdates != null) {
            EntityUpdates modifiedPacket = new EntityUpdates(updates);
            modifiedPacket.updates = modifiedUpdates;
            return modifiedPacket;
        }

        return packet;
    }

    private Equipment applyVanityOverrides(Equipment equipment) {
        VanityManager.VanityLoadout loadout = vanityManager.getLoadout(playerUuid);
        if (!loadout.hasAnyItems()) {
            return equipment;
        }

        String[] originalArmorIds = equipment.armorIds;
        if (originalArmorIds == null || originalArmorIds.length < 4) {
            return equipment;
        }

        String[] modifiedArmorIds = null;

        // Check each vanity slot
        for (VanitySlot slot : VanitySlot.values()) {
            String vanityItem = loadout.getItem(slot);
            if (vanityItem == null) {
                continue;
            }

            int index = slot.getSlotIndex();
            if (index >= originalArmorIds.length) {
                continue;
            }

            // Lazy clone
            if (modifiedArmorIds == null) {
                modifiedArmorIds = originalArmorIds.clone();
            }

            modifiedArmorIds[index] = vanityItem;
        }

        if (modifiedArmorIds != null) {
            Equipment modified = new Equipment(equipment);
            modified.armorIds = modifiedArmorIds;
            return modified;
        }

        return equipment;
    }
}
