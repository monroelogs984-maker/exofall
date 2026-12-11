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
        return "/exofall <blocks>";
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
            default:
                throw new WrongUsageException(getUsage(sender));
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
