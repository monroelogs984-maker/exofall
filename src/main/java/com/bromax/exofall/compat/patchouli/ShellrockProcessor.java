package com.bromax.exofall.compat.patchouli;

import com.bromax.exofall.crafting.ShellrockRecipe;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import vazkii.patchouli.api.IComponentProcessor;
import vazkii.patchouli.api.IVariableProvider;
import vazkii.patchouli.api.PatchouliAPI;

/** Patchouli page for a Shellrock Crafting Table recipe: the 5x5 grid (centred), the result and its name. */
public class ShellrockProcessor implements IComponentProcessor {
    private ShellrockRecipe recipe;

    @Override
    public void setup(IVariableProvider<String> vars) {
        String id = vars.get("recipe");
        recipe = null;
        for (ShellrockRecipe r : ShellrockRecipe.all()) if (r.id.toString().equals(id)) recipe = r;
    }

    @Override
    public String process(String key) {
        if (recipe == null) return key.equals("title") ? "Missing recipe" : PatchouliAPI.instance.serializeItemStack(ItemStack.EMPTY);
        if (key.equals("out")) return PatchouliAPI.instance.serializeItemStack(recipe.result());
        if (key.equals("title")) return recipe.result().getDisplayName();
        if (key.startsWith("s")) {
            int i = Integer.parseInt(key.substring(1)), gx = i % 5, gy = i / 5;
            int ox = (5 - recipe.width) / 2, oy = (5 - recipe.height) / 2;
            int x = gx - ox, y = gy - oy;
            if (x < 0 || y < 0 || x >= recipe.width || y >= recipe.height) return PatchouliAPI.instance.serializeItemStack(ItemStack.EMPTY);
            Ingredient ing = recipe.ingredients.get(x + y * recipe.width);
            return ing == Ingredient.EMPTY ? PatchouliAPI.instance.serializeItemStack(ItemStack.EMPTY) : PatchouliAPI.instance.serializeIngredient(ing);
        }
        return null;
    }
}
