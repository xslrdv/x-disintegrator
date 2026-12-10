package com.xslrdv.xintech.disintegrator.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.xslrdv.xintech.disintegrator.item.DisintegratorMode;
import com.xslrdv.xintech.disintegrator.network.SetModePayload;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jetbrains.annotations.Nullable;

public class ModeScreen extends Screen {

    private static final int TEXT_RADIUS = 88;
    private static final int CENTER_HALF = 18;
    private static final double DEADZONE = 22.0;

    private static final int CURRENT_COLOR = 0xFFffc859;

    private static final long FADE_IN_MS = 150L;
    private static final int MAX_BG_ALPHA = 0xAA;
    private static final int LINE_COLOR = (CURRENT_COLOR & 0x00FFFFFF) | 0x88000000;

    // Order of modes in a clockwise direction, starting from the top -90*
    private static final DisintegratorMode[] WHEEL_ORDER = {
        DisintegratorMode.DEFAULT, // +90* strictly centered at the bottom
        DisintegratorMode.UTILITY, // +162* bottom-left
        DisintegratorMode.HOE, // -126* top-left
        DisintegratorMode.SHEARS, // -54* top-right
        DisintegratorMode.SILK_TOUCH // +18* right-bottom
    };

    private static final double SECTOR_ANGLE = 360.0 / WHEEL_ORDER.length; // 72.0*
    private static final double START_RAY_ANGLE = 90.0 - (SECTOR_ANGLE / 2.0); // 54.0*

    private final long openedAtMs;
    private final ItemStack stack;
    private final DisintegratorMode initialMode;
    private final KeyMapping holdKey;

    @Nullable
    private DisintegratorMode hoveredMode;

    public ModeScreen(ItemStack stack, DisintegratorMode currentMode, KeyMapping holdKey) {
        super(Component.literal("Disintegrator Mode"));
        this.stack = stack;
        this.initialMode = currentMode;
        this.holdKey = holdKey;
        this.hoveredMode = currentMode;
        this.openedAtMs = System.currentTimeMillis();
    }

    private boolean isModeUnlocked(DisintegratorMode mode) {
        return mode.isUnlocked(this.stack);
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

        this.hoveredMode = calculateHoveredMode(cx, cy, mouseX, mouseY);

        int maxDist = (int) Math.hypot(this.width, this.height);
        for (int i = 0; i < WHEEL_ORDER.length; i++) {
            double rayAngle = START_RAY_ANGLE + (i * SECTOR_ANGLE);
            drawRay(guiGraphics, cx, cy, rayAngle, maxDist, LINE_COLOR);
        }

        guiGraphics.fill(cx - CENTER_HALF, cy - CENTER_HALF, cx + CENTER_HALF, cy + CENTER_HALF, 0xEE18181D);
        renderBorder(guiGraphics, cx - CENTER_HALF, cy - CENTER_HALF, CENTER_HALF * 2, CENTER_HALF * 2, CURRENT_COLOR);

        float itemScale = 1.5f;
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(cx - 12, cy - 12);
        guiGraphics.pose().scale(itemScale, itemScale);
        guiGraphics.item(this.stack, 0, 0);
        guiGraphics.pose().popMatrix();

        for (DisintegratorMode mode : WHEEL_ORDER) {
            int[] pos = getModeCenter(cx, cy, mode);

            boolean unlocked = isModeUnlocked(mode);
            boolean isHovered = unlocked && (mode == this.hoveredMode);
            boolean isCurrent = unlocked && (mode == this.initialMode);

            int textColor;
            if (!unlocked) {
                textColor = 0xFF333333;
            } else if (isHovered) {
                textColor = mode.getColor();
            } else if (isCurrent) {
                textColor = CURRENT_COLOR;
            } else {
                textColor = 0xFFAAAAAA;
            }

            Component label = unlocked
                    ? mode.getDisplayName()
                    : Component.literal("🔒 ").append(mode.getDisplayName());

            int textWidth = this.font.width(label);
            int textX = pos[0] - textWidth / 2;
            int textY = pos[1] - this.font.lineHeight / 2;

            if (isHovered) {
                guiGraphics.fill(textX, textY + this.font.lineHeight + 2, textX + textWidth, textY + this.font.lineHeight + 4, mode.getColor());
            }

            guiGraphics.text(this.font, label, textX, textY, textColor, true);
        }
    }

    @Nullable
    private DisintegratorMode calculateHoveredMode(int cx, int cy, int mouseX, int mouseY) {
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        double dist = Math.hypot(dx, dy);

        if (dist < DEADZONE) {
            return null;
        }

        double angle = Math.toDegrees(Math.atan2(dy, dx));
        double shifted = (angle - START_RAY_ANGLE) % 360.0;
        if (shifted < 0) {
            shifted += 360.0;
        }

        int sectorIndex = Math.min(WHEEL_ORDER.length - 1, (int) (shifted / SECTOR_ANGLE));
        DisintegratorMode candidate = WHEEL_ORDER[sectorIndex];

        return isModeUnlocked(candidate) ? candidate : null;
    }

    private int[] getModeCenter(int cx, int cy, DisintegratorMode mode) {
        int index = 0;
        for (int i = 0; i < WHEEL_ORDER.length; i++) {
            if (WHEEL_ORDER[i] == mode) {
                index = i;
                break;
            }
        }

        double centerAngleRad = Math.toRadians(90.0 + (index * SECTOR_ANGLE));
        int x = cx + (int) Math.round(Math.cos(centerAngleRad) * TEXT_RADIUS);
        int y = cy + (int) Math.round(Math.sin(centerAngleRad) * TEXT_RADIUS);
        return new int[]{x, y};
    }

    private void confirmAndClose() {
        if (this.hoveredMode != null && isModeUnlocked(this.hoveredMode) && this.hoveredMode != this.initialMode) {
            ClientPacketDistributor.sendToServer(new SetModePayload(this.hoveredMode));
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
