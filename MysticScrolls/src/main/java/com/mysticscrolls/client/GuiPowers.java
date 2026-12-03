package com.mysticscrolls.client;

import java.io.IOException;

import com.mysticscrolls.Power;
import com.mysticscrolls.network.Network;
import com.mysticscrolls.network.PacketAction;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/** Interface ouverte par le parchemin : liste des pouvoirs, on clique pour activer. */
public class GuiPowers extends GuiScreen {

    private static final int BUTTON_CLOSE = 100;

    @Override
    public void initGui() {
        this.buttonList.clear();
        int cx = this.width / 2;
        int y = this.height / 2 - 50;

        Power[] powers = { Power.LIGHTNING, Power.INFECTION, Power.VOID };
        int row = 0;
        for (Power power : powers) {
            String label;
            boolean enabled;
            if (!power.isImplemented()) {
                label = power.getDisplayName() + " (bientôt)";
                enabled = false;
            } else if ((ClientState.unlocked & power.mask()) == 0) {
                label = "??? (parchemin requis)";
                enabled = false;
            } else {
                label = power.getDisplayName() + (ClientState.active == power.getId() ? "  [ACTIF]" : "");
                enabled = true;
            }
            GuiButton button = new GuiButton(power.getId(), cx - 100, y + row * 24, 200, 20, label);
            button.enabled = enabled;
            this.buttonList.add(button);
            row++;
        }
        this.buttonList.add(new GuiButton(Power.NONE.getId(), cx - 100, y + row * 24 + 8, 200, 20, "Désactiver le pouvoir"));
        this.buttonList.add(new GuiButton(BUTTON_CLOSE, cx - 100, y + row * 24 + 32, 200, 20, "Fermer"));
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
        this.drawCenteredString(this.fontRenderer, "Parchemins de pouvoir", this.width / 2, this.height / 2 - 82, 0x7FD4FF);
        this.drawCenteredString(this.fontRenderer, "Clique sur un pouvoir appris pour l'activer", this.width / 2, this.height / 2 - 68, 0xAAAAAA);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
