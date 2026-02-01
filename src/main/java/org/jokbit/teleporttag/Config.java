package org.jokbit.teleporttag;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;

// An example config class. This is not required, but it's a good idea to have one to keep your config organized.
// Demonstrates how to use Forge's config APIs
@Mod.EventBusSubscriber(modid = TeleportTag.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class Config
{
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue TELEPORT_TAG_ENABLE = BUILDER
            .comment("teleport tag enable")
            .define("teleportTagEnable", true);

    public static final ForgeConfigSpec.BooleanValue BACKHAUL_TAG_ENABLE = BUILDER
            .comment("backhaul tag enable")
            .define("backhaulTagEnable", true);

    public static final ForgeConfigSpec.BooleanValue NETHER_TAG_ENABLE = BUILDER
            .comment("nether tag enable")
            .define("netherTagEnable", true);

    public static final ForgeConfigSpec.BooleanValue END_TAG_ENABLE = BUILDER
            .comment("end tag enable")
            .define("endTagEnable", true);

    public static final ForgeConfigSpec.BooleanValue THE_DEAD_TAG_ENABLE = BUILDER
            .comment("the dead tag enable")
            .define("theDeadTagEnable", true);

    public static final ForgeConfigSpec.BooleanValue PLAYER_TAG_ENABLE = BUILDER
            .comment("player tag enable")
            .define("playerTagEnable", true);

    public static final ForgeConfigSpec.BooleanValue TELEPORT_TAG_ALLOW_ACROSS_DIMENSION = BUILDER
            .comment("teleport tag allow across dimension")
            .define("teleportTagAllowAcrossDimension", false);

    public static final ForgeConfigSpec.BooleanValue THE_DEAD_TAG_ALLOW_ACROSS_DIMENSION = BUILDER
            .comment("the dead tag allow across dimension")
            .define("theDeadTagAllowAcrossDimension", false);

    public static final ForgeConfigSpec.BooleanValue PLAYER_TAG_ALLOW_ACROSS_DIMENSION = BUILDER
            .comment("player tag allow across dimension")
            .define("playerTagAllowAcrossDimension", false);

    static final ForgeConfigSpec SPEC = BUILDER.build();

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event)
    {

    }
}
