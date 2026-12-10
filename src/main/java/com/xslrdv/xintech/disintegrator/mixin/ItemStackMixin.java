package com.xslrdv.xintech.disintegrator.mixin;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.xslrdv.xintech.disintegrator.item.DisintegratorItem;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {

    @Inject(method = "setDamageValue", at = @At("HEAD"), cancellable = true)
    private void xintech_disintegrator$onSetDamageValue(int damage, CallbackInfo ci) {
        ItemStack self = (ItemStack) (Object) this;
        if (self.getItem() instanceof DisintegratorItem) {
            int currentDamage = self.getDamageValue();
            int delta = damage - currentDamage;
            if (delta > 0) {
                DisintegratorItem.consumeEnergy(self, delta * DisintegratorItem.BASE_MINE_COST);
            }
            ci.cancel();
        }
    }
}
