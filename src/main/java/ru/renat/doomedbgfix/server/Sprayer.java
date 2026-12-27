package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.ConsentGate;
import net.mattlives.doomedmatu.body.DrugType;
import net.mattlives.doomedmatu.body.LimbData;
import net.mattlives.doomedmatu.body.TreatmentKind;
import net.mattlives.doomedmatu.body.WoundLedgerService;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.mattlives.doomedmatu.capability.DoomedDataUtil;
import net.mattlives.doomedmatu.config.DoomedConfig;
import net.mattlives.doomedmatu.fluid.ChemistryFluidData;
import net.mattlives.doomedmatu.fluid.Purity;
import net.mattlives.doomedmatu.item.FluidSyringeItem;
import net.mattlives.doomedmatu.item.SyringeContents;
import net.mattlives.doomedmatu.item.SyringeItem;
import net.mattlives.doomedmatu.registry.DoomedFluids;
import net.mattlives.doomedmatu.registry.DoomedItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import ru.renat.doomedbgfix.registry.ChemFluids;
import ru.renat.doomedbgfix.registry.SprayerItem;

/** The sprayer: 10 mL of an external medicine on one limb per puff. */
public final class Sprayer {

    private static final int COOLDOWN_TICKS = 10;

    private Sprayer() {}

    public static void spray(ServerPlayer healer, ServerPlayer patient, BodyPart part) {
        ItemStack stack = healer.getMainHandItem();
        if (!(stack.getItem() instanceof SprayerItem) || part == null) return;
        if (healer.getCooldowns().isOnCooldown(stack.getItem())) return;
        FluidStack inside = SprayerItem.contents(stack);
        if (inside.isEmpty()) {
            say(healer, "message.doomedbgfix.sprayer.empty");
            return;
        }
        DoomedData data = CutBridge.data(patient);
        if (data == null || !data.isActive()) return;
        LimbData limb = data.getLimb(part);
        if (limb.isDismembered()) return;
        if (ChemFluids.isSynthflesh(inside.getFluid()) && limb.getSkinHealth() >= 100.0f && limb.getMuscleHealth() >= 100.0f) {
            say(healer, "message.doomedbgfix.sprayer.nothing");
            return;
        }
        int ml = Math.min(SprayerItem.DOSE, inside.getAmount());
        if (healer != patient && !ConsentGate.clears(healer, patient, TreatmentKind.APPLY_LIMB_MED, part, ml)) return;

        Fluid fluid = inside.getFluid();
        DrugType drug = DoomedFluids.drugFor(fluid);
        boolean antiseptic = ChemFluids.isChlorhexidine(fluid);
        boolean flesh = ChemFluids.isSynthflesh(fluid);
        float purity = Purity.get(inside) / 100.0f;
        float microbial = antiseptic ? 0.0f : ChemistryFluidData.microbial(inside);
        float chemical = flesh ? 0.0f : ChemistryFluidData.chemical(inside);

        WoundLedgerService.reconcileRegion(data, part);
        if (antiseptic) {
            topUpDisinfect(limb, limb.getDisinfectTicks(), Math.round(560 * purity * ml / 10.0f), 3600);
            limb.setPain(Math.min(100.0f, limb.getPain() + ml * 0.1f));
        } else if (flesh) {
            regrow(limb, ml * purity);
        } else {
            int before = limb.getDisinfectTicks();
            if (!DrugReflect.applyDrugEffect(patient, data, part, drug, ml * purity)) return;
            topUpDisinfect(limb, before, Math.round(800 * purity * ml / 10.0f), 6000);
        }
        if (chemical > 0.0f) limb.setSkinHealth(Math.max(0.0f, limb.getSkinHealth() - chemical / 100.0f * ml * 0.3f));
        if (microbial > 0.0f && DoomedConfig.infectionEnabled()) {
            float infection = Math.min(100.0f, limb.getInfection() + microbial / 100.0f * ml * 0.8f);
            limb.setInfection(infection);
            if (infection >= 3.0f) limb.setInfected(true);
        }
        WoundLedgerService.reconcileRegion(data, part);
        if (antiseptic) WoundLedgerService.disinfectSelected(data, part, 2.0f * purity * ml / 10.0f, 0.0f);

        FluidStack left = inside.copy();
        left.shrink(ml);
        SprayerItem.setContents(stack, left);
        healer.getCooldowns().addCooldown(stack.getItem(), COOLDOWN_TICKS);
        patient.level().playSound(null, patient.getX(), patient.getY() + 1.0, patient.getZ(),
                SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.5f, 1.9f);
        DoomedDataUtil.sync(patient);
        if (healer != patient) DoomedDataUtil.sync(healer);
    }

    /** Doomed only keeps the strongest disinfection, so small puffs add up instead, up to the full dose. */
    private static void topUpDisinfect(LimbData limb, int before, int add, int cap) {
        limb.setDisinfectTicks(Math.max(limb.getDisinfectTicks(), Math.min(cap, before + add)));
    }

    /** Skin and muscle regrow; bleeding drops by the same share as the missing tissue that was filled in. */
    private static void regrow(LimbData limb, float ml) {
        float skinMissing = Math.max(0.0f, 100.0f - limb.getSkinHealth());
        float muscleMissing = Math.max(0.0f, 100.0f - limb.getMuscleHealth());
        float missing = skinMissing + muscleMissing;
        float skin = Math.min(skinMissing, ml * 1.7f);
        float muscle = Math.min(muscleMissing, ml * 1.5f);
        limb.setSkinHealth(limb.getSkinHealth() + skin);
        limb.setMuscleHealth(limb.getMuscleHealth() + muscle);
        limb.setBleed(limb.getBleed() * Math.max(0.0f, 1.0f - (skin + muscle) / missing));
    }

    /** The limb another player gets sprayed on when nothing was aimed at. */
    public static BodyPart worstLimb(DoomedData data) {
        BodyPart best = BodyPart.THORAX;
        float worst = 0.0f;
        for (BodyPart part : BodyPart.VALUES) {
            LimbData limb = data.getLimb(part);
            if (limb.isDismembered()) continue;
            float score = 200.0f - limb.getSkinHealth() - limb.getMuscleHealth() + limb.getBleed() + limb.getInfection();
            if (score > worst) {
                worst = score;
                best = part;
            }
        }
        return best;
    }

    /** Adds fluid to the sprayer, mixing purity and contamination by volume. Returns the millilitres taken. */
    public static int fill(ItemStack sprayer, FluidStack incoming) {
        if (!ChemFluids.isTopical(incoming)) return 0;
        FluidStack cur = SprayerItem.contents(sprayer);
        if (!cur.isEmpty() && cur.getFluid() != incoming.getFluid()) return 0;
        int held = cur.isEmpty() ? 0 : cur.getAmount();
        int take = Math.min(SprayerItem.CAPACITY - held, incoming.getAmount());
        if (take <= 0) return 0;
        FluidStack result;
        if (cur.isEmpty()) {
            result = incoming.copy();
            result.setAmount(take);
        } else {
            int purity = Purity.blendedValue(cur, incoming, take);
            int chemical = ChemistryFluidData.blendedChemical(cur, incoming, take);
            int microbial = ChemistryFluidData.blendedMicrobial(cur, incoming, take);
            result = cur.copy();
            result.grow(take);
            Purity.set(result, purity);
            ChemistryFluidData.set(result, chemical, microbial);
        }
        SprayerItem.setContents(sprayer, result);
        return take;
    }

    public static void empty(ServerPlayer sp, ItemStack sprayer) {
        if (SprayerItem.contents(sprayer).isEmpty()) return;
        SprayerItem.setContents(sprayer, FluidStack.EMPTY);
        playAt(sp, SoundEvents.BOTTLE_EMPTY, 0.9f);
    }

    public static boolean isTopicalSyringe(ItemStack stack) {
        if (stack.getItem() instanceof SyringeItem s) {
            return s.getDrug() == DrugType.RELIEFCREAM || s.getDrug() == DrugType.WOUNDGLUE;
        }
        return stack.getItem() instanceof FluidSyringeItem && ChemFluids.isTopical(syringeNbtFluid(stack));
    }

    /** Read straight from NBT: the syringe capability now hides external medicines filled by older versions. */
    private static FluidStack syringeNbtFluid(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? FluidStack.EMPTY : FluidStack.loadFluidStackFromNBT(tag.getCompound("Fluid"));
    }

    /** Ready-made cream and glue syringes (loot, old saves) are poured into the sprayer from the off hand. */
    public static void pourOffhand(ServerPlayer sp, ItemStack sprayer) {
        ItemStack tube = sp.getOffhandItem();
        if (!isTopicalSyringe(tube)) return;
        FluidStack source;
        if (tube.getItem() instanceof SyringeItem s) {
            int ml = tube.getMaxDamage() - tube.getDamageValue();
            if (ml <= 0) return;
            source = new FluidStack(DoomedFluids.stillFor(s.getDrug()), ml);
            int purity = SyringeContents.factoryPurity(tube);
            if (purity < 100) Purity.set(source, purity);
        } else {
            source = syringeNbtFluid(tube);
        }
        int moved = fill(sprayer, source);
        if (moved <= 0) return;
        int left = source.getAmount() - moved;
        if (tube.getItem() instanceof SyringeItem) {
            if (left <= 0) sp.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(DoomedItems.SYRINGE.get()));
            else tube.setDamageValue(tube.getMaxDamage() - left);
        } else if (left <= 0) {
            tube.removeTagKey("Fluid");
        } else {
            source.setAmount(left);
            tube.getOrCreateTag().put("Fluid", source.writeToNBT(new CompoundTag()));
        }
        playAt(sp, SoundEvents.BOTTLE_FILL, 1.4f);
    }

    static void playAt(ServerPlayer sp, SoundEvent sound, float pitch) {
        sp.level().playSound(null, sp.blockPosition(), sound, SoundSource.PLAYERS, 0.6f, pitch);
    }

    private static void say(ServerPlayer sp, String key) {
        sp.displayClientMessage(Component.translatable(key), true);
    }
}
