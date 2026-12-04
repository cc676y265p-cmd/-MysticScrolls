// ModItems.java
package com.mysticscrolls;

import com.mysticscrolls.item.ItemScroll;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;

public final class ModItems {
    public static final CreativeTabs TAB = new ModTab();

    public static final Item SCROLL_LIGHTNING = new ItemScroll(Power.LIGHTNING);
    public static final Item SCROLL_INFECTION = new ItemScroll(Power.INFECTION);
    public static final Item SCROLL_VOID      = new ItemScroll(Power.VOID);

    private ModItems() {}
}
