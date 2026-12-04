package dev.cyb3rl00m.undying.api;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * Posted on MinecraftForge.EVENT_BUS after a form change has been applied.
 * Server: right after the server applied it. Client: when the sync packet arrives.
 */
public class FormChangedEvent extends PlayerEvent {
    private final Form previous;
    private final Form current;

    public FormChangedEvent(Player player, Form previous, Form current) {
        super(player);
        this.previous = previous;
        this.current = current;
    }

    public Form getPrevious() {
        return previous;
    }

    public Form getCurrent() {
        return current;
    }
}
