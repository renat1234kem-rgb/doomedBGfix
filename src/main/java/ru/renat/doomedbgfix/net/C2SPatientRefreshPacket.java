package ru.renat.doomedbgfix.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ru.renat.doomedbgfix.server.PatientRefresh;

import java.util.function.Supplier;

public record C2SPatientRefreshPacket(int patientId) {

    public void encode(FriendlyByteBuf buf) { buf.writeVarInt(patientId); }

    public static C2SPatientRefreshPacket decode(FriendlyByteBuf buf) { return new C2SPatientRefreshPacket(buf.readVarInt()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender != null) PatientRefresh.request(sender, patientId);
        });
        ctx.get().setPacketHandled(true);
    }
}
