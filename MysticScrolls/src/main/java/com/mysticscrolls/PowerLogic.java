package com.mysticscrolls;

import java.util.HashSet;
import java.util.Set;

import com.mysticscrolls.entity.EntityElectricBall;
import com.mysticscrolls.entity.EntityInfectedCocoon;
import com.mysticscrolls.entity.EntityVoidSingularity;
import com.mysticscrolls.network.Network;
import com.mysticscrolls.network.PacketAction;
import com.mysticscrolls.network.PacketBeam;
import com.mysticscrolls.network.PacketSync;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityElderGuardian;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityEvoker;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntityShulker;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.monster.EntityStray;
import net.minecraft.entity.monster.EntityVex;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.entity.passive.EntityLlama;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityDragonFireball;
import net.minecraft.entity.projectile.EntityEvokerFangs;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.entity.projectile.EntityLlamaSpit;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.entity.projectile.EntityShulkerBullet;
import net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.entity.projectile.EntityTippedArrow;
import net.minecraft.entity.projectile.EntityWitherSkull;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.PotionTypes;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.NetworkRegistry;

public final class PowerLogic {

    public static final int SURCHARGE_TICKS = 20 * 20;  // 20 s de surcharge
    public static final int WEAPONS_TICKS   = 60 * 20;  // 60 s d'armes chargees
    public static final int STRIKE_CD_TICKS = 10 * 20;  // 10 s (reduit depuis 30 s)

    private PowerLogic() {}

    // ------------------------------------------------------------------ synchro

    public static void sync(EntityPlayerMP player, boolean openGui) {
        PacketSync packet = new PacketSync(
                PlayerPowers.getActive(player).getId(),
                PlayerPowers.getUnlocked(player),
                PlayerPowers.timerLeft(player, "surcharge"),
                PlayerPowers.timerLeft(player, "weapons"),
                PlayerPowers.timerLeft(player, "cd_strike"),
                PlayerPowers.timerLeft(player, "void_walk"),
                PlayerPowers.getPossessedMobId(player),
                openGui);
        Network.CHANNEL.sendTo(packet, player);
    }

    private static void msg(EntityPlayerMP player, String text) {
        player.sendStatusMessage(new TextComponentString(text), true);
    }

    private static void sendBeam(WorldServer world, Vec3d start, Vec3d end, int beamType, int durationTicks) {
        PacketBeam packet = new PacketBeam(
                start.x, start.y, start.z,
                end.x, end.y, end.z,
                beamType, durationTicks);
        Network.CHANNEL.sendToAllAround(packet,
                new NetworkRegistry.TargetPoint(world.provider.getDimension(), start.x, start.y, start.z, 96.0D));
    }

    // ------------------------------------------------------------------ dispatch

    public static void handleAction(EntityPlayerMP player, int type, int value) {
        if (!player.isEntityAlive()) {
            return;
        }
        if (type == PacketAction.SELECT) {
            if (PlayerPowers.isPossessing(player)) {
                endPossession(player, true);
            }
            select(player, value);
            return;
        }

        Power active = PlayerPowers.getActive(player);
        if (active == Power.LIGHTNING) {
            switch (type) {
                case PacketAction.SKILL_1: sphere(player, value); break;
                case PacketAction.SKILL_2: strike(player); break;
                case PacketAction.SKILL_3: selfCharge(player); break;
                case PacketAction.SKILL_4: laser(player); break;
                case PacketAction.SKILL_5: chargeWeapons(player); break;
                default: break;
            }
        } else if (active == Power.VOID) {
            switch (type) {
                case PacketAction.SKILL_1: voidRiftSlash(player); break;
                case PacketAction.SKILL_2: voidSwapOrBlink(player); break;
                case PacketAction.SKILL_3: voidSingularity(player); break;
                case PacketAction.SKILL_4: voidStasis(player); break;
                case PacketAction.SKILL_5: voidWalk(player); break;
                default: break;
            }
        } else if (active == Power.INFECTION) {
            if (PlayerPowers.isPossessing(player)) {
                switch (type) {
                    case PacketAction.SKILL_1: mobAttackPrimary(player); break;
                    case PacketAction.SKILL_2: mobAttackSecondary(player); break;
                    case PacketAction.EXIT_POSSESS: endPossession(player, true); break;
                    default: break;
                }
            } else if (type == PacketAction.SKILL_1) {
                tryPossessLookedMob(player);
            }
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

    // ==================================================================
    // 1. POUVOIR DE LA FOUDRE
    // ==================================================================

    private static void sphere(EntityPlayerMP player, int chargeTicks) {
        if (PlayerPowers.timerLeft(player, "cd_sphere") > 0) return;
        int c = MathHelper.clamp(chargeTicks, 1, 40);
        float charge = c / 40.0F;

        EntityElectricBall ball = new EntityElectricBall(player.world, player);
        ball.setCharge(charge);
        ball.shoot(player, player.rotationPitch, player.rotationYaw, 0.0F, 1.4F + charge * 0.8F, 0.0F);
        player.world.spawnEntity(ball);

        player.world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.PLAYERS, 1.0F, 0.6F + charge * 0.4F);
        PlayerPowers.setTimer(player, "cd_sphere", 8);
    }

    private static void strike(EntityPlayerMP player) {
        int left = PlayerPowers.timerLeft(player, "cd_strike");
        if (left > 0) {
            msg(player, "Foudre ciblée en recharge (" + ((left + 19) / 20) + " s)");
            return;
        }
        RayTraceResult target = player.rayTrace(64.0D, 1.0F);
        if (target == null || target.typeOfHit == RayTraceResult.Type.MISS) {
            msg(player, "Aucune cible à portée");
            return;
        }
        WorldServer world = player.getServerWorld();
        world.addWeatherEffect(new EntityLightningBolt(world, target.hitVec.x, target.hitVec.y, target.hitVec.z, false));
        PlayerPowers.setTimer(player, "cd_strike", STRIKE_CD_TICKS);
        sync(player, false);
    }

    private static void selfCharge(EntityPlayerMP player) {
        if (PlayerPowers.timerLeft(player, "cd_self") > 0) return;
        WorldServer world = player.getServerWorld();
        // Eclair purement visuel sur le joueur (0 degat, 0 feu)
        world.addWeatherEffect(new EntityLightningBolt(world, player.posX, player.posY, player.posZ, true));
        PlayerPowers.setTimer(player, "surcharge", SURCHARGE_TICKS);
        PlayerPowers.setTimer(player, "cd_self", 60);
        msg(player, "Surchargé ! Lasers illimités pendant 20 s");
        sync(player, false);
    }

    private static void laser(EntityPlayerMP player) {
        if (PlayerPowers.timerLeft(player, "surcharge") <= 0) {
            msg(player, "Il faut d'abord se surcharger");
            return;
        }
        if (PlayerPowers.timerLeft(player, "cd_laser") > 0) {
            return;
        }
        WorldServer world = player.getServerWorld();
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLook(1.0F);
        Vec3d right = look.crossProduct(new Vec3d(0.0D, 1.0D, 0.0D)).normalize();
        Vec3d start = eye.add(look.scale(0.6D)).add(right.scale(0.28D)).add(0.0D, -0.25D, 0.0D);
        Vec3d far = eye.add(look.scale(48.0D));

        RayTraceResult hit = world.rayTraceBlocks(eye, far, false, true, false);
        Vec3d end = hit != null ? hit.hitVec : far;
        double length = eye.distanceTo(end);

        sendBeam(world, start, end, PacketBeam.TYPE_LIGHTNING, 12);

        Set<Entity> alreadyHit = new HashSet<Entity>();
        for (double d = 0.5D; d <= length; d += 0.5D) {
            Vec3d pt = eye.add(look.scale(d));
            AxisAlignedBB box = new AxisAlignedBB(pt.x - 0.8D, pt.y - 0.8D, pt.z - 0.8D, pt.x + 0.8D, pt.y + 0.8D, pt.z + 0.8D);
            for (EntityLivingBase victim : world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
                if (victim == player || !alreadyHit.add(victim)) continue;
                victim.attackEntityFrom(DamageSource.causePlayerDamage(player), 20.0F);
                victim.setFire(4);
                victim.addPotionEffect(new PotionEffect(ModPotions.ELECTROCUTION, 160, 1));
            }
        }

        if (hit != null) {
            world.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, end.x, end.y, end.z, 2, 0.4D, 0.4D, 0.4D, 0.0D);
            AxisAlignedBB zone = new AxisAlignedBB(end.x - 3.0D, end.y - 3.0D, end.z - 3.0D, end.x + 3.0D, end.y + 3.0D, end.z + 3.0D);
            for (EntityLivingBase victim : world.getEntitiesWithinAABB(EntityLivingBase.class, zone)) {
                if (victim == player || !alreadyHit.add(victim)) continue;
                victim.attackEntityFrom(DamageSource.causePlayerDamage(player), 8.0F);
                victim.addPotionEffect(new PotionEffect(ModPotions.ELECTROCUTION, 100, 0));
            }
        }

        world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_LIGHTNING_THUNDER, SoundCategory.PLAYERS, 1.6F, 1.7F);
        world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 0.8F, 1.9F);

        // Aucun ralentissement + la surcharge reste active pour tirer d'autres lasers
        PlayerPowers.setTimer(player, "cd_laser", 20);
    }

    private static void chargeWeapons(EntityPlayerMP player) {
        if (PlayerPowers.timerLeft(player, "cd_weapons") > 0) return;
        PlayerPowers.setTimer(player, "weapons", WEAPONS_TICKS);
        PlayerPowers.setTimer(player, "cd_weapons", 20);
        player.world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_LIGHTNING_IMPACT, SoundCategory.PLAYERS, 0.7F, 1.8F);
        msg(player, "Halo électrique actif sur les armes (60 s)");
        sync(player, false);
    }

    // ==================================================================
    // 2. POUVOIR DU VIDE (DISTORSION SPATIALE & GRAVITE)
    // ==================================================================

    /** [R] Dechirure Spatiale : tranche l'espace, attire les ennemis et aspire le butin. */
    private static void voidRiftSlash(EntityPlayerMP player) {
        if (PlayerPowers.timerLeft(player, "cd_void_slash") > 0) return;
        WorldServer world = player.getServerWorld();
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLook(1.0F);
        Vec3d right = look.crossProduct(new Vec3d(0.0D, 1.0D, 0.0D)).normalize();

        // Trace une entaille diagonale dans l'espace devant le joueur
        Vec3d center = eye.add(look.scale(4.5D));
        Vec3d slashStart = center.subtract(right.scale(2.6D)).add(0.0D, 1.4D, 0.0D);
        Vec3d slashEnd   = center.add(right.scale(2.6D)).add(0.0D, -1.4D, 0.0D);
        sendBeam(world, slashStart, slashEnd, PacketBeam.TYPE_VOID_SLASH, 10);

        AxisAlignedBB zone = new AxisAlignedBB(eye.x, eye.y, eye.z, eye.x, eye.y, eye.z)
                .expand(look.x * 16.0D, look.y * 16.0D, look.z * 16.0D).grow(2.5D);

        for (Entity e : world.getEntitiesWithinAABBExcludingEntity(player, zone)) {
            if (e instanceof EntityLivingBase) {
                EntityLivingBase target = (EntityLivingBase) e;
                target.attackEntityFrom(DamageSource.causeIndirectMagicDamage(player, player), 12.0F);
                target.addPotionEffect(new PotionEffect(MobEffects.WITHER, 80, 1));
                // Attire la cible vers le joueur
                target.motionX = (player.posX - target.posX) * 0.25D;
                target.motionY = 0.25D;
                target.motionZ = (player.posZ - target.posZ) * 0.25D;
                target.velocityChanged = true;
            } else if (e instanceof EntityItem || e instanceof EntityXPOrb) {
                // Teleporte le butin directement sur le joueur
                e.setPositionAndUpdate(player.posX, player.posY + 0.5D, player.posZ);
            }
        }

        world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.PLAYERS, 1.2F, 1.6F);
        PlayerPowers.setTimer(player, "cd_void_slash", 18);
    }

    /** [G] Transposition : echange de place avec une entite ou traverse les murs. */
    private static void voidSwapOrBlink(EntityPlayerMP player) {
        int left = PlayerPowers.timerLeft(player, "cd_void_swap");
        if (left > 0) {
            msg(player, "Transposition en recharge (" + ((left + 19) / 20) + " s)");
            return;
        }
        WorldServer world = player.getServerWorld();
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLook(1.0F);
        Vec3d far = eye.add(look.scale(24.0D));

        // 1. Cherche une entite vivante sur la ligne de visee pour echanger de place
        EntityLivingBase swapTarget = findLookedLiving(player, 24.0D);
        if (swapTarget != null) {
            double px = player.posX, py = player.posY, pz = player.posZ;
            double tx = swapTarget.posX, ty = swapTarget.posY, tz = swapTarget.posZ;

            world.spawnParticle(EnumParticleTypes.PORTAL, px, py + 1.0D, pz, 40, 0.5D, 0.8D, 0.5D, 0.2D);
            world.spawnParticle(EnumParticleTypes.PORTAL, tx, ty + 1.0D, tz, 40, 0.5D, 0.8D, 0.5D, 0.2D);

            player.setPositionAndUpdate(tx, ty, tz);
            swapTarget.setPositionAndUpdate(px, py, pz);
            swapTarget.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 60, 0));
            swapTarget.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 2));

            world.playSound(null, tx, ty, tz, SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.PLAYERS, 1.3F, 0.8F);
            msg(player, "Transposition avec " + swapTarget.getName() + " !");
            PlayerPowers.setTimer(player, "cd_void_swap", 80); // 4 s
            return;
        }

        // 2. Sinon, traverse l'espace / les obstacles jusqu'a 16 blocs
        Vec3d dest = eye.add(look.scale(14.0D));
        BlockPos pos = new BlockPos(dest.x, dest.y, dest.z);
        for (int i = 0; i < 6; i++) {
            if (world.isAirBlock(pos) && world.isAirBlock(pos.up())) break;
            pos = pos.up();
        }
        world.spawnParticle(EnumParticleTypes.PORTAL, player.posX, player.posY + 1.0D, player.posZ, 35, 0.5D, 0.8D, 0.5D, 0.2D);
        player.setPositionAndUpdate(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        player.fallDistance = 0.0F;
        world.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.PLAYERS, 1.2F, 1.2F);
        PlayerPowers.setTimer(player, "cd_void_swap", 80);
    }

    /** [V] Puits Gravitationnel : ouvre un trou noir qui attire et ecrase les ennemis. */
    private static void voidSingularity(EntityPlayerMP player) {
        int left = PlayerPowers.timerLeft(player, "cd_void_sing");
        if (left > 0) {
            msg(player, "Puits gravitationnel en recharge (" + ((left + 19) / 20) + " s)");
            return;
        }
        RayTraceResult target = player.rayTrace(28.0D, 1.0F);
        Vec3d pos = (target != null && target.typeOfHit != RayTraceResult.Type.MISS)
                ? target.hitVec.add(0.0D, 1.5D, 0.0D)
                : player.getPositionEyes(1.0F).add(player.getLook(1.0F).scale(9.0D));

        WorldServer world = player.getServerWorld();
        EntityVoidSingularity sing = new EntityVoidSingularity(world, player);
        sing.setPosition(pos.x, pos.y, pos.z);
        world.spawnEntity(sing);

        world.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.PLAYERS, 0.7F, 1.8F);
        PlayerPowers.setTimer(player, "cd_void_sing", 200); // 10 s
        msg(player, "Puits gravitationnel ouvert !");
    }

    /** [B] Stase Dimensionnelle : fige les ennemis en apesanteur puis les ecrase au sol. */
    private static void voidStasis(EntityPlayerMP player) {
        int left = PlayerPowers.timerLeft(player, "cd_void_stasis");
        if (left > 0) {
            msg(player, "Stase en recharge (" + ((left + 19) / 20) + " s)");
            return;
        }
        WorldServer world = player.getServerWorld();
        AxisAlignedBB area = player.getEntityBoundingBox().grow(10.0D);
        int count = 0;
        for (EntityLivingBase target : world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            if (target == player) continue;
            // Marque l'entite en stase pendant 80 ticks (4 s)
            target.getEntityData().setLong("mystic_stasis_until", world.getTotalWorldTime() + 80L);
            target.motionY = 0.35D;
            target.velocityChanged = true;
            count++;
        }
        world.spawnParticle(EnumParticleTypes.DRAGON_BREATH, player.posX, player.posY + 1.0D, player.posZ, 60, 4.0D, 1.5D, 4.0D, 0.05D);
        world.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_ILLAGER_CAST_SPELL, SoundCategory.PLAYERS, 1.3F, 0.5F);
        PlayerPowers.setTimer(player, "cd_void_stasis", 220); // 11 s
        msg(player, count > 0 ? ("Stase dimensionnelle (" + count + " cibles figées)") : "Onde de stase libérée");
    }

    /** [N] Marche du Neant : vol libre intangible pendant 8 secondes. */
    private static void voidWalk(EntityPlayerMP player) {
        int left = PlayerPowers.timerLeft(player, "cd_void_walk");
        if (left > 0) {
            msg(player, "Marche du Néant en recharge (" + ((left + 19) / 20) + " s)");
            return;
        }
        PlayerPowers.setTimer(player, "void_walk", 160);    // 8 s
        PlayerPowers.setTimer(player, "cd_void_walk", 240); // 12 s
        player.capabilities.allowFlying = true;
        player.capabilities.isFlying = true;
        player.sendPlayerAbilities();
        player.addPotionEffect(new PotionEffect(MobEffects.INVISIBILITY, 160, 0, false, false));
        player.world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_ENDERDRAGON_FLAP, SoundCategory.PLAYERS, 1.1F, 0.6F);
        msg(player, "Marche du Néant activée (8 s de vol astral)");
        sync(player, false);
    }

    private static EntityLivingBase findLookedLiving(EntityPlayerMP player, double maxDist) {
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLook(1.0F);
        Vec3d far = eye.add(look.scale(maxDist));
        AxisAlignedBB searchBox = player.getEntityBoundingBox().expand(look.x * maxDist, look.y * maxDist, look.z * maxDist).grow(1.0D);

        EntityLivingBase best = null;
        double bestDist = maxDist;
        for (Entity e : player.world.getEntitiesWithinAABBExcludingEntity(player, searchBox)) {
            if (!(e instanceof EntityLivingBase) || e instanceof EntityInfectedCocoon) continue;
            AxisAlignedBB bb = e.getEntityBoundingBox().grow(0.35D);
            RayTraceResult intercept = bb.calculateIntercept(eye, far);
            if (intercept != null) {
                double d = eye.distanceTo(intercept.hitVec);
                if (d < bestDist) {
                    bestDist = d;
                    best = (EntityLivingBase) e;
                }
            }
        }
        return best;
    }

    // ==================================================================
    // 3. POUVOIR DE L'INFECTION (POSSESSION DE MOBS & BOSS + COCON)
    // ==================================================================

    private static void tryPossessLookedMob(EntityPlayerMP player) {
        EntityLivingBase target = findLookedLiving(player, 14.0D);
        if (target instanceof EntityLiving) {
            startPossession(player, (EntityLiving) target);
        } else {
            msg(player, "Vise une créature ou un boss à moins de 14 blocs");
        }
    }

    public static void startPossession(EntityPlayerMP player, EntityLiving target) {
        if (PlayerPowers.isPossessing(player)) return;
        if (target == null || !target.isEntityAlive()) {
            return;
        }

        WorldServer world = player.getServerWorld();
        EntityInfectedCocoon cocoon = new EntityInfectedCocoon(world, player, target);
        cocoon.setPosition(player.posX, player.posY, player.posZ);
        world.spawnEntity(cocoon);

        // Desactive l'IA autonome du mob/boss
        target.setAttackTarget(null);
        target.getNavigator().clearPath();
        target.enablePersistence();
        if (target instanceof EntityDragon) {
            ((EntityDragon) target).setNoAI(true);
        }

        player.setInvisible(true);
        player.setEntityInvulnerable(true);

        PlayerPowers.setPossession(player, target.getEntityId(), cocoon.getEntityId());
        world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_SLIME_SQUISH, SoundCategory.PLAYERS, 1.4F, 0.5F);
        world.spawnParticle(EnumParticleTypes.SMOKE_LARGE, player.posX, player.posY + 1.0D, player.posZ, 30, 0.5D, 0.8D, 0.5D, 0.05D);

        msg(player, "Possession : " + target.getName() + " ([X] pour quitter)");
        sync(player, false);
    }

    public static void endPossession(EntityPlayerMP player, boolean killHost) {
        int mobId = PlayerPowers.getPossessedMobId(player);
        int cocoonId = PlayerPowers.getCocoonId(player);
        PlayerPowers.clearPossession(player);

        WorldServer world = player.getServerWorld();
        Entity cocoonEntity = world.getEntityByID(cocoonId);
        if (cocoonEntity instanceof EntityInfectedCocoon) {
            player.setPositionAndUpdate(cocoonEntity.posX, cocoonEntity.posY, cocoonEntity.posZ);
            world.spawnParticle(EnumParticleTypes.SMOKE_LARGE, cocoonEntity.posX, cocoonEntity.posY + 1.0D, cocoonEntity.posZ,
                    35, 0.6D, 0.8D, 0.6D, 0.08D);
            world.playSound(null, cocoonEntity.posX, cocoonEntity.posY, cocoonEntity.posZ,
                    SoundEvents.ENTITY_SLIME_SQUISH, SoundCategory.PLAYERS, 1.4F, 0.7F);
            cocoonEntity.setDead();
        }

        Entity mobEntity = world.getEntityByID(mobId);
        if (mobEntity instanceof EntityLivingBase && mobEntity.isEntityAlive() && killHost) {
            EntityLivingBase living = (EntityLivingBase) mobEntity;
            if (living instanceof EntityDragon) {
                ((EntityDragon) living).setNoAI(false);
            }
            living.attackEntityFrom(DamageSource.causePlayerDamage(player), Float.MAX_VALUE);
            if (living.isEntityAlive()) {
                living.setHealth(0.0F);
                living.onDeath(DamageSource.causePlayerDamage(player));
            }
        }

        player.setInvisible(false);
        player.setEntityInvulnerable(false);
        player.fallDistance = 0.0F;
        msg(player, "Fin de possession — Cocon ouvert");
        sync(player, false);
    }

    private static EntityLiving getControlledMob(EntityPlayerMP player) {
        Entity e = player.world.getEntityByID(PlayerPowers.getPossessedMobId(player));
        return (e instanceof EntityLiving && e.isEntityAlive()) ? (EntityLiving) e : null;
    }

    // ---- Vraies attaques et capacites vanilla du mob/boss possede ----

    private static void mobAttackPrimary(EntityPlayerMP player) {
        EntityLiving mob = getControlledMob(player);
        if (mob == null || PlayerPowers.timerLeft(player, "cd_mob_1") > 0) return;
        WorldServer world = player.getServerWorld();
        Vec3d look = mob.getLookVec();
        mob.swingArm(EnumHand.MAIN_HAND);

        // 1. Ender Dragon : Boule de feu du Dragon
        if (mob instanceof EntityDragon) {
            Vec3d head = mob.getPositionEyes(1.0F).add(look.scale(3.5D));
            EntityDragonFireball dfb = new EntityDragonFireball(world, mob, look.x * 2.0D, look.y * 2.0D, look.z * 2.0D);
            dfb.setPosition(head.x, head.y, head.z);
            world.spawnEntity(dfb);
            world.playSound(null, mob.posX, mob.posY, mob.posZ, SoundEvents.ENTITY_ENDERDRAGON_SHOOT, SoundCategory.HOSTILE, 2.0F, 1.0F);
            PlayerPowers.setTimer(player, "cd_mob_1", 18);
            return;
        }
        // 2. Wither : Crane de Wither noir
        if (mob instanceof EntityWither) {
            Vec3d head = mob.getPositionEyes(1.0F).add(look.scale(1.5D));
            EntityWitherSkull skull = new EntityWitherSkull(world, mob, look.x * 2.2D, look.y * 2.2D, look.z * 2.2D);
            skull.setPosition(head.x, head.y, head.z);
            world.spawnEntity(skull);
            world.playSound(null, mob.posX, mob.posY, mob.posZ, SoundEvents.ENTITY_WITHER_SHOOT, SoundCategory.HOSTILE, 1.5F, 1.0F);
            PlayerPowers.setTimer(player, "cd_mob_1", 14);
            return;
        }
        // 3. Creeper : Explosion native
        if (mob instanceof EntityCreeper) {
            float power = ((EntityCreeper) mob).getPowered() ? 6.0F : 3.0F;
            world.createExplosion(mob, mob.posX, mob.posY, mob.posZ, power, true);
            endPossession(player, true);
            return;
        }
        // 4. Squelette / Stray : Tir d'arc
        if (mob instanceof EntitySkeleton || mob instanceof EntityStray) {
            EntityTippedArrow arrow = new EntityTippedArrow(world, mob);
            if (mob instanceof EntityStray) {
                arrow.addEffect(new PotionEffect(MobEffects.SLOWNESS, 600, 0));
            }
            arrow.shoot(mob, mob.rotationPitch, mob.rotationYaw, 0.0F, 2.2F, 1.0F);
            world.spawnEntity(arrow);
            world.playSound(null, mob.posX, mob.posY, mob.posZ, SoundEvents.ENTITY_SKELETON_SHOOT, SoundCategory.HOSTILE, 1.0F, 1.0F);
            PlayerPowers.setTimer(player, "cd_mob_1", 16);
            return;
        }
        // 5. Blaze : Boule de feu incendiaire
        if (mob instanceof EntityBlaze) {
            EntitySmallFireball sfb = new EntitySmallFireball(world, mob, look.x * 2.0D, look.y * 2.0D, look.z * 2.0D);
            sfb.posY = mob.posY + mob.height * 0.6D;
            world.spawnEntity(sfb);
            world.playSound(null, mob.posX, mob.posY, mob.posZ, SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.HOSTILE, 1.0F, 1.0F);
            PlayerPowers.setTimer(player, "cd_mob_1", 12);
            return;
        }
        // 6. Ghast : Boule de feu explosive
        if (mob instanceof EntityGhast) {
            Vec3d mouth = mob.getPositionEyes(1.0F).add(look.scale(2.5D));
            EntityLargeFireball lfb = new EntityLargeFireball(world, mob, look.x * 2.0D, look.y * 2.0D, look.z * 2.0D);
            lfb.setPosition(mouth.x, mouth.y, mouth.z);
            lfb.explosionPower = 2;
            world.spawnEntity(lfb);
            world.playSound(null, mob.posX, mob.posY, mob.posZ, SoundEvents.ENTITY_GHAST_SHOOT, SoundCategory.HOSTILE, 2.0F, 1.0F);
            PlayerPowers.setTimer(player, "cd_mob_1", 25);
            return;
        }
        // 7. Sorciere : Potion jetable de degats/poison
        if (mob instanceof EntityWitch) {
            ItemStack potion = PotionUtils.addPotionToItemStack(new ItemStack(Items.SPLASH_POTION), PotionTypes.HARMING);
            EntityPotion ep = new EntityPotion(world, mob, potion);
            ep.shoot(mob, mob.rotationPitch, mob.rotationYaw, -10.0F, 1.1F, 1.0F);
            world.spawnEntity(ep);
            world.playSound(null, mob.posX, mob.posY, mob.posZ, SoundEvents.ENTITY_WITCH_THROW, SoundCategory.HOSTILE, 1.0F, 1.0F);
            PlayerPowers.setTimer(player, "cd_mob_1", 22);
            return;
        }
        // 8. Gardien / Ancien Gardien : Rayon laser aquatique
        if (mob instanceof EntityGuardian) {
            Vec3d eye = mob.getPositionEyes(1.0F);
            Vec3d far = eye.add(look.scale(16.0D));
            RayTraceResult hit = world.rayTraceBlocks(eye, far, false, true, false);
            Vec3d end = hit != null ? hit.hitVec : far;
            sendBeam(world, eye, end, PacketBeam.TYPE_GUARDIAN, 10);
            for (EntityLivingBase t : world.getEntitiesWithinAABB(EntityLivingBase.class,
                    mob.getEntityBoundingBox().expand(look.x * 16.0D, look.y * 16.0D, look.z * 16.0D).grow(1.0D))) {
                if (t == mob || t == player) continue;
                t.attackEntityFrom(DamageSource.causeIndirectMagicDamage(mob, mob), (mob instanceof EntityElderGuardian) ? 12.0F : 8.0F);
            }
            PlayerPowers.setTimer(player, "cd_mob_1", 25);
            return;
        }
        // 9. Shulker : Projectile a tete chercheuse
        if (mob instanceof EntityShulker) {
            EntityLivingBase target = findLookedLiving(player, 24.0D);
            if (target != null && target != mob) {
                EntityShulkerBullet bullet = new EntityShulkerBullet(world, mob, target, EnumFacing.Axis.Y);
                world.spawnEntity(bullet);
                world.playSound(null, mob.posX, mob.posY, mob.posZ, SoundEvents.ENTITY_SHULKER_SHOOT, SoundCategory.HOSTILE, 1.0F, 1.0F);
            }
            PlayerPowers.setTimer(player, "cd_mob_1", 20);
            return;
        }
        // 10. Evocateur : Machoires d'evocateur
        if (mob instanceof EntityEvoker) {
            for (int i = 1; i <= 8; i++) {
                double fx = mob.posX + look.x * i * 1.3D;
                double fz = mob.posZ + look.z * i * 1.3D;
                world.spawnEntity(new EntityEvokerFangs(world, fx, mob.posY, fz, mob.rotationYaw, i * 2, mob));
            }
            PlayerPowers.setTimer(player, "cd_mob_1", 30);
            return;
        }
        // 11. Bonhomme de neige / Lama
        if (mob instanceof EntitySnowman) {
            EntitySnowball sb = new EntitySnowball(world, mob);
            sb.shoot(mob, mob.rotationPitch, mob.rotationYaw, 0.0F, 1.6F, 1.0F);
            world.spawnEntity(sb);
            PlayerPowers.setTimer(player, "cd_mob_1", 6);
            return;
        }
        if (mob instanceof EntityLlama) {
            EntityLlamaSpit spit = new EntityLlamaSpit(world);
            spit.setPosition(mob.posX + look.x, mob.posY + mob.getEyeHeight(), mob.posZ + look.z);
            spit.shoot(look.x, look.y, look.z, 1.5F, 1.0F);
            world.spawnEntity(spit);
            PlayerPowers.setTimer(player, "cd_mob_1", 15);
            return;
        }

        // 12. Attaque de melee vanilla authentique (Zombie, Husk, Pigman, Araignee, Golem, Enderman, Loup, etc.)
        double reachDist = Math.max(2.6D, mob.width * 1.6D + 1.4D);
        AxisAlignedBB reach = mob.getEntityBoundingBox().grow(1.2D).offset(look.x * reachDist * 0.6D, 0.0D, look.z * reachDist * 0.6D);
        for (EntityLivingBase target : world.getEntitiesWithinAABB(EntityLivingBase.class, reach)) {
            if (target == mob || target == player) continue;
            // Utilise la methode native du mob (degats exacts + effets natifs : faim, poison, projection golem, etc.)
            boolean hit = mob.attackEntityAsMob(target);
            if (!hit) {
                target.attackEntityFrom(DamageSource.causeMobDamage(mob), 4.0F);
            }
        }
        PlayerPowers.setTimer(player, "cd_mob_1", 12);
    }

    /** Capacite secondaire native (uniquement pour les mobs qui en ont une vraie en jeu). */
    private static void mobAttackSecondary(EntityPlayerMP player) {
        EntityLiving mob = getControlledMob(player);
        if (mob == null || PlayerPowers.timerLeft(player, "cd_mob_2") > 0) return;
        WorldServer world = player.getServerWorld();
        Vec3d look = mob.getLookVec();

        if (mob instanceof EntityDragon) {
            // Charge aerienne et battement d'ailes
            mob.motionX = look.x * 2.2D;
            mob.motionY = look.y * 1.5D;
            mob.motionZ = look.z * 2.2D;
            mob.velocityChanged = true;
            world.playSound(null, mob.posX, mob.posY, mob.posZ, SoundEvents.ENTITY_ENDERDRAGON_GROWL, SoundCategory.HOSTILE, 2.0F, 1.0F);
            PlayerPowers.setTimer(player, "cd_mob_2", 50);
        } else if (mob instanceof EntityWither) {
            // Crane bleu perforant (invulnerable)
            Vec3d head = mob.getPositionEyes(1.0F).add(look.scale(1.5D));
            EntityWitherSkull blueSkull = new EntityWitherSkull(world, mob, look.x * 2.0D, look.y * 2.0D, look.z * 2.0D);
            blueSkull.setPosition(head.x, head.y, head.z);
            blueSkull.setInvulnerable(true);
            world.spawnEntity(blueSkull);
            PlayerPowers.setTimer(player, "cd_mob_2", 60);
        } else if (mob instanceof EntityEnderman || mob instanceof EntityShulker) {
            // Teleportation vanilla
            Vec3d eye = mob.getPositionEyes(1.0F);
            Vec3d far = eye.add(look.scale(16.0D));
            RayTraceResult hit = world.rayTraceBlocks(eye, far, false, true, false);
            Vec3d dest = hit != null ? hit.hitVec.subtract(look) : far;
            mob.setPositionAndUpdate(dest.x, dest.y, dest.z);
            world.playSound(null, mob.posX, mob.posY, mob.posZ, SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.HOSTILE, 1.0F, 1.0F);
            PlayerPowers.setTimer(player, "cd_mob_2", 50);
        } else if (mob instanceof EntityWitch) {
            // Potion de soin vanilla
            mob.heal(8.0F);
            world.playSound(null, mob.posX, mob.posY, mob.posZ, SoundEvents.ENTITY_WITCH_DRINK, SoundCategory.HOSTILE, 1.0F, 1.0F);
            world.spawnParticle(EnumParticleTypes.HEART, mob.posX, mob.posY + mob.height, mob.posZ, 6, 0.3D, 0.3D, 0.3D, 0.0D);
            PlayerPowers.setTimer(player, "cd_mob_2", 70);
        } else if (mob instanceof EntityEvoker) {
            // Invocation de Vexes
            for (int i = 0; i < 2; i++) {
                EntityVex vex = new EntityVex(world);
                vex.setPosition(mob.posX + (i == 0 ? 1.0D : -1.0D), mob.posY + 1.0D, mob.posZ);
                world.spawnEntity(vex);
            }
            PlayerPowers.setTimer(player, "cd_mob_2", 120);
        } else if (mob instanceof EntitySpider || mob instanceof EntitySlime || mob instanceof EntityMagmaCube) {
            // Bond d'araignee / grand saut de Slime
            mob.motionX = look.x * 1.15D;
            mob.motionY = 0.65D;
            mob.motionZ = look.z * 1.15D;
            mob.velocityChanged = true;
            PlayerPowers.setTimer(player, "cd_mob_2", 30);
        }
    }
}
