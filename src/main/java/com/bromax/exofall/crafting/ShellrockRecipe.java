package com.bromax.exofall.crafting;

import com.bromax.exofall.registry.ModRecipes;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSyntaxException;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A shaped recipe up to 5x5, only craftable in the Shellrock Crafting Table. JSON:
 * <pre>{"type": "exofall:shellrock_crafting", "pattern": ["A A", " B "], "key": {"A": ..., "B": ...},
 *  "result": {"item": "...", "count": 1}}</pre>
 * Like vanilla shaped recipes the pattern may sit anywhere in the grid and may be mirrored left-right.
 * The table also crafts every vanilla crafting recipe.
 */
public record ShellrockRecipe(ResourceLocation id, String group, int width, int height, NonNullList<Ingredient> ingredients,
                              ItemStack result, List<String> pattern, Map<Character, Ingredient> key) implements Recipe<CraftingContainer> {
    public static final int MAX = 5;

    @Override
    public boolean matches(CraftingContainer in, Level level) {
        for (int ox = 0; ox <= in.getWidth() - width; ox++) {
            for (int oy = 0; oy <= in.getHeight() - height; oy++) {
                if (matches(in, ox, oy, false) || matches(in, ox, oy, true)) return true;
            }
        }
        return false;
    }

    private boolean matches(CraftingContainer in, int ox, int oy, boolean mirror) {
        for (int y = 0; y < in.getHeight(); y++) {
            for (int x = 0; x < in.getWidth(); x++) {
                int rx = x - ox, ry = y - oy;
                Ingredient want = Ingredient.EMPTY;
                if (rx >= 0 && ry >= 0 && rx < width && ry < height) {
                    want = ingredients.get((mirror ? width - 1 - rx : rx) + ry * width);
                }
                if (!want.test(in.getItem(x + y * in.getWidth()))) return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(CraftingContainer in, RegistryAccess registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w >= width && h >= height;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return result;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return ingredients;
    }

    @Override
    public String getGroup() {
        return group;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.SHELLROCK_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.SHELLROCK_TYPE.get();
    }

    private static ShellrockRecipe build(ResourceLocation id, String group, List<String> pattern, Map<Character, Ingredient> key, ItemStack result) {
        int h = pattern.size();
        if (h == 0 || h > MAX) throw new JsonSyntaxException("pattern needs 1 to " + MAX + " rows");
        int w = pattern.get(0).length();
        if (w == 0 || w > MAX) throw new JsonSyntaxException("pattern rows need 1 to " + MAX + " characters");
        NonNullList<Ingredient> ings = NonNullList.withSize(w * h, Ingredient.EMPTY);
        for (int y = 0; y < h; y++) {
            String row = pattern.get(y);
            if (row.length() != w) throw new JsonSyntaxException("pattern rows must all be the same length");
            for (int x = 0; x < w; x++) {
                char c = row.charAt(x);
                if (c == ' ') continue;
                Ingredient ing = key.get(c);
                if (ing == null) throw new JsonSyntaxException("pattern uses '" + c + "', which is not in the key");
                ings.set(x + y * w, ing);
            }
        }
        return new ShellrockRecipe(id, group, w, h, ings, result, pattern, key);
    }

    public static final class Serializer implements RecipeSerializer<ShellrockRecipe> {
        @Override
        public ShellrockRecipe fromJson(ResourceLocation id, JsonObject json) {
            String group = GsonHelper.getAsString(json, "group", "");
            List<String> pattern = new ArrayList<>();
            for (JsonElement e : GsonHelper.getAsJsonArray(json, "pattern")) pattern.add(GsonHelper.convertToString(e, "pattern row"));
            Map<Character, Ingredient> key = new HashMap<>();
            for (Map.Entry<String, JsonElement> e : GsonHelper.getAsJsonObject(json, "key").entrySet()) {
                if (e.getKey().length() != 1 || e.getKey().equals(" ")) throw new JsonParseException("key symbols are one character, not space");
                Ingredient ing = Ingredient.fromJson(e.getValue(), false);
                key.put(e.getKey().charAt(0), ing);
            }
            ItemStack result = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
            return build(id, group, pattern, key, result);
        }

        @Override
        public ShellrockRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            String group = buf.readUtf();
            int w = buf.readVarInt(), h = buf.readVarInt();
            NonNullList<Ingredient> ings = NonNullList.withSize(w * h, Ingredient.EMPTY);
            for (int k = 0; k < ings.size(); k++) ings.set(k, Ingredient.fromNetwork(buf));
            ItemStack result = buf.readItem();
            return new ShellrockRecipe(id, group, w, h, ings, result, new ArrayList<>(), Map.of());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, ShellrockRecipe r) {
            buf.writeUtf(r.group);
            buf.writeVarInt(r.width);
            buf.writeVarInt(r.height);
            for (Ingredient ing : r.ingredients) ing.toNetwork(buf);
            buf.writeItem(r.result);
        }
    }
}
