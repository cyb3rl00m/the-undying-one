package dev.cyb3rl00m.undying.form;

import dev.cyb3rl00m.undying.UndyingOne;
import dev.cyb3rl00m.undying.api.Form;
import dev.cyb3rl00m.undying.api.FormChangedEvent;
import dev.cyb3rl00m.undying.compat.RpgStatsCompat;
import dev.cyb3rl00m.undying.data.UndyingData;
import dev.cyb3rl00m.undying.ghost.GhostAbilities;
import dev.cyb3rl00m.undying.network.UndyingNetwork;
import dev.cyb3rl00m.undying.undead.UndeadAbilities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.MinecraftForge;
import org.jetbrains.annotations.Nullable;

/** The only place that changes a player's form. Server side only. */
public final class FormManager {
    private FormManager() {
    }

    public static void setForm(ServerPlayer player, Form next, @Nullable Entity host) {
        UndyingData data = UndyingData.get(player).orElse(null);
        if (data == null) {
            return;
        }
        Form previous = data.form();
        data.setForm(next);
        if (next.isUndead()) {
            data.setCursed(true);
        }
        if (next != Form.GHOST) {
            data.setPhasing(false);
            data.setDawnGraceTicks(0);
            if (previous == Form.GHOST) {
                GhostAbilities.moveOutOfBlocks(player, true);
                GhostAbilities.revokeFlight(player);
            }
        }
        apply(player, data);
        // A freshly possessed body, or restored flesh, starts at full health.
        player.setHealth(player.getMaxHealth());
        UndyingNetwork.syncToAll(player);
        MinecraftForge.EVENT_BUS.post(new FormChangedEvent(player, previous, next));
        announce(player, next, host);
        UndyingOne.debug("{}: {} -> {}", player.getName().getString(), previous, next);
    }

    /** Re-applies attributes, abilities and the RPGStats flag for the stored form. Idempotent. */
    public static void apply(ServerPlayer player) {
        UndyingData.get(player).ifPresent(data -> apply(player, data));
    }

    private static void apply(ServerPlayer player, UndyingData data) {
        RpgStatsCompat.updateFlag(player, data.form());
        FormAttributes.update(player, data.form());
        if (data.form() == Form.GHOST) {
            GhostAbilities.grantFlight(player);
        }
    }

    public static void onRespawn(ServerPlayer player, boolean endConquered) {
        UndyingData data = UndyingData.get(player).orElse(null);
        if (data == null) {
            return;
        }
        apply(player, data);
        if (!endConquered) {
            // Leaving the End keeps the old health; only a real death respawns at full (form) health.
            player.setHealth(player.getMaxHealth());
        }
        UndyingNetwork.syncToAll(player);
        if (!endConquered && data.form() == Form.GHOST) {
            MinecraftForge.EVENT_BUS.post(new FormChangedEvent(player, data.formBeforeDeath(), Form.GHOST));
            announce(player, Form.GHOST, null);
        }
    }

    public static void tick(ServerPlayer player) {
        UndyingData data = UndyingData.get(player).orElse(null);
        if (data == null) {
            return;
        }
        Form form = data.form();
        if (form == Form.GHOST) {
            GhostAbilities.tick(player, data);
        } else if (form.hasUndeadBody()) {
            UndeadAbilities.tick(player, form);
        }
        // Other mods can change modifiers at any time; re-assert the form's values once a second.
        if (form.isUndead() && player.level().getGameTime() % 20L == 0L) {
            FormAttributes.update(player, form);
            RpgStatsCompat.updateFlag(player, form);
        }
    }

    private static void announce(ServerPlayer player, Form form, @Nullable Entity host) {
        ChatFormatting color;
        SoundEvent sound;
        ParticleOptions particle;
        switch (form) {
            case GHOST -> {
                color = ChatFormatting.DARK_AQUA;
                sound = SoundEvents.SOUL_ESCAPE;
                particle = ParticleTypes.SOUL;
            }
            case ZOMBIE -> {
                color = ChatFormatting.DARK_GREEN;
                sound = SoundEvents.ZOMBIE_INFECT;
                particle = ParticleTypes.SOUL;
            }
            case SKELETON -> {
                color = ChatFormatting.GRAY;
                sound = SoundEvents.SKELETON_AMBIENT;
                particle = ParticleTypes.SOUL;
            }
            default -> {
                color = ChatFormatting.GOLD;
                sound = SoundEvents.ZOMBIE_VILLAGER_CURE;
                particle = ParticleTypes.TOTEM_OF_UNDYING;
            }
        }
        player.displayClientMessage(Component.translatable("message.the_undying_one.form." + form.name().toLowerCase())
                .withStyle(color, ChatFormatting.ITALIC), true);
        ServerLevel level = player.serverLevel();
        level.sendParticles(particle, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.35, 0.7, 0.35, 0.03);
        if (host != null) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, host.getX(), host.getY() + host.getBbHeight() * 0.6, host.getZ(),
                    12, 0.25, 0.4, 0.25, 0.02);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
