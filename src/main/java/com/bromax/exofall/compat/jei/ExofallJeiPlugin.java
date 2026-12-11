package com.bromax.exofall.compat.jei;

import com.bromax.exofall.Exofall;
import com.bromax.exofall.crafting.ContainerShellrockTable;
import com.bromax.exofall.crafting.ShellrockRecipe;
import com.bromax.exofall.registry.ModBlocks;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IDrawableStatic;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeCategory;
import mezz.jei.api.recipe.IRecipeCategoryRegistration;
import mezz.jei.api.recipe.IRecipeWrapper;
import mezz.jei.api.recipe.VanillaRecipeCategoryUid;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@JEIPlugin
public class ExofallJeiPlugin implements IModPlugin {
    public static final String SHELLROCK = Exofall.MOD_ID + ".shellrock_crafting";

    @Override
    public void registerCategories(IRecipeCategoryRegistration reg) {
        reg.addRecipeCategories(new Category(reg.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void register(IModRegistry reg) {
        List<Wrapper> recipes = new ArrayList<>();
        for (ShellrockRecipe r : ShellrockRecipe.all()) recipes.add(new Wrapper(r));
        reg.addRecipes(recipes, SHELLROCK);
        ItemStack table = new ItemStack(ModBlocks.SHELLROCK_CRAFTING_TABLE.get());
        reg.addRecipeCatalyst(table, SHELLROCK, VanillaRecipeCategoryUid.CRAFTING);
        reg.getRecipeTransferRegistry().addRecipeTransferHandler(ContainerShellrockTable.class, SHELLROCK,
                ContainerShellrockTable.GRID_START, ContainerShellrockTable.GRID * ContainerShellrockTable.GRID, ContainerShellrockTable.INV_START, 36);
        reg.getRecipeTransferRegistry().addRecipeTransferHandler(new GridTransfer());
    }

    /** Vanilla 3x3 recipes go into the top-left of the 5x5 grid. */
    static final class GridTransfer implements mezz.jei.api.recipe.transfer.IRecipeTransferInfo<ContainerShellrockTable> {
        @Override public Class<ContainerShellrockTable> getContainerClass() { return ContainerShellrockTable.class; }
        @Override public String getRecipeCategoryUid() { return VanillaRecipeCategoryUid.CRAFTING; }
        @Override public boolean canHandle(ContainerShellrockTable c) { return true; }

        @Override
        public List<net.minecraft.inventory.Slot> getRecipeSlots(ContainerShellrockTable c) {
            List<net.minecraft.inventory.Slot> out = new ArrayList<>();
            for (int y = 0; y < 3; y++) for (int x = 0; x < 3; x++) out.add(c.getSlot(ContainerShellrockTable.GRID_START + x + y * ContainerShellrockTable.GRID));
            return out;
        }

        @Override
        public List<net.minecraft.inventory.Slot> getInventorySlots(ContainerShellrockTable c) {
            List<net.minecraft.inventory.Slot> out = new ArrayList<>();
            for (int i = ContainerShellrockTable.INV_START; i < ContainerShellrockTable.INV_END; i++) out.add(c.getSlot(i));
            return out;
        }
    }

    static final class Wrapper implements IRecipeWrapper {
        final ShellrockRecipe recipe;

        Wrapper(ShellrockRecipe recipe) {
            this.recipe = recipe;
        }

        @Override
        public void getIngredients(IIngredients ing) {
            List<List<ItemStack>> inputs = new ArrayList<>();
            int g = ContainerShellrockTable.GRID;
            for (int y = 0; y < g; y++) {
                for (int x = 0; x < g; x++) {
                    Ingredient i = x < recipe.width && y < recipe.height ? recipe.ingredients.get(x + y * recipe.width) : Ingredient.EMPTY;
                    inputs.add(i == Ingredient.EMPTY ? Collections.emptyList() : Arrays.asList(i.getMatchingStacks()));
                }
            }
            ing.setInputLists(VanillaTypes.ITEM, inputs);
            ing.setOutput(VanillaTypes.ITEM, recipe.result());
        }
    }

    /** 5x5 grid, an arrow, the result. Every grid cell gets a slot (empty ones too) so "+" maps cell for cell. */
    static final class Category implements IRecipeCategory<Wrapper> {
        private static final int W = 150, H = 92, CELL = 18, OUT_X = 128, OUT_Y = 37;
        private static final ResourceLocation VANILLA = new ResourceLocation("minecraft", "textures/gui/container/crafting_table.png");
        private final IDrawable background, icon;
        private final IDrawableStatic slot, arrow;

        Category(IGuiHelper gui) {
            background = gui.createBlankDrawable(W, H);
            icon = gui.createDrawableIngredient(new ItemStack(ModBlocks.SHELLROCK_CRAFTING_TABLE.get()));
            slot = gui.getSlotDrawable();
            arrow = gui.createDrawable(VANILLA, 90, 35, 22, 15);
        }

        @Override public String getUid() { return SHELLROCK; }
        @Override public String getTitle() { return I18n.format("tile.exofall.shellrock_crafting_table.name"); }
        @Override public String getModName() { return "BROMAX's Exofall"; }
        @Override public IDrawable getBackground() { return background; }
        @Override public IDrawable getIcon() { return icon; }

        @Override
        public void drawExtras(Minecraft mc) {
            int g = ContainerShellrockTable.GRID;
            for (int y = 0; y < g; y++) for (int x = 0; x < g; x++) slot.draw(mc, x * CELL, y * CELL);
            slot.draw(mc, OUT_X - 1, OUT_Y - 1);
            arrow.draw(mc, 96, 38);
        }

        @Override
        public void setRecipe(IRecipeLayout layout, Wrapper w, IIngredients ing) {
            IGuiItemStackGroup items = layout.getItemStacks();
            int g = ContainerShellrockTable.GRID;
            items.init(0, false, OUT_X - 1, OUT_Y - 1);
            for (int y = 0; y < g; y++) for (int x = 0; x < g; x++) items.init(1 + x + y * g, true, x * CELL, y * CELL);
            items.set(0, ing.getOutputs(VanillaTypes.ITEM).get(0));
            List<List<ItemStack>> in = ing.getInputs(VanillaTypes.ITEM);
            for (int k = 0; k < in.size(); k++) items.set(1 + k, in.get(k));
        }
    }
}
