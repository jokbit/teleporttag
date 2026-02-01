package org.jokbit.teleporttag.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import org.jokbit.teleporttag.TeleportTag;
import org.jokbit.teleporttag.helper.I18n;
import org.jokbit.teleporttag.network.BindTagPacket;

import static org.jokbit.teleporttag.helper.I18n.t;

public class TeleportTagScreen extends Screen {
    
    private EditBox nameInput;
    private Button confirmButton;
    private Button cancelButton;
    private final InteractionHand hand;
    
    public TeleportTagScreen(InteractionHand hand) {
        super(Component.literal(t(I18n.BINDING_TAG)));
        this.hand = hand;
    }
    
    @Override
    protected void init() {
        super.init();
        
        int guiWidth = 176;
        int guiHeight = 166;
        int left = (this.width - guiWidth) / 2;
        int top = (this.height - guiHeight) / 2;
        
        // 创建输入框
        this.nameInput = new EditBox(
            this.font,
            left + 30, top + 60,
            120, 20,
            Component.literal(t(I18n.TAG_NAME))
        );
        this.nameInput.setMaxLength(20);
        this.nameInput.setValue(t(I18n.TELEPORT_POINT) + "1");
        this.addWidget(this.nameInput);
        
        // 确认按钮
        this.confirmButton = Button.builder(
            Component.literal(t(I18n.CONFIRM_TO_BIND)),
            button -> this.onConfirm()
        )
        .bounds(left + 30, top + 100, 50, 20)
        .build();
        this.addRenderableWidget(this.confirmButton);
        
        // 取消按钮
        this.cancelButton = Button.builder(
            Component.literal(t(I18n.CANCEL)),
            button -> this.onClose()
        )
        .bounds(left + 100, top + 100, 50, 20)
        .build();
        this.addRenderableWidget(this.cancelButton);
        
        // 设置初始焦点
        this.setInitialFocus(this.nameInput);
    }
    
    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        
        // 绘制背景
        int guiWidth = 176;
        int guiHeight = 166;
        int left = (this.width - guiWidth) / 2;
        int top = (this.height - guiHeight) / 2;
        
//        guiGraphics.blit(TEXTURE, left, top, 0, 0, guiWidth, guiHeight, 256, 256);
        
        // 绘制标题
        guiGraphics.drawCenteredString(
            this.font,
            Component.literal("§6"+t(I18n.BINDING_TAG)),
            this.width / 2,
            top + 20,
            0xFFFFFF
        );
        
        // 绘制提示文本
        guiGraphics.drawString(
            this.font,
            Component.literal("§7"+t(I18n.PLS_INPUT_TELEPORT_NAME)+":"),
            left + 30,
            top + 45,
            0xCCCCCC
        );
        
        // 绘制输入框
        this.nameInput.render(guiGraphics, mouseX, mouseY, partialTick);
        
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    // TeleportTagScreen.java - 修复发送部分
    private void onConfirm() {
        if (this.nameInput.getValue().trim().isEmpty()) {
            // 可以添加一个视觉反馈，比如让输入框闪红
            return;
        }

        String tagName = this.nameInput.getValue().trim();

        try {
            // 创建数据包
            BindTagPacket packet = new BindTagPacket(this.hand, tagName);

            // 发送到服务器
            TeleportTag.NETWORK.sendToServer(packet);

        } catch (Exception e) {
            // 显示错误信息
            if (this.minecraft != null && this.minecraft.player != null) {
                this.minecraft.player.displayClientMessage(
                        net.minecraft.network.chat.Component.literal("§c" + t(I18n.SEND_DATA_FAIL)),
                        true
                );
            }
        }

        // 关闭界面
        this.onClose();
    }
    
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) { // ESC键
            this.onClose();
            return true;
        } else if (keyCode == 257 || keyCode == 335) { // 回车键
            this.onConfirm();
            return true;
        }
        
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}