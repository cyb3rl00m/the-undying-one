package dev.cyb3rl00m.undying.form;

import dev.cyb3rl00m.undying.UndyingConfig;
import dev.cyb3rl00m.undying.api.Form;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Form attributes as transient modifiers with fixed UUIDs: never saved, never duplicated,
 * removed again when the player returns to Normal Living. Base values are never modified.
 */
public final class FormAttributes {
    private static final UUID HEALTH = UUID.fromString("5b1e0b7a-55a4-4d8e-9d31-0a7c1f3e6a01");
    private static final UUID ZOMBIE_STRENGTH = UUID.fromString("5b1e0b7a-55a4-4d8e-9d31-0a7c1f3e6a02");
    private static final UUID CANCEL_ADD = UUID.fromString("5b1e0b7a-55a4-4d8e-9d31-0a7c1f3e6a03");
    private static final UUID CANCEL_MULTIPLY_BASE = UUID.fromString("5b1e0b7a-55a4-4d8e-9d31-0a7c1f3e6a04");
    private static final UUID CANCEL_MULTIPLY_TOTAL = UUID.fromString("5b1e0b7a-55a4-4d8e-9d31-0a7c1f3e6a05");
    private static final Set<UUID> OURS = Set.of(HEALTH, ZOMBIE_STRENGTH, CANCEL_ADD, CANCEL_MULTIPLY_BASE, CANCEL_MULTIPLY_TOTAL);
    /** Vanilla zombies hit for 3, players for 1: possessing a zombie adds the difference. */
    private static final double ZOMBIE_BONUS_DAMAGE = 2.0;

    private FormAttributes() {
    }

    public static void update(ServerPlayer player, Form form) {
        boolean cancelRpg = form.isUndead() && UndyingConfig.get(UndyingConfig.COMMON.enableRpgStatsIntegration, true);
        List<? extends String> tokens = UndyingConfig.get(UndyingConfig.COMMON.rpgStatsModifierTokens, List.of("rpgstats"));
        for (Attribute attribute : ForgeRegistries.ATTRIBUTES) {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance != null) {
                cancelMatching(instance, cancelRpg, tokens);
            }
        }

        AttributeInstance damage = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage != null) {
            set(damage, ZOMBIE_STRENGTH, form == Form.ZOMBIE ? ZOMBIE_BONUS_DAMAGE : 0.0, AttributeModifier.Operation.ADDITION);
        }

        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            double target = switch (form) {
                case GHOST -> UndyingConfig.get(UndyingConfig.COMMON.ghostMaxHealth, 6.0);
                case ZOMBIE -> UndyingConfig.get(UndyingConfig.COMMON.zombieMaxHealth, 20.0);
                case SKELETON -> UndyingConfig.get(UndyingConfig.COMMON.skeletonMaxHealth, 20.0);
                default -> -1.0;
            };
            forceValue(health, target);
        }
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    /**
     * Pins the final value to {@code target} (or releases it when target <= 0) with a last-applied
     * MULTIPLY_TOTAL modifier, so every other health bonus is overridden without being touched.
     */
    private static void forceValue(AttributeInstance instance, double target) {
        if (target <= 0) {
            set(instance, HEALTH, 0.0, AttributeModifier.Operation.MULTIPLY_TOTAL);
            return;
        }
        AttributeModifier existing = instance.getModifier(HEALTH);
        double factor = existing == null ? 1.0 : 1.0 + existing.getAmount();
        double withoutOurs = factor == 0.0 ? 0.0 : instance.getValue() / factor;
        if (withoutOurs <= 0.0) {
            return;
        }
        set(instance, HEALTH, target / withoutOurs - 1.0, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    /** Adds counter-modifiers that exactly cancel modifiers whose name matches a token. Theirs stay untouched. */
    private static void cancelMatching(AttributeInstance instance, boolean active, List<? extends String> tokens) {
        double add = 0.0;
        double multiplyBase = 0.0;
        double multiplyTotal = 1.0;
        if (active) {
            for (AttributeModifier modifier : instance.getModifiers()) {
                if (OURS.contains(modifier.getId()) || !matches(modifier.getName(), tokens)) {
                    continue;
                }
                switch (modifier.getOperation()) {
                    case ADDITION -> add += modifier.getAmount();
                    case MULTIPLY_BASE -> multiplyBase += modifier.getAmount();
                    case MULTIPLY_TOTAL -> multiplyTotal *= 1.0 + modifier.getAmount();
                }
            }
        }
        set(instance, CANCEL_ADD, -add, AttributeModifier.Operation.ADDITION);
        set(instance, CANCEL_MULTIPLY_BASE, -multiplyBase, AttributeModifier.Operation.MULTIPLY_BASE);
        set(instance, CANCEL_MULTIPLY_TOTAL, multiplyTotal == 0.0 ? 0.0 : 1.0 / multiplyTotal - 1.0,
                AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    private static boolean matches(String name, List<? extends String> tokens) {
        String lower = name.toLowerCase(Locale.ROOT);
        for (String token : tokens) {
            if (!token.isBlank() && lower.contains(token.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    /** Only touches the instance when the value really changes, to avoid needless attribute sync packets. */
    private static void set(AttributeInstance instance, UUID id, double amount, AttributeModifier.Operation operation) {
        AttributeModifier existing = instance.getModifier(id);
        if (Math.abs(amount) < 1.0E-9) {
            if (existing != null) {
                instance.removeModifier(id);
            }
            return;
        }
        if (existing != null && existing.getOperation() == operation && Math.abs(existing.getAmount() - amount) < 1.0E-6) {
            return;
        }
        if (existing != null) {
            instance.removeModifier(id);
        }
        instance.addTransientModifier(new AttributeModifier(id, "the_undying_one form", amount, operation));
    }
}
