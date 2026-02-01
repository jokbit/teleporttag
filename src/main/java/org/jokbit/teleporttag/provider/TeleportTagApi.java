package org.jokbit.teleporttag.provider;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jokbit.teleporttag.helper.TeleportHelper;
import org.slf4j.Logger;

public class TeleportTagApi {

    private static final Logger LOGGER = LogUtils.getLogger();

    public static boolean teleportPlayerToNetherOrBack(ServerPlayer player){
        return TeleportHelper.teleportPlayerToNetherOrBack(player);
    }

    public static boolean teleportPlayerToTheEnd(ServerPlayer player) {
        return TeleportHelper.teleportPlayerToTheEnd(player);
    }

    public static boolean backhaul(ServerPlayer player) {
        return TeleportHelper.backhaul(player);
    }

    public static boolean teleportPlayerToDeathLocation(ServerPlayer player) {
        return TeleportHelper.teleportPlayerToDeathLocation(player);
    }

    public static boolean teleportPlayerToOtherPlayer(ServerPlayer player, ServerPlayer otherPlayer) {
        return TeleportHelper.teleportPlayerToOtherPlayer(player, otherPlayer);
    }

    public static boolean teleportPlayerToPos(ServerPlayer player, String dimensionName, int x, int y, int z) {
        ResourceKey<Level> levelResourceKey = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(dimensionName));
        ServerLevel targetLevel = player.server.getLevel(levelResourceKey);
        if (targetLevel == null) {
            LOGGER.warn("dimension: {} is not found", dimensionName);
            return false;
        }
        return TeleportHelper.teleportPlayerToPosition(
                player, targetLevel, new BlockPos(x, y, z),
                0.0f, 0.0f
        );
    }
}
