package ru.renat.doomedbgfix.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import ru.renat.doomedbgfix.DoomedBGFix;
import ru.renat.doomedbgfix.bag.BarrelFill;
import ru.renat.doomedbgfix.medicine.BagTake;
import ru.renat.doomedbgfix.server.CutSessions;
import ru.renat.doomedbgfix.server.EyeCutSessions;
import ru.renat.doomedbgfix.server.PatientRefresh;
import ru.renat.doomedbgfix.server.Sprayer;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

public final class BGNetwork {

    private static final String PROTOCOL = "10";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(DoomedBGFix.MODID, "cut"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();

    private static int nextId;

    private BGNetwork() {}

    public static void register() {
        toServerType(Packets.CutWork.class, Packets.CutWork::encode, Packets.CutWork::decode,
                (p, sp) -> CutSessions.work(sp, p.token(), p.part(), p.work(), p.reversals(), p.contact()));
        toServerType(Packets.CutStop.class, Packets.CutStop::encode, Packets.CutStop::decode, (p, sp) -> {
            CutSessions.stop(sp, p.token());
            EyeCutSessions.stop(sp, p.token());
        });
        toServerType(Packets.EyeWork.class, Packets.EyeWork::encode, Packets.EyeWork::decode,
                (p, sp) -> EyeCutSessions.work(sp, p.token(), p.part(), p.index(), p.delta()));
        toServerType(Packets.RefreshPatient.class, Packets.RefreshPatient::encode, Packets.RefreshPatient::decode,
                (p, sp) -> PatientRefresh.request(sp, p.patientId()));
        toServerType(Packets.TakeFromBag.class, Packets.TakeFromBag::encode, Packets.TakeFromBag::decode,
                (p, sp) -> BagTake.take(sp, p.bagSlot(), p.nestedSlot()));
        toServerType(Packets.BarrelQuery.class, Packets.BarrelQuery::encode, Packets.BarrelQuery::decode,
                (p, sp) -> BarrelFill.report(sp, p.pos()));
        toServerType(Packets.Spray.class, Packets.Spray::encode, Packets.Spray::decode, (p, sp) -> {
            if (sp.isAlive()) Sprayer.spray(sp, sp, p.part());
        });

        toClientType(Packets.OpenCut.class, Packets.OpenCut::encode, Packets.OpenCut::decode, p ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ru.renat.doomedbgfix.client.SurgeryClient.open(p)));
        toClientType(Packets.CutState.class, Packets.CutState::encode, Packets.CutState::decode, p ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ru.renat.doomedbgfix.client.SurgeryClient.accept(p)));
        toClientType(Packets.OpenEyeCut.class, Packets.OpenEyeCut::encode, Packets.OpenEyeCut::decode, p ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ru.renat.doomedbgfix.client.SurgeryClient.open(p)));
        toClientType(Packets.EyeCutState.class, Packets.EyeCutState::encode, Packets.EyeCutState::decode, p ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ru.renat.doomedbgfix.client.SurgeryClient.accept(p)));
        toClientType(Packets.PatientState.class, Packets.PatientState::encode, Packets.PatientState::decode, p ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ru.renat.doomedbgfix.client.PatientLive.accept(p)));
        toClientType(Packets.BarrelInfo.class, Packets.BarrelInfo::encode, Packets.BarrelInfo::decode, p ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ru.renat.doomedbgfix.client.BarrelPeek.accept(p)));
        toClientType(Packets.NapPose.class, Packets.NapPose::encode, Packets.NapPose::decode, p ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ru.renat.doomedbgfix.client.NapClient.accept(p)));
        toClientType(Packets.Status.class, Packets.Status::encode, Packets.Status::decode, p ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ru.renat.doomedbgfix.client.StatusIcons.accept(p)));
    }

    private static <T> void toServerType(Class<T> type, BiConsumer<T, FriendlyByteBuf> encoder,
                                         Function<FriendlyByteBuf, T> decoder, BiConsumer<T, ServerPlayer> handler) {
        CHANNEL.registerMessage(nextId++, type, encoder, decoder, (packet, ctx) -> {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sender = ctx.get().getSender();
                if (sender != null) handler.accept(packet, sender);
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    private static <T> void toClientType(Class<T> type, BiConsumer<T, FriendlyByteBuf> encoder,
                                         Function<FriendlyByteBuf, T> decoder, Consumer<T> handler) {
        CHANNEL.registerMessage(nextId++, type, encoder, decoder, (packet, ctx) -> {
            ctx.get().enqueueWork(() -> handler.accept(packet));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void send(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void toServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }
}
