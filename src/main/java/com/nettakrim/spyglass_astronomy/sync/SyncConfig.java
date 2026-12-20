package com.nettakrim.spyglass_astronomy.sync;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class SyncConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ALLOW_ADMIN_COMMANDS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("sync");
        ALLOW_ADMIN_COMMANDS = builder
            .comment(
                "When true, every player may use /sga:admin commands while the server is forcing sky sync.",
                "Players with permission level 2 or higher can always use them."
            )
            .define("allowAdminCommands", false);
        builder.pop();
        SPEC = builder.build();
    }

    private SyncConfig() {
    }

    public static boolean allowAdminCommands() {
        return ALLOW_ADMIN_COMMANDS.get();
    }
}
