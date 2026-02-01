package org.jokbit.teleporttag.item;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import org.jokbit.teleporttag.Config;
import org.jokbit.teleporttag.common.MessageHelper;
import org.jokbit.teleporttag.helper.I18n;
import org.jokbit.teleporttag.screen.TeleportTagScreen;

import javax.annotation.Nullable;
import java.util.List;

import static org.jokbit.teleporttag.helper.I18n.t;

public class BlankTag extends Item {
    
    public BlankTag(Properties properties) {
        super(properties
            .stacksTo(1)  // 可以堆叠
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

        // 客户端打开UI界面
        if (level.isClientSide()) {
            openBindingUI(player, hand);
        }
        
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
    
    /**
     * 在客户端打开绑定UI
     */
    private void openBindingUI(Player player, InteractionHand hand) {
        Minecraft.getInstance().setScreen(new TeleportTagScreen(hand));
    }
    
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, 
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§6"+ t(I18n.BLANK_TAG) +"§r"));
        tooltip.add(Component.literal("§7"+ t(I18n.RIGHT_CLICK_OPEN_BINDING_SCREEN)));
        tooltip.add(Component.literal("§8"+ t(I18n.RECORD_LOCATION_NAME_IT)));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}