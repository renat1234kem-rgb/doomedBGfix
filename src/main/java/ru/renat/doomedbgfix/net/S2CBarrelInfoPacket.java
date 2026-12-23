package ru.renat.doomedbgfix.net;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CBarrelInfoPacket(BlockPos pos, FluidStack fluid, int purity, int spread) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeFluidStack(fluid);
        buf.writeVarInt(purity + 1);
        buf.writeVarInt(spread);
    }

    public static S2CBarrelInfoPacket decode(FriendlyByteBuf buf) {
        return new S2CBarrelInfoPacket(buf.readBlockPos(), buf.readFluidStack(), buf.readVarInt() - 1, buf.readVarInt());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ru.renat.doomedbgfix.client.BarrelPeek.accept(this)));
        ctx.get().setPacketHandled(true);
    }
}
