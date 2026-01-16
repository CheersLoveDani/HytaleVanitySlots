package com.pixeldani.vanity;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.modules.entity.tracker.EntityTrackerSystems.EntityViewer;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;

import javax.annotation.Nonnull;

/**
 * VanitySlots - Adds Terraria-style vanity armor slots.
 * Players can equip cosmetic armor that visually overrides their equipped armor
 * without affecting stats.
 */
public class VanitySlotsPlugin extends JavaPlugin {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static VanitySlotsPlugin instance;

    private VanityManager vanityManager;

    public VanitySlotsPlugin(@Nonnull JavaPluginInit init) {
        super(init);
        instance = this;
        LOGGER.atInfo().log("VanitySlots v" + this.getManifest().getVersion().toString() + " loading...");
    }

    @Override
    protected void setup() {
        LOGGER.atInfo().log("Setting up VanitySlots...");

        // Initialize the vanity manager
        this.vanityManager = new VanityManager();

        // Register commands
        this.getCommandRegistry().registerCommand(new VanityCommand(this.vanityManager));

        // Register event to wrap packet receiver on player ready
        this.getEventRegistry().registerGlobal(PlayerReadyEvent.class, this::onPlayerReady);

        LOGGER.atInfo().log("VanitySlots setup complete!");
    }

    /**
     * Called when a player is ready (spawned in world).
     * Wraps their packet receiver to intercept equipment updates.
     */
    private void onPlayerReady(PlayerReadyEvent event) {
        Player player = event.getPlayer();
        var world = player.getWorld();
        if (world == null) {
            return;
        }

        world.execute(() -> {
            try {
                var store = world.getEntityStore().getStore();
                var ref = player.getReference();
                if (ref == null) {
                    return;
                }

                EntityViewer viewer = store.getComponent(ref, EntityViewer.getComponentType());
                if (viewer == null || viewer.packetReceiver == null) {
                    return;
                }

                // Don't double-wrap
                if (viewer.packetReceiver instanceof VanityPacketReceiver) {
                    return;
                }

                // Wrap the packet receiver
                viewer.packetReceiver = new VanityPacketReceiver(
                        viewer.packetReceiver,
                        player.getPlayerRef().getUuid(),
                        player.getNetworkId(),
                        vanityManager
                );

                LOGGER.atInfo().log("Wrapped packet receiver for player: " + player.getPlayerRef().getUsername());
            } catch (Exception e) {
                LOGGER.atWarning().log("Failed to wrap packet receiver: " + e.getMessage());
            }
        });
    }

    /**
     * Invalidates a player's equipment network state, causing the server
     * to resend equipment data (with vanity overrides applied).
     */
    public static void invalidatePlayerEquipment(Player player) {
        if (player == null) {
            return;
        }

        var world = player.getWorld();
        if (world == null) {
            return;
        }

        world.execute(() -> {
            try {
                player.invalidateEquipmentNetwork();
            } catch (Exception e) {
                LOGGER.atWarning().log("Failed to invalidate equipment: " + e.getMessage());
            }
        });
    }

    public static VanitySlotsPlugin getInstance() {
        return instance;
    }

    public VanityManager getVanityManager() {
        return vanityManager;
    }
}
