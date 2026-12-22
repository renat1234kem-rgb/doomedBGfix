package ru.renat.doomedbgfix.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CStatusPacket(int ringerSeconds, float blood, float redCells, float bloodPerMin, float redPerMin,
                              int pumpSeconds) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(ringerSeconds);
        buf.writeFloat(blood);
        buf.writeFloat(redCells);
        buf.writeFloat(bloodPerMin);
        buf.writeFloat(redPerMin);
        buf.writeVarInt(pumpSeconds);
    }

    public static S2CStatusPacket decode(FriendlyByteBuf buf) {
        return new S2CStatusPacket(buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readFloat(), buf.readVarInt());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ru.renat.doomedbgfix.client.StatusLines.accept(this)));
        ctx.get().setPacketHandled(true);
    }
}
