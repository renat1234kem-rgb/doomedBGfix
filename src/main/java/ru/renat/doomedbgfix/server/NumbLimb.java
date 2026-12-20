package ru.renat.doomedbgfix.server;

/** Added to Doomed's LimbData by LimbDataMixin. */
public interface NumbLimb {

    /** Millilitres of local sedative in this limb; above 0 the limb feels no pain at all. */
    float bg$numb();

    void bg$setNumb(float ml);

    /** Pain that was blocked while numb; returned once and cleared. */
    float bg$takeDebt();
}
