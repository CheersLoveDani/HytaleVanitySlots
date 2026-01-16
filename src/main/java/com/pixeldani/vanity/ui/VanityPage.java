package com.pixeldani.vanity.ui;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.CustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.pixeldani.vanity.VanityManager;

import javax.annotation.Nonnull;

/**
 * Simple page for vanity management.
 */
public class VanityPage extends CustomUIPage {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final VanityManager vanityManager;
    private final Player player;

    public VanityPage(@Nonnull PlayerRef playerRef, Player player, VanityManager vanityManager) {
        super(playerRef, CustomPageLifetime.CanDismiss);
        this.player = player;
        this.vanityManager = vanityManager;
    }

    @Override
    public void build(Ref<EntityStore> ref, UICommandBuilder builder, UIEventBuilder events, Store<EntityStore> store) {
        // Just the filename - Hytale looks in Common/UI/Custom/ automatically
        builder.append("VanityPage.ui");
    }

    @Override
    public void handleDataEvent(Ref<EntityStore> ref, Store<EntityStore> store, String jsonData) {
        LOGGER.atInfo().log("VanityPage event: " + jsonData);
        sendUpdate();
    }
}
