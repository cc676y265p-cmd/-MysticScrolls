package com.mysticscrolls.client;

import java.io.IOException;

import com.mysticscrolls.Power;
import com.mysticscrolls.network.Network;
import com.mysticscrolls.network.PacketAction;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;

public class GuiPowers extends GuiScreen {

    private static final int BUTTON_CLOSE = 100;

    @Override
    public void initGui() {
        this.buttonList.clear();
        int cx = this.width / 2;
        int cy = this.height / 2;
        int startY = cy - 62;

        Power[] powers = { Power.LIGHTNING, Power.INFECTION, Power.VOID };
        for (int i = 0; i < powers.length; i++) {
            Power p = powers[i];
            boolean unlocked = (ClientState.unlocked & p.mask()) != 0;
            boolean isActive = ClientState.active == p.getId();
            PowerCardButton btn = new PowerCardButton(p.getId(), cx - 115, startY + i * 36, 230, 30, p, unlocked, isActive);
            btn.enabled = p.isImplemented() && unlocked;
            this.buttonList.add(btn);
        }

        this.buttonList.add(new StyledButton(Power.NONE.getId(), cx - 115, startY + 114, 112, 22, "Désactiver", 0xFFEF4444));
        this.buttonList.add(new StyledButton(BUTTON_CLOSE, cx + 3, startY + 114, 112, 22, "Fermer", 0xFF64748B));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id != BUTTON_CLOSE) {
            Network.CHANNEL.sendToServer(new PacketAction(PacketAction.SELECT, button.id));
        }
        this.mc.displayGuiScreen(null);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();

        int cx = this.width / 2;
        int cy = this.height / 2;
        int panelW = 260;
        int panelH = 195;
        int left = cx - panelW / 2;
        int top = cy - panelH / 2;

        // Fond principal sombre + bordures lumineuses
        drawRect(left - 2, top - 2, left + panelW + 2, top + panelH + 2, 0xFF1E293B);
        drawRect(left, top, left + panelW, top + panelH, 0xF00B0F19);
        drawHorizontalLine(left, left + panelW - 1, top, 0xFF38BDF8);
        drawHorizontalLine(left, left + panelW - 1, top + panelH - 1, 0xFF38BDF8);

        // En-tete
        this.drawCenteredString(this.fontRenderer, "\u00A7l\u2726 PARCHEMINS MYSTIQUES \u2726", cx, top + 12, 0x7FD4FF);
        this.drawCenteredString(this.fontRenderer, "Choisis une affinité élémentaire", cx, top + 24, 0x94A3B8);

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private static int accentFor(Power p) {
        switch (p) {
            case LIGHTNING: return 0xFF38BDF8; // Bleu electrique
            case INFECTION: return 0xFFEF4444; // Rouge infectieux
            case VOID:      return 0xFFA855F7; // Violet du Vide
            default:        return 0xFF94A3B8;
        }
    }

    private static String subtitleFor(Power p) {
        switch (p) {
            case LIGHTNING: return "Sphères, éclairs ciblés, laser & armes bleues";
            case INFECTION: return "Cocon noir & possession totale des créatures";
            case VOID:      return "Singularité, téléportation & rayon du néant";
            default:        return "";
        }
    }

    private static class PowerCardButton extends GuiButton {
        private final Power power;
        private final boolean unlocked;
        private final boolean active;

        public PowerCardButton(int id, int x, int y, int w, int h, Power power, boolean unlocked, boolean active) {
            super(id, x, y, w, h, power.getDisplayName());
            this.power = power;
            this.unlocked = unlocked;
            this.active = active;
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
            if (!this.visible) return;
            this.hovered = mouseX >= this.x && mouseY >= this.y && mouseX < this.x + this.width && mouseY < this.y + this.height;

            int accent = unlocked ? accentFor(power) : 0xFF334155;
            int bg = active ? 0xFF172554 : (this.hovered && enabled ? 0xFF1E293B : 0xFF0F172A);

            drawRect(this.x, this.y, this.x + this.width, this.y + this.height, bg);
            // Barre laterale coloree
            drawRect(this.x, this.y, this.x + 4, this.y + this.height, accent);
            // Cadre fin
            drawHorizontalLine(this.x, this.x + this.width - 1, this.y, active ? accent : 0xFF1E293B);
            drawHorizontalLine(this.x, this.x + this.width - 1, this.y + this.height - 1, active ? accent : 0xFF1E293B);

            String title = unlocked ? ("\u00A7l" + power.getDisplayName()) : "\u00A7kXXXXX\u00A7r (Verrouillé)";
            String sub = unlocked ? subtitleFor(power) : "Lis le parchemin correspondant pour débloquer";
            mc.fontRenderer.drawStringWithShadow(title, this.x + 12, this.y + 5, unlocked ? 0xFFFFFF : 0x64748B);
            mc.fontRenderer.drawString(sub, this.x + 12, this.y + 17, unlocked ? 0x94A3B8 : 0x475569);

            if (active) {
                String badge = "ACTIF";
                int bw = mc.fontRenderer.getStringWidth(badge);
                mc.fontRenderer.drawStringWithShadow(badge, this.x + this.width - bw - 8, this.y + 5, 0x4ADE80);
            }
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static class StyledButton extends GuiButton {
        private final int borderColor;

        public StyledButton(int id, int x, int y, int w, int h, String text, int borderColor) {
            super(id, x, y, w, h, text);
            this.borderColor = borderColor;
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
            if (!this.visible) return;
            this.hovered = mouseX >= this.x && mouseY >= this.y && mouseX < this.x + this.width && mouseY < this.y + this.height;
            int bg = this.hovered ? 0xFF1E293B : 0xFF0F172A;
            drawRect(this.x, this.y, this.x + this.width, this.y + this.height, bg);
            drawHorizontalLine(this.x, this.x + this.width - 1, this.y, borderColor);
            drawHorizontalLine(this.x, this.x + this.width - 1, this.y + this.height - 1, borderColor);
            this.drawCenteredString(mc.fontRenderer, this.displayString, this.x + this.width / 2, this.y + (this.height - 8) / 2, 0xE2E8F0);
        }
    }
}
