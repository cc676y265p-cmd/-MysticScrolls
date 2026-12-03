package com.mysticscrolls.proxy;

import com.mysticscrolls.network.PacketSync;

public class CommonProxy {

    public void preInit() {}

    /** Appele quand le serveur envoie l'etat des pouvoirs (ne fait rien cote serveur). */
    public void handleSync(PacketSync message) {}
}
