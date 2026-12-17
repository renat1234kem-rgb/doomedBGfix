package ru.renat.doomedbgfix.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ru.renat.doomedbgfix.medicine.BagTake;

import java.util.function.Supplier;

public record C2STakeFromBagPacket(int bagSlot, int nestedSlot) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(bagSlot);
        buf.writeVarInt(nestedSlot);
    }

    public static C2STakeFromBagPacket decode(FriendlyByteBuf buf) {
        return new C2STakeFromBagPacket(buf.readVarInt(), buf.readVarInt());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender != null) BagTake.take(sender, bagSlot, nestedSlot);
        });
        ctx.get().setPacketHandled(true);
    }
}
