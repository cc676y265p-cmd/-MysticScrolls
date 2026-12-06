package com.mysticscrolls;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = MysticScrolls.MODID)
public class ServerEvents {

    public static boolean isToolOrWeapon(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.getItem() instanceof ItemSword || stack.getItem() instanceof ItemTool || stack.getItem() instanceof ItemHoe;
    }

    /** Clic droit sur un mob avec le pouvoir Infection : lance la possession et cree le cocon. */
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getWorld().isRemote || event.getHand() != EnumHand.MAIN_HAND) return;
        if (!(event.getEntityPlayer() instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.getEntityPlayer();
        if (PlayerPowers.getActive(player) == Power.INFECTION
                && !PlayerPowers.isPossessing(player)
                && event.getTarget() instanceof EntityLiving) {
            PowerLogic.startPossession(player, (EntityLiving) event.getTarget());
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != Side.SERVER) {
            return;
        }
        if (!(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        Power active = PlayerPowers.getActive(player);
        WorldServer world = player.getServerWorld();
        long time = world.getTotalWorldTime();

        // --- Gestion de la possession (Infection) ---
        if (PlayerPowers.isPossessing(player)) {
            Entity mob = world.getEntityByID(PlayerPowers.getPossessedMobId(player));
            Entity cocoon = world.getEntityByID(PlayerPowers.getCocoonId(player));

            if (!(mob instanceof EntityLiving) || !mob.isEntityAlive() || cocoon == null || !cocoon.isEntityAlive()) {
                PowerLogic.endPossession(player, true);
                return;
            }
            // Maintien le joueur bloque dans le cocon
            player.setPositionAndUpdate(cocoon.posX, cocoon.posY, cocoon.posZ);
            player.motionX = 0.0D;
            player.motionY = 0.0D;
            player.motionZ = 0.0D;
            player.fallDistance = 0.0F;
            ((EntityLiving) mob).setAttackTarget(null);
            return;
        }

        // --- Particules passives Infection (aura sombre) ---
        if (active == Power.INFECTION && time % 5 == 0) {
            world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, player.posX, player.posY + 1.0D, player.posZ, 3, 0.3D, 0.6D, 0.3D, 0.01D);
        }

        // --- Particules passives Vide (Pas Astral) ---
        if (active == Power.VOID && PlayerPowers.timerLeft(player, "void_astral") > 0) {
            player.fallDistance = 0.0F;
            if (time % 3 == 0) {
                world.spawnParticle(EnumParticleTypes.PORTAL, player.posX, player.posY + 0.5D, player.posZ, 4, 0.4D, 0.4D, 0.4D, 0.05D);
            }
        }

        // --- Effets Foudre ---
        if (active == Power.LIGHTNING) {
            if (time % 3 == 0 && PlayerPowers.timerLeft(player, "surcharge") > 0) {
                world.spawnParticle(EnumParticleTypes.CRIT_MAGIC, player.posX, player.posY + 1.0D, player.posZ, 6, 0.4D, 0.7D, 0.4D, 0.05D);
                world.spawnParticle(EnumParticleTypes.END_ROD, player.posX, player.posY + 1.0D, player.posZ, 1, 0.4D, 0.7D, 0.4D, 0.02D);
            }
            if (PlayerPowers.timerLeft(player, "weapons") > 0) {
                if (time % 10 == 0) {
                    player.addPotionEffect(new PotionEffect(MobEffects.HASTE, 30, 1, true, false));
                }
                if (time % 4 == 0 && isToolOrWeapon(player.getHeldItemMainhand())) {
                    world.spawnParticle(EnumParticleTypes.END_ROD, player.posX, player.posY + 1.2D, player.posZ, 2, 0.35D, 0.3D, 0.35D, 0.02D);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        Entity source = event.getSource().getTrueSource();
        if (!(source instanceof EntityPlayer) || event.getSource().getImmediateSource() != source) {
            return;
        }
        EntityPlayer attacker = (EntityPlayer) source;
        if (attacker.world.isRemote || event.getEntityLiving() == attacker) {
            return;
        }
        if (PlayerPowers.getActive(attacker) != Power.LIGHTNING || PlayerPowers.timerLeft(attacker, "weapons") <= 0) {
            return;
        }
        if (!isToolOrWeapon(attacker.getHeldItemMainhand())) {
            return;
        }
        event.getEntityLiving().addPotionEffect(new PotionEffect(ModPotions.ELECTROCUTION, 120, 0));
        ((WorldServer) attacker.world).spawnParticle(EnumParticleTypes.CRIT_MAGIC,
                event.getEntityLiving().posX, event.getEntityLiving().posY + event.getEntityLiving().height * 0.5D,
                event.getEntityLiving().posZ, 15, 0.3D, 0.4D, 0.3D, 0.3D);
    }

    @SubscribeEvent
    public static void onStruckByLightning(EntityStruckByLightningEvent event) {
        if (event.getEntity() instanceof EntityPlayer
                && PlayerPowers.getActive((EntityPlayer) event.getEntity()) == Power.LIGHTNING) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            PlayerPowers.clearPossession(event.player);
            PowerLogic.sync((EntityPlayerMP) event.player, false);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP && PlayerPowers.isPossessing(event.player)) {
            PowerLogic.endPossession((EntityPlayerMP) event.player, true);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            PowerLogic.sync((EntityPlayerMP) event.player, false);
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            if (PlayerPowers.isPossessing(event.player)) {
                PowerLogic.endPossession((EntityPlayerMP) event.player, true);
            }
            PowerLogic.sync((EntityPlayerMP) event.player, false);
        }
    }

    @SubscribeEvent
    public static void onClone(net.minecraftforge.event.entity.player.PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            PlayerPowers.copyFrom(event.getOriginal(), event.getEntityPlayer());
        }
    }
}
