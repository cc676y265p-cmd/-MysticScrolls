package com.mysticscrolls.client;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.util.math.Vec3d;

public final class ClientState {

    public static class ActiveBeam {
        public final Vec3d start;
        public final Vec3d end;
        public final int type;
        public int ticksLeft;
        public final int maxTicks;

        public ActiveBeam(Vec3d start, Vec3d end, int type, int ticks) {
            this.start = start;
            this.end = end;
            this.type = type;
            this.ticksLeft = ticks;
            this.maxTicks = ticks;
        }
    }

    public static int active = 0;
    public static int unlocked = 0;
    public static int surchargeTicks = 0;
    public static int weaponTicks = 0;
    public static int strikeCdTicks = 0;
    public static int voidWalkTicks = 0;
    public static int possessedMobId = -1;
    public static int sphereCharge = 0;

    public static final List<ActiveBeam> BEAMS = new ArrayList<ActiveBeam>();

    private ClientState() {}

    public static void update(int active, int unlocked, int surchargeTicks, int weaponTicks,
                              int strikeCdTicks, int voidWalkTicks, int possessedMobId) {
        ClientState.active = active;
        ClientState.unlocked = unlocked;
        ClientState.surchargeTicks = surchargeTicks;
        ClientState.weaponTicks = weaponTicks;
        ClientState.strikeCdTicks = strikeCdTicks;
        ClientState.voidWalkTicks = voidWalkTicks;
        ClientState.possessedMobId = possessedMobId;
    }

    public static void addBeam(double sx, double sy, double sz, double ex, double ey, double ez, int type, int duration) {
        BEAMS.add(new ActiveBeam(new Vec3d(sx, sy, sz), new Vec3d(ex, ey, ez), type, duration));
    }

    public static void tick() {
        if (surchargeTicks > 0) surchargeTicks--;
        if (weaponTicks > 0) weaponTicks--;
        if (strikeCdTicks > 0) strikeCdTicks--;
        if (voidWalkTicks > 0) voidWalkTicks--;

        Iterator<ActiveBeam> it = BEAMS.iterator();
        while (it.hasNext()) {
            ActiveBeam b = it.next();
            b.ticksLeft--;
            if (b.ticksLeft <= 0) {
                it.remove();
            }
        }
    }
}
