package com.mysticscrolls;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;

/** Donnees du joueur (pouvoir actif, pouvoirs appris, minuteurs), sauvegardees avec le joueur. */
public final class PlayerPowers {

    private PlayerPowers() {}

    private static NBTTagCompound data(EntityPlayer player) {
        NBTTagCompound root = player.getEntityData();
        if (!root.hasKey(EntityPlayer.PERSISTED_NBT_TAG, 10)) {
            root.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        NBTTagCompound persisted = root.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if (!persisted.hasKey(MysticScrolls.MODID, 10)) {
            persisted.setTag(MysticScrolls.MODID, new NBTTagCompound());
        }
        return persisted.getCompoundTag(MysticScrolls.MODID);
    }

    public static Power getActive(EntityPlayer player) {
        return Power.byId(data(player).getInteger("active"));
    }

    public static void setActive(EntityPlayer player, Power power) {
        data(player).setInteger("active", power.getId());
    }

    public static int getUnlocked(EntityPlayer player) {
        return data(player).getInteger("unlocked");
    }

    public static boolean isUnlocked(EntityPlayer player, Power power) {
        return (getUnlocked(player) & power.mask()) != 0;
    }

    /** Retourne true si le pouvoir vient d'etre appris (et n'etait pas deja connu). */
    public static boolean unlock(EntityPlayer player, Power power) {
        if (isUnlocked(player, power)) return false;
        data(player).setInteger("unlocked", getUnlocked(player) | power.mask());
        return true;
    }

    /** Demarre un minuteur (utilise pour les temps de recharge et les etats temporaires). */
    public static void setTimer(EntityPlayer player, String key, int ticks) {
        long until = ticks <= 0 ? 0L : player.world.getTotalWorldTime() + ticks;
        data(player).setLong(key, until);
    }

    /** Ticks restants sur un minuteur (0 si termine). */
    public static int timerLeft(EntityPlayer player, String key) {
        long left = data(player).getLong(key) - player.world.getTotalWorldTime();
        return left > 0L ? (int) left : 0;
    }

    public static void clearStates(EntityPlayer player) {
        NBTTagCompound d = data(player);
        d.setLong("surcharge", 0L);
        d.setLong("weapons", 0L);
    }

    /** Appele a la mort : on garde les pouvoirs appris et le pouvoir actif, mais plus les etats temporaires. */
    public static void copyFrom(EntityPlayer oldPlayer, EntityPlayer newPlayer) {
        NBTTagCompound oldRoot = oldPlayer.getEntityData();
        if (oldRoot.hasKey(EntityPlayer.PERSISTED_NBT_TAG, 10)) {
            newPlayer.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG,
                    oldRoot.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG).copy());
        }
        NBTTagCompound d = data(newPlayer);
        d.setLong("surcharge", 0L);
        d.setLong("weapons", 0L);
    }
}
