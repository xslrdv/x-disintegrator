package com.xslrdv.xintech.disintegrator.event;

import com.xslrdv.xintech.disintegrator.Disintegrator;
import com.xslrdv.xintech.disintegrator.item.DisintegratorEfficiency;
import com.xslrdv.xintech.disintegrator.item.DisintegratorItem;
import com.xslrdv.xintech.disintegrator.item.DisintegratorMode;
import com.xslrdv.xintech.disintegrator.registry.ModItems;

import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.enchanting.GetEnchantmentLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;

@EventBusSubscriber(modid = Disintegrator.MODID)
public class ModEvents {

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity().hasInfiniteMaterials()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (stack.getItem() instanceof DisintegratorItem
                && DisintegratorItem.getEfficiency(stack) == DisintegratorEfficiency.OFF) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onGetEnchantmentLevel(GetEnchantmentLevelEvent event) {
        ItemInstance instance = event.getStack();
        if (!(instance instanceof ItemStack stack) || !stack.is(ModItems.DISINTEGRATOR.get())) {
            return;
        }

        DisintegratorEfficiency efficiency = DisintegratorItem.getEfficiency(stack);
        DisintegratorMode mode = DisintegratorItem.getMode(stack);

        // Silk Touch, works only when SILK_TOUCH mode is enabled
        if (mode == DisintegratorMode.SILK_TOUCH
                && efficiency != DisintegratorEfficiency.OFF
                && DisintegratorItem.hasEnergy(stack, DisintegratorItem.getMineCost(stack))) {
            event.getEnchantments().set(
                    event.getLookup().getOrThrow(Enchantments.SILK_TOUCH),
                    1
            );
        }

        // Fortune, works in all modes EXCEPT SILK_TOUCH
        int fortune = DisintegratorItem.getFortuneModules(stack);
        if (fortune > 0
                && mode != DisintegratorMode.SILK_TOUCH
                && efficiency != DisintegratorEfficiency.OFF
                && DisintegratorItem.hasEnergy(stack, DisintegratorItem.getMineCost(stack))) {
            event.getEnchantments().set(
                    event.getLookup().getOrThrow(Enchantments.FORTUNE),
                    fortune
            );
        }

        // Looting, works in any mode, including SILK_TOUCH
        int looting = DisintegratorItem.getLootingModules(stack);
        if (looting > 0 && DisintegratorItem.hasEnergy(stack, DisintegratorItem.getAttackCost(stack))) {
            event.getEnchantments().set(
                    event.getLookup().getOrThrow(Enchantments.LOOTING),
                    looting
            );
        }
    }

    @SubscribeEvent
    public static void onItemAttributeModifier(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof DisintegratorItem)) {
            return;
        }

        // If there isn’t enough energy for an attack, keep the base values, damage 9.0 and speed 1.0
        if (!DisintegratorItem.hasEnergy(stack, DisintegratorItem.getAttackCost(stack))) {
            return;
        }

        int damageModules = DisintegratorItem.getDamageModules(stack);
        if (damageModules > 0) {
            double extraDamage = damageModules * DisintegratorItem.DAMAGE_PER_MODULE;
            event.replaceModifier(
                    Attributes.ATTACK_DAMAGE,
                    new AttributeModifier(
                            Item.BASE_ATTACK_DAMAGE_ID,
                            DisintegratorItem.BASE_CALC_DAMAGE + extraDamage,
                            AttributeModifier.Operation.ADD_VALUE
                    ),
                    EquipmentSlotGroup.MAINHAND
            );
        }

        int attackSpeedModules = DisintegratorItem.getAttackSpeedModules(stack);
        if (attackSpeedModules > 0) {
            double extraSpeed = attackSpeedModules * DisintegratorItem.ATTACK_SPEED_PER_MODULE;
            event.replaceModifier(
                    Attributes.ATTACK_SPEED,
                    new AttributeModifier(
                            Item.BASE_ATTACK_SPEED_ID,
                            DisintegratorItem.BASE_CALC_ATTACK_SPEED + extraSpeed,
                            AttributeModifier.Operation.ADD_VALUE
                    ),
                    EquipmentSlotGroup.MAINHAND
            );
        }
    }
}
