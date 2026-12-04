package com.mysticscrolls.item;

import com.mysticscrolls.ModItems;
import com.mysticscrolls.MysticScrolls;
import com.mysticscrolls.PlayerPowers;
import com.mysticscrolls.Power;
import com.mysticscrolls.PowerLogic;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Parchemin : clic droit = apprend le pouvoir (la premiere fois) puis ouvre l'interface de selection.
 * En creatif le parchemin n'est pas consomme.
 */
public class ItemScroll extends Item {

    private final Power power;

    public ItemScroll(Power power) {
        this.power = power;
        setRegistryName(MysticScrolls.MODID, "scroll_" + power.getKey());
        setTranslationKey(MysticScrolls.MODID + ".scroll_" + power.getKey());
        setCreativeTab(ModItems.TAB);
        setMaxStackSize(16);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!world.isRemote && player instanceof EntityPlayerMP) {
            EntityPlayerMP mp = (EntityPlayerMP) player;
            boolean learned = PlayerPowers.unlock(mp, power);
            if (learned) {
                mp.sendStatusMessage(new TextComponentString("Pouvoir appris : " + power.getDisplayName()), true);
                if (!mp.capabilities.isCreativeMode) {
                    stack.shrink(1);
                }
            }
            PowerLogic.sync(mp, true);
        }
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean hasEffect(ItemStack stack) {
        return true;
    }
}
    public boolean hasEffect(ItemStack stack) {
        return true;
    }
}
