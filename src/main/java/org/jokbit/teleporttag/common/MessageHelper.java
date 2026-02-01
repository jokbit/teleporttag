package org.jokbit.teleporttag.common;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jokbit.teleporttag.helper.I18n;

public class MessageHelper {
    public static void sendMessage(Entity entity, String message) {
        if (entity instanceof ServerPlayer serverPlayer) {
            serverPlayer.displayClientMessage(
                    Component.translatable(message),
                    false
            );
        }
    }
}
