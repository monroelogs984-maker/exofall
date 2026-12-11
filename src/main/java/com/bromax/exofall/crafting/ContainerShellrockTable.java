package com.bromax.exofall.crafting;

import com.bromax.exofall.registry.ModBlocks;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.SPacketSetSlot;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

/** The Shellrock Crafting Table: a 5x5 grid that also takes vanilla recipes. */
public class ContainerShellrockTable extends Container {
    public static final int GRID = 5;
    public static final int RESULT = 0, GRID_START = 1, GRID_END = 1 + GRID * GRID, INV_START = GRID_END, INV_END = INV_START + 36;
    /** Slot positions in the screen texture. */
    public static final int GRID_X = 12, GRID_Y = 18, RESULT_X = 142, RESULT_Y = 54, INV_Y = 124;

    final InventoryCrafting craftMatrix = new InventoryCrafting(this, GRID, GRID);
    private final InventoryCraftResult craftResult = new InventoryCraftResult();
    private final World world;
    private final BlockPos pos;
    private final EntityPlayer player;

    public ContainerShellrockTable(InventoryPlayer inv, World world, BlockPos pos) {
        this.world = world;
        this.pos = pos;
        this.player = inv.player;
        addSlotToContainer(new ResultSlot(inv.player, craftMatrix, craftResult, 0, RESULT_X, RESULT_Y));
        for (int y = 0; y < GRID; y++) {
            for (int x = 0; x < GRID; x++) addSlotToContainer(new Slot(craftMatrix, x + y * GRID, GRID_X + x * 18, GRID_Y + y * 18));
        }
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 9; x++) addSlotToContainer(new Slot(inv, x + y * 9 + 9, 8 + x * 18, INV_Y + y * 18));
        }
        for (int x = 0; x < 9; x++) addSlotToContainer(new Slot(inv, x, 8 + x * 18, INV_Y + 58));
    }

    @Override
    public void onCraftMatrixChanged(IInventory inv) {
        if (world.isRemote || !(player instanceof EntityPlayerMP)) return;
        ItemStack out = ShellrockRecipe.craft(craftMatrix, world);
        craftResult.setInventorySlotContents(0, out);
        ((EntityPlayerMP) player).connection.sendPacket(new SPacketSetSlot(windowId, RESULT, out));
    }

    @Override
    public void onContainerClosed(EntityPlayer p) {
        super.onContainerClosed(p);
        if (!world.isRemote) clearContainer(p, world, craftMatrix);
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        return world.getBlockState(pos).getBlock() == ModBlocks.SHELLROCK_CRAFTING_TABLE.get()
                && p.getDistanceSq(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }

    @Override
    public boolean canMergeSlot(ItemStack stack, Slot slot) {
        return slot.inventory != craftResult && super.canMergeSlot(stack, slot);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer p, int index) {
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack(), copy = stack.copy();
        if (index == RESULT) {
            stack.getItem().onCreated(stack, world, p);
            if (!mergeItemStack(stack, INV_START, INV_END, true)) return ItemStack.EMPTY;
            slot.onSlotChange(stack, copy);
        } else if (index >= INV_START) {
            if (!mergeItemStack(stack, GRID_START, GRID_END, false)) {
                if (index < INV_END - 9) {
                    if (!mergeItemStack(stack, INV_END - 9, INV_END, false)) return ItemStack.EMPTY;
                } else if (!mergeItemStack(stack, INV_START, INV_END - 9, false)) {
                    return ItemStack.EMPTY;
                }
            }
        } else if (!mergeItemStack(stack, INV_START, INV_END, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
        else slot.onSlotChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        ItemStack taken = slot.onTake(p, stack);
        if (index == RESULT) p.dropItem(taken, false);
        return copy;
    }

    /** Vanilla's result slot only looks up remainders among crafting recipes; this one uses the table's lookup. */
    static final class ResultSlot extends SlotCrafting {
        private final InventoryCrafting grid;
        private final EntityPlayer player;

        ResultSlot(EntityPlayer player, InventoryCrafting grid, IInventory result, int index, int x, int y) {
            super(player, grid, result, index, x, y);
            this.grid = grid;
            this.player = player;
        }

        @Override
        public ItemStack onTake(EntityPlayer p, ItemStack stack) {
            onCrafting(stack);
            ForgeHooks.setCraftingPlayer(p);
            NonNullList<ItemStack> rest = ShellrockRecipe.remaining(grid, p.world);
            ForgeHooks.setCraftingPlayer(null);
            for (int slot = 0; slot < rest.size(); slot++) {
                ItemStack have = grid.getStackInSlot(slot);
                ItemStack left = rest.get(slot);
                if (!have.isEmpty()) {
                    grid.decrStackSize(slot, 1);
                    have = grid.getStackInSlot(slot);
                }
                if (!left.isEmpty()) {
                    if (have.isEmpty()) grid.setInventorySlotContents(slot, left);
                    else if (ItemStack.areItemsEqual(have, left) && ItemStack.areItemStackTagsEqual(have, left)) {
                        left.grow(have.getCount());
                        grid.setInventorySlotContents(slot, left);
                    } else if (!player.inventory.addItemStackToInventory(left)) {
                        player.dropItem(left, false);
                    }
                }
            }
            return stack;
        }
    }
}
