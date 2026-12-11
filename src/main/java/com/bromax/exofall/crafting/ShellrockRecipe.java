package com.bromax.exofall.crafting;

import com.bromax.exofall.Exofall;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSyntaxException;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.JsonContext;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

import javax.annotation.Nullable;
import java.io.BufferedReader;
import java.nio.file.Files;
import java.util.*;

/**
 * A Shellrock Crafting Table recipe: shaped, up to 5x5, mirrorable. Loaded from assets/exofall/shellrock_recipes/
 * (1.12.2 has no data-driven custom recipe types, so the mod reads its own folder at init).
 */
public final class ShellrockRecipe {
    public static final int MAX = 5;
    private static final List<ShellrockRecipe> ALL = new ArrayList<>();

    public final ResourceLocation id;
    public final String group;
    public final int width, height;
    public final NonNullList<Ingredient> ingredients;
    private final ItemStack result;

    private ShellrockRecipe(ResourceLocation id, String group, int width, int height, NonNullList<Ingredient> ingredients, ItemStack result) {
        this.id = id;
        this.group = group;
        this.width = width;
        this.height = height;
        this.ingredients = ingredients;
        this.result = result;
    }

    public static List<ShellrockRecipe> all() {
        return Collections.unmodifiableList(ALL);
    }

    public ItemStack result() {
        return result.copy();
    }

    public boolean matches(InventoryCrafting in) {
        for (int ox = 0; ox <= in.getWidth() - width; ox++) {
            for (int oy = 0; oy <= in.getHeight() - height; oy++) {
                if (matches(in, ox, oy, false) || matches(in, ox, oy, true)) return true;
            }
        }
        return false;
    }

    private boolean matches(InventoryCrafting in, int ox, int oy, boolean mirror) {
        for (int y = 0; y < in.getHeight(); y++) {
            for (int x = 0; x < in.getWidth(); x++) {
                int rx = x - ox, ry = y - oy;
                Ingredient want = Ingredient.EMPTY;
                if (rx >= 0 && ry >= 0 && rx < width && ry < height) {
                    want = ingredients.get((mirror ? width - 1 - rx : rx) + ry * width);
                }
                if (!want.apply(in.getStackInRowAndColumn(x, y))) return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ lookup

    /** What the table makes from {@code in}: a table recipe first, then vanilla crafting. */
    public static ItemStack craft(InventoryCrafting in, World world) {
        for (ShellrockRecipe r : ALL) if (r.matches(in)) return r.result();
        IRecipe vanilla = CraftingManager.findMatchingRecipe(in, world);
        return vanilla == null ? ItemStack.EMPTY : vanilla.getCraftingResult(in);
    }

    /** Container items left in the grid (buckets and the like). */
    public static NonNullList<ItemStack> remaining(InventoryCrafting in, World world) {
        for (ShellrockRecipe r : ALL) if (r.matches(in)) return ForgeHooks.defaultRecipeGetRemainingItems(in);
        IRecipe vanilla = CraftingManager.findMatchingRecipe(in, world);
        return vanilla == null ? ForgeHooks.defaultRecipeGetRemainingItems(in) : vanilla.getRemainingItems(in);
    }

    // ------------------------------------------------------------------ loading

    public static void load() {
        ALL.clear();
        ModContainer mod = Loader.instance().getIndexedModList().get(Exofall.MOD_ID);
        JsonContext ctx = new JsonContext(Exofall.MOD_ID);
        CraftingHelper.findFiles(mod, "assets/" + Exofall.MOD_ID + "/shellrock_recipes", null, (root, file) -> {
            String name = root.relativize(file).toString();
            if (!name.endsWith(".json")) return true;
            // same ids as 1.20.1 (exofall:shellrock/<name>), which the guide's pages use
            ResourceLocation id = new ResourceLocation(Exofall.MOD_ID, "shellrock/" + name.substring(0, name.length() - 5).replace('\\', '/'));
            try (BufferedReader reader = Files.newBufferedReader(file)) {
                ALL.add(parse(id, JsonUtils.fromJson(CraftingHelper.GSON, reader, JsonObject.class), ctx));
            } catch (Exception e) {
                Exofall.LOGGER.error("Bad Shellrock recipe {}", id, e);
            }
            return true;
        }, true, true);
        ALL.sort(Comparator.comparing(r -> r.id.toString()));
        Exofall.LOGGER.info("Loaded {} Shellrock Crafting Table recipes", ALL.size());
    }

    private static ShellrockRecipe parse(ResourceLocation id, JsonObject json, JsonContext ctx) {
        String group = JsonUtils.getString(json, "group", "");
        List<String> pattern = new ArrayList<>();
        for (JsonElement e : JsonUtils.getJsonArray(json, "pattern")) pattern.add(JsonUtils.getString(e, "pattern row"));
        Map<Character, Ingredient> key = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : JsonUtils.getJsonObject(json, "key").entrySet()) {
            if (e.getKey().length() != 1 || e.getKey().equals(" ")) throw new JsonParseException("key symbols are one character, not space");
            key.put(e.getKey().charAt(0), CraftingHelper.getIngredient(e.getValue(), ctx));
        }
        ItemStack result = CraftingHelper.getItemStack(JsonUtils.getJsonObject(json, "result"), ctx);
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
        return new ShellrockRecipe(id, group, w, h, ings, result);
    }

    /** Dev self-test: every recipe, laid out at each offset and mirrored, must craft its own result. Returns the failures. */
    public static List<String> selfTest(World world) {
        List<String> bad = new ArrayList<>();
        net.minecraft.inventory.Container dummy = new net.minecraft.inventory.Container() {
            @Override public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer p) { return false; }
        };
        for (ShellrockRecipe r : ALL) {
            for (boolean mirror : new boolean[]{false, true}) {
                InventoryCrafting grid = new InventoryCrafting(dummy, MAX, MAX);
                int ox = MAX - r.width, oy = MAX - r.height;
                boolean missing = false;
                for (int y = 0; y < r.height; y++) {
                    for (int x = 0; x < r.width; x++) {
                        Ingredient ing = r.ingredients.get((mirror ? r.width - 1 - x : x) + y * r.width);
                        if (ing == Ingredient.EMPTY) continue;
                        ItemStack[] stacks = ing.getMatchingStacks();
                        if (stacks.length == 0) { missing = true; continue; }
                        grid.setInventorySlotContents(ox + x + (oy + y) * MAX, stacks[0].copy());
                    }
                }
                ItemStack out = craft(grid, world);
                if (missing || !ItemStack.areItemStacksEqual(out, r.result)) bad.add(r.id + (mirror ? " (mirrored)" : "") + (missing ? " empty ingredient" : " -> " + out));
            }
        }
        return bad;
    }

    @Nullable
    public static ShellrockRecipe byResult(ItemStack stack) {
        for (ShellrockRecipe r : ALL) if (ItemStack.areItemsEqual(r.result, stack)) return r;
        return null;
    }
}
