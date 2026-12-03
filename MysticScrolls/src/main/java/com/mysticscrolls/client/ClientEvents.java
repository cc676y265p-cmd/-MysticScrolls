package com.mysticscrolls.client;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.input.Keyboard;

import com.mysticscrolls.ModPotions;
import com.mysticscrolls.MysticScrolls;
import com.mysticscrolls.Power;
import com.mysticscrolls.network.Network;
import com.mysticscrolls.network.PacketAction;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.MovementInput;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(value = Side.CLIENT, modid = MysticScrolls.MODID)
public class ClientEvents {

    private static final String CATEGORY = "key.categories.mysticscrolls";

    public static final KeyBinding KEY_SPHERE  = new KeyBinding("key.mysticscrolls.sphere",  Keyboard.KEY_R, CATEGORY);
    public static final KeyBinding KEY_STRIKE  = new KeyBinding("key.mysticscrolls.strike",  Keyboard.KEY_G, CATEGORY);
    public static final KeyBinding KEY_SELF    = new KeyBinding("key.mysticscrolls.self",    Keyboard.KEY_V, CATEGORY);
    public static final KeyBinding KEY_LASER   = new KeyBinding("key.mysticscrolls.laser",   Keyboard.KEY_B, CATEGORY);
    public static final KeyBinding KEY_WEAPONS = new KeyBinding("key.mysticscrolls.weapons", Keyboard.KEY_N, CATEGORY);

    public static void registerKeys() {
        ClientRegistry.registerKeyBinding(KEY_SPHERE);
        ClientRegistry.registerKeyBinding(KEY_STRIKE);
        ClientRegistry.registerKeyBinding(KEY_SELF);
        ClientRegistry.registerKeyBinding(KEY_LASER);
        ClientRegistry.registerKeyBinding(KEY_WEAPONS);
    }

    private static void send(int type, int value) {
        Network.CHANNEL.sendToServer(new PacketAction(type, value));
    }

    private static void drainKeys() {
        while (KEY_SPHERE.isPressed()) { }
        while (KEY_STRIKE.isPressed()) { }
        while (KEY_SELF.isPressed()) { }
        while (KEY_LASER.isPressed()) { }
        while (KEY_WEAPONS.isPressed()) { }
    }

    // ------------------------------------------------------------ touches

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        ClientState.tick();

        Minecraft mc = Minecraft.getMinecraft();
        boolean enabled = mc.player != null && mc.world != null && mc.currentScreen == null
                && ClientState.active == Power.LIGHTNING.getId();
        if (!enabled) {
            ClientState.sphereCharge = 0;
            drainKeys();
            return;
        }

        // Sphere : on maintient pour charger, on relache pour lancer
        if (KEY_SPHERE.isKeyDown()) {
            if (ClientState.sphereCharge < 40) {
                ClientState.sphereCharge++;
            }
        } else if (ClientState.sphereCharge > 0) {
            send(PacketAction.SPHERE, ClientState.sphereCharge);
            ClientState.sphereCharge = 0;
        }

        while (KEY_SPHERE.isPressed()) { }
        while (KEY_STRIKE.isPressed())  { send(PacketAction.STRIKE, 0); }
        while (KEY_SELF.isPressed())    { send(PacketAction.SELF, 0); }
        while (KEY_LASER.isPressed())   { send(PacketAction.LASER, 0); }
        while (KEY_WEAPONS.isPressed()) { send(PacketAction.WEAPONS, 0); }
    }

    // ------------------------------------------------------------ fatigue statique : plus de course

    @SubscribeEvent
    public static void onInput(InputUpdateEvent event) {
        if (event.getEntityPlayer().isPotionActive(ModPotions.STATIC_FATIGUE)) {
            MovementInput input = event.getMovementInput();
            // La course demande moveForward >= 0.8 : en restant en dessous, impossible de courir
            if (input.moveForward > 0.7F) {
                input.moveForward = 0.7F;
            }
        }
    }

    // ------------------------------------------------------------ petit affichage discret

    @SubscribeEvent
    public static void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        if (ClientState.active != Power.LIGHTNING.getId()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.gameSettings.hideGUI) {
            return;
        }

        boolean surcharged = ClientState.surchargeTicks > 0;
        boolean weapons = ClientState.weaponTicks > 0;

        List<String> texts = new ArrayList<String>();
        List<Integer> colors = new ArrayList<Integer>();

        texts.add("Foudre");
        colors.add(0x7FD4FF);

        String sphere = "[" + KEY_SPHERE.getDisplayName() + "] Sphère (maintenir)";
        if (ClientState.sphereCharge > 0) {
            sphere += "  " + (ClientState.sphereCharge * 100 / 40) + "%";
        }
        texts.add(sphere);
        colors.add(ClientState.sphereCharge > 0 ? 0xFFE94F : 0xFFFFFF);

        texts.add("[" + KEY_STRIKE.getDisplayName() + "] Foudre ciblée");
        colors.add(0xFFFFFF);

        texts.add("[" + KEY_SELF.getDisplayName() + "] Surcharge" + (surcharged ? "  " + seconds(ClientState.surchargeTicks) + "s" : ""));
        colors.add(surcharged ? 0xFFE94F : 0xFFFFFF);

        texts.add("[" + KEY_LASER.getDisplayName() + "] Laser");
        colors.add(surcharged ? 0x66FF66 : 0x777777);

        texts.add("[" + KEY_WEAPONS.getDisplayName() + "] Armes" + (weapons ? "  " + seconds(ClientState.weaponTicks) + "s" : ""));
        colors.add(weapons ? 0xFFE94F : 0xFFFFFF);

        FontRenderer fr = mc.fontRenderer;
        ScaledResolution sr = event.getResolution();
        float scale = 0.75F;
        int lineHeight = 10;
        float topY = (sr.getScaledHeight() - texts.size() * lineHeight * scale) / 2.0F;

        GlStateManager.pushMatrix();
        GlStateManager.scale(scale, scale, 1.0F);
        for (int i = 0; i < texts.size(); i++) {
            String text = texts.get(i);
            float x = sr.getScaledWidth() / scale - fr.getStringWidth(text) - 5.0F;
            float y = topY / scale + i * lineHeight;
            fr.drawStringWithShadow(text, x, y, colors.get(i));
        }
        GlStateManager.popMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static int seconds(int ticks) {
        return (ticks + 19) / 20;
    }
}
