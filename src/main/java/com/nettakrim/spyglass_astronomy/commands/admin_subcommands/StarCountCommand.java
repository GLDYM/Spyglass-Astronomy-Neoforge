package com.nettakrim.spyglass_astronomy.commands.admin_subcommands;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.nettakrim.spyglass_astronomy.Constellation;
import com.nettakrim.spyglass_astronomy.SpaceDataManager;
import com.nettakrim.spyglass_astronomy.SpyglassAstronomyClient;
import com.nettakrim.spyglass_astronomy.StarLine;
import com.nettakrim.spyglass_astronomy.sync.SyncClient;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;

import java.util.ArrayList;

public class StarCountCommand {
    public static LiteralCommandNode<CommandSourceStack> getCommandNode() {
        LiteralCommandNode<CommandSourceStack> starCountNode = Commands
            .literal("starcount")
            .build();

        LiteralCommandNode<CommandSourceStack> queryNode = Commands
            .literal("query")
            .executes(StarCountCommand::queryStarCount)
            .build();

        LiteralCommandNode<CommandSourceStack> resetNode = Commands
            .literal("reset")
            .executes(StarCountCommand::resetStarCount)
            .build();

        LiteralCommandNode<CommandSourceStack> setNode = Commands
            .literal("set")
            .then(
                Commands.argument("amount", IntegerArgumentType.integer(0,4095))
                    .executes(StarCountCommand::setStarCount)
            )
            .build();

        starCountNode.addChild(queryNode);
        starCountNode.addChild(resetNode);
        starCountNode.addChild(setNode);
        return starCountNode;
    }

    public static final ArrayList<Constellation> invalidatedConstellations = new ArrayList<>();

    private static int setStarCount(CommandContext<CommandSourceStack> context) {
        if (!SyncClient.checkCommand(true)) {
            return 0;
        }
        return setStarCount(IntegerArgumentType.getInteger(context, "amount"));
    }

    private static int resetStarCount(CommandContext<CommandSourceStack> context) {
        if (!SyncClient.checkCommand(true)) {
            return 0;
        }
        return setStarCount(1024);
    }

    private static int setStarCount(int amount) {
        boolean reducedStars = amount < SpyglassAstronomyClient.getStarCount();
        SpyglassAstronomyClient.say("commands.admin.starcount.set", Integer.toString(amount), Integer.toString(SpyglassAstronomyClient.getStarCount()));
        SpyglassAstronomyClient.setStarCount(amount);
        SpyglassAstronomyClient.generateStars(null, true, false);

        if (reducedStars) {
            ArrayList<Constellation> validConstellations = new ArrayList<>(SpyglassAstronomyClient.constellations.size());
            for (Constellation constellation : SpyglassAstronomyClient.constellations) {
                boolean valid = true;
                for (StarLine line : constellation.getLines()) {
                    int star = line.getOtherStar(-1);
                    int max = Math.max(line.getOtherStar(star), star);
                    if (max >= amount) {
                        invalidatedConstellations.add(constellation);
                        valid = false;
                        break;
                    }
                }
                if (valid) {
                    validConstellations.add(constellation);
                }
            }
            int difference = SpyglassAstronomyClient.constellations.size()-validConstellations.size();
            if (difference != 0) {
                SpyglassAstronomyClient.say("commands.admin.starcount.set.invalidate", difference);
            }
            SpyglassAstronomyClient.constellations.clear();
            for (Constellation constellation : validConstellations) {
                ConstellationsCommand.addConstellation(constellation, false, false);
            }
            SpyglassAstronomyClient.spaceRenderingManager.scheduleConstellationsUpdate();
        } else {
            ArrayList<Constellation> validConstellations = new ArrayList<>(invalidatedConstellations.size());
            for (Constellation constellation : invalidatedConstellations) {
                boolean valid = true;
                for (StarLine line : constellation.getLines()) {
                    int star = line.getOtherStar(-1);
                    int max = Math.max(line.getOtherStar(star), star);
                    if (max >= amount) {
                        valid = false;
                        break;
                    }
                }
                if (valid) {
                    validConstellations.add(constellation);
                }
            }
            if (validConstellations.size() != 0) {
                int validated = 0;
                for (Constellation constellation : validConstellations) {
                    if (ConstellationsCommand.addConstellation(constellation, false, false) == 1) {
                        invalidatedConstellations.remove(constellation);
                        validated++;
                    }
                }
                if (validated > 0) {
                    SpyglassAstronomyClient.say("commands.admin.starcount.set.validate", validated);
                    SpyglassAstronomyClient.spaceRenderingManager.scheduleConstellationsUpdate();
                }
            }
        }

        SpaceDataManager.makeChange();
        return 1;
    }

    private static int queryStarCount(CommandContext<CommandSourceStack> context) {
        if (!SyncClient.checkCommand(true)) {
            return 0;
        }
        SpyglassAstronomyClient.say("commands.admin.starcount.query", Integer.toString(SpyglassAstronomyClient.getStarCount()));
        return 1;
    }
}
