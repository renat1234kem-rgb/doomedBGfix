package ru.renat.doomedbgfix.net;

import net.mattlives.doomedmatu.body.BodyPart;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ru.renat.doomedbgfix.server.Sprayer;

import java.util.function.Supplier;

public record C2SSprayPacket(BodyPart part) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(part);
    }

    public static C2SSprayPacket decode(FriendlyByteBuf buf) {
        return new C2SSprayPacket(buf.readEnum(BodyPart.class));
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender != null && sender.isAlive()) Sprayer.spray(sender, sender, part);
        });
        ctx.get().setPacketHandled(true);
    }
}
