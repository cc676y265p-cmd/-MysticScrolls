package com.mysticscrolls.client;

/** Etat des pouvoirs connu du client (rempli par PacketSync). */
public final class ClientState {

    public static int active = 0;
    public static int unlocked = 0;
    public static int surchargeTicks = 0;
    public static int weaponTicks = 0;
    public static int sphereCharge = 0; // 0..40 ticks de charge en cours

    private ClientState() {}

    public static void update(int active, int unlocked, int surchargeTicks, int weaponTicks) {
        ClientState.active = active;
        ClientState.unlocked = unlocked;
        ClientState.surchargeTicks = surchargeTicks;
        ClientState.weaponTicks = weaponTicks;
    }

    public static void tick() {
        if (surchargeTicks > 0) surchargeTicks--;
        if (weaponTicks > 0) weaponTicks--;
    }
}
