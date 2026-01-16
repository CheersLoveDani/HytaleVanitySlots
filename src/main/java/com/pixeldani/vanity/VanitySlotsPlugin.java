package com.pixeldani.vanity;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.packets.interface_.Page;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.hud.HudManager;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.modules.entity.tracker.EntityTrackerSystems.EntityViewer;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.pixeldani.vanity.ui.VanityHud;
import com.pixeldani.vanity.ui.VanityPage;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * VanitySlots - Adds Terraria-style vanity armor slots.
 * Players can equip cosmetic armor that visually overrides their equipped armor
 * without affecting stats.
 */
public class VanitySlotsPlugin extends JavaPlugin {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    private static VanitySlotsPlugin instance;

    private VanityManager vanityManager;

    // Track packet receivers and HUDs per player
    private final Map<UUID, VanityPacketReceiver> packetReceivers = new ConcurrentHashMap<>();
    private final Map<UUID, VanityHud> playerHuds = new ConcurrentHashMap<>();
    private final Map<UUID, Player> playerCache = new ConcurrentHashMap<>();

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

                UUID uuid = player.getPlayerRef().getUuid();

                // Create and wrap the packet receiver
                VanityPacketReceiver vanityReceiver = new VanityPacketReceiver(
                        viewer.packetReceiver,
                        uuid,
                        player.getNetworkId(),
                        vanityManager
                );

                // Set up page change callback for HUD management
                vanityReceiver.setPageChangeCallback(page -> handlePageChange(uuid, page));

                viewer.packetReceiver = vanityReceiver;

                // Store references
                packetReceivers.put(uuid, vanityReceiver);
                playerCache.put(uuid, player);

                LOGGER.atInfo().log("Wrapped packet receiver for player: " + player.getPlayerRef().getUsername());
            } catch (Exception e) {
                LOGGER.atWarning().log("Failed to wrap packet receiver: " + e.getMessage());
            }
        });
    }

    /**
     * Handles page changes to show/hide the vanity HUD.
     */
    private void handlePageChange(UUID uuid, Page page) {
        Player player = playerCache.get(uuid);
        if (player == null) {
            return;
        }

        var world = player.getWorld();
        if (world == null) {
            return;
        }

        // Check if player reference is still valid
        var playerRef = player.getPlayerRef();
        if (playerRef == null) {
            return;
        }

        try {
            world.execute(() -> {
                try {
                    HudManager hudManager = player.getHudManager();
                    if (hudManager == null) {
                        return;
                    }

                    var ref = player.getPlayerRef();
                    if (ref == null) {
                        return;
                    }

                    if (page == Page.Inventory) {
                        // Inventory opened - show vanity HUD
                        VanityHud hud = new VanityHud(ref, vanityManager);
                        playerHuds.put(uuid, hud);
                        hudManager.setCustomHud(ref, hud);
                        LOGGER.atInfo().log("Showing vanity HUD for player");
                    } else {
                        // Inventory closed - hide vanity HUD
                        VanityHud hud = playerHuds.remove(uuid);
                        if (hud != null) {
                            hudManager.setCustomHud(ref, null);
                            LOGGER.atInfo().log("Hiding vanity HUD for player");
                        }
                    }
                } catch (Exception e) {
                    LOGGER.atWarning().log("Failed to update HUD: " + e.getMessage());
                }
            });
        } catch (Exception e) {
            // Handle case where world.execute fails (e.g., world unloaded)
            LOGGER.atWarning().log("Failed to schedule HUD update: " + e.getMessage());
        }
    }

    /**
     * Opens the vanity management page for a player.
     */
    public static void openVanityPage(Player player) {
        if (player == null || instance == null) {
            return;
        }

        var world = player.getWorld();
        if (world == null) {
            return;
        }

        var playerRef = player.getPlayerRef();
        if (playerRef == null) {
            return;
        }

        try {
            world.execute(() -> {
                try {
                    var store = world.getEntityStore().getStore();
                    var ref = player.getReference();
                    var pRef = player.getPlayerRef();
                    if (ref == null || pRef == null) {
                        return;
                    }

                    VanityPage page = new VanityPage(
                            pRef,
                            player,
                            instance.vanityManager
                    );

                    player.getPageManager().openCustomPage(ref, store, page);
                    LOGGER.atInfo().log("Opened vanity page for player: " + pRef.getUsername());
                } catch (Exception e) {
                    LOGGER.atWarning().log("Failed to open vanity page: " + e.getMessage());
                }
            });
        } catch (Exception e) {
            LOGGER.atWarning().log("Failed to schedule vanity page open: " + e.getMessage());
        }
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

    /**
     * Refreshes the vanity HUD for a player if it's currently visible.
     */
    public static void refreshPlayerHud(UUID uuid) {
        if (instance == null) {
            return;
        }

        VanityHud hud = instance.playerHuds.get(uuid);
        if (hud != null) {
            hud.refresh();
        }
    }

    public static VanitySlotsPlugin getInstance() {
        return instance;
    }

    public VanityManager getVanityManager() {
        return vanityManager;
    }
}
