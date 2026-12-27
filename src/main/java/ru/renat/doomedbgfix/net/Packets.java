package ru.renat.doomedbgfix.net;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.LimbData;
import net.mattlives.doomedmatu.body.PatientSnapshot;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.fluids.FluidStack;
import ru.renat.doomedbgfix.cut.LimbCut;
import ru.renat.doomedbgfix.eye.EyeCutModel;

/** Every message of the add-on; BGNetwork registers them and holds the handlers. */
public final class Packets {

    private Packets() {}

    private static void writeFloats(FriendlyByteBuf buf, float[] values) {
        for (float v : values) buf.writeFloat(v);
    }

    private static float[] readFloats(FriendlyByteBuf buf, int count) {
        float[] values = new float[count];
        for (int i = 0; i < count; i++) values[i] = buf.readFloat();
        return values;
    }

    public record LimbView(float skin, float muscle, int bone, float bleed, float pain,
                           boolean tourniquet, boolean blocked, float bleedRate, float blood) {

        public static LimbView of(DoomedData data, BodyPart part) {
            LimbData l = data.getLimb(part);
            return new LimbView(l.getSkinHealth(), l.getMuscleHealth(), l.getBone().ordinal(), l.getBleed(), l.getPain(),
                    l.isTourniquet(), data.isBleedBlocked(part), data.getBleedRate(), data.getBloodVolume());
        }

        void encode(FriendlyByteBuf buf) {
            buf.writeFloat(skin);
            buf.writeFloat(muscle);
            buf.writeByte(bone);
            buf.writeFloat(bleed);
            buf.writeFloat(pain);
            buf.writeBoolean(tourniquet);
            buf.writeBoolean(blocked);
            buf.writeFloat(bleedRate);
            buf.writeFloat(blood);
        }

        static LimbView decode(FriendlyByteBuf buf) {
            return new LimbView(buf.readFloat(), buf.readFloat(), buf.readByte(), buf.readFloat(), buf.readFloat(),
                    buf.readBoolean(), buf.readBoolean(), buf.readFloat(), buf.readFloat());
        }
    }

    public record CutWork(long token, int part, float work, int reversals, float contact) {
        void encode(FriendlyByteBuf buf) {
            buf.writeLong(token);
            buf.writeVarInt(part);
            buf.writeFloat(work);
            buf.writeVarInt(reversals);
            buf.writeFloat(contact);
        }

        static CutWork decode(FriendlyByteBuf buf) {
            return new CutWork(buf.readLong(), buf.readVarInt(), buf.readFloat(), buf.readVarInt(), buf.readFloat());
        }
    }

    public record CutStop(long token) {
        void encode(FriendlyByteBuf buf) { buf.writeLong(token); }
        static CutStop decode(FriendlyByteBuf buf) { return new CutStop(buf.readLong()); }
    }

    public record EyeWork(long token, int part, int index, float delta) {
        void encode(FriendlyByteBuf buf) {
            buf.writeLong(token);
            buf.writeVarInt(part);
            buf.writeVarInt(index);
            buf.writeFloat(delta);
        }

        static EyeWork decode(FriendlyByteBuf buf) {
            return new EyeWork(buf.readLong(), buf.readVarInt(), buf.readVarInt(), buf.readFloat());
        }
    }

    public record RefreshPatient(int patientId) {
        void encode(FriendlyByteBuf buf) { buf.writeVarInt(patientId); }
        static RefreshPatient decode(FriendlyByteBuf buf) { return new RefreshPatient(buf.readVarInt()); }
    }

    public record Spray(BodyPart part) {
        void encode(FriendlyByteBuf buf) { buf.writeEnum(part); }
        static Spray decode(FriendlyByteBuf buf) { return new Spray(buf.readEnum(BodyPart.class)); }
    }

    public record TakeFromBag(int bagSlot, int nestedSlot) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(bagSlot);
            buf.writeVarInt(nestedSlot);
        }

        static TakeFromBag decode(FriendlyByteBuf buf) { return new TakeFromBag(buf.readVarInt(), buf.readVarInt()); }
    }

    public record BarrelQuery(BlockPos pos) {
        void encode(FriendlyByteBuf buf) { buf.writeBlockPos(pos); }
        static BarrelQuery decode(FriendlyByteBuf buf) { return new BarrelQuery(buf.readBlockPos()); }
    }

    /** purity is -1 while the barrel content has not been assayed. */
    public record BarrelInfo(BlockPos pos, FluidStack fluid, int purity, int spread) {
        void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
            buf.writeFluidStack(fluid);
            buf.writeVarInt(purity + 1);
            buf.writeVarInt(spread);
        }

        static BarrelInfo decode(FriendlyByteBuf buf) {
            return new BarrelInfo(buf.readBlockPos(), buf.readFluidStack(), buf.readVarInt() - 1, buf.readVarInt());
        }
    }

    public record OpenCut(int part, int patientId, long token, float[] layers, int tool,
                          LimbView view, PatientSnapshot snapshot, boolean forceInteractive) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(part);
            buf.writeInt(patientId);
            buf.writeLong(token);
            writeFloats(buf, layers);
            buf.writeVarInt(tool);
            view.encode(buf);
            buf.writeNullable(snapshot, (b, s) -> s.encode(b));
            buf.writeBoolean(forceInteractive);
        }

        static OpenCut decode(FriendlyByteBuf buf) {
            return new OpenCut(buf.readVarInt(), buf.readInt(), buf.readLong(), readFloats(buf, LimbCut.LAYERS),
                    buf.readVarInt(), LimbView.decode(buf), buf.readNullable(PatientSnapshot::decode), buf.readBoolean());
        }
    }

    public record CutState(int part, int patientId, long token, float[] layers,
                           boolean valid, boolean severed, LimbView view) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(part);
            buf.writeInt(patientId);
            buf.writeLong(token);
            writeFloats(buf, layers);
            buf.writeBoolean(valid);
            buf.writeBoolean(severed);
            buf.writeNullable(view, (b, v) -> v.encode(b));
        }

        static CutState decode(FriendlyByteBuf buf) {
            return new CutState(buf.readVarInt(), buf.readInt(), buf.readLong(), readFloats(buf, LimbCut.LAYERS),
                    buf.readBoolean(), buf.readBoolean(), buf.readNullable(LimbView::decode));
        }
    }

    public record OpenEyeCut(int part, int patientId, long token, int mode, float[] progress,
                             LimbView view, PatientSnapshot snapshot, boolean forceInteractive) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(part);
            buf.writeInt(patientId);
            buf.writeLong(token);
            buf.writeVarInt(mode);
            writeFloats(buf, progress);
            view.encode(buf);
            buf.writeNullable(snapshot, (b, s) -> s.encode(b));
            buf.writeBoolean(forceInteractive);
        }

        static OpenEyeCut decode(FriendlyByteBuf buf) {
            return new OpenEyeCut(buf.readVarInt(), buf.readInt(), buf.readLong(), buf.readVarInt(),
                    readFloats(buf, EyeCutModel.SEGMENTS), LimbView.decode(buf),
                    buf.readNullable(PatientSnapshot::decode), buf.readBoolean());
        }
    }

    public record EyeCutState(long token, int stage, float[] progress, boolean valid, boolean done, LimbView view) {
        void encode(FriendlyByteBuf buf) {
            buf.writeLong(token);
            buf.writeVarInt(stage);
            writeFloats(buf, progress);
            buf.writeBoolean(valid);
            buf.writeBoolean(done);
            buf.writeNullable(view, (b, v) -> v.encode(b));
        }

        static EyeCutState decode(FriendlyByteBuf buf) {
            return new EyeCutState(buf.readLong(), buf.readVarInt(), readFloats(buf, EyeCutModel.SEGMENTS),
                    buf.readBoolean(), buf.readBoolean(), buf.readNullable(LimbView::decode));
        }
    }

    public record PatientState(PatientSnapshot snapshot) {
        void encode(FriendlyByteBuf buf) { snapshot.encode(buf); }
        static PatientState decode(FriendlyByteBuf buf) { return new PatientState(PatientSnapshot.decode(buf)); }
    }

    public record NapPose(int entityId, boolean napping) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(entityId);
            buf.writeBoolean(napping);
        }

        static NapPose decode(FriendlyByteBuf buf) { return new NapPose(buf.readVarInt(), buf.readBoolean()); }
    }

    /** The add-on's active effects, for the icons in the health panel. numb holds millilitres per BodyPart. */
    public record Status(int ringerTicks, int pillTicks, boolean redox, float[] numb) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(ringerTicks);
            buf.writeVarInt(pillTicks);
            buf.writeBoolean(redox);
            writeFloats(buf, numb);
        }

        static Status decode(FriendlyByteBuf buf) {
            return new Status(buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), readFloats(buf, BodyPart.VALUES.length));
        }
    }
}
