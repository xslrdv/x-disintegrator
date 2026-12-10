package com.xslrdv.xintech.disintegrator.client.screen;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.xslrdv.xintech.disintegrator.Disintegrator;
import com.xslrdv.xintech.disintegrator.item.DisintegratorItem;
import com.xslrdv.xintech.disintegrator.item.DisintegratorModuleItem;
import com.xslrdv.xintech.disintegrator.menu.DisintegratorModificationMenu;
import com.xslrdv.xintech.util.AmountFormatter;

public class DisintegratorModificationScreen extends AbstractContainerScreen<DisintegratorModificationMenu> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(Disintegrator.MODID, "textures/gui/disintegrator_modification.png");

    private static final int LIST_X = 36;
    private static final int LIST_Y = 18;
    private static final int LIST_WIDTH = 90;
    private static final int LIST_HEIGHT = 49;
    private static final int ROW_HEIGHT = 12;
    private static final int MAX_VISIBLE_ROWS = 4;

    private static final int SCROLL_X = 129;
    private static final int SCROLL_Y = 18;
    private static final int SCROLL_WIDTH = 7;
    private static final int SCROLL_HEIGHT = 49;

    private static final int THUMB_DISABLED_U = 177;
    private static final int THUMB_ACTIVE_U = 185;
    private static final int THUMB_V = 1;
    private static final int THUMB_WIDTH = 7;
    private static final int THUMB_HEIGHT = 15;

    private static final int PROGRESS_X = 26;
    private static final int PROGRESS_Y = 18;
    private static final int PROGRESS_WIDTH = 8;
    private static final int PROGRESS_HEIGHT = 16;
    private static final int PROGRESS_U = 193;
    private static final int PROGRESS_V = 1;

    private static final int ENERGY_BAR_X = 164;
    private static final int ENERGY_BAR_Y = 21;
    private static final int ENERGY_BAR_WIDTH = 4;
    private static final int ENERGY_BAR_HEIGHT = 43;
    private static final int ENERGY_BAR_U = 202;
    private static final int ENERGY_BAR_V = 1;

    private float scrollOffs = 0.0F;
    private boolean scrolling = false;
    private int startIndex = 0;
    private float dragOffsetY = 0.0F;

    public DisintegratorModificationScreen(DisintegratorModificationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 166);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(guiGraphics, mouseX, mouseY, partialTick);

        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;

        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight, 256, 256);

        clampScroll();
        extractInstallProgress(guiGraphics, x, y);
        extractEnergyBar(guiGraphics, x, y);
        extractModulesList(guiGraphics, x, y, mouseX, mouseY);
        extractScrollbar(guiGraphics, x, y);
    }

    private void extractInstallProgress(GuiGraphicsExtractor guiGraphics, int guiLeft, int guiTop) {
        int progress = this.menu.getInstallProgress();
        int duration = this.menu.getInstallDuration();
        if (progress <= 0 || duration <= 0) return;

        int filledWidth = Mth.clamp(Math.round((float) progress / duration * PROGRESS_WIDTH), 1, PROGRESS_WIDTH);

        guiGraphics.blit(
                RenderPipelines.GUI_TEXTURED,
                TEXTURE,
                guiLeft + PROGRESS_X,
                guiTop + PROGRESS_Y,
                PROGRESS_U,
                PROGRESS_V,
                filledWidth,
                PROGRESS_HEIGHT,
                256, 256
        );
    }
    
    private int getMaxModuleCount(ItemStack module) {
        if (module.getItem() instanceof DisintegratorModuleItem moduleItem) {
            return moduleItem.getMaxInstalledCount();
        }
        return module.getMaxStackSize();
    }

    private void extractModulesList(GuiGraphicsExtractor guiGraphics, int guiLeft, int guiTop, int mouseX, int mouseY) {
        List<ItemStack> modules = this.menu.getInstalledModules();
        int visibleCount = Math.min(modules.size() - this.startIndex, MAX_VISIBLE_ROWS);

        float iconScale = 0.625f;
        int iconAreaWidth = 12; // 10px icon + 2px margin right

        // Smaller font
        float textScale = 0.72f;
        int textLeftOffset = iconAreaWidth + 1;
        int scaledTextAreaWidth = (int) ((LIST_WIDTH - textLeftOffset - 2) / textScale);
        int textOffsetY = Math.round((ROW_HEIGHT - this.font.lineHeight * textScale) / 2.0f);

        guiGraphics.enableScissor(
                guiLeft + LIST_X,
                guiTop + LIST_Y,
                guiLeft + LIST_X + LIST_WIDTH,
                guiTop + LIST_Y + LIST_HEIGHT
        );

        for (int i = 0; i < visibleCount; i++) {
            int actualIndex = i + this.startIndex;
            ItemStack module = modules.get(actualIndex);

            int rowRelY = LIST_Y + i * ROW_HEIGHT;
            int rowAbsX = guiLeft + LIST_X;
            int rowAbsY = guiTop + rowRelY;

            boolean hovered = this.isHovering(LIST_X, rowRelY, LIST_WIDTH, ROW_HEIGHT, mouseX, mouseY);

            if (hovered) {
                guiGraphics.fill(rowAbsX, rowAbsY, rowAbsX + LIST_WIDTH, rowAbsY + ROW_HEIGHT, 0x33FFFFFF);
            }

            // Draw icon on start line
            guiGraphics.pose().pushMatrix();
            guiGraphics.pose().translate(rowAbsX + 1, rowAbsY + 1);
            guiGraphics.pose().scale(iconScale, iconScale);
            guiGraphics.item(module, 0, 0);
            guiGraphics.pose().popMatrix();

            // Name and stack count
            String countSuffix = module.getCount() + "/" + getMaxModuleCount(module);
            int suffixWidth = this.font.width(countSuffix);
            int maxNameWidth = scaledTextAreaWidth - suffixWidth - 4;

            String name = getShortModuleName(module).getString();
            if (this.font.width(name) > maxNameWidth) {
                String ellipsis = "...";
                int availableForName = maxNameWidth - this.font.width(ellipsis);
                name = this.font.plainSubstrByWidth(name, Math.max(0, availableForName)) + ellipsis;
            }

            boolean enabled = DisintegratorItem.isModuleEnabled(this.menu.getDisintegratorStack(), module.getItem());

            ChatFormatting nameColor = !enabled
                ? (hovered ? ChatFormatting.RED : ChatFormatting.DARK_RED)
                : (hovered ? ChatFormatting.GOLD : ChatFormatting.WHITE);

            ChatFormatting countColor = !enabled
                ? (hovered ? ChatFormatting.RED : ChatFormatting.DARK_RED)
                : ChatFormatting.GOLD;

            Component nameComponent = Component.literal(name)
                    .withStyle(nameColor);
            Component countComponent = Component.literal(countSuffix)
                    .withStyle(countColor);

            // Draw Smaller font text
            guiGraphics.pose().pushMatrix();
            guiGraphics.pose().translate(rowAbsX + textLeftOffset, rowAbsY + textOffsetY);
            guiGraphics.pose().scale(textScale, textScale);

            guiGraphics.text(this.font, nameComponent, 0, 0, 0xFFFFFFFF, true);
            guiGraphics.text(this.font, countComponent, scaledTextAreaWidth - suffixWidth, 0, 0xFFFFFFFF, true);

            guiGraphics.pose().popMatrix();
        }

        guiGraphics.disableScissor();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (isScrollBarActive() && (this.isHovering(LIST_X, LIST_Y, LIST_WIDTH, LIST_HEIGHT, mouseX, mouseY)
                || this.isHovering(SCROLL_X, SCROLL_Y, SCROLL_WIDTH, SCROLL_HEIGHT, mouseX, mouseY))) {
            int offscreenRows = getOffscreenRows();
            float step = (float) scrollY / (float) offscreenRows;
            this.scrollOffs = Mth.clamp(this.scrollOffs - step, 0.0F, 1.0F);
            this.startIndex = (int) ((double) (this.scrollOffs * (float) offscreenRows) + 0.5D);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        this.scrolling = false;

        int button = event.button();

        // ScrollBar click
        if (button == 0 || button == 1) {
            if (isScrollBarActive() && this.isHovering(SCROLL_X, SCROLL_Y, SCROLL_WIDTH, SCROLL_HEIGHT, event.x(), event.y())) {
                int guiTop = (this.height - this.imageHeight) / 2;
                int thumbTop = guiTop + SCROLL_Y + (int) ((SCROLL_HEIGHT - THUMB_HEIGHT) * this.scrollOffs);

                if (event.y() >= thumbTop && event.y() <= thumbTop + THUMB_HEIGHT) {
                    this.dragOffsetY = (float) (event.y() - thumbTop);
                } else {
                    this.dragOffsetY = THUMB_HEIGHT / 2.0F;
                }

                this.scrolling = true;
                this.setDragging(true);
                updateScrollFromMouse(event.y());
                return true;
            }
        }

        // Click on list of modules with Shift / Ctrl
        if (button == 0 || button == 1) {
            List<ItemStack> modules = this.menu.getInstalledModules();
            int visibleCount = Math.min(modules.size() - this.startIndex, MAX_VISIBLE_ROWS);

            for (int i = 0; i < visibleCount; i++) {
                int rowRelY = LIST_Y + i * ROW_HEIGHT;
                if (this.isHovering(LIST_X, rowRelY, LIST_WIDTH, ROW_HEIGHT, event.x(), event.y())) {
                    if (this.minecraft != null && this.minecraft.gameMode != null) {
                        int actualIndex = i + this.startIndex;
                        int buttonId = -1;

                        if (event.hasShiftDown()) {
                            buttonId = DisintegratorModificationMenu.TOGGLE_MODULE_BUTTON_OFFSET + actualIndex;
                        } else if (event.hasControlDown()) {
                            buttonId = actualIndex;
                        }

                        if (buttonId != -1) {
                            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, buttonId);
                            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                            return true;
                        }
                    }
                    break;
                }
            }
        }

        return super.mouseClicked(event, isDoubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.scrolling && isScrollBarActive() && (event.button() == 0 || event.button() == 1)) {
            updateScrollFromMouse(event.y());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if ((event.button() == 0 || event.button() == 1) && this.scrolling) {
            this.scrolling = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
        super.extractTooltip(guiGraphics, mouseX, mouseY);

        List<ItemStack> modules = this.menu.getInstalledModules();
        int visibleCount = Math.min(modules.size() - this.startIndex, MAX_VISIBLE_ROWS);

        for (int i = 0; i < visibleCount; i++) {
            int rowRelY = LIST_Y + i * ROW_HEIGHT;
            if (this.isHovering(LIST_X, rowRelY, LIST_WIDTH, ROW_HEIGHT, mouseX, mouseY)) {
                ItemStack module = modules.get(i + this.startIndex);

                List<Component> tooltip = new ArrayList<>();
                tooltip.add(module.getHoverName());

                boolean enabled = DisintegratorItem.isModuleEnabled(this.menu.getDisintegratorStack(), module.getItem());
                tooltip.add(
                        Component.translatable(enabled
                                ? "tooltip." + Disintegrator.MODID + ".modification.enabled"
                                : "tooltip." + Disintegrator.MODID + ".modification.disabled"
                        ).withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED)
                );

                tooltip.add(
                    Component.translatable(module.getItem().getDescriptionId() + ".desc")
                            .withStyle(ChatFormatting.GRAY)
                );

                tooltip.add(
                    Component.translatable(
                            "tooltip." + Disintegrator.MODID + ".modification.installed",
                            module.getCount(),
                            getMaxModuleCount(module)
                    ).withStyle(ChatFormatting.GOLD)
                );

                tooltip.add(
                        Component.translatable("tooltip." + Disintegrator.MODID + ".modification.toggle_hint")
                                .withStyle(ChatFormatting.DARK_GRAY)
                );

                tooltip.add(
                        Component.translatable("tooltip." + Disintegrator.MODID + ".modification.remove_hint")
                                .withStyle(ChatFormatting.DARK_GRAY)
                );

                guiGraphics.setTooltipForNextFrame(this.font, tooltip, Optional.empty(), mouseX, mouseY);
                break;
            }
        }

        if (this.isHovering(ENERGY_BAR_X, ENERGY_BAR_Y, ENERGY_BAR_WIDTH, ENERGY_BAR_HEIGHT, mouseX, mouseY)) {
            List<Component> energyTooltip = List.of(
                Component.translatable("tooltip." + Disintegrator.MODID + ".modification.energy"),
                Component.literal(AmountFormatter.formatEnergy(this.menu.getStoredEnergy(), this.menu.getMaxEnergy())).withStyle(ChatFormatting.GRAY)
            );

            guiGraphics.setTooltipForNextFrame(this.font, energyTooltip, Optional.empty(), mouseX, mouseY);
        }
    }

    private Component getShortModuleName(ItemStack module) {
        Identifier id = BuiltInRegistries.ITEM.getKey(module.getItem());
        String path = id.getPath();
        if (path.endsWith("_module")) {
            path = path.substring(0, path.length() - "_module".length());
        }
        return Component.translatable("module." + id.getNamespace() + "." + path);
    }

    //#region ScrollBar logic
    private void extractScrollbar(GuiGraphicsExtractor guiGraphics, int guiLeft, int guiTop) {
        boolean canScroll = isScrollBarActive();
        int thumbU = canScroll ? THUMB_ACTIVE_U : THUMB_DISABLED_U;
        int thumbOffset = canScroll ? (int) ((SCROLL_HEIGHT - THUMB_HEIGHT) * this.scrollOffs) : 0;

        guiGraphics.blit(
                RenderPipelines.GUI_TEXTURED,
                TEXTURE,
                guiLeft + SCROLL_X,
                guiTop + SCROLL_Y + thumbOffset,
                thumbU,
                THUMB_V,
                THUMB_WIDTH,
                THUMB_HEIGHT,
                256, 256
        );
    }

    private void updateScrollFromMouse(double mouseY) {
        int guiTop = (this.height - this.imageHeight) / 2;
        int top = guiTop + SCROLL_Y;
        float scrollableTrack = (float) (SCROLL_HEIGHT - THUMB_HEIGHT);

        this.scrollOffs = ((float) mouseY - (float) top - this.dragOffsetY) / scrollableTrack;
        this.scrollOffs = Mth.clamp(this.scrollOffs, 0.0F, 1.0F);
        this.startIndex = (int) ((double) (this.scrollOffs * (float) getOffscreenRows()) + 0.5D);
    }

    private boolean isScrollBarActive() {
        return this.menu.getInstalledModules().size() > MAX_VISIBLE_ROWS;
    }

    private int getOffscreenRows() {
        return Math.max(0, this.menu.getInstalledModules().size() - MAX_VISIBLE_ROWS);
    }

    private void clampScroll() {
        if (!isScrollBarActive()) {
            this.scrollOffs = 0.0F;
            this.startIndex = 0;
            this.scrolling = false;
        } else {
            this.scrollOffs = Mth.clamp(this.scrollOffs, 0.0F, 1.0F);
            this.startIndex = Math.max(0, (int) ((double) (this.scrollOffs * (float) getOffscreenRows()) + 0.5D));
        }
    }
    //#endregion

    private void extractEnergyBar(GuiGraphicsExtractor guiGraphics, int guiLeft, int guiTop) {
        int energy = this.menu.getStoredEnergy();
        int capacity = this.menu.getMaxEnergy();
        if (energy <= 0 || capacity <= 0) return;

        int filledHeight = Mth.clamp(Math.round((float) energy / capacity * ENERGY_BAR_HEIGHT), 1, ENERGY_BAR_HEIGHT);
        int offsetY = ENERGY_BAR_HEIGHT - filledHeight;

        guiGraphics.blit(
                RenderPipelines.GUI_TEXTURED,
                TEXTURE,
                guiLeft + ENERGY_BAR_X,
                guiTop + ENERGY_BAR_Y + offsetY,
                ENERGY_BAR_U,
                ENERGY_BAR_V + offsetY,
                ENERGY_BAR_WIDTH,
                filledHeight,
                256, 256
        );
    }
}