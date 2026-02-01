// BindTagPacket.java
package org.jokbit.teleporttag.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import org.jokbit.teleporttag.TeleportTag;
import org.jokbit.teleporttag.helper.I18n;

import java.util.function.Supplier;

import static org.jokbit.teleporttag.helper.I18n.t;

public class BindTagPacket {
    private final InteractionHand hand;
    private final String tagName;

    // 用于创建的构造函数（客户端使用）
    public BindTagPacket(InteractionHand hand, String tagName) {
        this.hand = hand;
        this.tagName = tagName != null ? tagName : t(I18n.TELEPORT_POINT);
    }

    // 用于解码的构造函数（服务器端使用） - 必须要有这个！
    public BindTagPacket(FriendlyByteBuf buf) {
        this.hand = buf.readBoolean() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        this.tagName = buf.readUtf(50); // 限制最大长度防止恶意数据
    }

    // 编码方法
    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(this.hand == InteractionHand.MAIN_HAND);
        buf.writeUtf(this.tagName, 50);
    }

    // 处理方法（在服务器端线程执行）
    public void handle(Supplier<NetworkEvent.Context> context) {
        // 切换到服务器线程执行
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null) {
                return;
            }

            // 获取玩家手中的空白标签
            ItemStack stack = player.getItemInHand(this.hand);

            // 验证物品
            if (stack.isEmpty() || stack.getItem() != TeleportTag.BLANK_TAG.get()) {
                player.displayClientMessage(
                        net.minecraft.network.chat.Component.literal("§c"+t(I18n.PLS_BLANK_IN_HAND)+"！"),
                        true
                );
                return;
            }

            // 验证名称
            if (this.tagName.trim().isEmpty()) {
                player.displayClientMessage(
                        net.minecraft.network.chat.Component.literal("§c"+t(I18n.TAG_NAME_CAN_NOT_BE_BLANK)+"！"),
                        true
                );
                return;
            }

            if (this.tagName.length() > 20) {
                player.displayClientMessage(
                        net.minecraft.network.chat.Component.literal("§c"+t(I18n.MAX_20_CHAR_NAME)+"！"),
                        true
                );
                return;
            }

            // 消耗空白标签
            stack.shrink(1);

            // 创建绑定标签
            createBoundTag(player, this.tagName);

            // 发送确认消息
            player.displayClientMessage(
                    net.minecraft.network.chat.Component.literal("§a"+t(I18n.BINDING_SUCC)+": §e" + this.tagName),
                    false
            );
        });

        context.get().setPacketHandled(true);
    }

    private void createBoundTag(ServerPlayer player, String tagName) {
        try {
            // 创建绑定标签物品
            ItemStack boundTag = new ItemStack(TeleportTag.BOUND_TAG.get(), 1);

            // 创建或获取NBT标签
            var tag = boundTag.getOrCreateTag();

            // 保存位置信息
            tag.putInt("PosX", player.getBlockX());
            tag.putInt("PosY", player.getBlockY());
            tag.putInt("PosZ", player.getBlockZ());

            // 保存维度信息
            tag.putString("Dimension", player.level().dimension().location().toString());

            // 保存旋转信息（可选）
            tag.putFloat("Yaw", player.getYRot());
            tag.putFloat("Pitch", player.getXRot());

            // 保存绑定信息
            tag.putLong("BindTime", System.currentTimeMillis());
            tag.putString("BoundTo", player.getStringUUID());
            tag.putString("BoundName", player.getName().getString());
            tag.putString("TagName", tagName);

            // 设置物品的自定义显示名称
            boundTag.setHoverName(
                    net.minecraft.network.chat.Component.literal("§b" + tagName)
            );

            // 添加到玩家背包
            if (!player.getInventory().add(boundTag)) {
                // 背包满了，丢在玩家脚下
                player.drop(boundTag, false);
            }

            // 播放音效
            player.playSound(
                    net.minecraft.sounds.SoundEvents.ENCHANTMENT_TABLE_USE,
                    0.7F, 1.0F
            );

        } catch (Exception e) {
            e.printStackTrace();

            player.displayClientMessage(
                    net.minecraft.network.chat.Component.literal("§c"+t(I18n.BINDING_ERR)+"！"),
                    true
            );
        }
    }
}