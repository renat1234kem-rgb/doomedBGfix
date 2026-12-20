package ru.renat.doomedbgfix.bag;

import net.mattlives.doomedmatu.body.BloodType;
import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.Consumption;
import net.mattlives.doomedmatu.body.ContagionHandler;
import net.mattlives.doomedmatu.body.DoomedBlood;
import net.mattlives.doomedmatu.body.DrugType;
import net.mattlives.doomedmatu.body.ForeignBodyKind;
import net.mattlives.doomedmatu.body.LimbData;
import net.mattlives.doomedmatu.body.OripathyHandler;
import net.mattlives.doomedmatu.body.PathogenType;
import net.mattlives.doomedmatu.body.TransfusionReactionHandler;
import net.mattlives.doomedmatu.body.VesselInvolvement;
import net.mattlives.doomedmatu.body.WoundLedgerService;
import net.mattlives.doomedmatu.body.WoundType;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.capability.DoomedDataUtil;
import net.mattlives.doomedmatu.item.BloodBagItem;
import net.mattlives.doomedmatu.item.FluidSyringeItem;
import net.mattlives.doomedmatu.item.SalineItem;
import net.mattlives.doomedmatu.registry.DoomedSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import ru.renat.doomedbgfix.server.CutBridge;

public final class BagInfusion {

    private BagInfusion() {}

    public static boolean handles(ServerPlayer healer, DrugType drug) {
        if (drug == DrugType.BLOOD) return find(healer, drug) != null;
        return drug == DrugType.SALINE && held(healer) != null;
    }

    private static ItemStack held(ServerPlayer healer) {
        if (BagVolume.isSaline(healer.getMainHandItem())) return healer.getMainHandItem();
        if (BagVolume.isSaline(healer.getOffhandItem())) return healer.getOffhandItem();
        return null;
    }

    public static ItemStack find(ServerPlayer healer, DrugType drug) {
        if (matches(healer.getMainHandItem(), drug)) return healer.getMainHandItem();
        if (matches(healer.getOffhandItem(), drug)) return healer.getOffhandItem();
        Inventory inv = healer.getInventory();
        ItemStack fresh = null;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!matches(s, drug)) continue;
            if (BagVolume.get(s) < BagVolume.FULL) return s;
            if (fresh == null) fresh = s;
        }
        return fresh;
    }

    private static boolean matches(ItemStack s, DrugType drug) {
        return drug == DrugType.BLOOD ? BagVolume.isBlood(s) : BagVolume.isSaline(s);
    }

    public static void inject(ServerPlayer healer, ServerPlayer patient, BodyPart part, DrugType drug, float requestedUnits) {
        DoomedData data = CutBridge.data(patient);
        if (data == null || !data.isActive() || part == null || data.getLimb(part).isDismembered()) return;

        boolean blood = drug == DrugType.BLOOD;
        ItemStack bag = find(healer, drug);
        if (bag == null) {
            healer.displayClientMessage(Component.translatable(blood ? "doomedbgfix.infusion.no_blood" : "doomedbgfix.infusion.no_saline"), true);
            return;
        }

        int use = Math.min(Math.max(0, Math.round(requestedUnits)), BagVolume.get(bag));
        if (use <= 0) return;
        float frac = use / (float) BagVolume.FULL;
        int capacityMl = BagVolume.capacityMl(bag);

        if (blood) {
            BloodBagItem.settleAge(healer.level(), bag, 1.0f);
            if (BloodBagItem.isExpired(bag)) {
                healer.displayClientMessage(Component.translatable("doomedbgfix.infusion.blood_expired"), true);
                return;
            }
        } else {
            SalineItem.settleAge(healer.level(), bag, 1.0f);
            if (SalineItem.isExpired(bag)) {
                puncture(data, patient, part);
                LimbData limb = data.getLimb(part);
                limb.setInfection(Math.max(limb.getInfection(), 12f));
                BagVolume.consume(healer, data, bag, BagVolume.get(bag));
                healer.displayClientMessage(Component.translatable("doomedbgfix.infusion.saline_expired"), true);
                patient.displayClientMessage(Component.translatable("doomedbgfix.infusion.not_clean"), true);
                DoomedDataUtil.sync(patient);
                return;
            }
            SalineItem.open(healer.level(), bag);
        }

        puncture(data, patient, part);

        if (blood) {
            transfuse(healer, patient, data, part, bag, frac);
        } else {
            if (BagVolume.isRinger(bag)) RingerBuff.apply(patient, data, BagVolume.mlFor(capacityMl, use));
            data.setBloodVolume(data.getBloodVolume() + 0.5f * frac);
            data.setBloodViscosity(data.getBloodViscosity() - 40f * frac);
            Consumption.drink(patient, data, 60f * frac);
        }

        int left = BagVolume.consume(healer, data, bag, use);
        if (left > 0) {
            healer.displayClientMessage(Component.translatable("doomedbgfix.infusion.pushed", use,
                    BagVolume.mlFor(capacityMl, left)), true);
        }

        patient.level().playSound(null, patient.getX(), patient.getY(), patient.getZ(),
                DoomedSounds.SYRINGE.get(), SoundSource.PLAYERS, 0.6f, 0.9f);
        DoomedDataUtil.sync(patient);
        if (healer != patient) DoomedDataUtil.sync(healer);
    }

    private static void puncture(DoomedData data, ServerPlayer patient, BodyPart part) {
        WoundLedgerService.create(data, part, WoundType.PUNCTURE,
                part.ordinal() * 7919L + patient.getUUID().getLeastSignificantBits(),
                0.5f, 0.0f, 0.3f, 0.1f, 0.0f, 0.0f,
                ForeignBodyKind.NONE, 0, VesselInvolvement.NONE);
    }

    private static void transfuse(ServerPlayer healer, ServerPlayer patient, DoomedData data, BodyPart part,
                                  ItemStack bag, float frac) {
        if (FluidSyringeItem.isPhysicallyContaminated(bag)) {
            LimbData limb = data.getLimb(part);
            limb.setInfection(Math.min(100f, limb.getInfection() + 12f));
            patient.displayClientMessage(Component.translatable("doomedbgfix.infusion.bag_used"), true);
        }
        int carried = FluidSyringeItem.bloodPathogenMask(bag);
        OripathyHandler.transfusion(patient, data, part, carried);
        for (PathogenType p : PathogenType.VALUES) {
            if ((carried & (1 << p.ordinal())) != 0) ContagionHandler.bloodExposure(patient, data, p, 1.0f);
        }

        BloodType donor = BloodBagItem.ensureType(bag, healer.getRandom());
        data.addWholeBlood(0.75f * frac);
        BloodType recipient = data.getBloodType() == BloodType.UNKNOWN
                ? BloodType.fromUuid(patient.getUUID()) : data.getBloodType();
        data.setBloodType(recipient);

        float divergence = DoomedBlood.divergenceSeverity(DoomedBlood.factor(patient));
        float clash = donor.mismatchSeverity(recipient);
        float raw = Math.min(100f, clash + divergence);
        float mismatch = raw * frac;
        if (mismatch <= 0f) {
            if (donor != BloodType.UNKNOWN) {
                patient.displayClientMessage(Component.translatable("doomedbgfix.infusion.compatible", donor.label()), true);
            }
            return;
        }
        TransfusionReactionHandler.start(patient, data, mismatch, 0.75f * frac * (1.2f + raw / 100f));
        Component why = clash <= 0f
                ? Component.translatable("doomedbgfix.infusion.reject_body")
                : Component.translatable(divergence > 0f ? "doomedbgfix.infusion.reject_both" : "doomedbgfix.infusion.reject_type",
                        donor.label(), recipient.label());
        patient.displayClientMessage(why, true);
        if (healer != patient) healer.displayClientMessage(why, true);
    }
}
