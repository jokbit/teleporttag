package org.jokbit.teleporttag.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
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

import javax.annotation.Nullable;
import java.util.List;

import static org.jokbit.teleporttag.helper.I18n.t;
import static org.jokbit.teleporttag.helper.TeleportHelper.COOLDOWN_TICKS;
import static org.jokbit.teleporttag.helper.TeleportHelper.USE_DURATION;

public class BoundTag extends Item {
    
    public BoundTag(Properties properties) {
        super(properties
            .stacksTo(1)  // 绑定标签不可堆叠
            .rarity(Rarity.COMMON)
        );
    }
    
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!Config.TELEPORT_TAG_ENABLE.get()) {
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

            // 执行传送
            if (teleportToBoundLocation(serverPlayer, stack)) {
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

    /**
     * 传送到绑定的位置
     */
    private boolean teleportToBoundLocation(ServerPlayer player, ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains("PosX") || !tag.contains("PosY") || !tag.contains("PosZ")) {
            MessageHelper.sendMessage(player, I18n.TAG_DATA_CORRUPTION);
            return false;
        }
        
        try {
            // 读取位置
            int posX = tag.getInt("PosX");
            int posY = tag.getInt("PosY");
            int posZ = tag.getInt("PosZ");

            // 获取目标维度
            ServerLevel targetLevel = getLevel(stack, player.server);

            BlockPos targetPos = new BlockPos(posX, posY, posZ);

            // 使用TeleporterHelper传送
            return TeleportHelper.teleportPlayerToPosition(
                player, targetLevel, targetPos,
                tag.getFloat("Yaw"), tag.getFloat("Pitch")
            );
            
        } catch (Exception e) {
            MessageHelper.sendMessage(player, I18n.TELEPORT_FAILED);
            return false;
        }
    }
    
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, 
                                List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            // 显示位置信息
            tooltip.add(Component.literal("§7§e[" +
                tag.getInt("PosX") + ", " + 
                tag.getInt("PosY") + ", " + 
                tag.getInt("PosZ") + "]"));
            
            // 显示维度
            String dimStr = tag.getString("Dimension");
            String dimName = dimStr.contains("overworld") ? t(I18n.OVERWORLD) :
                            dimStr.contains("nether") ? t(I18n.THE_NETHER) :
                            dimStr.contains("end") ? t(I18n.THE_END) : dimStr;
            tooltip.add(Component.literal("§7"+t(I18n.DIMENSION)+": §e" + dimName));
            
            // 显示绑定信息
            if (tag.contains("BoundName")) {
                tooltip.add(Component.literal("§7"+t(I18n.BINDER)+": §a" + tag.getString("BoundName")));
            }
            
            if (tag.contains("BindTime")) {
                long time = tag.getLong("BindTime");
                String formatted = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm")
                    .format(new java.util.Date(time));
                tooltip.add(Component.literal("§7"+t(I18n.BINDING_TIME)+": §8" + formatted));
            }
        }
        
        tooltip.add(Component.literal("§6"+t(I18n.USE_TO_TELEPORT_RECORD_LOCATION)+"§r"));
        tooltip.add(Component.literal("§9"+t(I18n.COOLING)+": §e3s"));
        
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
        if (tag != null && tag.contains("TagName")) {
            return Component.literal("§b" + tag.getString("TagName"));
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

    private ServerLevel getLevel(ItemStack stack, MinecraftServer server) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return null;
        }
        String dimensionStr = tag.getString("Dimension");
        ResourceKey<Level> dimensionKey = ResourceKey.create(
                Registries.DIMENSION,
                new ResourceLocation(dimensionStr)
        );;

        if (server == null) {
            return null;
        }
        // 获取目标维度
        return server.getLevel(dimensionKey);
    }
}