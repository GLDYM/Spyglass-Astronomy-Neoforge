package com.nettakrim.spyglass_astronomy.commands.admin_subcommands;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.nettakrim.spyglass_astronomy.SpaceDataManager;
import com.nettakrim.spyglass_astronomy.SpyglassAstronomyClient;
import com.nettakrim.spyglass_astronomy.sync.SyncClient;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;

public class ChangesCommand {
    public static LiteralCommandNode<CommandSourceStack> getCommandNode() {
        LiteralCommandNode<CommandSourceStack> changesNode = Commands
            .literal("changes")
            .build();

        LiteralCommandNode<CommandSourceStack> discardNode = Commands
            .literal("discard")
            .executes(ChangesCommand::discardUnsavedChanges)
            .build();

        LiteralCommandNode<CommandSourceStack> saveNode = Commands
            .literal("save")
            .executes(ChangesCommand::saveChanges)
            .build();

        LiteralCommandNode<CommandSourceStack> queryNode = Commands
            .literal("query")
            .executes(ChangesCommand::queryChanges)
            .build();

        changesNode.addChild(discardNode);
        changesNode.addChild(saveNode);
        changesNode.addChild(queryNode);
        return changesNode;
    }

    private static int saveChanges(CommandContext<CommandSourceStack> context) {
        if (!SyncClient.checkCommand(false)) {
            return 0;
        }
        int changes = SpaceDataManager.getChanges();
        if (changes != 0) {
            SpyglassAstronomyClient.say("commands.admin.changes.save", Integer.toString(changes));
        } else {
            SpyglassAstronomyClient.say("commands.admin.changes.save.none");
        }
        SpyglassAstronomyClient.saveSpace();
        return 1;
    }

    private static int discardUnsavedChanges(CommandContext<CommandSourceStack> context) {
        if (!SyncClient.checkCommand(false)) {
            return 0;
        }
        int changes = SpaceDataManager.getChanges();
        if (changes != 0) {
            SpyglassAstronomyClient.say("commands.admin.changes.discard", Integer.toString(changes));
        } else {
            SpyglassAstronomyClient.say("commands.admin.changes.discard.none");
        }
        SpyglassAstronomyClient.discardUnsavedChanges();
        return 1;
    }

    private static int queryChanges(CommandContext<CommandSourceStack> context) {
        if (!SyncClient.checkCommand(false)) {
            return 0;
        }
        SpyglassAstronomyClient.say("commands.admin.changes.query", Integer.toString(SpaceDataManager.getChanges()));
        return 1;
    }
}
