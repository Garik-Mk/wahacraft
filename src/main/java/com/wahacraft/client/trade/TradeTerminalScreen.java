package com.wahacraft.client.trade;

import com.wahacraft.trade.TradeTerminalMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class TradeTerminalScreen extends AbstractContainerScreen<TradeTerminalMenu> {
    private static final int ROWS = 3;
    private final Button[] tradeButtons = new Button[ROWS];
    private Button previous;
    private Button next;
    private int page;

    public TradeTerminalScreen(TradeTerminalMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 240;
        imageHeight = 220;
    }

    @Override
    protected void init() {
        super.init();
        for (int row = 0; row < ROWS; row++) {
            final int rowIndex = row;
            tradeButtons[row] = addRenderableWidget(Button.builder(Component.empty(), button -> {
                int index = page * ROWS + rowIndex;
                if (index < menu.offers().size() && minecraft != null && minecraft.gameMode != null) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, index);
                }
            }).bounds(leftPos + 173, topPos + 32 + row * 24, 58, 20).build());
        }
        previous = addRenderableWidget(Button.builder(Component.literal("<"), button -> {
            if (page > 0) page--;
            refreshButtons();
        }).bounds(leftPos + 8, topPos + 105, 20, 18).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), button -> {
            if (page + 1 < pages()) page++;
            refreshButtons();
        }).bounds(leftPos + 62, topPos + 105, 20, 18).build());
        refreshButtons();
    }

    private int pages() {
        return Math.max(1, (menu.offers().size() + ROWS - 1) / ROWS);
    }

    private void refreshButtons() {
        if (previous == null) return;
        previous.active = page > 0;
        next.active = page + 1 < pages();
        for (int row = 0; row < ROWS; row++) {
            int index = page * ROWS + row;
            Button button = tradeButtons[row];
            button.visible = index < menu.offers().size();
            if (!button.visible) continue;
            var offer = menu.offers().get(index);
            button.setMessage(Component.translatable(offer.buying()
                    ? "gui.wahacraft.trade.buy" : "gui.wahacraft.trade.sell"));
            button.active = menu.remaining(index) > 0
                    && (!offer.buying() || menu.credits() >= offer.credits());
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refreshButtons();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFF202326);
        graphics.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFC6C6C6);
        graphics.fill(x + 4, y + 27, x + imageWidth - 4, y + 102, 0xFF34383A);

        for (int row = 0; row < ROWS; row++) {
            int index = page * ROWS + row;
            if (index >= menu.offers().size()) break;
            var offer = menu.offers().get(index);
            int ry = y + 30 + row * 24;
            graphics.fill(x + 6, ry, x + imageWidth - 6, ry + 23, 0xFFB1B5B6);
            graphics.fill(x + 8, ry + 2, x + 28, ry + 22, 0xFF73787B);
            graphics.renderItem(offer.goods(), x + 10, ry + 4);
            graphics.renderItemDecorations(font, offer.goods(), x + 10, ry + 4);
            String name = font.plainSubstrByWidth(offer.goods().getHoverName().getString(), 135);
            graphics.drawString(font, name, x + 32, ry + 3, 0x202020, false);
            Component details = Component.translatable("gui.wahacraft.trade.details",
                    offer.credits(), menu.remaining(index));
            graphics.drawString(font, details, x + 32, ry + 14, 0x373737, false);
        }

        for (var slot : menu.slots) {
            int sx = x + slot.x, sy = y + slot.y;
            graphics.fill(sx - 1, sy - 1, sx + 17, sy + 17, 0xFF8B8B8B);
            graphics.fill(sx, sy, sx + 16, sy + 16, 0xFFABABAB);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("gui.wahacraft.trade.balance", menu.credits()),
                8, 17, 0x404040, false);
        graphics.drawCenteredString(font, (page + 1) + "/" + pages(), 45, 110, 0xFFFFFF);
        String status = switch (menu.status()) {
            case 1 -> "message.wahacraft.trade.success";
            case 2 -> "message.wahacraft.trade.out_of_stock";
            case 3 -> "message.wahacraft.trade.not_enough";
            case 4 -> "message.wahacraft.trade.no_space";
            default -> "";
        };
        if (!status.isEmpty()) {
            graphics.drawString(font, font.plainSubstrByWidth(
                    Component.translatable(status).getString(), 146), 89, 110,
                    menu.status() == 1 ? 0x205B2E : 0x962A24, false);
        }
        graphics.drawString(font, playerInventoryTitle, 39, 127, 0x404040, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        refreshButtons();
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        for (int row = 0; row < ROWS; row++) {
            int index = page * ROWS + row;
            if (index >= menu.offers().size()) break;
            int iy = topPos + 34 + row * 24;
            if (mouseX >= leftPos + 10 && mouseX < leftPos + 26
                    && mouseY >= iy && mouseY < iy + 16) {
                graphics.renderTooltip(font, menu.offers().get(index).goods(), mouseX, mouseY);
                break;
            }
        }
    }
}
