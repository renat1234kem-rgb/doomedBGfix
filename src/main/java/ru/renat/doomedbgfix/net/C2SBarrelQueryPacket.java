package ru.renat.doomedbgfix.net;

import net.mattlives.doomedmatu.block.entity.FluidBarrelBlockEntity;
import net.mattlives.doomedmatu.fluid.Purity;
import net.mattlives.doomedmatu.registry.DoomedFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

public record C2SBarrelQueryPacket(BlockPos pos) {

    public void encode(FriendlyByteBuf buf) { buf.writeBlockPos(pos); }

    public static C2SBarrelQueryPacket decode(FriendlyByteBuf buf) { return new C2SBarrelQueryPacket(buf.readBlockPos()); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null || sp.distanceToSqr(pos.getCenter()) > 64.0 || !sp.level().isLoaded(pos)) return;
            if (!(sp.level().getBlockEntity(pos) instanceof FluidBarrelBlockEntity barrel)) return;
            FluidStack fluid = barrel.tank().getFluid().copy();
            boolean graded = !fluid.isEmpty()
                    && (Purity.hasValue(fluid) || DoomedFluids.drugFor(fluid.getFluid()) != null);
            int purity = graded ? Purity.inspectionValue(fluid) : -1;
            BGNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new S2CBarrelInfoPacket(pos, fluid, purity));
        });
        ctx.get().setPacketHandled(true);
    }
}
