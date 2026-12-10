package com.xslrdv.xintech.disintegrator.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.xslrdv.xintech.disintegrator.Disintegrator;
import com.xslrdv.xintech.disintegrator.registry.ModDataComponents;
import com.xslrdv.xintech.disintegrator.registry.ModItems;
import com.xslrdv.xintech.util.AmountFormatter;

public class DisintegratorItem extends Item {

    public static final int MAX_EFFICIENCY_MODULES = 2;

    public static final int MAX_ENERGY_MODULES = 4; // max modules
    public static final int ENERGY_PER_MODULE = 4_000; // FE per 1 energy module
    public static final int MAX_ENERGY_SAVING_MODULES = 4;
    public static final float ENERGY_REDUCTION_PER_MODULE = 0.1F; // 10%

    public static final int MAX_FORTUNE_MODULES = 3; // fortune max 3
    public static final int MAX_LOOTING_MODULES = 3; // looting max 3

    public static final int MAX_DAMAGE_MODULES = 4;
    public static final double DAMAGE_PER_MODULE = 2.5;
    public static final int DAMAGE_MODULE_ATTACK_COST = 1; // additional energy per strike

    public static final int MAX_ATTACK_SPEED_MODULES = 4;
    public static final double ATTACK_SPEED_PER_MODULE = 0.2;
    public static final int ATTACK_SPEED_MODULE_ATTACK_COST = 1; // additional energy per strike

    public static final int BASE_CAPACITY = 4_000; // FE
    public static final int MAX_RECEIVE = 50; // FE/t, 50 FE/t = 1 000 FE/s

    public static final int BASE_MINE_COST = 1;
    public static final int ATTACK_COST = 1;
    public static final int SILK_TOUCH_COST_MULTIPLIER = 8; // additional energy cost, BASE_MINE_COST * Mode (EFFICIENCY) * SILK_TOUCH_COST_MULTIPLIER

    public static final double BASE_CALC_DAMAGE = 8f; // 3.0 diamond + 5.0 my bonus, in game show 9.0 damage
    public static final float BASE_CALC_ATTACK_SPEED = -3.0F; // 4.0 hand - 3.0 = 1.0 

    public DisintegratorItem(Properties props) {
        super(props
            .attributes(ItemAttributeModifiers.builder()
            .add(
                Attributes.ATTACK_DAMAGE,
                new AttributeModifier(
                    Item.BASE_ATTACK_DAMAGE_ID,
                    BASE_CALC_DAMAGE,
                    AttributeModifier.Operation.ADD_VALUE
                ),
                EquipmentSlotGroup.MAINHAND
            )
            .add(
                Attributes.ATTACK_SPEED,
                new AttributeModifier(
                    Item.BASE_ATTACK_SPEED_ID,
                    BASE_CALC_ATTACK_SPEED,
                    AttributeModifier.Operation.ADD_VALUE
                ),
                EquipmentSlotGroup.MAINHAND
            )
            .build()
        )
            .stacksTo(1)
            .component(ModDataComponents.MODE.get(), DisintegratorMode.DEFAULT)
            .component(ModDataComponents.EFFICIENCY.get(), DisintegratorEfficiency.SLOW)
            .component(ModDataComponents.MODULES.get(), ItemContainerContents.EMPTY)
            .component(ModDataComponents.STORED_ENERGY.get(), BASE_CAPACITY)
            .component(ModDataComponents.DISABLED_MODULES.get(), List.of())
        );
    }

    //#region Energy
    public static int getCapacity(ItemStack stack) {
        return BASE_CAPACITY + (getEnergyModules(stack) * ENERGY_PER_MODULE);
    }

    public static int getStoredEnergy(ItemStack stack) {
        return Mth.clamp(stack.getOrDefault(ModDataComponents.STORED_ENERGY.get(), 0), 0, getCapacity(stack));
    }

    public static void setStoredEnergy(ItemStack stack, int energy) {
        stack.set(ModDataComponents.STORED_ENERGY.get(), Mth.clamp(energy, 0, getCapacity(stack)));
    }

    public static boolean hasEnergy(ItemStack stack, int amount) {
        return getStoredEnergy(stack) >= amount;
    }

    public static boolean consumeEnergy(ItemStack stack, int amount) {
        int stored = getStoredEnergy(stack);
        if (stored < amount) {
            return false;
        }
        setStoredEnergy(stack, stored - amount);
        return true;
    }

    private static int applyEnergyReduction(ItemStack stack, int rawCost) {
        if (rawCost <= 0) {
            return 0;
        }
        int modules = getEnergySavingModules(stack);
        if (modules <= 0) {
            return rawCost;
        }
        float multiplier = 1.0F - (modules * ENERGY_REDUCTION_PER_MODULE);
        return Math.max(1, Math.round(rawCost * multiplier));
    }

    public static int getMineCost(ItemStack stack) {
        DisintegratorEfficiency eff = getEfficiency(stack);
        int baseCost = switch (eff) {
            case OFF -> 0;
            case SLOW -> BASE_MINE_COST;
            case NORMAL -> BASE_MINE_COST * 2;
            case FAST -> BASE_MINE_COST * 4;
        };

        if (getMode(stack) == DisintegratorMode.SILK_TOUCH) {
            baseCost *= SILK_TOUCH_COST_MULTIPLIER;
        }

        return applyEnergyReduction(stack, baseCost);
    }

    public static int getAttackCost(ItemStack stack) {
        int rawCost = ATTACK_COST
                + (getDamageModules(stack) * DAMAGE_MODULE_ATTACK_COST)
                + (getAttackSpeedModules(stack) * ATTACK_SPEED_MODULE_ATTACK_COST);
        return applyEnergyReduction(stack, rawCost);
    }
    
    public static int getActionCost(ItemStack stack) {
        return applyEnergyReduction(stack, BASE_MINE_COST);
    }
    //#endregion
    
    //#region Energy scale on item
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true; // always show energy line
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        int energy = getStoredEnergy(stack);
        int capacity = getCapacity(stack);
        if (capacity <= 0) return 0;
        return Math.round(13.0F * energy / capacity);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xff0000;
    }
    //#endregion

    //#region Mode
    public static boolean hasModule(ItemStack stack, Item moduleItem) {
        return isModuleEnabled(stack, moduleItem) && getModuleCount(stack, moduleItem) > 0;
    }

    public static DisintegratorMode getMode(ItemStack stack) {
        DisintegratorMode mode = stack.getOrDefault(ModDataComponents.MODE.get(), DisintegratorMode.DEFAULT);
        return mode.isUnlocked(stack) ? mode : DisintegratorMode.DEFAULT;
    }

    public static void setMode(ItemStack stack, DisintegratorMode mode) {
        DisintegratorMode resolved = mode.isUnlocked(stack) ? mode : DisintegratorMode.DEFAULT;
        stack.set(ModDataComponents.MODE.get(), resolved);
    }

    public static void cycleMode(ItemStack stack) {
        DisintegratorMode current = getMode(stack);
        setMode(stack, current.next(stack));
    }
    //#endregion

    //#region Modules
    private static int getModuleCount(ItemStack stack, Item targetModule) {
        if (!isModuleEnabled(stack, targetModule)) {
            return 0;
        }
        return getInstalledModuleCount(stack, targetModule);
    }

    public static int getEfficiencyModules(ItemStack stack) {
        return Mth.clamp(getModuleCount(stack, ModItems.EFFICIENCY_MODULE.get()), 0, MAX_EFFICIENCY_MODULES);
    }

    public static int getEnergyModules(ItemStack stack) {
        return Mth.clamp(getModuleCount(stack, ModItems.ENERGY_MODULE.get()), 0, MAX_ENERGY_MODULES);
    }

    public static int getEnergySavingModules(ItemStack stack) {
        return Mth.clamp(getModuleCount(stack, ModItems.ENERGY_SAVING_MODULE.get()), 0, MAX_ENERGY_SAVING_MODULES);
    }

    public static int getFortuneModules(ItemStack stack) {
        return Mth.clamp(getModuleCount(stack, ModItems.FORTUNE_MODULE.get()), 0, MAX_FORTUNE_MODULES);
    }

    public static int getLootingModules(ItemStack stack) {
        return Mth.clamp(getModuleCount(stack, ModItems.LOOTING_MODULE.get()), 0, MAX_LOOTING_MODULES);
    }

    public static int getDamageModules(ItemStack stack) {
        return Mth.clamp(getModuleCount(stack, ModItems.DAMAGE_MODULE.get()), 0, MAX_DAMAGE_MODULES);
    }

    public static int getAttackSpeedModules(ItemStack stack) {
        return Mth.clamp(getModuleCount(stack, ModItems.ATTACK_SPEED_MODULE.get()), 0, MAX_ATTACK_SPEED_MODULES);
    }

    public static DisintegratorEfficiency getEfficiency(ItemStack stack) {
        int modules = getEfficiencyModules(stack);
        DisintegratorEfficiency efficiency = stack.getOrDefault(ModDataComponents.EFFICIENCY.get(), DisintegratorEfficiency.SLOW);
        return efficiency.clampToModules(modules);
    }

    public static void setEfficiency(ItemStack stack, DisintegratorEfficiency efficiency) {
        int modules = getEfficiencyModules(stack);
        stack.set(ModDataComponents.EFFICIENCY.get(), efficiency.clampToModules(modules));
    }

    public static void cycleEfficiency(ItemStack stack) {
        int modules = getEfficiencyModules(stack);
        DisintegratorEfficiency current = getEfficiency(stack);
        setEfficiency(stack, current.next(modules));
    }

    public static boolean isModuleEnabled(ItemStack stack, Item moduleItem) {
        Identifier id = BuiltInRegistries.ITEM.getKey(moduleItem);
        return !stack.getOrDefault(ModDataComponents.DISABLED_MODULES.get(), List.of()).contains(id);
    }

    public static void setModuleEnabled(ItemStack stack, Item moduleItem, boolean enabled) {
        Identifier id = BuiltInRegistries.ITEM.getKey(moduleItem);
        List<Identifier> current = new ArrayList<>(stack.getOrDefault(ModDataComponents.DISABLED_MODULES.get(), List.of()));
        if (enabled) {
            current.remove(id);
        } else if (!current.contains(id)) {
            current.add(id);
        }
        stack.set(ModDataComponents.DISABLED_MODULES.get(), List.copyOf(current));
    }

    public static void toggleModule(ItemStack stack, Item moduleItem) {
        setModuleEnabled(stack, moduleItem, !isModuleEnabled(stack, moduleItem));
    }

    private static int getInstalledModuleCount(ItemStack stack, Item targetModule) {
        ItemContainerContents contents = stack.getOrDefault(
                ModDataComponents.MODULES.get(), ItemContainerContents.EMPTY);
        int count = 0;
        for (ItemStackTemplate template : contents.nonEmptyItems()) {
            if (template.item().value() == targetModule) {
                count += template.count();
            }
        }
        return count;
    }
    //#endregion

    //#region Actions

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        DisintegratorEfficiency efficiency = getEfficiency(stack);
        if (efficiency == DisintegratorEfficiency.OFF || !hasEnergy(stack, getMineCost(stack))) {
            return 0.0F;
        }

        DisintegratorMode mode = getMode(stack);
        if (mode == DisintegratorMode.SHEARS || mode == DisintegratorMode.HOE) {
            Item referenceTool = (mode == DisintegratorMode.SHEARS) ? Items.SHEARS : Items.DIAMOND_HOE;
            float baseSpeed = referenceTool.getDestroySpeed(new ItemStack(referenceTool), state);

            // Incompatible blocks are mined with hand speed
            if (baseSpeed <= 1.0F) {
                return 1.0F;
            }

            float multiplier = efficiency.getMiningEfficiency() / DisintegratorEfficiency.SLOW.getMiningEfficiency();
            return baseSpeed * multiplier;
        }

        return efficiency.getMiningEfficiency();
    }

    @Override
public boolean canPerformAction(ItemInstance stack, ItemAbility itemAbility) {
    if (stack instanceof ItemStack itemStack) {
        // Sweep attack only if have SWEEP_MODULE
        if (itemAbility == ItemAbilities.SWORD_SWEEP) {
            return hasModule(itemStack, ModItems.SWEEP_MODULE.get()) && hasEnergy(itemStack, getAttackCost(itemStack));
        }

        DisintegratorEfficiency efficiency = getEfficiency(itemStack);
        if (efficiency == DisintegratorEfficiency.OFF || !hasEnergy(itemStack, getMineCost(itemStack))) {
            return false;
        }

        return switch (getMode(itemStack)) {
            case SHEARS -> new ItemStack(Items.SHEARS).canPerformAction(itemAbility);
            case HOE -> new ItemStack(Items.DIAMOND_HOE).canPerformAction(itemAbility);
            case DEFAULT, UTILITY, SILK_TOUCH  -> super.canPerformAction(stack, itemAbility);
        };
    }
    return super.canPerformAction(stack, itemAbility);
}

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        DisintegratorEfficiency efficiency = getEfficiency(stack);
        if (efficiency == DisintegratorEfficiency.OFF || !hasEnergy(stack, getMineCost(stack))) {
            return false;
        }

        if (state.is(ToolMaterial.DIAMOND.incorrectBlocksForDrops())) {
            return false;
        }

        DisintegratorMode mode = getMode(stack);
        return switch (mode) {
            case DEFAULT, UTILITY, SILK_TOUCH -> state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                    || state.is(BlockTags.MINEABLE_WITH_AXE)
                    || state.is(BlockTags.MINEABLE_WITH_SHOVEL);
            case HOE -> state.is(BlockTags.MINEABLE_WITH_HOE);
            case SHEARS -> state.is(BlockTags.LEAVES)
                    || state.is(BlockTags.WOOL)
                    || state.is(net.minecraft.world.level.block.Blocks.COBWEB);
        };
    }

    @Override
    public boolean canDestroyBlock(ItemStack stack, BlockState state, Level level, BlockPos pos, LivingEntity entity) {
        if (entity instanceof Player player && player.hasInfiniteMaterials()) {
            return true;
        }
        DisintegratorEfficiency efficiency = getEfficiency(stack);
        if (efficiency == DisintegratorEfficiency.OFF || !hasEnergy(stack, getMineCost(stack))) {
            return false;
        }
        return super.canDestroyBlock(stack, state, level, pos, entity);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miningEntity) {
        if (!level.isClientSide() && state.getDestroySpeed(level, pos) != 0.0F) {
            if (!(miningEntity instanceof Player player && player.hasInfiniteMaterials())) {
                consumeEnergy(stack, getMineCost(stack));
            }
        }
        return true;
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide()) {
            if (!(attacker instanceof Player player && player.hasInfiniteMaterials())) {
                consumeEnergy(stack, getAttackCost(stack));
            }
        }
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, @org.jetbrains.annotations.Nullable T entity, Consumer<ItemStack> onBroken) {
        consumeEnergy(stack, amount * BASE_MINE_COST);
        return 0;
    }

    @Override
    public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.Entity entity, @org.jetbrains.annotations.Nullable net.minecraft.world.entity.EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        int damage = stack.getOrDefault(DataComponents.DAMAGE, 0);
        if (damage > 0) {
            stack.remove(DataComponents.DAMAGE);
            consumeEnergy(stack, damage * BASE_MINE_COST);
        }

        DisintegratorMode rawMode = stack.getOrDefault(ModDataComponents.MODE.get(), DisintegratorMode.DEFAULT);
        if (!rawMode.isUnlocked(stack)) {
            setMode(stack, DisintegratorMode.DEFAULT);
        }
    }

@Override
public InteractionResult useOn(UseOnContext context) {
    Level level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    ItemStack stack = context.getItemInHand();
    Player player = context.getPlayer();
    boolean isCreative = player != null && player.hasInfiniteMaterials();

    int cost = getActionCost(stack);
    if (getEfficiency(stack) == DisintegratorEfficiency.OFF || (!isCreative && !hasEnergy(stack, cost))) {
        return InteractionResult.PASS;
    }

    BlockState before = level.getBlockState(pos);
    DisintegratorMode mode = getMode(stack);

    switch (mode) {
        case DEFAULT, SILK_TOUCH -> {
            // Empty use right click
        }

        case UTILITY -> {
            InteractionResult axeResult = tryVanillaToolUseOn(context, Items.DIAMOND_AXE);
            if (axeResult.consumesAction()) {
                if (!level.isClientSide() && !isCreative && level.getBlockState(pos) != before) {
                    consumeEnergy(stack, cost);
                }
                return axeResult;
            }

            InteractionResult shovelResult = tryVanillaToolUseOn(context, Items.DIAMOND_SHOVEL);
            if (shovelResult.consumesAction()) {
                if (!level.isClientSide() && !isCreative && level.getBlockState(pos) != before) {
                    consumeEnergy(stack, cost);
                }
                return shovelResult;
            }
        }

        case HOE -> {
            InteractionResult hoeResult = tryVanillaToolUseOn(context, Items.DIAMOND_HOE);
            if (hoeResult.consumesAction()) {
                if (!level.isClientSide() && !isCreative && level.getBlockState(pos) != before) {
                    consumeEnergy(stack, cost);
                }
                return hoeResult;
            }
        }

        case SHEARS -> {
            InteractionResult shearsResult = tryVanillaToolUseOn(context, Items.SHEARS);
            if (shearsResult.consumesAction()) {
                if (!level.isClientSide() && !isCreative && level.getBlockState(pos) != before) {
                    consumeEnergy(stack, cost);
                }
                return shearsResult;
            }
        }
    }

    return super.useOn(context);
}

    private static InteractionResult tryVanillaToolUseOn(UseOnContext context, Item vanillaTool) {
        UseOnContext fakeContext = new UseOnContext(
                context.getLevel(),
                context.getPlayer(),
                context.getHand(),
                new ItemStack(vanillaTool),
                new net.minecraft.world.phys.BlockHitResult(
                        context.getClickLocation(),
                        context.getClickedFace(),
                        context.getClickedPos(),
                        context.isInside()
                )
        );
        return vanillaTool.useOn(fakeContext);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, net.minecraft.world.InteractionHand hand) {
        boolean isCreative = player.hasInfiniteMaterials();
        int cost = getActionCost(stack);

        if (getMode(stack) == DisintegratorMode.SHEARS
                && getEfficiency(stack) != DisintegratorEfficiency.OFF
                && (isCreative || hasEnergy(stack, cost))) {
            ItemStack fakeShears = new ItemStack(Items.SHEARS);
            InteractionResult result = fakeShears.interactLivingEntity(player, target, hand);
            if (result.consumesAction()) {
                if (!player.level().isClientSide() && !isCreative) {
                    consumeEnergy(stack, cost);
                }
                return result;
            }
        }
        return super.interactLivingEntity(stack, player, target, hand);
    }
    //#endregion
    

//#region Tooltip
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay tooltipDisplay, Consumer<Component> tooltipAdder, TooltipFlag flag) {
        tooltipAdder.accept(
            Component.translatable("item." + Disintegrator.MODID + ".disintegrator.desc")
                .withStyle(ChatFormatting.GRAY)
        );
            
        DisintegratorMode mode = getMode(stack);
        tooltipAdder.accept(
            Component.translatable(
                "tooltip." + Disintegrator.MODID + ".mode",
                mode.getDisplayName()
            ).withStyle(ChatFormatting.GOLD)
        );

        DisintegratorEfficiency efficiency = getEfficiency(stack);
        tooltipAdder.accept(
            Component.translatable(
                "tooltip." + Disintegrator.MODID + ".efficiency",
                efficiency.getMultiplierDisplayName()
            ).withStyle(ChatFormatting.AQUA)
        );

        tooltipAdder.accept(
            Component.translatable(
                "tooltip." + Disintegrator.MODID + ".stored_energy",
                AmountFormatter.formatEnergy(getStoredEnergy(stack), getCapacity(stack))
            ).withStyle(ChatFormatting.RED)
        );

        List<Component> modules = new ArrayList<>();

        addModuleToTooltip(stack, modules, ModItems.SILK_TOUCH_MODULE.get(), "silk_touch", 1);
        addModuleToTooltip(stack, modules, ModItems.HOE_MODULE.get(), "hoe", 1);
        addModuleToTooltip(stack, modules, ModItems.SHEARS_MODULE.get(), "shears", 1);
        addModuleToTooltip(stack, modules, ModItems.UTILITY_MODULE.get(), "utility", 1);
        addModuleToTooltip(stack, modules, ModItems.EFFICIENCY_MODULE.get(), "efficiency", MAX_EFFICIENCY_MODULES);
        addModuleToTooltip(stack, modules, ModItems.ENERGY_MODULE.get(), "energy", MAX_ENERGY_MODULES);
        addModuleToTooltip(stack, modules, ModItems.ENERGY_SAVING_MODULE.get(), "energy_saving", MAX_ENERGY_SAVING_MODULES);
        addModuleToTooltip(stack, modules, ModItems.FORTUNE_MODULE.get(), "fortune", MAX_FORTUNE_MODULES);
        addModuleToTooltip(stack, modules, ModItems.LOOTING_MODULE.get(), "looting", MAX_LOOTING_MODULES);
        addModuleToTooltip(stack, modules, ModItems.DAMAGE_MODULE.get(), "damage", MAX_DAMAGE_MODULES);
        addModuleToTooltip(stack, modules, ModItems.ATTACK_SPEED_MODULE.get(), "attack_speed", MAX_ATTACK_SPEED_MODULES);
        addModuleToTooltip(stack, modules, ModItems.SWEEP_MODULE.get(), "sweep", 1);

        if (!modules.isEmpty()) {
            Component joinedModules = ComponentUtils.formatList(modules, Component.literal(", "));
            tooltipAdder.accept(
                Component.translatable("tooltip." + Disintegrator.MODID + ".modules", joinedModules)
                    .withStyle(ChatFormatting.GRAY)
            );
        }
    }

    private static void addModuleToTooltip(ItemStack stack, List<Component> modules, Item moduleItem, String moduleKey, int maxCount) {
        int count = Mth.clamp(getInstalledModuleCount(stack, moduleItem), 0, maxCount);
        if (count > 0) {
            modules.add(formatModule(stack, moduleItem, moduleKey, count));
        }
    }

    private static Component formatModule(ItemStack stack, Item moduleItem, String moduleKey, int count) {
        MutableComponent name = Component.translatable("module." + Disintegrator.MODID + "." + moduleKey);
        if (count > 1) {
            name.append(" x" + count);
        }
        if (!isModuleEnabled(stack, moduleItem)) {
            name.withStyle(ChatFormatting.DARK_RED);
        }
        return name;
    }
    //#endregion
}