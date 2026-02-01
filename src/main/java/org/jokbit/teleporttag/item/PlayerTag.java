package org.jokbit.teleporttag.item;

import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import org.jokbit.teleporttag.Config;
import org.jokbit.teleporttag.common.MessageHelper;
import org.jokbit.teleporttag.helper.I18n;
import org.jokbit.teleporttag.helper.TeleportHelper;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

import static org.jokbit.teleporttag.helper.I18n.t;
import static org.jokbit.teleporttag.helper.TeleportHelper.COOLDOWN_TICKS;
import static org.jokbit.teleporttag.helper.TeleportHelper.USE_DURATION;

public class PlayerTag extends Item {

    private static final Logger LOGGER = LogUtils.getLogger();


    public static final String CRAFTER_UUID = "CrafterUUID";

    public static final String CRAFTER_NAME = "CrafterName";

    public PlayerTag(Properties properties) {
        super(properties
            .stacksTo(TeleportHelper.MAX_TAG_STACK_SIZE)  // 绑定标签不可堆叠
            .rarity(Rarity.COMMON)
        );
    }

    @Override
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
        if (!level.isClientSide) {
            CompoundTag tag = stack.getOrCreateTag();
            tag.putUUID(CRAFTER_UUID, player.getUUID());
            tag.putString(CRAFTER_NAME, player.getName().getString());
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!Config.PLAYER_TAG_ENABLE.get()) {
            MessageHelper.sendMessage(player, I18n.THE_TAG_DISABLED);
            return InteractionResultHolder.fail(stack);
        }

        // 重要：检查是否在冷却中
        if (player.getCooldowns().isOnCooldown(this)) {
            // 客户端返回失败，但不要消耗物品
            return InteractionResultHolder.fail(stack);
        }

        // 重要：对于食物或可使用的物品，需要检查是否可以食用
        if (!player.canEat(false) && this.isEdible()) {
            return InteractionResultHolder.pass(stack);
        }

        player.startUsingItem(hand);
        
        return InteractionResultHolder.success(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, net.minecraft.world.entity.LivingEntity entity) {
        // 只在服务器端处理核心逻辑
        if (!level.isClientSide() && entity instanceof Player player) {
            ServerPlayer serverPlayer = (ServerPlayer) player;

            // 检查冷却（服务器端）
            if (player.getCooldowns().isOnCooldown(this)) {
                return stack;
            }

            CompoundTag tag = stack.getTag();

            if (tag == null || !tag.contains(CRAFTER_NAME) || !tag.contains(CRAFTER_UUID)) {
                MessageHelper.sendMessage(serverPlayer, I18n.CAN_NOT_FIND_PLAYER);
                return stack;
            }

            UUID playerUUID = tag.getUUID(CRAFTER_UUID);


            MinecraftServer server = level.getServer();

            if (server == null) {
                return stack;
            }
            ServerPlayer existPlayer = server.getPlayerList().getPlayer(playerUUID);

            if (existPlayer == null) {
                MessageHelper.sendMessage(serverPlayer, I18n.CAN_NOT_FIND_PLAYER);
                return stack;
            }

            if (existPlayer.getUUID().equals(serverPlayer.getUUID())) {
                MessageHelper.sendMessage(serverPlayer, I18n.CAN_NOT_USE_FOR_YOURSELF);
                return stack;
            }

            if (existPlayer.serverLevel() != serverPlayer.serverLevel() && !Config.PLAYER_TAG_ALLOW_ACROSS_DIMENSION.get()){
                MessageHelper.sendMessage(serverPlayer, I18n.CAN_NOT_ACROSS_DIMENSION);
                return stack;
            }

            // 执行传送
            if (TeleportHelper.teleportPlayerToOtherPlayer(serverPlayer, existPlayer)) {
                player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
                if (!player.isCreative()) {
                    stack.shrink(1);
                }

                // 播放传送音效（服务器端）
                player.level().playSound(null, player.blockPosition(),
                        net.minecraft.sounds.SoundEvents.PORTAL_TRAVEL,
                        net.minecraft.sounds.SoundSource.PLAYERS,
                        0.7F, 1.0F);
            }
        }

        // 客户端返回原始stack（物品消耗由服务器同步）
        return stack;
    }
    
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, 
                                List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            // 显示绑定信息
            if (tag.contains(CRAFTER_NAME)) {
                tooltip.add(Component.literal("§7"+t(I18n.BINDER)+": §a" + tag.getString(CRAFTER_NAME)));
            }
        }
        
        tooltip.add(Component.literal("§6"+t(I18n.USE_TO_TELEPORT_BINDER)+"§r"));
        
        super.appendHoverText(stack, level, tooltip, flag);
    }
    
    @Override
    public Component getName(ItemStack stack) {
        // 如果物品有自定义名称，使用自定义名称
        if (stack.hasCustomHoverName()) {
            return Component.literal("§b" + stack.getHoverName().getString());
        }
        // 否则从NBT读取标签名称
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(CRAFTER_NAME)) {
            return Component.literal("§b" + tag.getString(CRAFTER_NAME));
        }
        return super.getName(stack);
    }

    // 重写此方法设置使用动画
    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW; // 使用拉弓动画，看起来像在蓄力
    }

    // 设置使用时间（单位：tick）
    @Override
    public int getUseDuration(ItemStack stack) {
        return USE_DURATION; // 需要按住2秒
    }

    // 阻止物品被快速使用
    @Override
    public boolean canPerformAction(ItemStack stack, net.minecraftforge.common.ToolAction toolAction) {
        // 阻止快速使用（如剑的横扫攻击等）
        return false;
    }
}