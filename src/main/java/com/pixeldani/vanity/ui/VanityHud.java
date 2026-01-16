package com.pixeldani.vanity.ui;

import com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.pixeldani.vanity.VanityManager;

import javax.annotation.Nonnull;

/**
 * Simple HUD overlay for vanity preview.
 */
public class VanityHud extends CustomUIHud {

    private final VanityManager vanityManager;

    public VanityHud(@Nonnull PlayerRef playerRef, VanityManager vanityManager) {
        super(playerRef);
        this.vanityManager = vanityManager;
    }

    @Override
    protected void build(@Nonnull UICommandBuilder builder) {
        // Just the filename - Hytale looks in Common/UI/Custom/ automatically
        builder.append("VanityHud.ui");
    }

    public void refresh() {
        update(false, new UICommandBuilder());
    }
}
