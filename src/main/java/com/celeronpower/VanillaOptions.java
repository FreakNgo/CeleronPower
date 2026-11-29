package com.celeronpower;

import com.celeronpower.core.VanillaTargets;
import net.minecraft.client.option.*;

import java.util.Objects;

/** Applies a preset's vanilla video options through the normal GameOptions setters (Sodium reads the same values). */
public final class VanillaOptions {
    private VanillaOptions() {}

    private static <T> void set(String name, SimpleOption<T> opt, T value) {
        try {
            if (!Objects.equals(opt.getValue(), value)) opt.setValue(value);
        } catch (Throwable t) {
            CeleronPower.LOG.warn("Could not set option {}: {}", name, t.toString());
        }
    }

    public static void apply(GameOptions o, VanillaTargets t) {
        set("viewDistance", o.getViewDistance(), t.viewDistance);
        set("simulationDistance", o.getSimulationDistance(), t.simulationDistance);
        set("graphics", o.getGraphicsMode(), t.fastGraphics ? GraphicsMode.FAST : GraphicsMode.FANCY);
        set("clouds", o.getCloudRenderMode(), t.clouds == 0 ? CloudRenderMode.OFF : t.clouds == 1 ? CloudRenderMode.FAST : CloudRenderMode.FANCY);
        set("particles", o.getParticles(), t.particles == 0 ? ParticlesMode.MINIMAL : t.particles == 1 ? ParticlesMode.DECREASED : ParticlesMode.ALL);
        set("ao", o.getAo(), t.ambientOcclusion);
        set("biomeBlend", o.getBiomeBlendRadius(), t.biomeBlend);
        set("entityDistanceScaling", o.getEntityDistanceScaling(), t.entityScaling);
        set("entityShadows", o.getEntityShadows(), t.entityShadows);
        set("mipmaps", o.getMipmapLevels(), t.mipmap); // last: changing it reloads resources
        try { o.write(); } catch (Throwable ignored) { }
    }
}
