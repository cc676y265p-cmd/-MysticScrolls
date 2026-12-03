package com.mysticscrolls;

import java.util.HashSet;
import java.util.Set;

import com.mysticscrolls.entity.EntityElectricBall;
import com.mysticscrolls.network.Network;
import com.mysticscrolls.network.PacketAction;
import com.mysticscrolls.network.PacketSync;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;

/** Toute la logique cote serveur des pouvoirs. */
public final class PowerLogic {

    public static final int SURCHARGE_TICKS = 20 * 20;  // 20 s pour utiliser le laser apres s'etre surcharge
    public static final int WEAPONS_TICKS = 60 * 20;    // 60 s d'armes chargees
    public static final int FATIGUE_TICKS = 30 * 20;    // 30 s de fatigue apres le laser

    private PowerLogic() {}

    // ------------------------------------------------------------------ synchro

    public static void sync(EntityPlayerMP player, boolean openGui) {
        PacketSync packet = new PacketSync(
                PlayerPowers.getActive(player).getId(),
                PlayerPowers.getUnlocked(player),
                PlayerPowers.timerLeft(player, "surcharge"),
                PlayerPowers.timerLeft(player, "weapons"),
                openGui);
        Network.CHANNEL.sendTo(packet, player);
    }

    private static void msg(EntityPlayerMP player, String text) {
        player.sendStatusMessage(new TextComponentString(text), true);
    }

    // ------------------------------------------------------------------ actions

    public static void handleAction(EntityPlayerMP player, int type, int value) {
        if (!player.isEntityAlive()) {
            return;
        }
        if (type == PacketAction.SELECT) {
            select(player, value);
            return;
        }
        if (PlayerPowers.getActive(player) != Power.LIGHTNING) {
            return;
        }
        switch (type) {
            case PacketAction.SPHERE:  sphere(player, value); break;
            case PacketAction.STRIKE:  strike(player); break;
            case PacketAction.SELF:    selfCharge(player); break;
            case PacketAction.LASER:   laser(player); break;
            case PacketAction.WEAPONS: chargeWeapons(player); break;
            default: break;
        }
    }

    private static void select(EntityPlayerMP player, int id) {
        Power power = Power.byId(id);
        if (power != Power.NONE && (!power.isImplemented() || !PlayerPowers.isUnlocked(player, power))) {
            return;
        }
        PlayerPowers.setActive(player, power);
        PlayerPowers.clearStates(player);
        if (power == Power.NONE) {
            msg(player, "Pouvoir désactivé");
        } else {
            msg(player, "Pouvoir actif : " + power.getDisplayName());
        }
        sync(player, false);
    }

    // ---- Sphere electrique (maintenir la touche = plus de charge)

    private static void sphere(EntityPlayerMP player, int chargeTicks) {
        if (PlayerPowers.timerLeft(player, "cd_sphere") > 0) {
            return;
        }
        int c = MathHelper.clamp(chargeTicks, 1, 40);
        float charge = c / 40.0F;

        EntityElectricBall ball = new EntityElectricBall(player.world, player);
        ball.setCharge(charge);
        ball.shoot(player, player.rotationPitch, player.rotationYaw, 0.0F, 1.4F + charge * 0.8F, 0.0F);
        player.world.spawnEntity(ball);

        player.world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.PLAYERS, 1.0F, 0.6F + charge * 0.4F);
        PlayerPowers.setTimer(player, "cd_sphere", 12);
    }

    // ---- Foudre ciblee (la ou on regarde)

    private static void strike(EntityPlayerMP player) {
        if (PlayerPowers.timerLeft(player, "cd_strike") > 0) {
            return;
        }
        RayTraceResult target = player.rayTrace(64.0D, 1.0F);
        if (target == null || target.typeOfHit != RayTraceResult.Type.BLOCK) {
            msg(player, "Aucune cible à portée");
            return;
        }
        WorldServer world = player.getServerWorld();
        world.addWeatherEffect(new EntityLightningBolt(world, target.hitVec.x, target.hitVec.y, target.hitVec.z, false));
        PlayerPowers.setTimer(player, "cd_strike", 40);
    }

    // ---- Foudre sur soi : se surcharger (ouvre la possibilite du laser)

    private static void selfCharge(EntityPlayerMP player) {
        if (PlayerPowers.timerLeft(player, "cd_self") > 0) {
            return;
        }
        WorldServer world = player.getServerWorld();
        // effectOnly = true : eclair visuel et sonore, sans degats ni feu
        world.addWeatherEffect(new EntityLightningBolt(world, player.posX, player.posY, player.posZ, true));
        PlayerPowers.setTimer(player, "surcharge", SURCHARGE_TICKS);
        PlayerPowers.setTimer(player, "cd_self", 100);
        msg(player, "Surchargé ! Laser disponible pendant 20 s");
        sync(player, false);
    }

    // ---- Laser de foudre

    private static void laser(EntityPlayerMP player) {
        if (PlayerPowers.timerLeft(player, "surcharge") <= 0) {
            msg(player, "Il faut d'abord se surcharger");
            return;
        }
        WorldServer world = player.getServerWorld();
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLook(1.0F);
        Vec3d far = eye.add(look.scale(48.0D));

        RayTraceResult hit = world.rayTraceBlocks(eye, far, false, true, false);
        Vec3d end = hit != null ? hit.hitVec : far;
        double length = eye.distanceTo(end);

        Set<Entity> alreadyHit = new HashSet<Entity>();
        for (double d = 1.0D; d <= length; d += 0.5D) {
            Vec3d pt = eye.add(look.scale(d));
            world.spawnParticle(EnumParticleTypes.END_ROD, pt.x, pt.y - 0.2D, pt.z, 2, 0.04D, 0.04D, 0.04D, 0.0D);
            world.spawnParticle(EnumParticleTypes.CRIT_MAGIC, pt.x, pt.y - 0.2D, pt.z, 1, 0.12D, 0.12D, 0.12D, 0.0D);

            AxisAlignedBB box = new AxisAlignedBB(pt.x - 0.7D, pt.y - 0.7D, pt.z - 0.7D, pt.x + 0.7D, pt.y + 0.7D, pt.z + 0.7D);
            for (EntityLivingBase victim : world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
                if (victim == player || !alreadyHit.add(victim)) {
                    continue;
                }
                victim.attackEntityFrom(DamageSource.causePlayerDamage(player), 20.0F);
                victim.setFire(5);
                victim.addPotionEffect(new PotionEffect(ModPotions.ELECTROCUTION, 200, 1));
            }
        }

        if (hit != null) {
            world.addWeatherEffect(new EntityLightningBolt(world, end.x, end.y, end.z, true));
            world.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, end.x, end.y, end.z, 3, 0.5D, 0.5D, 0.5D, 0.0D);
            AxisAlignedBB zone = new AxisAlignedBB(end.x - 3.0D, end.y - 3.0D, end.z - 3.0D, end.x + 3.0D, end.y + 3.0D, end.z + 3.0D);
            for (EntityLivingBase victim : world.getEntitiesWithinAABB(EntityLivingBase.class, zone)) {
                if (victim == player || !alreadyHit.add(victim)) {
                    continue;
                }
                victim.attackEntityFrom(DamageSource.causePlayerDamage(player), 8.0F);
                victim.addPotionEffect(new PotionEffect(ModPotions.ELECTROCUTION, 120, 0));
            }
        }

        world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_LIGHTNING_THUNDER, SoundCategory.PLAYERS, 2.0F, 1.6F);
        world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 1.0F, 1.8F);

        // Contrepartie : ralenti et ne peut plus courir pendant 30 s
        player.addPotionEffect(new PotionEffect(ModPotions.STATIC_FATIGUE, FATIGUE_TICKS, 0));
        PlayerPowers.setTimer(player, "surcharge", 0);
        PlayerPowers.setTimer(player, "cd_self", 200);
        msg(player, "Laser ! Fatigue statique pendant 30 s");
        sync(player, false);
    }

    // ---- Armes et outils charges

    private static void chargeWeapons(EntityPlayerMP player) {
        if (PlayerPowers.timerLeft(player, "cd_weapons") > 0) {
            return;
        }
        PlayerPowers.setTimer(player, "weapons", WEAPONS_TICKS);
        PlayerPowers.setTimer(player, "cd_weapons", 40);
        player.world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_LIGHTNING_IMPACT, SoundCategory.PLAYERS, 0.7F, 1.8F);
        msg(player, "Armes et outils chargés pendant 60 s");
        sync(player, false);
    }
}
