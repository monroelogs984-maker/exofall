package com.bromax.exofall.dev;

import com.bromax.exofall.Exofall;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.common.FMLCommonHandler;

/** Dev only (-Dexofall.dev.watchdog=true): logs the server thread's stack while a tick runs over 1 s. */
public final class TickWatchdog {
    public static void startIfRequested() {
        if (!Boolean.getBoolean("exofall.dev.watchdog")) return;
        Thread t = new Thread(() -> {
            int lastTick = -1;
            long since = System.currentTimeMillis();
            while (true) {
                try { Thread.sleep(250); } catch (InterruptedException e) { return; }
                MinecraftServer s = FMLCommonHandler.instance().getMinecraftServerInstance();
                if (s == null) continue;
                int tick = s.getTickCounter();
                long now = System.currentTimeMillis();
                if (tick != lastTick) { lastTick = tick; since = now; continue; }
                if (now - since >= 1000 && (now - since) % 1000 < 250) {
                    StringBuilder sb = new StringBuilder();
                    StackTraceElement[] st = new StackTraceElement[0];
                    for (Thread th : Thread.getAllStackTraces().keySet()) if (th.getName().equals("Server thread")) st = th.getStackTrace();
                    for (int i = 0; i < Math.min(40, st.length); i++) sb.append("\n    at ").append(st[i]);
                    Exofall.LOGGER.warn("Tick {} stalled {} ms:{}", tick, now - since, sb);
                }
            }
        }, "Exofall tick watchdog");
        t.setDaemon(true);
        t.start();
    }

    private TickWatchdog() {}
}
