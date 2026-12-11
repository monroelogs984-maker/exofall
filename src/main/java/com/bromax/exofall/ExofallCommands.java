package com.bromax.exofall;

import com.bromax.exofall.port.DeferredItem;
import com.bromax.exofall.registry.ModItems;
import net.minecraft.block.Block;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** /exofall: dev and test commands (op only). */
public class ExofallCommands extends CommandBase {
    @Override
    public String getName() {
        return "exofall";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/exofall <blocks|locate [style|any] [tp|side|in]|meteors|dungeon>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) throw new WrongUsageException(getUsage(sender));
        switch (args[0]) {
            case "blocks":
                blocks(getCommandSenderAsPlayer(sender));
                break;
            case "locate":
                locate(sender, args.length > 1 && !args[1].equals("any") ? args[1] : null, args.length > 2 ? args[2] : "");
                break;
            case "dungeon": {
                com.bromax.exofall.world.MeteorPiece m = nearest(sender);
                if (m == null) { sender.sendMessage(new TextComponentString("Not near a meteor")); break; }
                for (String line : com.bromax.exofall.world.dungeon.DungeonCheck.run(sender.getEntityWorld(), m)) {
                    sender.sendMessage(new TextComponentString(line));
                }
                break;
            }
            case "meteors":
                sender.sendMessage(new TextComponentString(com.bromax.exofall.world.MeteorGen.carves + " region carves, avg "
                        + (com.bromax.exofall.world.MeteorGen.carves == 0 ? 0 : com.bromax.exofall.world.MeteorGen.carveNanos / com.bromax.exofall.world.MeteorGen.carves / 1000000) + " ms"));
                for (com.bromax.exofall.world.MeteorPiece m : com.bromax.exofall.world.MeteorStore.get(sender.getEntityWorld()).all()) {
                    sender.sendMessage(new TextComponentString(m.style().getSerializedName() + " r=" + m.radius() + " at " + m.centre().getX() + " " + m.centre().getY() + " " + m.centre().getZ()));
                }
                break;
            case "loottest": {
                // dev: loads and rolls every Exofall loot table, and counts recipes and advancements
                net.minecraft.world.WorldServer ws = (net.minecraft.world.WorldServer) sender.getEntityWorld();
                net.minecraftforge.fml.common.ModContainer mod = net.minecraftforge.fml.common.Loader.instance().getIndexedModList().get(Exofall.MOD_ID);
                java.util.List<String> bad = new java.util.ArrayList<>();
                int[] n = {0};
                net.minecraftforge.common.crafting.CraftingHelper.findFiles(mod, "assets/exofall/loot_tables", null, (root, file) -> {
                    String name = root.relativize(file).toString();
                    if (!name.endsWith(".json")) return true;
                    net.minecraft.util.ResourceLocation id = new net.minecraft.util.ResourceLocation(Exofall.MOD_ID, name.substring(0, name.length() - 5));
                    net.minecraft.world.storage.loot.LootTable t = ws.getLootTableManager().getLootTableFromLocation(id);
                    int items = 0;
                    if (t != net.minecraft.world.storage.loot.LootTable.EMPTY_LOOT_TABLE) {
                        net.minecraft.world.storage.loot.LootContext ctx = new net.minecraft.world.storage.loot.LootContext.Builder(ws)
                                .withPlayer((sender instanceof net.minecraft.entity.player.EntityPlayer ? (net.minecraft.entity.player.EntityPlayer) sender : null)).withLuck(100).build();
                        for (int i = 0; i < 20; i++) items += t.generateLootForPools(ws.rand, ctx).size();
                    }
                    if (t == net.minecraft.world.storage.loot.LootTable.EMPTY_LOOT_TABLE) bad.add(id + " (failed to load)");
                    n[0]++;
                    Exofall.LOGGER.info("loottest {} -> {} items in 20 rolls", id, items);
                    return true;
                }, true, true);
                int adv = 0;
                for (net.minecraft.advancements.Advancement a : ws.getAdvancementManager().getAdvancements()) if (a.getId().getResourceDomain().equals(Exofall.MOD_ID)) adv++;
                int recipes = 0;
                for (net.minecraft.item.crafting.IRecipe r : net.minecraftforge.fml.common.registry.ForgeRegistries.RECIPES) if (r.getRegistryName().getResourceDomain().equals(Exofall.MOD_ID)) recipes++;
                for (String b : com.bromax.exofall.crafting.ShellrockRecipe.selfTest(ws)) sender.sendMessage(new TextComponentString("shellrock FAIL " + b));
                sender.sendMessage(new TextComponentString("loot tables " + n[0] + ", failed " + bad + "; advancements " + adv
                        + "; recipes " + recipes + "; shellrock " + com.bromax.exofall.crafting.ShellrockRecipe.all().size()));
                break;
            }
            case "table": {
                // dev: places a Shellrock table under the player and opens it
                EntityPlayerMP p = getCommandSenderAsPlayer(sender);
                net.minecraft.util.math.BlockPos at = new net.minecraft.util.math.BlockPos(p).down();
                p.world.setBlockState(at, com.bromax.exofall.registry.ModBlocks.SHELLROCK_CRAFTING_TABLE.get().getDefaultState());
                p.openGui(Exofall.instance, 0, p.world, at.getX(), at.getY(), at.getZ());
                break;
            }
            case "dump": {
                // dev: registry names, for checking converted data files (tools/data_1122.py)
                java.util.List<String> out = new java.util.ArrayList<>();
                for (net.minecraft.item.Item i : net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS) out.add("item " + i.getRegistryName() + (i.getHasSubtypes() ? " subtypes" : ""));
                for (net.minecraft.block.Block b : net.minecraftforge.fml.common.registry.ForgeRegistries.BLOCKS) out.add("block " + b.getRegistryName());
                for (net.minecraft.enchantment.Enchantment e : net.minecraftforge.fml.common.registry.ForgeRegistries.ENCHANTMENTS) out.add("enchant " + e.getRegistryName());
                for (net.minecraft.potion.Potion e : net.minecraftforge.fml.common.registry.ForgeRegistries.POTIONS) out.add("potion " + e.getRegistryName());
                for (net.minecraftforge.fml.common.registry.EntityEntry e : net.minecraftforge.fml.common.registry.ForgeRegistries.ENTITIES) out.add("entity " + e.getRegistryName());
                try {
                    java.nio.file.Files.write(java.nio.file.Paths.get("exofall_registry.txt"), out);
                } catch (java.io.IOException e) {
                    throw new net.minecraft.command.CommandException(e.toString());
                }
                sender.sendMessage(new TextComponentString("dumped " + out.size() + " names"));
                break;
            }
            default:
                throw new WrongUsageException(getUsage(sender));
        }
    }

    /** The meteor whose box holds the sender, or null. */
    private static com.bromax.exofall.world.MeteorPiece nearest(ICommandSender sender) {
        BlockPos p = sender.getPosition();
        for (com.bromax.exofall.world.MeteorPiece m : com.bromax.exofall.world.MeteorGen.near(sender.getEntityWorld(), p.getX(), p.getZ(), 200)) {
            if (m.box().isInside(p.getX(), m.centre().getY(), p.getZ())) return m;
        }
        return null;
    }

    /**
     * Nearest meteor (of a style, if given), searching grid cells outward from the sender. Deciding a new cell
     * generates throwaway terrain, so the search stops 12 cells out.
     */
    private static void locate(ICommandSender sender, String style, String mode) {
        World world = sender.getEntityWorld();
        BlockPos at = sender.getPosition();
        int span = com.bromax.exofall.world.MeteorGen.SPACING * 16;
        int ccx = Math.floorDiv(at.getX(), span), ccz = Math.floorDiv(at.getZ(), span);
        com.bromax.exofall.world.MeteorPiece best = null;
        double bestD = Double.MAX_VALUE;
        for (int ring = 0; ring <= 12 && best == null; ring++) {
            for (int dx = -ring; dx <= ring; dx++) for (int dz = -ring; dz <= ring; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                com.bromax.exofall.world.MeteorPiece m = com.bromax.exofall.world.MeteorGen.meteorInCell(world, ccx + dx, ccz + dz);
                if (m == null || style != null && !m.style().getSerializedName().equals(style)) continue;
                double d = m.centre().distanceSq(at);
                if (d < bestD) { bestD = d; best = m; }
            }
        }
        if (best == null) {
            sender.sendMessage(new TextComponentString("[Exofall] no meteor found within 12 cells"));
            return;
        }
        BlockPos c = best.centre();
        sender.sendMessage(new TextComponentString("[Exofall] " + best.style().getSerializedName() + " meteor r=" + best.radius()
                + " at " + c.getX() + " " + c.getY() + " " + c.getZ() + " (" + (int) Math.sqrt(bestD) + " blocks)"));
        if (!mode.isEmpty() && sender.getCommandSenderEntity() instanceof net.minecraft.entity.player.EntityPlayerMP) {
            net.minecraft.entity.player.EntityPlayerMP p = (net.minecraft.entity.player.EntityPlayerMP) sender.getCommandSenderEntity();
            p.capabilities.isFlying = true;
            p.sendPlayerAbilities();
            int r = best.radius();
            if (mode.equals("side")) p.connection.setPlayerLocation(c.getX() - 2.6 * r, c.getY() + 0.7 * r, c.getZ() + 0.5, -90, 15);
            else if (mode.equals("in")) p.connection.setPlayerLocation(c.getX() + 0.5, best.baseFloor() + 10, c.getZ() - 0.5 * r, 0, 12);
            else p.connection.setPlayerLocation(c.getX() + 0.5, c.getY() + r + 30, c.getZ() + 0.5, 0, 90);
        }
    }

    /** Lays every Exofall block item out in rows of 12 on a glowmarl-and-stone floor south of the player. */
    private static void blocks(EntityPlayerMP player) {
        World world = player.world;
        BlockPos origin = player.getPosition().add(-6, -1, 3);
        List<Block> blocks = new ArrayList<>();
        for (DeferredItem<? extends Item> h : ModItems.ITEMS.getEntries()) {
            if (h.get() instanceof ItemBlock) blocks.add(((ItemBlock) h.get()).getBlock());
        }
        int i = 0;
        for (Block b : blocks) {
            int x = (i % 12) * 2, z = (i / 12) * 2;
            BlockPos floor = origin.add(x, 0, z);
            world.setBlockState(floor, com.bromax.exofall.registry.ModBlocks.GLOWMARL.get().getDefaultState(), 2);
            BlockPos at = floor.up();
            String id = b.getRegistryName().getResourcePath();
            if (id.contains("lanternpod") || id.contains("weepvine") || id.contains("glowmoss") || id.contains("rootlace")) {
                world.setBlockState(at.up(2), com.bromax.exofall.registry.ModBlocks.CHITINSTONE.get().getDefaultState(), 2);
                at = at.up();
            }
            if (id.equals("bladderpad") || id.equals("driftmoss")) world.setBlockState(at.down(), net.minecraft.init.Blocks.WATER.getDefaultState(), 2);
            if (b instanceof com.bromax.exofall.block.AlienDoublePlantBlock) {
                ((com.bromax.exofall.block.AlienDoublePlantBlock) b).placeAt(world, at, 2);
            } else if (b instanceof net.minecraft.block.BlockDoor) {
                world.setBlockState(at, b.getDefaultState(), 2);
                world.setBlockState(at.up(), b.getDefaultState().withProperty(net.minecraft.block.BlockDoor.HALF, net.minecraft.block.BlockDoor.EnumDoorHalf.UPPER), 2);
            } else {
                world.setBlockState(at, b.getDefaultState(), 2);
            }
            i++;
        }
        player.sendMessage(new TextComponentString("[Exofall] placed " + i + " blocks"));
    }
}
