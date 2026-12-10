package com.xslrdv.xintech.disintegrator.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.xslrdv.xintech.disintegrator.item.DisintegratorEfficiency;
import com.xslrdv.xintech.disintegrator.item.DisintegratorItem;
import com.xslrdv.xintech.disintegrator.network.SetEfficiencyPayload;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jetbrains.annotations.Nullable;

public class EfficiencyScreen extends Screen {

    private static final int TEXT_RADIUS = 72;
    private static final int CENTER_HALF = 18;
    private static final double DEADZONE = 22.0;

    private static final int CURRENT_COLOR = 0xFFa1ffff;
    
    private static final long FADE_IN_MS = 150L;
    private static final int MAX_BG_ALPHA = 0xAA;
    private static final int LINE_COLOR = (CURRENT_COLOR & 0x00FFFFFF) | 0x88000000;

    private final long openedAtMs;
    private final ItemStack stack;
    private final DisintegratorEfficiency initialEfficiency;
    private final KeyMapping holdKey;
    private final int installedModules;

    @Nullable
    private DisintegratorEfficiency hoveredEfficiency;

    public EfficiencyScreen(ItemStack stack, DisintegratorEfficiency currentEfficiency, KeyMapping holdKey) {
        super(Component.literal("Disintegrator Efficiency"));
        this.stack = stack;
        this.initialEfficiency = currentEfficiency;
        this.holdKey = holdKey;
        this.installedModules = DisintegratorItem.getEfficiencyModules(stack);
        this.hoveredEfficiency = currentEfficiency;
        this.openedAtMs = System.currentTimeMillis();
    }

    private boolean isEfficiencyUnlocked(DisintegratorEfficiency efficiency) {
        return efficiency.getRequiredModules() <= this.installedModules;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private float getFadeProgress() {
        long elapsed = System.currentTimeMillis() - this.openedAtMs;
        float t = Math.min(1.0f, Math.max(0.0f, elapsed / (float) FADE_IN_MS));
        return 1.0f - (1.0f - t) * (1.0f - t);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        int alpha = (int) (MAX_BG_ALPHA * getFadeProgress());
        int bgColor = (alpha << 24);
        guiGraphics.fill(0, 0, this.width, this.height, bgColor);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        int cx = this.width / 2;
        int cy = this.height / 2;

        this.hoveredEfficiency = calculateHoveredEfficiency(cx, cy, mouseX, mouseY);

        int maxDist = (int) Math.hypot(this.width, this.height);
        drawRay(guiGraphics, cx, cy, -135.0, maxDist, LINE_COLOR);
        drawRay(guiGraphics, cx, cy, -45.0, maxDist, LINE_COLOR);
        drawRay(guiGraphics, cx, cy, 45.0, maxDist, LINE_COLOR);
        drawRay(guiGraphics, cx, cy, 135.0, maxDist, LINE_COLOR);

        guiGraphics.fill(cx - CENTER_HALF, cy - CENTER_HALF, cx + CENTER_HALF, cy + CENTER_HALF, 0xEE18181D);
        renderBorder(guiGraphics, cx - CENTER_HALF, cy - CENTER_HALF, CENTER_HALF * 2, CENTER_HALF * 2, CURRENT_COLOR);

        float itemScale = 1.5f;
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(cx - 12, cy - 12);
        guiGraphics.pose().scale(itemScale, itemScale);
        guiGraphics.item(this.stack, 0, 0);
        guiGraphics.pose().popMatrix();

        for (DisintegratorEfficiency efficiency : DisintegratorEfficiency.values()) {
            int[] pos = getEfficiencyCenter(cx, cy, efficiency);

            boolean unlocked = isEfficiencyUnlocked(efficiency);
            boolean isHovered = unlocked && (efficiency == this.hoveredEfficiency);
            boolean isCurrent = unlocked && (efficiency == this.initialEfficiency);

            int textColor;
            if (!unlocked) {
                textColor = 0xFF333333;
            } else if (isHovered) {
                textColor = efficiency.getColor();
            } else if (isCurrent) {
                textColor = CURRENT_COLOR;
            } else {
                textColor = 0xFFAAAAAA;
            }

            Component label = unlocked
                    ? efficiency.getMultiplierDisplayName()
                    : Component.literal("🔒 ").append(efficiency.getMultiplierDisplayName());

            int textWidth = this.font.width(label);
            int textX = pos[0] - textWidth / 2;
            int textY = pos[1] - this.font.lineHeight / 2;

            if (isHovered) {
                guiGraphics.fill(textX, textY + this.font.lineHeight + 2, textX + textWidth, textY + this.font.lineHeight + 4, efficiency.getColor());
            }

            guiGraphics.text(this.font, label, textX, textY, textColor, true);
        }
    }

    @Nullable
    private DisintegratorEfficiency calculateHoveredEfficiency(int cx, int cy, int mouseX, int mouseY) {
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        double dist = Math.hypot(dx, dy);

        if (dist < DEADZONE) {
            return null;
        }

        double angle = Math.toDegrees(Math.atan2(dy, dx));
        DisintegratorEfficiency candidate;

        if (angle >= -135 && angle < -45) {
            candidate = DisintegratorEfficiency.SLOW;   // top
        } else if (angle >= -45 && angle < 45) {
            candidate = DisintegratorEfficiency.FAST;   // right
        } else if (angle >= 45 && angle < 135) {
            candidate = DisintegratorEfficiency.OFF;    // down
        } else {
            candidate = DisintegratorEfficiency.NORMAL; // left
        }

        return isEfficiencyUnlocked(candidate) ? candidate : null;
    }

    private int[] getEfficiencyCenter(int cx, int cy, DisintegratorEfficiency efficiency) {
        return switch (efficiency) {
            case SLOW   -> new int[]{cx, cy - TEXT_RADIUS}; // top
            case FAST   -> new int[]{cx + TEXT_RADIUS, cy}; // right
            case OFF    -> new int[]{cx, cy + TEXT_RADIUS}; // down
            case NORMAL -> new int[]{cx - TEXT_RADIUS, cy}; // left
        };
    }

    private void confirmAndClose() {
        if (this.hoveredEfficiency != null && isEfficiencyUnlocked(this.hoveredEfficiency) && this.hoveredEfficiency != this.initialEfficiency) {
            ClientPacketDistributor.sendToServer(new SetEfficiencyPayload(this.hoveredEfficiency));
        }
        this.onClose();
    }

    @Override
    public void tick() {
        super.tick();
        int keyCode = this.holdKey.getKey().getValue();
        if (!InputConstants.isKeyDown(keyCode)) {
            confirmAndClose();
        }
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (this.holdKey.matches(event)) {
            confirmAndClose();
            return true;
        }
        return super.keyReleased(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (event.button() == 0) {
            confirmAndClose();
            return true;
        }
        return super.mouseClicked(event, isDoubleClick);
    }

    private static void renderBorder(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }
    private static void drawRay(GuiGraphicsExtractor g, int cx, int cy, double angleDeg, int length, int color) {
        double rad = Math.toRadians(angleDeg);
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);

        for (int i = CENTER_HALF; i <= length; i++) {
            int x = cx + (int) Math.round(cos * i);
            int y = cy + (int) Math.round(sin * i);
            g.fill(x, y, x + 1, y + 1, color);
        }
    }
}
