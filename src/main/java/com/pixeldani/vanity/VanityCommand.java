package com.pixeldani.vanity;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.OptionalArg;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractCommandCollection;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.Map;

/**
 * Command collection for managing vanity armor slots.
 * Usage:
 *   /vanity open - Open the vanity management UI
 *   /vanity set <slot> <item> - Set a vanity item for a slot
 *   /vanity clear [slot] - Clear a specific slot or all slots
 *   /vanity show - Show current vanity loadout
 */
public class VanityCommand extends AbstractCommandCollection {

    public VanityCommand(VanityManager vanityManager) {
        super("vanity", "Manage your vanity armor slots");

        addSubCommand(new OpenSubcommand());
        addSubCommand(new SetSubcommand(vanityManager));
        addSubCommand(new ClearSubcommand(vanityManager));
        addSubCommand(new ShowSubcommand(vanityManager));
    }

    /**
     * Subcommand: /vanity open - Opens the vanity management page
     */
    static class OpenSubcommand extends AbstractPlayerCommand {
        public OpenSubcommand() {
            super("open", "Open the vanity management UI");
        }

        @Override
        protected void execute(@Nonnull CommandContext context,
                               @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref,
                               @Nonnull PlayerRef playerRef,
                               @Nonnull World world) {
            Player player = store.getComponent(ref, Player.getComponentType());
            if (player != null) {
                VanitySlotsPlugin.openVanityPage(player);
            }
        }
    }

    /**
     * Subcommand: /vanity set <slot> <item>
     */
    static class SetSubcommand extends AbstractPlayerCommand {
        private final VanityManager vanityManager;
        private final RequiredArg<String> slotArg;
        private final RequiredArg<String> itemArg;

        public SetSubcommand(VanityManager vanityManager) {
            super("set", "Set a vanity item for a slot");
            this.vanityManager = vanityManager;

            slotArg = withRequiredArg("slot", "Armor slot (helm, cuirass, gauntlet, greaves)", ArgTypes.STRING);
            itemArg = withRequiredArg("item", "Item identifier to use as vanity", ArgTypes.STRING);
        }

        @Override
        protected void execute(@Nonnull CommandContext context,
                               @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref,
                               @Nonnull PlayerRef playerRef,
                               @Nonnull World world) {
            String slotName = slotArg.get(context);
            String itemId = itemArg.get(context);

            VanitySlot slot = VanitySlot.fromId(slotName);
            if (slot == null) {
                playerRef.sendMessage(Message.raw("Invalid slot: " + slotName));
                playerRef.sendMessage(Message.raw("Valid slots: helm, cuirass, gauntlet, greaves"));
                return;
            }

            // Validate the item exists and is armor
            ItemValidator.ValidationResult result = ItemValidator.validateForSlot(itemId, slot);
            if (!result.valid()) {
                playerRef.sendMessage(Message.raw("Error: " + result.message()));
                return;
            }

            vanityManager.setVanityItem(playerRef.getUuid(), slot, itemId);
            playerRef.sendMessage(Message.raw("Set vanity " + slot.getDisplayName() + " to: " + itemId));

            // Invalidate equipment to apply changes immediately
            Player player = store.getComponent(ref, Player.getComponentType());
            if (player != null) {
                VanitySlotsPlugin.invalidatePlayerEquipment(player);
            }
        }
    }

    /**
     * Subcommand: /vanity clear [slot]
     */
    static class ClearSubcommand extends AbstractPlayerCommand {
        private final VanityManager vanityManager;
        private final OptionalArg<String> slotArg;

        public ClearSubcommand(VanityManager vanityManager) {
            super("clear", "Clear vanity items");
            this.vanityManager = vanityManager;

            slotArg = withOptionalArg("slot", "Specific slot to clear (or omit for all)", ArgTypes.STRING);
        }

        @Override
        protected void execute(@Nonnull CommandContext context,
                               @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref,
                               @Nonnull PlayerRef playerRef,
                               @Nonnull World world) {
            if (!slotArg.provided(context)) {
                vanityManager.clearVanity(playerRef.getUuid());
                playerRef.sendMessage(Message.raw("Cleared all vanity items."));
            } else {
                String slotName = slotArg.get(context);
                VanitySlot slot = VanitySlot.fromId(slotName);
                if (slot == null) {
                    playerRef.sendMessage(Message.raw("Invalid slot: " + slotName));
                    playerRef.sendMessage(Message.raw("Valid slots: helm, cuirass, gauntlet, greaves"));
                    return;
                }

                vanityManager.clearVanitySlot(playerRef.getUuid(), slot);
                playerRef.sendMessage(Message.raw("Cleared vanity " + slot.getDisplayName() + "."));
            }

            // Invalidate equipment to apply changes immediately
            Player player = store.getComponent(ref, Player.getComponentType());
            if (player != null) {
                VanitySlotsPlugin.invalidatePlayerEquipment(player);
            }
        }
    }

    /**
     * Subcommand: /vanity show
     */
    static class ShowSubcommand extends AbstractPlayerCommand {
        private final VanityManager vanityManager;

        public ShowSubcommand(VanityManager vanityManager) {
            super("show", "Show your current vanity loadout");
            this.vanityManager = vanityManager;
        }

        @Override
        protected void execute(@Nonnull CommandContext context,
                               @Nonnull Store<EntityStore> store,
                               @Nonnull Ref<EntityStore> ref,
                               @Nonnull PlayerRef playerRef,
                               @Nonnull World world) {
            playerRef.sendMessage(Message.raw("=== Your Vanity Loadout ==="));

            VanityManager.VanityLoadout loadout = vanityManager.getLoadout(playerRef.getUuid());
            Map<VanitySlot, String> items = loadout.getAllItems();

            if (items.isEmpty()) {
                playerRef.sendMessage(Message.raw("No vanity items equipped."));
            } else {
                for (VanitySlot slot : VanitySlot.values()) {
                    String item = items.get(slot);
                    String status = item != null ? item : "(empty)";
                    playerRef.sendMessage(Message.raw(slot.getDisplayName() + ": " + status));
                }
            }
        }
    }
}
