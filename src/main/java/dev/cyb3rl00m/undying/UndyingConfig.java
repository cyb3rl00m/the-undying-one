package dev.cyb3rl00m.undying;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/**
 * Common config: gameplay (read on the server; config/the_undying_one-common.toml).
 * Client config: visuals only (config/the_undying_one-client.toml).
 * There is deliberately no option that removes the curse from a player.
 */
public final class UndyingConfig {
    public static final Common COMMON;
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final Client CLIENT;
    public static final ForgeConfigSpec CLIENT_SPEC;

    static {
        ForgeConfigSpec.Builder common = new ForgeConfigSpec.Builder();
        COMMON = new Common(common);
        COMMON_SPEC = common.build();
        ForgeConfigSpec.Builder client = new ForgeConfigSpec.Builder();
        CLIENT = new Client(client);
        CLIENT_SPEC = client.build();
    }

    private UndyingConfig() {
    }

    /** Config values throw before the file is loaded; fall back to the default in that window. */
    public static <T> T get(ForgeConfigSpec.ConfigValue<T> value, T fallback) {
        try {
            return value.get();
        } catch (IllegalStateException notLoadedYet) {
            return fallback;
        }
    }

    public static final class Common {
        public final ForgeConfigSpec.BooleanValue enableTransformations;
        public final ForgeConfigSpec.BooleanValue enableRpgStatsIntegration;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> rpgStatsModifierTokens;
        public final ForgeConfigSpec.BooleanValue debugLogging;

        public final ForgeConfigSpec.DoubleValue ghostMaxHealth;
        public final ForgeConfigSpec.BooleanValue ghostFlight;
        public final ForgeConfigSpec.BooleanValue ghostNightPhasing;
        public final ForgeConfigSpec.IntValue nightStartTick;
        public final ForgeConfigSpec.IntValue nightEndTick;
        public final ForgeConfigSpec.BooleanValue phaseInTimelessDimensions;
        public final ForgeConfigSpec.IntValue dawnGraceSeconds;

        public final ForgeConfigSpec.DoubleValue zombieMaxHealth;
        public final ForgeConfigSpec.BooleanValue zombieSunlightBurn;
        public final ForgeConfigSpec.BooleanValue zombieHelmetProtects;
        public final ForgeConfigSpec.BooleanValue zombieUndeadPotions;

        public final ForgeConfigSpec.DoubleValue skeletonMaxHealth;
        public final ForgeConfigSpec.BooleanValue skeletonSunlightBurn;
        public final ForgeConfigSpec.BooleanValue skeletonHelmetProtects;
        public final ForgeConfigSpec.BooleanValue skeletonUndeadPotions;
        public final ForgeConfigSpec.BooleanValue skeletonRangedAttack;
        public final ForgeConfigSpec.IntValue skeletonArrowCooldownTicks;
        public final ForgeConfigSpec.DoubleValue skeletonArrowDamage;

        public final ForgeConfigSpec.BooleanValue appleRecipeEnabled;

        Common(ForgeConfigSpec.Builder b) {
            b.push("general");
            enableTransformations = b
                    .comment("Master switch for new transformations (death -> Ghost, possession).",
                            "Turning it off never removes an existing curse or form.")
                    .define("enableTransformations", true);
            enableRpgStatsIntegration = b
                    .comment("Suspend RPGStats while the player is a Ghost, Zombie or Skeleton.")
                    .define("enableRpgStatsIntegration", true);
            rpgStatsModifierTokens = b
                    .comment("While undead, attribute modifiers whose name contains one of these tokens",
                            "(case-insensitive) are cancelled out. Their data is never touched or removed.")
                    .defineList("rpgStatsModifierTokens", List.of("rpgstats", "rpg_stats", "rpg stats"), o -> o instanceof String);
            debugLogging = b.comment("Log transformation details.").define("debugLogging", false);
            b.pop();

            b.push("ghost");
            ghostMaxHealth = b.comment("Ghost maximum health (2 = one heart).").defineInRange("maxHealth", 6.0, 1.0, 1024.0);
            ghostFlight = b.comment("Ghosts can fly like in creative mode (game mode is not changed).").define("flight", true);
            ghostNightPhasing = b.comment("Ghosts phase through blocks at night while flying.").define("nightPhasing", true);
            nightStartTick = b.comment("Day time (0-23999) when night starts. 13000 = dusk.").defineInRange("nightStartTick", 13000, 0, 23999);
            nightEndTick = b.comment("Day time (0-23999) when night ends. 23000 = dawn.").defineInRange("nightEndTick", 23000, 0, 23999);
            phaseInTimelessDimensions = b
                    .comment("Dimensions without a day cycle (Nether, End) count as night, like Ice and Fire ghosts.")
                    .define("phaseInTimelessDimensions", true);
            dawnGraceSeconds = b
                    .comment("Seconds a ghost still inside blocks at dawn keeps phasing before being moved to safety.")
                    .defineInRange("dawnGraceSeconds", 10, 0, 300);
            b.pop();

            b.push("zombie");
            zombieMaxHealth = b.defineInRange("maxHealth", 20.0, 1.0, 1024.0);
            zombieSunlightBurn = b.define("sunlightBurn", true);
            zombieHelmetProtects = b.define("helmetProtectsFromSun", true);
            zombieUndeadPotions = b.comment("Instant Health harms, Instant Damage heals, immune to Poison and Regeneration.")
                    .define("undeadPotionBehavior", true);
            b.pop();

            b.push("skeleton");
            skeletonMaxHealth = b.defineInRange("maxHealth", 20.0, 1.0, 1024.0);
            skeletonSunlightBurn = b.define("sunlightBurn", true);
            skeletonHelmetProtects = b.define("helmetProtectsFromSun", true);
            skeletonUndeadPotions = b.define("undeadPotionBehavior", true);
            skeletonRangedAttack = b.comment("Right-click air with an empty main hand to shoot an arrow.").define("rangedAttack", true);
            skeletonArrowCooldownTicks = b.defineInRange("arrowCooldownTicks", 30, 0, 1200);
            skeletonArrowDamage = b.comment("Arrow base damage (vanilla arrows use 2.0).").defineInRange("arrowDamage", 2.0, 0.0, 100.0);
            b.pop();

            b.push("refleshing_apple");
            appleRecipeEnabled = b.comment("Enable the crafting recipe. Change ingredients with a datapack overriding",
                            "data/the_undying_one/recipes/refleshing_apple.json. Needs /reload.")
                    .define("recipeEnabled", true);
            b.pop();
        }
    }

    public enum VisionMode { AUTO, SHADER, OVERLAY, OFF }

    public enum GhostColor { GREEN, WHITE, BLUE }

    public static final class Client {
        public final ForgeConfigSpec.BooleanValue useIceAndFireTexture;
        public final ForgeConfigSpec.BooleanValue fallbackGhostModel;
        public final ForgeConfigSpec.EnumValue<GhostColor> ghostColor;
        public final ForgeConfigSpec.EnumValue<VisionMode> ghostVision;
        public final ForgeConfigSpec.DoubleValue ghostVisionStrength;
        public final ForgeConfigSpec.BooleanValue ghostWisps;
        public final ForgeConfigSpec.BooleanValue rpgStatsClientSuppression;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> rpgStatsClientTokens;

        Client(ForgeConfigSpec.Builder b) {
            b.push("ghost");
            useIceAndFireTexture = b.comment("Use Ice and Fire's ghost texture when Ice and Fire is installed.")
                    .define("useIceAndFireTexture", true);
            fallbackGhostModel = b.comment("Without Ice and Fire, still render the ghost model with the built-in texture.",
                            "If false, ghosts look like normal players when Ice and Fire is missing.")
                    .define("fallbackGhostModel", true);
            ghostColor = b.comment("Which Ice and Fire ghost texture to use.").defineEnum("ghostColor", GhostColor.GREEN);
            ghostVision = b.comment("Spectral screen effect: AUTO picks SHADER, or OVERLAY when Oculus is installed.")
                    .defineEnum("ghostVision", VisionMode.AUTO);
            ghostVisionStrength = b.defineInRange("ghostVisionStrength", 1.0, 0.0, 1.0);
            ghostWisps = b.comment("Faint drifting wisps around you while a ghost.").define("ghostWisps", true);
            b.pop();

            b.push("rpgstats");
            rpgStatsClientSuppression = b
                    .comment("While undead, hide GUI overlays from the RPGStats mod id, swallow key presses of key",
                            "bindings and block screens whose name contains a token below.")
                    .define("clientSuppression", true);
            rpgStatsClientTokens = b.defineList("tokens", List.of("rpgstats"), o -> o instanceof String);
            b.pop();
        }
    }
}
