package ru.renat.doomedbgfix.client;

import net.mattlives.doomedmatu.block.HeatSource;
import net.mattlives.doomedmatu.crafting.ChemistryProcessManager;
import net.mattlives.doomedmatu.crafting.Glassware;
import net.mattlives.doomedmatu.crafting.ProcessRecipe;
import net.mattlives.doomedmatu.crafting.ReactorProcessRecipe;
import net.mattlives.doomedmatu.inventory.MachineMenu;
import net.mattlives.doomedmatu.registry.DoomedFluids;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;
import java.util.Locale;

public final class ChemPanel {

    private static final int WIDTH = 236;
    private static final int LINE = 11;
    private static final int ROLLS_PER_SECOND = 2;
    private static final int TICKS_PER_ROLL = 10;
    private static final int GOOD = 0xFF7CE08A;
    private static final int WARN = 0xFFE8C65A;
    private static final int BAD = 0xFFE86A5A;
    private static final int TEXT = 0xFFD8E4D8;

    private record Info(int purity, boolean flammable, int pressure, int compat, boolean violent,
                        boolean overheatIgnites, int heatLimit, int ticks, boolean invasive, int recovery) {}

    private ChemPanel() {}

    public static void render(GuiGraphics g, MachineMenu menu, int guiLeft, int guiTop) {
        if (!menu.hasChemistryTelemetry()) return;
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        Info info = info(menu.chemistryKind(), menu.activeRecipeIndex());

        int glass = menu.glassCondition();
        int potential = info == null ? 100 : info.purity();
        MutableComponent sources = Component.empty();
        if (info != null) sources.append(Component.translatable("doomedbgfix.chem.src.recipe", info.purity()));
        if (glass >= 0) {
            int ceiling = Glassware.ceiling(glass);
            potential = Math.min(potential, ceiling);
            if (!sources.getString().isEmpty()) sources.append(" · ");
            sources.append(Component.translatable("doomedbgfix.chem.src.flask", ceiling));
        }
        int input = menu.chargeQuality();
        if (input >= 0) {
            int recovery = info == null ? 0 : Math.min(info.recovery(), Math.round((100 - input) * 0.2f));
            int cap = Math.min(100, input + recovery);
            potential = Math.min(potential, cap);
            if (!sources.getString().isEmpty()) sources.append(" · ");
            sources.append(Component.translatable("doomedbgfix.chem.src.input", cap));
        }

        int sterility = menu.equipmentSterility();
        boolean invasive = info == null || info.invasive();
        int sterilityPenalty = invasive && sterility < 90 ? (90 - sterility) / 2 : 0;
        int vesselCarry = Math.round(menu.equipmentMicrobial() * 0.45f);

        float blast = 0f;
        float fire = 0f;
        if (info != null) {
            var level = mc.level;
            boolean open = level != null && menu.pos != null && HeatSource.openFlameNearby(level, menu.pos);
            boolean over = menu.chemistryKind() == 2
                    ? menu.heatTier() > 3
                    : menu.heatTier() > info.heatLimit() && info.overheatIgnites();
            if (info.violent() && (open || over)) blast += (open ? 0.004f : 0f) + (over ? 0.008f : 0f);
            float ignite = info.flammable()
                    ? 0.001f + (open ? 0.004f : 0f) + (over ? 0.008f : 0f)
                    : (over ? 0.0015f : 0f);
            if (info.flammable() && over) blast += ignite;
            else fire += ignite;
            float equipment = info.pressure() * 3.5e-4f + info.compat() * 7.5e-4f;
            if (info.pressure() >= 2 || info.compat() >= 2) blast += equipment;
            else fire += equipment;
        }
        int rolls = info == null ? 0 : Math.max(1, info.ticks() / TICKS_PER_ROLL);

        int lines = glass >= 0 ? 4 : 3;
        int h = 8 + lines * LINE;
        int x = guiLeft + 88 - WIDTH / 2;
        int y = Math.max(2, guiTop - h - 4);
        g.fill(x - 1, y - 1, x + WIDTH + 1, y + h + 1, 0xFF3A5A40);
        g.fill(x, y, x + WIDTH, y + h, 0xE0101820);

        int ty = y + 5;
        g.drawString(font, Component.translatable("doomedbgfix.chem.max_purity", potential)
                .append(Component.literal("  ").append(Component.empty().append(sources))), x + 6, ty,
                potential >= 90 ? GOOD : potential >= 70 ? WARN : BAD, false);
        ty += LINE;

        Component sterile = sterilityPenalty > 0 || vesselCarry > 0
                ? Component.translatable("doomedbgfix.chem.sterility", sterility, Math.max(sterilityPenalty, vesselCarry))
                : Component.translatable("doomedbgfix.chem.sterility_ok", sterility);
        g.drawString(font, sterile, x + 6, ty, sterilityPenalty > 0 ? BAD : vesselCarry > 0 ? WARN : GOOD, false);
        ty += LINE;

        if (info == null) {
            g.drawString(font, Component.translatable("doomedbgfix.chem.hazard_idle"), x + 6, ty, TEXT, false);
        } else {
            g.drawString(font, Component.translatable("doomedbgfix.chem.hazard", pct(perSecond(blast)), pct(perBatch(blast, rolls)),
                    pct(perSecond(fire)), pct(perBatch(fire, rolls))), x + 6, ty,
                    blast > 0f ? BAD : fire > 0f ? WARN : GOOD, false);
        }
        ty += LINE;

        if (glass >= 0) {
            int ceiling = Glassware.ceiling(glass);
            g.drawString(font, Component.translatable("doomedbgfix.chem.flask", glass, ceiling, Glassware.WEAR), x + 6, ty,
                    glass >= 60 ? GOOD : glass >= 25 ? WARN : BAD, false);
        }
    }

    private static float perSecond(float perRoll) {
        return 1f - (float) Math.pow(1f - Math.min(perRoll, 1f), ROLLS_PER_SECOND);
    }

    private static float perBatch(float perRoll, int rolls) {
        return 1f - (float) Math.pow(1f - Math.min(perRoll, 1f), rolls);
    }

    private static String pct(float fraction) {
        return String.format(Locale.ROOT, "%.1f", fraction * 100f);
    }

    private static Info info(int kind, int index) {
        if (index < 0) return null;
        if (kind == 2) {
            List<ReactorProcessRecipe> all = ChemistryProcessManager.reactorRecipes();
            if (index >= all.size()) return null;
            ReactorProcessRecipe r = all.get(index);
            return new Info(r.purity, r.flammable, r.sealed ? r.pressureRisk : 0, Math.max(0, r.corrosiveRisk - 2),
                    r.pressureRisk >= 2, true, 3, r.ticks, true, 0);
        }
        if (kind == 1) {
            List<ProcessRecipe> all = ProcessRecipe.all();
            if (index >= all.size()) return null;
            ProcessRecipe r = all.get(index);
            int recovery = switch (r.type) {
                case RECRYSTALLIZER -> 20;
                case SLAKING_VAT -> 12;
                case FILTER_PRESS -> 8;
                default -> 0;
            };
            return new Info(r.outPurity >= 0 ? r.outPurity : 100, r.flammable(), r.pressureRisk(), r.compatibilityRisk(),
                    false, r.overheatCanIgnite(), r.heatMax, r.ticks,
                    r.outFluid != null && DoomedFluids.drugFor(r.outFluid) != null, recovery);
        }
        return null;
    }
}
