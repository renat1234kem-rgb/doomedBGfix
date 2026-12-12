package ru.renat.doomedbgfix.net;

import net.mattlives.doomedmatu.body.PatientSnapshot;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CPatientStatePacket(PatientSnapshot snapshot) {

    public void encode(FriendlyByteBuf buf) { snapshot.encode(buf); }

    public static S2CPatientStatePacket decode(FriendlyByteBuf buf) { return new S2CPatientStatePacket(PatientSnapshot.decode(buf)); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ru.renat.doomedbgfix.client.DefibLive.accept(this)));
        ctx.get().setPacketHandled(true);
    }
}
