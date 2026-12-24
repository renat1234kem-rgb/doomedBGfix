package ru.renat.doomedbgfix.net;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import ru.renat.doomedbgfix.DoomedBGFix;

import java.util.Optional;

public final class BGNetwork {

    private static final String PROTOCOL = "9";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(DoomedBGFix.MODID, "cut"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();

    private BGNetwork() {}

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, C2SCutWorkPacket.class, C2SCutWorkPacket::encode, C2SCutWorkPacket::decode,
                C2SCutWorkPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, C2SCutStopPacket.class, C2SCutStopPacket::encode, C2SCutStopPacket::decode,
                C2SCutStopPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, S2COpenCutPacket.class, S2COpenCutPacket::encode, S2COpenCutPacket::decode,
                S2COpenCutPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, S2CCutStatePacket.class, S2CCutStatePacket::encode, S2CCutStatePacket::decode,
                S2CCutStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, C2SEyeCutWorkPacket.class, C2SEyeCutWorkPacket::encode, C2SEyeCutWorkPacket::decode,
                C2SEyeCutWorkPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, S2COpenEyeCutPacket.class, S2COpenEyeCutPacket::encode, S2COpenEyeCutPacket::decode,
                S2COpenEyeCutPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, S2CEyeCutStatePacket.class, S2CEyeCutStatePacket::encode, S2CEyeCutStatePacket::decode,
                S2CEyeCutStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, C2SPatientRefreshPacket.class, C2SPatientRefreshPacket::encode, C2SPatientRefreshPacket::decode,
                C2SPatientRefreshPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, S2CPatientStatePacket.class, S2CPatientStatePacket::encode, S2CPatientStatePacket::decode,
                S2CPatientStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, C2STakeFromBagPacket.class, C2STakeFromBagPacket::encode, C2STakeFromBagPacket::decode,
                C2STakeFromBagPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, C2SBarrelQueryPacket.class, C2SBarrelQueryPacket::encode, C2SBarrelQueryPacket::decode,
                C2SBarrelQueryPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, S2CBarrelInfoPacket.class, S2CBarrelInfoPacket::encode, S2CBarrelInfoPacket::decode,
                S2CBarrelInfoPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, S2CNapPosePacket.class, S2CNapPosePacket::encode, S2CNapPosePacket::decode,
                S2CNapPosePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, C2SSprayPacket.class, C2SSprayPacket::encode, C2SSprayPacket::decode,
                C2SSprayPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sendOpen(ServerPlayer player, S2COpenCutPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendState(ServerPlayer player, S2CCutStatePacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendOpenEye(ServerPlayer player, S2COpenEyeCutPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendEyeState(ServerPlayer player, S2CEyeCutStatePacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendPatientState(ServerPlayer player, S2CPatientStatePacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendSpray(net.mattlives.doomedmatu.body.BodyPart part) { CHANNEL.sendToServer(new C2SSprayPacket(part)); }

    public static void sendTakeFromBag(int bagSlot, int nestedSlot) { CHANNEL.sendToServer(new C2STakeFromBagPacket(bagSlot, nestedSlot)); }

    public static void sendPatientRefresh(int patientId) { CHANNEL.sendToServer(new C2SPatientRefreshPacket(patientId)); }

    public static void sendEyeWork(C2SEyeCutWorkPacket packet) { CHANNEL.sendToServer(packet); }

    public static void sendWork(C2SCutWorkPacket packet) { CHANNEL.sendToServer(packet); }
    public static void sendStop(C2SCutStopPacket packet) { CHANNEL.sendToServer(packet); }
}
