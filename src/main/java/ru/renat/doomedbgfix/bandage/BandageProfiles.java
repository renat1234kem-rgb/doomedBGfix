package ru.renat.doomedbgfix.bandage;

import net.mattlives.doomedmatu.body.DressingVisual;
import ru.renat.doomedbgfix.config.BGConfig;

public final class BandageProfiles {

    private BandageProfiles() {}

    public static float quality(String path) {
        if (path == null || path.isEmpty()) return BGConfig.bandageQualityDefault();
        for (String entry : BGConfig.bandageProfiles()) {
            int i = entry.indexOf('=');
            if (i <= 0 || !entry.substring(0, i).trim().equalsIgnoreCase(path)) continue;
            try {
                return Float.parseFloat(entry.substring(i + 1).trim());
            } catch (NumberFormatException ignored) {
                break;
            }
        }
        return BGConfig.bandageQualityDefault();
    }

    public static float quality(DressingVisual visual) {
        return quality(switch (visual) {
            case ADHESIVE -> "adhesivebandage";
            case IMPROVISED -> "rippeddressing";
            case MEDICATED -> "analgesicgauze";
            case OCCLUSIVE -> "plasticbandage";
            case ALGINATE -> "alginate";
            default -> "bandage";
        });
    }
}
