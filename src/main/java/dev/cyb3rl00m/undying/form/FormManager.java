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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.common.MinecraftForge;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** The only place that changes a player's form. Server side only. */
public final class FormManager {
    private FormManager() {
    }

    /** Command / apple / generic change. Never part of an astral projection. */
    public static void setForm(ServerPlayer player, Form next, @Nullable Entity host) {
        UndyingData data = UndyingData.get(player).orElse(null);
        if (data == null) {
            return;
        }
        data.endProjection();
        if (!next.hasUndeadBody()) {
            data.setPossessed(null);
        }
        change(player, data, next, host, true, null, "form." + next.name().toLowerCase(Locale.ROOT));
    }

    /**
     * The ghost enters the creature: the mob is consumed, the player takes its exact place, facing,
     * current health and look (husk, drowned, stray...).
     */
    public static void possess(ServerPlayer player, Mob mob, Form form) {
        UndyingData data = UndyingData.get(player).orElse(null);
        if (data == null) {
            return;
        }
        data.setPossessed(ForgeRegistries.ENTITY_TYPES.getKey(mob.getType()));
        float health = mob.getHealth();
        float yaw = mob.getYHeadRot();
        float pitch = mob.getXRot();
        Vec3 target = mob.position();

        ServerLevel level = player.serverLevel();
        Vec3 from = player.position().add(0.0, 1.0, 0.0);
        Vec3 to = target.add(0.0, mob.getBbHeight() * 0.6, 0.0);
        for (int i = 0; i <= 12; i++) {
            Vec3 at = from.lerp(to, i / 12.0);
            level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 2, 0.05, 0.05, 0.05, 0.0);
        }
        mob.discard();
        player.connection.teleport(target.x, target.y, target.z, yaw, pitch);
        change(player, data, form, null, true, health, "form." + form.name().toLowerCase(Locale.ROOT));
    }

    /** Astral projection: the curse is not touched, health is set explicitly (null = full). */
    public static void changeForProjection(ServerPlayer player, Form next, @Nullable Float health, String messageKey) {
        UndyingData.get(player).ifPresent(data -> change(player, data, next, null, false, health, messageKey));
    }

    private static void change(ServerPlayer player, UndyingData data, Form next, @Nullable Entity host, boolean curse,
                               @Nullable Float health, String messageKey) {
        Form previous = data.form();
        data.setForm(next);
        if (curse && next.isUndead()) {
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
        player.setHealth(health == null ? player.getMaxHealth() : Math.min(health, player.getMaxHealth()));
        UndyingNetwork.syncToAll(player);
        MinecraftForge.EVENT_BUS.post(new FormChangedEvent(player, previous, next));
        announce(player, next, host, messageKey);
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
            announce(player, Form.GHOST, null, "form.ghost");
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
            UndeadAbilities.tick(player, form, data.possessed());
        }
        // Other mods can change modifiers at any time; re-assert the form's values once a second.
        if (form.isUndead() && player.level().getGameTime() % 20L == 0L) {
            FormAttributes.update(player, form);
            RpgStatsCompat.updateFlag(player, form);
        }
    }

    private static void announce(ServerPlayer player, Form form, @Nullable Entity host, String messageKey) {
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
        player.displayClientMessage(Component.translatable("message.the_undying_one." + messageKey)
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
