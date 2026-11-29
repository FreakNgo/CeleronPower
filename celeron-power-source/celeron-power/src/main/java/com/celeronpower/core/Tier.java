package com.celeronpower.core;

/** Performance presets, ordered from most aggressive savings to most headroom. */
public enum Tier {
    POTATO("Potato"), LOW("Low"), BALANCED("Balanced"), EXTREME("Extreme");

    private final String label;
    Tier(String label) { this.label = label; }
    public String label() { return label; }
}
