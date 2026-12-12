package com.bromax.exofall.client.dev;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Dev-only scripted client run: {@code -Dexofall.dev.steps="cmd:/time set 6000;wait:20;cam:x,y,z,yaw,pitch;shot:name"}.
 * Opens a world ({@code -Dexofall.dev.world=flat|default}, {@code -Dexofall.dev.seed=N}), runs the steps in order,
 * saves screenshots to screenshots/, and quits. Steps: cmd (chat command), wait (ticks), cam (teleport + look,
 * relative to the spawn point when prefixed with ~), shot (screenshot), gui (true/false: show the HUD).
 */
public final class DevHarness {
    private static final Deque<String> steps = new ArrayDeque<>();
    private static boolean launched;
    private static int worldTicks, wait;
    private static String pendingShot;
    private static double sx, sy, sz;

    public static void initIfRequested() {
        String spec = System.getProperty("exofall.dev.steps");
        if (spec == null || spec.isEmpty()) return;
        for (String s : spec.split(";")) if (!s.trim().isEmpty()) steps.add(s.trim());
        MinecraftForge.EVENT_BUS.register(DevHarness.class);
    }

    @SubscribeEvent
    public static void onGui(GuiOpenEvent event) {
        if (launched || !(event.getGui() instanceof GuiMainMenu)) return;
        launched = true;
        Minecraft.getMinecraft().addScheduledTask(() -> {
            boolean flat = !"default".equals(System.getProperty("exofall.dev.world", "flat"));
            long seed = Long.getLong("exofall.dev.seed", 0L);
            String name = System.getProperty("exofall.dev.save", "exofall_dev");
            WorldSettings settings = new WorldSettings(seed, GameType.CREATIVE, true, false, flat ? WorldType.FLAT : WorldType.DEFAULT).enableCommands();
            Minecraft.getMinecraft().launchIntegratedServer(name, name, settings);
        });
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (player == null || mc.world == null) return;
        if (++worldTicks == 40) {
            sx = Math.floor(player.posX);
            sy = Math.floor(player.posY);
            sz = Math.floor(player.posZ);
            player.sendChatMessage("/gamerule doDaylightCycle false");
            player.sendChatMessage("/gamerule doMobSpawning false");
            player.sendChatMessage("/time set 6000");
            player.capabilities.isFlying = true;
            player.sendPlayerAbilities();
        }
        if (worldTicks < 60 || pendingShot != null) return;
        if (wait > 0) {
            wait--;
            return;
        }
        String step = steps.poll();
        if (step == null) {
            mc.shutdown();
            return;
        }
        int c = step.indexOf(':');
        String kind = c < 0 ? step : step.substring(0, c), arg = c < 0 ? "" : step.substring(c + 1);
        switch (kind) {
            case "book":
                // dev: open the Patchouli guide (client side)
                vazkii.patchouli.api.PatchouliAPI.instance.openBookGUI(new net.minecraft.util.ResourceLocation("exofall", "guide"));
                if (!arg.isEmpty()) {   // book:<entry>@<spread>, e.g. book:gear/baubles@1 (Patchouli 1.0 internals, dev only)
                    String[] ep = arg.split("@");
                    vazkii.patchouli.common.book.Book b = vazkii.patchouli.common.book.BookRegistry.INSTANCE.books.get(new net.minecraft.util.ResourceLocation("exofall", "guide"));
                    vazkii.patchouli.client.book.BookEntry e = b.contents.entries.get(new net.minecraft.util.ResourceLocation("exofall", ep[0]));
                    if (e != null) b.contents.openLexiconGui(new vazkii.patchouli.client.book.gui.GuiBookEntry(b, e, ep.length > 1 ? Integer.parseInt(ep[1]) : 0), false);
                    else com.bromax.exofall.Exofall.LOGGER.error("dev: no guide entry {}; have {}", ep[0], b.contents.entries.keySet());
                }
                break;
            case "cmd":
                player.sendChatMessage(arg);
                wait = 2;
                break;
            case "wait":
                wait = Integer.parseInt(arg);
                break;
            case "gui":
                mc.gameSettings.hideGUI = !Boolean.parseBoolean(arg);
                break;
            case "cam": {
                String[] p = arg.split(",");
                double x = coord(p[0], sx), y = coord(p[1], sy), z = coord(p[2], sz);
                float yaw = Float.parseFloat(p[3]), pitch = Float.parseFloat(p[4]);
                player.capabilities.isFlying = true;
                player.sendPlayerAbilities();
                player.sendChatMessage(String.format(java.util.Locale.ROOT, "/tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
                wait = 10;
                break;
            }
            case "shot":
                pendingShot = arg;
                break;
            case "view":
                // view:0 first person, 1 behind, 2 in front
                mc.gameSettings.thirdPersonView = Integer.parseInt(arg);
                wait = 3;
                break;
            case "close":
                mc.displayGuiScreen(null);
                wait = 3;
                break;
            case "creative": {
                // creative:<tab label>@<scroll 0..1>: the creative inventory on a tab, to look at item icons
                String[] tp = arg.split("@");
                net.minecraft.client.gui.inventory.GuiContainerCreative gui = new net.minecraft.client.gui.inventory.GuiContainerCreative(player);
                mc.displayGuiScreen(gui);
                for (net.minecraft.creativetab.CreativeTabs tab : net.minecraft.creativetab.CreativeTabs.CREATIVE_TAB_ARRAY) {
                    if (tab != null && tab.getTabLabel().equals(tp[0])) {
                        try {
                            java.lang.reflect.Method m = net.minecraftforge.fml.relauncher.ReflectionHelper.findMethod(
                                    net.minecraft.client.gui.inventory.GuiContainerCreative.class, "setCurrentCreativeTab", "func_147050_b",
                                    net.minecraft.creativetab.CreativeTabs.class);
                            m.invoke(gui, tab);
                        } catch (ReflectiveOperationException e) {
                            com.bromax.exofall.Exofall.LOGGER.error("dev: creative tab", e);
                        }
                    }
                }
                if (tp.length > 1) {
                    float scroll = Float.parseFloat(tp[1]);
                    net.minecraftforge.fml.common.ObfuscationReflectionHelper.setPrivateValue(
                            net.minecraft.client.gui.inventory.GuiContainerCreative.class, gui, scroll, "field_147067_x");
                    ((net.minecraft.client.gui.inventory.GuiContainerCreative.ContainerCreative) gui.inventorySlots).scrollTo(scroll);
                }
                wait = 5;
                break;
            }
            default:
                System.out.println("[exofall dev] unknown step " + step);
        }
    }

    private static double coord(String s, double origin) {
        return s.startsWith("~") ? origin + (s.length() > 1 ? Double.parseDouble(s.substring(1)) : 0) : Double.parseDouble(s);
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || pendingShot == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        ScreenShotHelper.saveScreenshot(mc.mcDataDir, pendingShot + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
        System.out.println("[exofall dev] shot " + pendingShot);
        pendingShot = null;
    }

    private DevHarness() {}
}
