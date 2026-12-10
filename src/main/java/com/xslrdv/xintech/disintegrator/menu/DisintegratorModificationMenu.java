package com.xslrdv.xintech.disintegrator.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

import com.xslrdv.xintech.disintegrator.item.DisintegratorItem;
import com.xslrdv.xintech.disintegrator.item.DisintegratorModuleItem;
import com.xslrdv.xintech.disintegrator.registry.ModDataComponents;
import com.xslrdv.xintech.disintegrator.registry.ModMenus;

public class DisintegratorModificationMenu extends AbstractContainerMenu {
    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;
    public static final int ENERGY_SLOT = 2;
    private static final int CONTAINER_SLOTS = 3;

    public static final int INSTALL_DURATION = 20; // 1 sec, default 20 tick = 1 sec
    public static final int TOGGLE_MODULE_BUTTON_OFFSET = 1000;

    public static final int REDSTONE_ENERGY = 200; // FE per 1 Redstone

    private final Player player;
    private final InteractionHand hand;
    private final int lockedHotbarSlot;
    private final SimpleContainer ioContainer;
    private final ContainerData data;

    private int installProgress = 0;
    private int syncedEnergy = 0;
    private int syncedCapacity = 0;

    // Client
    public DisintegratorModificationMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, NeoForgeStreamCodecs.enumCodec(InteractionHand.class).decode(extraData));
    }

    // Server
    public DisintegratorModificationMenu(int containerId, Inventory playerInventory, InteractionHand hand) {
        super(ModMenus.DISINTEGRATOR_MODIFICATION.get(), containerId);
        this.player = playerInventory.player;
        this.hand = hand;
        this.lockedHotbarSlot = hand == InteractionHand.MAIN_HAND ? playerInventory.getSelectedSlot() : -1;

        this.ioContainer = new SimpleContainer(CONTAINER_SLOTS) {
            @Override
            public void setChanged() {
                super.setChanged();
                if (!canProcessInput()) {
                    installProgress = 0;
                }
            }
        };

        this.data = new ContainerData() {
            @Override
            public int get(int index) {
                ItemStack stack = getDisintegratorStack();
                int energy = player.level().isClientSide() ? syncedEnergy : DisintegratorItem.getStoredEnergy(stack);
                int capacity = player.level().isClientSide() ? syncedCapacity : DisintegratorItem.getCapacity(stack);

                return switch (index) {
                    case 0 -> installProgress;
                    case 1 -> INSTALL_DURATION;
                    case 2 -> energy & 0xFFFF;
                    case 3 -> (energy >>> 16) & 0xFFFF;
                    case 4 -> capacity & 0xFFFF;
                    case 5 -> (capacity >>> 16) & 0xFFFF;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
                int part = value & 0xFFFF;
                switch (index) {
                    case 0 -> installProgress = value;
                    case 2 -> syncedEnergy = (syncedEnergy & 0xFFFF0000) | part;
                    case 3 -> syncedEnergy = (syncedEnergy & 0x0000FFFF) | (part << 16);
                    case 4 -> syncedCapacity = (syncedCapacity & 0xFFFF0000) | part;
                    case 5 -> syncedCapacity = (syncedCapacity & 0x0000FFFF) | (part << 16);
                }
            }

            @Override
            public int getCount() {
                return 6;
            }
        };
        this.addDataSlots(this.data);

        this.addSlot(new Slot(this.ioContainer, INPUT_SLOT, 8, 18) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return canInstallModule(stack);
            }
        });

        this.addSlot(new Slot(this.ioContainer, OUTPUT_SLOT, 8, 51) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        this.addSlot(new Slot(this.ioContainer, ENERGY_SLOT, 142, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isEnergySlotItem(stack);
            }

            @Override
            public int getMaxStackSize(ItemStack stack) {
                return isRedstoneFuel(stack) ? stack.getMaxStackSize() : 1;
            }
        });

        addPlayerInventory(playerInventory);
        addPlayerHotbar(playerInventory);
    }


    //#region Energy
    public int getStoredEnergy() {
        if (!this.player.level().isClientSide()) {
            return DisintegratorItem.getStoredEnergy(getDisintegratorStack());
        }
        return this.syncedEnergy;
    }

    public int getMaxEnergy() {
        if (!this.player.level().isClientSide()) {
            return DisintegratorItem.getCapacity(getDisintegratorStack());
        }
        return this.syncedCapacity;
    }

    public static boolean isRedstoneFuel(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Items.REDSTONE);
    }

    public static boolean isEnergyItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        EnergyHandler handler = stack.getCapability(Capabilities.Energy.ITEM, ItemAccess.forStack(stack));
        return handler != null && handler.getCapacityAsInt() > 0;
    }

    public static boolean isEnergySlotItem(ItemStack stack) {
        return isEnergyItem(stack) || isRedstoneFuel(stack);
    }

    private void chargeFromBatterySlot() {
        ItemStack disintegrator = getDisintegratorStack();
        ItemStack fuelOrBattery = this.ioContainer.getItem(ENERGY_SLOT);
        if (disintegrator.isEmpty() || fuelOrBattery.isEmpty()) {
            return;
        }

        int stored = DisintegratorItem.getStoredEnergy(disintegrator);
        int capacity = DisintegratorItem.getCapacity(disintegrator);
        int needed = capacity - stored;
        if (needed <= 0) {
            return; // full energy, nothing to get, left in slot
        }

        // Charge from Redstone
        if (isRedstoneFuel(fuelOrBattery)) {
            fuelOrBattery.shrink(1);
            DisintegratorItem.setStoredEnergy(disintegrator, stored + REDSTONE_ENERGY);
            this.ioContainer.setChanged();
            return;
        }

        // Charge from FE items
        SimpleContainer tempSlot = new SimpleContainer(fuelOrBattery.copy());
        ItemAccess slotAccess = ItemAccess.forHandlerIndex(VanillaContainerWrapper.of(tempSlot), 0);
        EnergyHandler handler = slotAccess.getCapability(Capabilities.Energy.ITEM);
        if (handler == null) {
            return;
        }

        int maxTransfer = Math.min(needed, DisintegratorItem.MAX_RECEIVE);
        try (Transaction tx = Transaction.openRoot()) {
            int extracted = handler.extract(maxTransfer, tx);
            if (extracted > 0) {
                DisintegratorItem.setStoredEnergy(disintegrator, stored + extracted);
                tx.commit();
                this.ioContainer.setItem(ENERGY_SLOT, tempSlot.getItem(0));
                this.ioContainer.setChanged();
            }
        }
    }
    //#endregion

    public ItemStack getDisintegratorStack() {
        return this.player.getItemInHand(this.hand);
    }

    public int getInstallProgress() {
        return this.data.get(0);
    }

    public int getInstallDuration() {
        return this.data.get(1);
    }

    public boolean canInstallModule(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof DisintegratorModuleItem moduleItem)) {
            return false;
        }
        int installedCount = getInstalledCount(stack.getItem());
        return installedCount < moduleItem.getMaxInstalledCount();
    }

    public int getInstalledCount(Item moduleItem) {
        for (ItemStack installed : getInstalledModules()) {
            if (installed.is(moduleItem)) {
                return installed.getCount();
            }
        }
        return 0;
    }

    private boolean canProcessInput() {
        ItemStack input = this.ioContainer.getItem(INPUT_SLOT);
        return !input.isEmpty() && canInstallModule(input);
    }

    // Called BY the SERVER every tick while the container is open
    @Override
    public void broadcastChanges() {
        if (!this.player.level().isClientSide()) {
            if (canProcessInput()) {
                this.installProgress++;
                if (this.installProgress >= INSTALL_DURATION) {
                    this.installProgress = 0;
                    ItemStack input = this.ioContainer.getItem(INPUT_SLOT);
                    ItemStack oneModule = input.split(1);
                    addModuleToDisintegrator(oneModule);
                    this.ioContainer.setChanged();
                }
            } else if (this.installProgress != 0) {
                this.installProgress = 0;
            }

            chargeFromBatterySlot();
        }
        super.broadcastChanges();
    }

    private void addModuleToDisintegrator(ItemStack newModule) {
        List<ItemStack> modules = getInstalledModules();
        boolean merged = false;

        for (ItemStack existing : modules) {
            if (ItemStack.isSameItemSameComponents(existing, newModule)) {
                existing.grow(newModule.getCount());
                merged = true;
                break;
            }
        }

        if (!merged) {
            modules.add(newModule);
        }

        saveModules(modules);
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        List<ItemStack> modules = getInstalledModules();

        // Shift + Right-click = Toggle module on/off
        if (buttonId >= TOGGLE_MODULE_BUTTON_OFFSET) {
            int index = buttonId - TOGGLE_MODULE_BUTTON_OFFSET;
            if (index < 0 || index >= modules.size()) {
                return false;
            }

            Item moduleItem = modules.get(index).getItem();
            ItemStack disintegrator = getDisintegratorStack();
            DisintegratorItem.toggleModule(disintegrator, moduleItem);

            // Recalculating energy, mode, and efficiency constraints
            DisintegratorItem.setEfficiency(disintegrator, DisintegratorItem.getEfficiency(disintegrator));
            DisintegratorItem.setMode(disintegrator, DisintegratorItem.getMode(disintegrator));
            DisintegratorItem.setStoredEnergy(disintegrator, DisintegratorItem.getStoredEnergy(disintegrator));

            super.broadcastChanges();
            return true;
        }

        // Shift + Left Click = Remove module
        if (buttonId < 0 || buttonId >= modules.size()) {
            return false;
        }

        ItemStack selected = modules.get(buttonId);
        ItemStack output = this.ioContainer.getItem(OUTPUT_SLOT);

        if (output.isEmpty()) {
            this.ioContainer.setItem(OUTPUT_SLOT, selected.copyWithCount(1));
        } else if (ItemStack.isSameItemSameComponents(output, selected) && output.getCount() < output.getMaxStackSize()) {
            output.grow(1);
            this.ioContainer.setChanged();
        } else {
            return false;
        }

        Item removedItem = selected.getItem();
        selected.shrink(1);
        if (selected.isEmpty()) {
            modules.remove(buttonId);
            // If the module has been completely removed, reset its state to "enabled", for next time use 
            DisintegratorItem.setModuleEnabled(getDisintegratorStack(), removedItem, true);
        }

        saveModules(modules);
        return true;
    }

    public List<ItemStack> getInstalledModules() {
        ItemStack stack = getDisintegratorStack();
        ItemContainerContents contents = stack.getOrDefault(
                ModDataComponents.MODULES.get(), ItemContainerContents.EMPTY);
        List<ItemStack> list = new ArrayList<>();
        for (ItemStackTemplate template : contents.nonEmptyItems()) {
            list.add(template.create());
        }
        return list;
    }

    private void saveModules(List<ItemStack> modules) {
        ItemStack stack = getDisintegratorStack();
        if (modules.isEmpty()) {
            stack.set(ModDataComponents.MODULES.get(), ItemContainerContents.EMPTY);
        } else {
            stack.set(ModDataComponents.MODULES.get(), ItemContainerContents.fromItems(modules));
        }

        DisintegratorItem.setEfficiency(stack, DisintegratorItem.getEfficiency(stack));
        DisintegratorItem.setMode(stack, DisintegratorItem.getMode(stack));
        DisintegratorItem.setStoredEnergy(stack, DisintegratorItem.getStoredEnergy(stack));
        
        super.broadcastChanges();
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.clearContainer(player, this.ioContainer);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot sourceSlot = this.slots.get(index);
        if (sourceSlot == null || !sourceSlot.hasItem()) return ItemStack.EMPTY;
        ItemStack sourceStack = sourceSlot.getItem();
        ItemStack copyOfSourceStack = sourceStack.copy();

        if (index < CONTAINER_SLOTS) {
            if (!moveItemStackTo(sourceStack, CONTAINER_SLOTS, CONTAINER_SLOTS + 36, true)) return ItemStack.EMPTY;
        } else {
            if (canInstallModule(sourceStack)) {
                if (!moveItemStackTo(sourceStack, INPUT_SLOT, INPUT_SLOT + 1, false)) return ItemStack.EMPTY;
            } else if (isEnergySlotItem(sourceStack)) {
                if (!moveItemStackTo(sourceStack, ENERGY_SLOT, ENERGY_SLOT + 1, false)) return ItemStack.EMPTY;
            } else if (index < CONTAINER_SLOTS + 27) {
                if (!moveItemStackTo(sourceStack, CONTAINER_SLOTS + 27, CONTAINER_SLOTS + 36, false)) return ItemStack.EMPTY;
            } else if (index < CONTAINER_SLOTS + 36) {
                if (!moveItemStackTo(sourceStack, CONTAINER_SLOTS, CONTAINER_SLOTS + 27, false)) return ItemStack.EMPTY;
            }
        }

        if (sourceStack.isEmpty()) {
            sourceSlot.set(ItemStack.EMPTY);
        } else {
            sourceSlot.setChanged();
        }
        return copyOfSourceStack;
    }

    @Override
    public boolean stillValid(Player player) {
        ItemStack stack = getDisintegratorStack();
        return !stack.isEmpty() && stack.getItem() instanceof DisintegratorItem;
    }

    private void addPlayerInventory(Inventory playerInventory) {
        for (int i = 0; i < 3; ++i) {
            for (int l = 0; l < 9; ++l) {
                this.addSlot(new Slot(playerInventory, l + i * 9 + 9, 8 + l * 18, 84 + i * 18));
            }
        }
    }

    private void addPlayerHotbar(Inventory playerInventory) {
        for (int i = 0; i < 9; ++i) {
            final int slotIndex = i;
            this.addSlot(new Slot(playerInventory, i, 8 + i * 18, 142) {
                @Override
                public boolean mayPickup(Player player) {
                    return slotIndex != lockedHotbarSlot && super.mayPickup(player);
                }
            });
        }
    }
}