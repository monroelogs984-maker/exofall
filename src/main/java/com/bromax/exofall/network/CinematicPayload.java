package com.bromax.exofall.network;

import net.minecraft.network.FriendlyByteBuf;

/** Server to client: play the intro cinematic of boss {@code entityId} for {@code ticks}. */
public record CinematicPayload(int entityId, int ticks) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(ticks);
    }

    public static CinematicPayload decode(FriendlyByteBuf buf) {
        return new CinematicPayload(buf.readVarInt(), buf.readVarInt());
    }
}
