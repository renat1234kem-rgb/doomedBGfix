package ru.renat.doomedbgfix.server;

import net.mattlives.doomedmatu.body.BodyPart;
import net.mattlives.doomedmatu.body.DrugService;
import net.mattlives.doomedmatu.body.DrugType;
import net.mattlives.doomedmatu.capability.DoomedData;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Method;

/** DrugService.applyDrugEffect is package-private in Doomed; the inhaler reuses it through reflection. */
public final class DrugReflect {

    private static Method apply;
    private static boolean failed;

    private DrugReflect() {}

    public static boolean applyDrugEffect(ServerPlayer sp, DoomedData data, BodyPart part, DrugType drug, float ml) {
        if (failed) return false;
        try {
            if (apply == null) {
                apply = DrugService.class.getDeclaredMethod("applyDrugEffect",
                    ServerPlayer.class, DoomedData.class, BodyPart.class, DrugType.class, float.class);
                apply.setAccessible(true);
            }
            apply.invoke(null, sp, data, part, drug, ml);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            failed = true;
            return false;
        }
    }
}
