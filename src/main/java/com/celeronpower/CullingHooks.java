package com.celeronpower;

import com.celeronpower.core.Diag;
import com.celeronpower.core.Settings;
import net.minecraft.block.entity.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Decision code behind the mixins. Visual-only: never touches world state. */
public final class CullingHooks {
    private CullingHooks() {}

    public static boolean shouldCullEntity(Entity e, double cx, double cy, double cz) {
        Settings s = CeleronPower.cfg;
        if (!s.enabled || !s.entityCulling) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        Entity cam = mc.getCameraEntity();
        if (e == cam || e == mc.player) return false;
        if (cam != null && (e.hasPassenger(cam) || e.isConnectedThroughVehicle(cam))) return false;
        if (e instanceof PlayerEntity || e.isGlowing()) return false;
        float size = Math.max(e.getWidth(), e.getHeight());
        if (size >= 3.0f) return false; // dragons, ghasts, giants: leave to vanilla
        Diag.entityChecks++;
        double d = e.squaredDistanceTo(cx, cy, cz);
        if (d > (size < 0.8f ? s.smallEntityDistSq : s.entityDistSq)) {
            Diag.entityCulled++;
            return true;
        }
        return false;
    }

    public static boolean shouldCullBlockEntity(BlockEntity be) {
        Settings s = CeleronPower.cfg;
        if (!s.enabled || !s.blockEntityCulling) return false;
        // Long-range or state-carrying renderers stay vanilla.
        if (be instanceof BeaconBlockEntity || be instanceof EndPortalBlockEntity || be instanceof PistonBlockEntity) return false;
        Vec3d p = MinecraftClient.getInstance().gameRenderer.getCamera().getPos();
        BlockPos bp = be.getPos();
        double dx = bp.getX() + 0.5 - p.x, dy = bp.getY() + 0.5 - p.y, dz = bp.getZ() + 0.5 - p.z;
        Diag.blockEntityChecks++;
        if (dx * dx + dy * dy + dz * dz > s.blockEntityDistSq) {
            Diag.blockEntityCulled++;
            return true;
        }
        return false;
    }

    public static boolean shouldDropParticle(double x, double y, double z) {
        Settings s = CeleronPower.cfg;
        if (!s.enabled || !s.particleOptimizer) return false;
        Diag.particleChecks++;
        Vec3d p = MinecraftClient.getInstance().gameRenderer.getCamera().getPos();
        double dx = x - p.x, dy = y - p.y, dz = z - p.z;
        if (dx * dx + dy * dy + dz * dz > s.particleDistSq || ParticleBudget.estimate() >= s.particleMax) {
            Diag.particleDropped++;
            return true;
        }
        ParticleBudget.noteSpawn();
        return false;
    }
}
