package org.jokbit.teleporttag.item;


import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import org.jokbit.teleporttag.Config;
import org.jokbit.teleporttag.common.MessageHelper;
import org.jokbit.teleporttag.helper.I18n;
import org.jokbit.teleporttag.helper.TeleportHelper;
import org.slf4j.Logger;

import static org.jokbit.teleporttag.common.MessageHelper.sendMessage;
import static org.jokbit.teleporttag.helper.TeleportHelper.COOLDOWN_TICKS;
import static org.jokbit.teleporttag.helper.TeleportHelper.USE_DURATION;

public class NetherTag extends Item {
    private static final Logger LOGGER = LogUtils.getLogger();

    public NetherTag(Properties properties) {
        super(properties
                .stacksTo(TeleportHelper.MAX_TAG_STACK_SIZE) // 可以堆叠
                .rarity(Rarity.COMMON)
        );
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!Config.NETHER_TAG_ENABLE.get()) {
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

        // 开始使用物品，这将触发使用动画
        player.startUsingItem(hand);

        // 重要：返回 success 而不是 consume
        // success 会显示使用动画，consume 可能会被客户端解释为"消耗"操作
        return InteractionResultHolder.success(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, net.minecraft.world.entity.LivingEntity entity) {
        // 确保是玩家在使用
        if (entity instanceof Player player) {
            // 客户端和服务器端都需要处理
            if (!level.isClientSide()) {
                ServerPlayer serverPlayer = (ServerPlayer) player;
                ServerLevel currentLevel = (ServerLevel) level;

                // 检查冷却（服务器端）
                if (player.getCooldowns().isOnCooldown(this)) {
                    return stack;
                }

                // 检查是否允许下界
                if (!serverPlayer.server.isNetherEnabled()) {
                    sendMessage(player, I18n.DIMENSION_NOT_ENABLED);
                    return stack;
                }

                if (currentLevel.dimension() != Level.OVERWORLD && currentLevel.dimension() != Level.NETHER) {
                    MessageHelper.sendMessage(player, I18n.DIMENSION_NOT_SUPPORT);
                    return stack;
                }
                if (TeleportHelper.teleportPlayerToNetherOrBack(serverPlayer)) {
                    player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
                    if (!player.isCreative()) {
                        stack.shrink(1);
                    }
                    player.level().playSound(null, player.blockPosition(),
                            net.minecraft.sounds.SoundEvents.PORTAL_TRAVEL,
                            net.minecraft.sounds.SoundSource.PLAYERS,
                            0.7F, 1.0F);
                }

                // 客户端也需要处理物品消耗（如果有）
                if (level.isClientSide() && stack.getCount() > 0) {
                    // 客户端消耗物品（可选）
                    return stack;
                }
            }
        }

        return stack;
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
