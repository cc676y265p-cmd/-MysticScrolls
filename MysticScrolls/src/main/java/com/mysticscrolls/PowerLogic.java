package com.mysticscrolls;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mysticscrolls.entity.EntityElectricBall;
import com.mysticscrolls.entity.EntityInfectedCocoon;
import com.mysticscrolls.entity.EntityVoidOrb;
import com.mysticscrolls.entity.EntityVoidSingularity;
import com.mysticscrolls.network.Network;
import com.mysticscrolls.network.PacketAction;
import com.mysticscrolls.network.PacketBeam;
import com.mysticscrolls.network.PacketSync;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.entity.projectile.EntityTippedArrow;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.PotionTypes;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.DamageSource;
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

    public static final int SURCHARGE_TICKS = 20 * 20;   // 20 s
    public static final int WEAPONS_TICKS   = 60 * 20;   // 60 s
    public static final int FATIGUE_TICKS   = 30 * 20;   // 30 s
    public static final int STRIKE_CD_TICKS = 30 * 20;   // 30 s cooldown foudre ciblee

    private PowerLogic() {}

    // ------------------------------------------------------------------ synchro

    public static void sync(EntityPlayerMP player, boolean openGui) {
        PacketSync packet = new PacketSync(
                PlayerPowers.getActive(player).getId(),
                PlayerPowers.getUnlocked(player),
                PlayerPowers.timerLeft(player, "surcharge"),
                PlayerPowers.timerLeft(player, "weapons"),
                PlayerPowers.timerLeft(player, "cd_strike"),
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
                case PacketAction.SKILL_1: voidOrb(player, value); break;
                case PacketAction.SKILL_2: voidBlink(player); break;
                case PacketAction.SKILL_3: voidSingularity(player); break;
                case PacketAction.SKILL_4: voidBeam(player); break;
                case PacketAction.SKILL_5: voidAstralStep(player); break;
                default: break;
            }
        } else if (active == Power.INFECTION) {
            if (PlayerPowers.isPossessing(player)) {
                switch (type) {
                    case PacketAction.SKILL_1: mobAttackPrimary(player); break;
                    case PacketAction.SKILL_2: mobAttackSecondary(player); break;
                    case PacketAction.SKILL_3: mobAttackSpecial(player); break;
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
        PlayerPowers.setTimer(player, "cd_sphere", 12);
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
        // effectOnly = true : eclair visuel directement sur le joueur, 0 degat et 0 feu
        world.addWeatherEffect(new EntityLightningBolt(world, player.posX, player.posY, player.posZ, true));
        PlayerPowers.setTimer(player, "surcharge", SURCHARGE_TICKS);
        PlayerPowers.setTimer(player, "cd_self", 100);
        msg(player, "Surchargé ! Laser disponible pendant 20 s");
        sync(player, false);
    }

    private static void laser(EntityPlayerMP player) {
        if (PlayerPowers.timerLeft(player, "surcharge") <= 0) {
            msg(player, "Il faut d'abord se surcharger");
            return;
        }
        WorldServer world = player.getServerWorld();
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLook(1.0F);
        // Point de depart decale legerement vers la main droite/torse du joueur
        Vec3d right = look.crossProduct(new Vec3d(0.0D, 1.0D, 0.0D)).normalize();
        Vec3d start = eye.add(look.scale(0.6D)).add(right.scale(0.28D)).add(0.0D, -0.25D, 0.0D);
        Vec3d far = eye.add(look.scale(48.0D));

        RayTraceResult hit = world.rayTraceBlocks(eye, far, false, true, false);
        Vec3d end = hit != null ? hit.hitVec : far;
        double length = eye.distanceTo(end);

        // Envoi du vrai faisceau 3D aux joueurs proches (aucun eclair tombant du ciel)
        sendBeam(world, start, end, PacketBeam.TYPE_LIGHTNING, 14);

        Set<Entity> alreadyHit = new HashSet<Entity>();
        for (double d = 0.5D; d <= length; d += 0.5D) {
            Vec3d pt = eye.add(look.scale(d));
            AxisAlignedBB box = new AxisAlignedBB(pt.x - 0.8D, pt.y - 0.8D, pt.z - 0.8D, pt.x + 0.8D, pt.y + 0.8D, pt.z + 0.8D);
            for (EntityLivingBase victim : world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
                if (victim == player || !alreadyHit.add(victim)) continue;
                victim.attackEntityFrom(DamageSource.causePlayerDamage(player), 22.0F);
                victim.setFire(5);
                victim.addPotionEffect(new PotionEffect(ModPotions.ELECTROCUTION, 200, 1));
            }
        }

        if (hit != null) {
            world.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, end.x, end.y, end.z, 2, 0.4D, 0.4D, 0.4D, 0.0D);
            AxisAlignedBB zone = new AxisAlignedBB(end.x - 3.0D, end.y - 3.0D, end.z - 3.0D, end.x + 3.0D, end.y + 3.0D, end.z + 3.0D);
            for (EntityLivingBase victim : world.getEntitiesWithinAABB(EntityLivingBase.class, zone)) {
                if (victim == player || !alreadyHit.add(victim)) continue;
                victim.attackEntityFrom(DamageSource.causePlayerDamage(player), 8.0F);
                victim.addPotionEffect(new PotionEffect(ModPotions.ELECTROCUTION, 120, 0));
            }
        }

        world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_LIGHTNING_THUNDER, SoundCategory.PLAYERS, 2.0F, 1.6F);
        world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 1.0F, 1.8F);

        player.addPotionEffect(new PotionEffect(ModPotions.STATIC_FATIGUE, FATIGUE_TICKS, 0));
        PlayerPowers.setTimer(player, "surcharge", 0);
        PlayerPowers.setTimer(player, "cd_self", 200);
        msg(player, "Laser ! Fatigue statique pendant 30 s");
        sync(player, false);
    }

    private static void chargeWeapons(EntityPlayerMP player) {
        if (PlayerPowers.timerLeft(player, "cd_weapons") > 0) return;
        PlayerPowers.setTimer(player, "weapons", WEAPONS_TICKS);
        PlayerPowers.setTimer(player, "cd_weapons", 40);
        player.world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_LIGHTNING_IMPACT, SoundCategory.PLAYERS, 0.7F, 1.8F);
        msg(player, "Armes chargées (aura bleue) pendant 60 s");
        sync(player, false);
    }

    // ==================================================================
    // 2. POUVOIR DU VIDE
    // ==================================================================

    private static void voidOrb(EntityPlayerMP player, int chargeTicks) {
        if (PlayerPowers.timerLeft(player, "cd_void_orb") > 0) return;
        int c = MathHelper.clamp(chargeTicks, 1, 40);
        float charge = c / 40.0F;

        EntityVoidOrb orb = new EntityVoidOrb(player.world, player);
        orb.setCharge(charge);
        orb.shoot(player, player.rotationPitch, player.rotationYaw, 0.0F, 1.1F + charge * 0.7F, 0.0F);
        player.world.spawnEntity(orb);

        player.world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.PLAYERS, 1.0F, 0.7F);
        PlayerPowers.setTimer(player, "cd_void_orb", 20);
    }

    private static void voidBlink(EntityPlayerMP player) {
        int left = PlayerPowers.timerLeft(player, "cd_void_blink");
        if (left > 0) {
            msg(player, "Faille en recharge (" + ((left + 19) / 20) + " s)");
            return;
        }
        WorldServer world = player.getServerWorld();
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLook(1.0F);
        Vec3d far = eye.add(look.scale(22.0D));

        RayTraceResult hit = world.rayTraceBlocks(eye, far, false, true, false);
        Vec3d dest = hit != null ? hit.hitVec.subtract(look.scale(1.2D)) : far;
        BlockPos pos = new BlockPos(dest.x, dest.y, dest.z);
        if (!world.isAirBlock(pos) || !world.isAirBlock(pos.up())) {
            pos = pos.up();
        }

        world.spawnParticle(EnumParticleTypes.PORTAL, player.posX, player.posY + 1.0D, player.posZ, 40, 0.5D, 0.8D, 0.5D, 0.2D);
        player.setPositionAndUpdate(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        player.fallDistance = 0.0F;
        player.addPotionEffect(new PotionEffect(MobEffects.INVISIBILITY, 30, 0, false, false));
        player.addPotionEffect(new PotionEffect(MobEffects.SPEED, 40, 1, false, false));
        world.spawnParticle(EnumParticleTypes.PORTAL, player.posX, player.posY + 1.0D, player.posZ, 40, 0.5D, 0.8D, 0.5D, 0.2D);
        world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.PLAYERS, 1.2F, 1.1F);

        PlayerPowers.setTimer(player, "cd_void_blink", 140); // 7 s
    }

    private static void voidSingularity(EntityPlayerMP player) {
        int left = PlayerPowers.timerLeft(player, "cd_void_sing");
        if (left > 0) {
            msg(player, "Singularité en recharge (" + ((left + 19) / 20) + " s)");
            return;
        }
        RayTraceResult target = player.rayTrace(32.0D, 1.0F);
        Vec3d pos = (target != null && target.typeOfHit != RayTraceResult.Type.MISS)
                ? target.hitVec.add(0.0D, 1.5D, 0.0D)
                : player.getPositionEyes(1.0F).add(player.getLook(1.0F).scale(10.0D));

        WorldServer world = player.getServerWorld();
        EntityVoidSingularity sing = new EntityVoidSingularity(world, player);
        sing.setPosition(pos.x, pos.y, pos.z);
        world.spawnEntity(sing);

        world.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.PLAYERS, 0.8F, 1.6F);
        PlayerPowers.setTimer(player, "cd_void_sing", 360); // 18 s
        msg(player, "Singularité ouverte !");
    }

    private static void voidBeam(EntityPlayerMP player) {
        int left = PlayerPowers.timerLeft(player, "cd_void_beam");
        if (left > 0) {
            msg(player, "Rayon du Vide en recharge (" + ((left + 19) / 20) + " s)");
            return;
        }
        WorldServer world = player.getServerWorld();
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLook(1.0F);
        Vec3d right = look.crossProduct(new Vec3d(0.0D, 1.0D, 0.0D)).normalize();
        Vec3d start = eye.add(look.scale(0.6D)).add(right.scale(0.28D)).add(0.0D, -0.25D, 0.0D);
        Vec3d far = eye.add(look.scale(40.0D));

        RayTraceResult hit = world.rayTraceBlocks(eye, far, false, true, false);
        Vec3d end = hit != null ? hit.hitVec : far;
        double length = eye.distanceTo(end);

        sendBeam(world, start, end, PacketBeam.TYPE_VOID, 14);

        Set<Entity> alreadyHit = new HashSet<Entity>();
        float healed = 0.0F;
        for (double d = 0.5D; d <= length; d += 0.5D) {
            Vec3d pt = eye.add(look.scale(d));
            AxisAlignedBB box = new AxisAlignedBB(pt.x - 0.75D, pt.y - 0.75D, pt.z - 0.75D, pt.x + 0.75D, pt.y + 0.75D, pt.z + 0.75D);
            for (EntityLivingBase victim : world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
                if (victim == player || !alreadyHit.add(victim)) continue;
                victim.attackEntityFrom(DamageSource.causeIndirectMagicDamage(player, player), 16.0F);
                victim.addPotionEffect(new PotionEffect(MobEffects.WITHER, 100, 1));
                healed += 2.0F;
            }
        }
        if (healed > 0.0F) {
            player.heal(Math.min(healed, 8.0F));
        }

        world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_ENDERDRAGON_GROWL, SoundCategory.PLAYERS, 1.2F, 1.5F);
        PlayerPowers.setTimer(player, "cd_void_beam", 300); // 15 s
    }

    private static void voidAstralStep(EntityPlayerMP player) {
        if (PlayerPowers.timerLeft(player, "cd_void_astral") > 0) return;
        PlayerPowers.setTimer(player, "void_astral", 200); // 10 s
        PlayerPowers.setTimer(player, "cd_void_astral", 400); // 20 s
        player.addPotionEffect(new PotionEffect(MobEffects.LEVITATION, 35, 1, false, false));
        player.addPotionEffect(new PotionEffect(MobEffects.JUMP_BOOST, 200, 3, false, false));
        player.world.playSound(null, player.posX, player.posY, player.posZ,
                SoundEvents.ENTITY_ILLAGER_CAST_SPELL, SoundCategory.PLAYERS, 1.0F, 0.6F);
        msg(player, "Pas Astral activé (10 s)");
    }

    // ==================================================================
    // 3. POUVOIR DE L'INFECTION (POSSESSION + COCON)
    // ==================================================================

    private static void tryPossessLookedMob(EntityPlayerMP player) {
        Vec3d eye = player.getPositionEyes(1.0F);
        Vec3d look = player.getLook(1.0F);
        Vec3d far = eye.add(look.scale(10.0D));
        AxisAlignedBB searchBox = player.getEntityBoundingBox().expand(look.x * 10.0D, look.y * 10.0D, look.z * 10.0D).grow(1.0D);

        EntityLiving bestTarget = null;
        double bestDist = 10.0D;
        for (Entity e : player.world.getEntitiesWithinAABBExcludingEntity(player, searchBox)) {
            if (!(e instanceof EntityLiving)) continue;
            if (e instanceof EntityDragon || e instanceof EntityWither || e instanceof EntityInfectedCocoon) continue;
            AxisAlignedBB bb = e.getEntityBoundingBox().grow(0.3D);
            RayTraceResult intercept = bb.calculateIntercept(eye, far);
            if (intercept != null) {
                double dist = eye.distanceTo(intercept.hitVec);
                if (dist < bestDist) {
                    bestDist = dist;
                    bestTarget = (EntityLiving) e;
                }
            }
        }
        if (bestTarget != null) {
            startPossession(player, bestTarget);
        } else {
            msg(player, "Vise une créature à moins de 10 blocs");
        }
    }

    public static void startPossession(EntityPlayerMP player, EntityLiving target) {
        if (PlayerPowers.isPossessing(player)) return;
        if (target == null || !target.isEntityAlive() || target instanceof EntityDragon || target instanceof EntityWither) {
            return;
        }

        WorldServer world = player.getServerWorld();
        // Creation du cocon infecte a la position exacte du joueur
        EntityInfectedCocoon cocoon = new EntityInfectedCocoon(world, player, target);
        cocoon.setPosition(player.posX, player.posY, player.posZ);
        world.spawnEntity(cocoon);

        // Desactive l'IA autonome du mob pour que le joueur le controle totalement
        target.setAttackTarget(null);
        target.getNavigator().clearPath();
        target.enablePersistence();

        // Immobilise le corps du joueur dans le cocon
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

        // Le mob meurt obligatoirement a la fin de la transformation
        Entity mobEntity = world.getEntityByID(mobId);
        if (mobEntity instanceof EntityLivingBase && mobEntity.isEntityAlive() && killHost) {
            EntityLivingBase living = (EntityLivingBase) mobEntity;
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

    // ---- Attaques du mob possede ----

    private static void mobAttackPrimary(EntityPlayerMP player) {
        EntityLiving mob = getControlledMob(player);
        if (mob == null || PlayerPowers.timerLeft(player, "cd_mob_1") > 0) return;
        WorldServer world = player.getServerWorld();
        Vec3d look = mob.getLookVec();
        mob.swingArm(EnumHand.MAIN_HAND);

        if (mob instanceof EntityCreeper) {
            // Explosion suicide du Creeper (tue le Creeper et libere le joueur dans son cocon)
            world.createExplosion(mob, mob.posX, mob.posY, mob.posZ, 3.5F, false);
            endPossession(player, true);
            return;
        } else if (mob instanceof EntitySkeleton) {
            EntityTippedArrow arrow = new EntityTippedArrow(world, mob);
            arrow.shoot(mob, mob.rotationPitch, mob.rotationYaw, 0.0F, 2.2F, 1.0F);
            world.spawnEntity(arrow);
            world.playSound(null, mob.posX, mob.posY, mob.posZ, SoundEvents.ENTITY_SKELETON_SHOOT, SoundCategory.HOSTILE, 1.0F, 1.0F);
            PlayerPowers.setTimer(player, "cd_mob_1", 15);
            return;
        } else if (mob instanceof EntityBlaze) {
            EntityLargeFireball fb = new EntityLargeFireball(world, mob, look.x * 2.0D, look.y * 2.0D, look.z * 2.0D);
            fb.posY = mob.posY + mob.height * 0.6D;
            fb.explosionPower = 1;
            world.spawnEntity(fb);
            PlayerPowers.setTimer(player, "cd_mob_1", 20);
            return;
        } else if (mob instanceof EntityWitch) {
            ItemStack potion = PotionUtils.addPotionToItemStack(new ItemStack(Items.SPLASH_POTION), PotionTypes.POISON);
            EntityPotion ep = new EntityPotion(world, mob, potion);
            ep.shoot(mob, mob.rotationPitch, mob.rotationYaw, -10.0F, 1.1F, 1.0F);
            world.spawnEntity(ep);
            PlayerPowers.setTimer(player, "cd_mob_1", 25);
            return;
        }

        // Attaque de melee generique / specialisee (Zombie, Spider, Iron Golem, Enderman, etc.)
        AxisAlignedBB reach = mob.getEntityBoundingBox().grow(1.5D).offset(look.x * 1.5D, 0.0D, look.z * 1.5D);
        float dmg = (mob instanceof EntityIronGolem) ? 16.0F : (mob instanceof EntityEnderman ? 9.0F : 6.0F);
        for (EntityLivingBase target : world.getEntitiesWithinAABB(EntityLivingBase.class, reach)) {
            if (target == mob || target == player || target instanceof EntityInfectedCocoon) continue;
            target.attackEntityFrom(DamageSource.causeMobDamage(mob), dmg);
            if (mob instanceof EntitySpider) {
                target.addPotionEffect(new PotionEffect(MobEffects.POISON, 100, 0));
            } else if (mob instanceof EntityZombie) {
                target.addPotionEffect(new PotionEffect(MobEffects.HUNGER, 140, 1));
            } else if (mob instanceof EntityIronGolem) {
                target.motionY += 0.65D;
                target.velocityChanged = true;
            }
        }
        PlayerPowers.setTimer(player, "cd_mob_1", 12);
    }

    private static void mobAttackSecondary(EntityPlayerMP player) {
        EntityLiving mob = getControlledMob(player);
        if (mob == null || PlayerPowers.timerLeft(player, "cd_mob_2") > 0) return;
        WorldServer world = player.getServerWorld();
        Vec3d look = mob.getLookVec();

        if (mob instanceof EntityEnderman) {
            Vec3d eye = mob.getPositionEyes(1.0F);
            Vec3d far = eye.add(look.scale(16.0D));
            RayTraceResult hit = world.rayTraceBlocks(eye, far, false, true, false);
            Vec3d dest = hit != null ? hit.hitVec.subtract(look) : far;
            mob.setPositionAndUpdate(dest.x, dest.y, dest.z);
            world.playSound(null, mob.posX, mob.posY, mob.posZ, SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.HOSTILE, 1.0F, 1.0F);
            PlayerPowers.setTimer(player, "cd_mob_2", 60);
        } else if (mob instanceof EntitySkeleton) {
            for (int i = -1; i <= 1; i++) {
                EntityTippedArrow arrow = new EntityTippedArrow(world, mob);
                arrow.shoot(mob, mob.rotationPitch, mob.rotationYaw + i * 8.0F, 0.0F, 2.0F, 1.0F);
                world.spawnEntity(arrow);
            }
            PlayerPowers.setTimer(player, "cd_mob_2", 50);
        } else if (mob instanceof EntityWitch) {
            mob.heal(8.0F);
            world.spawnParticle(EnumParticleTypes.HEART, mob.posX, mob.posY + mob.height, mob.posZ, 6, 0.3D, 0.3D, 0.3D, 0.0D);
            PlayerPowers.setTimer(player, "cd_mob_2", 80);
        } else if (mob instanceof EntityCreeper) {
            AxisAlignedBB aoe = mob.getEntityBoundingBox().grow(5.0D);
            for (EntityLivingBase e : world.getEntitiesWithinAABB(EntityLivingBase.class, aoe)) {
                if (e != mob && e != player) e.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 80, 2));
            }
            world.playSound(null, mob.posX, mob.posY, mob.posZ, SoundEvents.ENTITY_CREEPER_PRIMED, SoundCategory.HOSTILE, 1.2F, 1.0F);
            PlayerPowers.setTimer(player, "cd_mob_2", 60);
        } else {
            // Bond / Ruee rapide pour Araignee, Zombie, Golem, etc.
            mob.motionX = look.x * 1.1D;
            mob.motionY = 0.45D;
            mob.motionZ = look.z * 1.1D;
            mob.velocityChanged = true;
            PlayerPowers.setTimer(player, "cd_mob_2", 40);
        }
    }

    private static void mobAttackSpecial(EntityPlayerMP player) {
        EntityLiving mob = getControlledMob(player);
        if (mob == null || PlayerPowers.timerLeft(player, "cd_mob_3") > 0) return;
        // Rugissement / Onde infectieuse de zone
        WorldServer world = player.getServerWorld();
        AxisAlignedBB aoe = mob.getEntityBoundingBox().grow(4.5D);
        for (EntityLivingBase e : world.getEntitiesWithinAABB(EntityLivingBase.class, aoe)) {
            if (e == mob || e == player || e instanceof EntityInfectedCocoon) continue;
            e.attackEntityFrom(DamageSource.causeMobDamage(mob), 5.0F);
            e.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 100, 1));
        }
        world.spawnParticle(EnumParticleTypes.SPELL_WITCH, mob.posX, mob.posY + 1.0D, mob.posZ, 25, 1.5D, 0.5D, 1.5D, 0.1D);
        PlayerPowers.setTimer(player, "cd_mob_3", 80);
    }
}
