package dev.cyb3rl00m.undying.data;

import dev.cyb3rl00m.undying.UndyingConfig;
import dev.cyb3rl00m.undying.UndyingOne;
import dev.cyb3rl00m.undying.api.Form;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public final class DataEvents {
    private DataEvents() {
    }

    @Mod.EventBusSubscriber(modid = UndyingOne.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void registerCaps(RegisterCapabilitiesEvent event) {
            event.register(UndyingData.class);
        }
    }

    @Mod.EventBusSubscriber(modid = UndyingOne.MODID)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void attach(AttachCapabilitiesEvent<Entity> event) {
            if (event.getObject() instanceof Player) {
                // No invalidate listener: Forge removes and revives players on death and dimension change,
                // and an invalidated LazyOptional can never be revived, which would wipe the curse.
                event.addCapability(UndyingData.ID, new UndyingData.Provider());
            }
        }

        /** Runs once per respawn / End exit: copy the curse, and turn any death into a Ghost. */
        @SubscribeEvent
        public static void clone(PlayerEvent.Clone event) {
            Player original = event.getOriginal();
            original.reviveCaps();
            UndyingData.get(original).ifPresent(old -> UndyingData.get(event.getEntity()).ifPresent(fresh -> {
                fresh.copyFrom(old);
                if (event.isWasDeath() && UndyingConfig.get(UndyingConfig.COMMON.enableTransformations, true)) {
                    fresh.setFormBeforeDeath(old.form());
                    fresh.setCursed(true);
                    fresh.setForm(Form.GHOST);
                    fresh.setPossessed(null);
                    fresh.endProjection();
                }
                UndyingOne.debug("{} cloned (death={}): {} -> {}", event.getEntity().getName().getString(),
                        event.isWasDeath(), old.form(), fresh.form());
            }));
            original.invalidateCaps();
        }
    }
}
