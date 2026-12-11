package com.bromax.exofall.network;

import com.bromax.exofall.Exofall;
import com.bromax.exofall.port.anim.GeoEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/** Exofall's network channel. */
public final class ExoNet {
    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(Exofall.MOD_ID);
    private static int nextId;

    public static void init() {
        CHANNEL.registerMessage(TriggerAnim.Handler.class, TriggerAnim.class, nextId++, Side.CLIENT);
        CHANNEL.registerMessage(Cinematic.Handler.class, Cinematic.class, nextId++, Side.CLIENT);
    }

    public static int nextId() {
        return nextId++;
    }

    public static void sendTrigger(Entity e, String controller, String key) {
        CHANNEL.sendToAllTracking(new TriggerAnim(e.getEntityId(), controller, key), e);
    }

    public static void sendCinematic(net.minecraft.entity.player.EntityPlayerMP player, int bossId, int ticks) {
        CHANNEL.sendTo(new Cinematic(bossId, ticks), player);
    }

    /** Server -> client: play the intro cinematic of boss {@code entity} for {@code ticks}. */
    public static class Cinematic implements IMessage {
        int entity, ticks;

        public Cinematic() {}

        Cinematic(int entity, int ticks) {
            this.entity = entity;
            this.ticks = ticks;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            entity = buf.readInt();
            ticks = buf.readInt();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(entity);
            buf.writeInt(ticks);
        }

        public static class Handler implements IMessageHandler<Cinematic, IMessage> {
            @Override
            public IMessage onMessage(Cinematic m, MessageContext ctx) {
                Minecraft.getMinecraft().addScheduledTask(() -> com.bromax.exofall.client.BossCinematic.start(m.entity, m.ticks));
                return null;
            }
        }
    }

    /** Server -> client: play a triggerable animation. */
    public static class TriggerAnim implements IMessage {
        int entity;
        String controller, key;

        public TriggerAnim() {}

        TriggerAnim(int entity, String controller, String key) {
            this.entity = entity;
            this.controller = controller;
            this.key = key;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            entity = buf.readInt();
            controller = ByteBufUtils.readUTF8String(buf);
            key = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(entity);
            ByteBufUtils.writeUTF8String(buf, controller);
            ByteBufUtils.writeUTF8String(buf, key);
        }

        public static class Handler implements IMessageHandler<TriggerAnim, IMessage> {
            @Override
            public IMessage onMessage(TriggerAnim m, MessageContext ctx) {
                Minecraft.getMinecraft().addScheduledTask(() -> {
                    if (Minecraft.getMinecraft().world == null) return;
                    Entity e = Minecraft.getMinecraft().world.getEntityByID(m.entity);
                    if (e instanceof GeoEntity) ((GeoEntity) e).applyTrigger(m.controller, m.key);
                });
                return null;
            }
        }
    }
}
