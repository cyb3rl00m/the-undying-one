package dev.cyb3rl00m.undying.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import dev.cyb3rl00m.undying.UndyingOne;
import dev.cyb3rl00m.undying.api.Form;
import dev.cyb3rl00m.undying.api.UndyingApi;
import dev.cyb3rl00m.undying.astral.AstralProjection;
import dev.cyb3rl00m.undying.astral.PlayerBodyEntity;
import dev.cyb3rl00m.undying.data.UndyingData;
import dev.cyb3rl00m.undying.form.FormManager;
import dev.cyb3rl00m.undying.ghost.GhostAbilities;
import dev.cyb3rl00m.undying.item.ModItems;
import dev.cyb3rl00m.undying.undead.SkeletonAbilities;
import dev.cyb3rl00m.undying.undead.UndeadAbilities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.UUID;

/**
 * Server-side behaviour tests, run by `./gradlew runGameTestServer` (CI does this on every push).
 * Forge only registers game tests in development, never in a normal game.
 */
@GameTestHolder(UndyingOne.MODID)
@PrefixGameTestTemplate(false)
public final class UndyingGameTests {
    private static final String EMPTY = "empty";

    private UndyingGameTests() {
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "undying-test")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
        // Forge's login code needs a live netty channel; an in-memory one swallows the outgoing packets.
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player);
        player.setGameMode(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        player.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        return player;
    }

    private static void done(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    private static void near(GameTestHelper helper, double expected, double actual, String what) {
        helper.assertTrue(Math.abs(expected - actual) < 1.0E-4, what + ": expected " + expected + " but was " + actual);
    }

    private static UndyingData data(ServerPlayer player) {
        return UndyingData.get(player).orElseThrow();
    }

    @GameTest(template = EMPTY)
    public static void startsAsNormalLiving(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        helper.assertTrue(UndyingApi.getForm(p) == Form.NORMAL, "new player should be NORMAL");
        helper.assertFalse(UndyingApi.isCursed(p), "new player should not be cursed");
        near(helper, 20.0, p.getMaxHealth(), "max health");
        helper.assertFalse(UndyingApi.isRpgSuspended(p), "RPGStats should run");
        done(helper, p);
    }

    @GameTest(template = EMPTY)
    public static void ghostFormStats(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        FormManager.setForm(p, Form.GHOST, null);
        near(helper, 6.0, p.getMaxHealth(), "ghost max health");
        near(helper, 6.0, p.getHealth(), "ghost health");
        helper.assertTrue(p.getAbilities().mayfly, "ghost can fly");
        helper.assertTrue(p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL, "game mode unchanged");
        helper.assertTrue(UndyingApi.isRpgSuspended(p), "RPGStats suspended");
        helper.assertTrue(UndyingApi.isCursed(p), "cursed");
        helper.assertTrue(p.getMobType() != MobType.UNDEAD, "ghost body is not an undead mob type");
        helper.assertFalse(p.causeFallDamage(30.0F, 1.0F, p.damageSources().fall()), "ghost takes no fall damage");
        near(helper, 6.0, p.getHealth(), "health after fall");
        done(helper, p);
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void zombieFormStatsAndUndeadRules(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        FormManager.setForm(p, Form.GHOST, null);
        FormManager.setForm(p, Form.ZOMBIE, null);
        near(helper, 20.0, p.getMaxHealth(), "zombie max health");
        near(helper, 3.0, p.getAttributeValue(Attributes.ATTACK_DAMAGE), "zombie attack damage");
        helper.assertFalse(p.getAbilities().mayfly, "zombie cannot fly");
        helper.assertTrue(p.getMobType() == MobType.UNDEAD, "zombie player is UNDEAD (mixin)");
        helper.assertTrue(p.isInvertedHealAndHarm(), "heal/harm inverted");
        helper.assertFalse(p.canBeAffected(new MobEffectInstance(MobEffects.POISON, 100)), "immune to poison");
        helper.assertFalse(p.canBeAffected(new MobEffectInstance(MobEffects.REGENERATION, 100)), "immune to regeneration");

        // Wait out the 3 s spawn invulnerability every freshly joined player has.
        helper.runAfterDelay(70, () -> {
            p.setHealth(20.0F);
            MobEffects.HEAL.applyInstantenousEffect(null, null, p, 0, 1.0);
            helper.assertTrue(p.getHealth() < 20.0F, "Instant Health must harm a zombie, health " + p.getHealth());
            p.setHealth(10.0F);
            MobEffects.HARM.applyInstantenousEffect(null, null, p, 0, 1.0);
            helper.assertTrue(p.getHealth() > 10.0F, "Instant Damage must heal a zombie, health " + p.getHealth());
            done(helper, p);
        });
    }

    @GameTest(template = EMPTY)
    public static void skeletonFormAndArrow(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        FormManager.setForm(p, Form.SKELETON, null);
        near(helper, 20.0, p.getMaxHealth(), "skeleton max health");
        near(helper, 1.0, p.getAttributeValue(Attributes.ATTACK_DAMAGE), "skeleton melee unchanged");
        helper.assertTrue(p.getMobType() == MobType.UNDEAD, "skeleton player is UNDEAD");

        AABB around = p.getBoundingBox().inflate(4.0);
        int before = helper.getLevel().getEntitiesOfClass(Arrow.class, around).size();
        SkeletonAbilities.tryShoot(p);
        SkeletonAbilities.tryShoot(p); // inside the cooldown: must not fire
        int after = helper.getLevel().getEntitiesOfClass(Arrow.class, around).size();
        helper.assertTrue(after - before == 1, "expected exactly one arrow, got " + (after - before));

        FormManager.setForm(p, Form.ZOMBIE, null);
        SkeletonAbilities.tryShoot(p);
        int zombieShots = helper.getLevel().getEntitiesOfClass(Arrow.class, around).size() - after;
        helper.assertTrue(zombieShots == 0, "a zombie must not shoot skeleton arrows");
        done(helper, p);
    }

    @GameTest(template = EMPTY)
    public static void possessionTakesOverTheCreature(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        Husk husk = helper.spawn(EntityType.HUSK, new BlockPos(1, 1, 1));
        husk.setHealth(12.0F);

        p.interactOn(husk, InteractionHand.MAIN_HAND);
        helper.assertTrue(UndyingApi.getForm(p) == Form.NORMAL && husk.isAlive(), "the living cannot possess");

        FormManager.setForm(p, Form.GHOST, null);
        Vec3 huskSpot = husk.position();
        InteractionResult result = p.interactOn(husk, InteractionHand.MAIN_HAND);
        helper.assertTrue(result.consumesAction(), "possession should consume the click, got " + result);
        helper.assertTrue(UndyingApi.getForm(p) == Form.ZOMBIE, "ghost should possess the husk as a zombie form");
        helper.assertTrue(EntityType.getKey(EntityType.HUSK).equals(data(p).possessed()), "possessed type " + data(p).possessed());
        helper.assertTrue(husk.isRemoved(), "the possessed husk is taken over, not left standing");
        helper.assertTrue(p.position().distanceTo(huskSpot) < 0.01, "player stands where the husk stood");
        near(helper, 12.0, p.getHealth(), "player takes over the husk's wounds");

        Stray stray = helper.spawn(EntityType.STRAY, new BlockPos(3, 1, 3));
        p.interactOn(stray, InteractionHand.MAIN_HAND);
        helper.assertTrue(UndyingApi.getForm(p) == Form.ZOMBIE && stray.isAlive(), "only a ghost can possess");

        FormManager.setForm(p, Form.GHOST, null);
        helper.assertTrue(data(p).possessed() == null, "a ghost has no borrowed body");
        p.interactOn(stray, InteractionHand.MAIN_HAND);
        helper.assertTrue(UndyingApi.getForm(p) == Form.SKELETON, "ghost should possess the stray");
        helper.assertTrue(EntityType.getKey(EntityType.STRAY).equals(data(p).possessed()), "possessed type " + data(p).possessed());
        helper.assertTrue(stray.isRemoved(), "the stray is taken over");
        done(helper, p);
    }

    private static void wearNecklace(ServerPlayer p) {
        CuriosApi.getCuriosInventory(p).resolve().orElseThrow()
                .getStacksHandler("necklace").orElseThrow(() -> new IllegalStateException("no Curios necklace slot on players"))
                .getStacks().setStackInSlot(0, new ItemStack(ModItems.NECKLACE_OF_UNDYING.get()));
    }

    private static PlayerBodyEntity bodyNear(GameTestHelper helper, Vec3 at) {
        var bodies = helper.getLevel().getEntitiesOfClass(PlayerBodyEntity.class, new AABB(at, at).inflate(2.0));
        helper.assertTrue(bodies.size() == 1, "expected one body, found " + bodies.size());
        return bodies.get(0);
    }

    @GameTest(template = EMPTY, batch = "astral")
    public static void necklaceAstralProjection(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        ServerLevel level = helper.getLevel();

        AstralProjection.tryProject(p);
        helper.assertTrue(UndyingApi.getForm(p) == Form.NORMAL, "no necklace worn: nothing happens");

        wearNecklace(p);
        Vec3 home = p.position();
        AstralProjection.tryProject(p);
        helper.assertTrue(UndyingApi.getForm(p) == Form.GHOST && AstralProjection.isProjecting(p), "spirit leaves the body");
        helper.assertFalse(UndyingApi.isCursed(p), "projection is not the curse");
        helper.assertTrue(p.getAbilities().mayfly && UndyingApi.isRpgSuspended(p), "ghost abilities, RPGStats suspended");
        PlayerBodyEntity body = bodyNear(helper, home);
        helper.assertTrue(body.isOwnedBy(p), "the body belongs to the player");

        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        p.interactOn(zombie, InteractionHand.MAIN_HAND);
        helper.assertTrue(UndyingApi.getForm(p) == Form.GHOST && zombie.isAlive(), "no possession while the body waits");
        zombie.discard();

        p.teleportTo(home.x + 4, home.y + 2, home.z);
        p.interactOn(body, InteractionHand.MAIN_HAND);
        helper.assertTrue(UndyingApi.getForm(p) == Form.NORMAL && !AstralProjection.isProjecting(p), "back in the body");
        helper.assertTrue(body.isRemoved(), "the empty body is gone");
        helper.assertTrue(p.position().distanceTo(home) < 0.01, "player stands where the body was");
        helper.assertFalse(UndyingApi.isCursed(p) || UndyingApi.isRpgSuspended(p), "fully alive again");

        AstralProjection.tryProject(p);
        helper.assertTrue(UndyingApi.getForm(p) == Form.NORMAL, "only once per day");

        level.setDayTime(level.getDayTime() + 24000L);
        AstralProjection.tryProject(p);
        helper.assertTrue(AstralProjection.isProjecting(p), "the necklace works again the next day");

        p.kill();
        helper.assertTrue(p.isAlive() && UndyingApi.getForm(p) == Form.NORMAL, "a slain projection is flung back into its body");
        helper.assertTrue(p.position().distanceTo(home) < 0.01, "flung back to the body");
        helper.assertFalse(UndyingApi.isCursed(p), "no curse from a projection death");
        done(helper, p);
    }

    @GameTest(template = EMPTY, batch = "astral")
    public static void destroyedBodyKillsTheOwner(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        wearNecklace(p);
        Vec3 home = p.position();
        AstralProjection.tryProject(p);
        PlayerBodyEntity body = bodyNear(helper, home);
        body.hurt(helper.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
        helper.assertTrue(p.isDeadOrDying(), "without a body the spirit dies");
        ServerPlayer respawned = helper.getLevel().getServer().getPlayerList().respawn(p, false);
        helper.assertTrue(UndyingApi.getForm(respawned) == Form.GHOST && UndyingApi.isCursed(respawned), "the curse takes over");
        helper.assertFalse(AstralProjection.isProjecting(respawned), "projection is over");
        done(helper, respawned);
    }

    @GameTest(template = EMPTY)
    public static void refleshingAppleRules(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        Level level = helper.getLevel();
        ItemStack apple = new ItemStack(ModItems.REFLESHING_APPLE.get(), 4);

        // Living: just food, the curse stays as it was.
        p.setItemInHand(InteractionHand.MAIN_HAND, apple);
        apple.getItem().finishUsingItem(apple, level, p);
        helper.assertTrue(UndyingApi.getForm(p) == Form.NORMAL && !UndyingApi.isCursed(p), "apple does nothing to the living");

        // Ghost: cannot even start eating.
        FormManager.setForm(p, Form.GHOST, null);
        InteractionResult ghostUse = apple.getItem().use(level, p, InteractionHand.MAIN_HAND).getResult();
        helper.assertTrue(ghostUse == InteractionResult.FAIL, "ghost must not eat the apple, got " + ghostUse);
        helper.assertTrue(UndyingApi.getForm(p) == Form.GHOST, "still a ghost");

        // Zombie: eating restores the living body, health full, curse kept.
        FormManager.setForm(p, Form.ZOMBIE, null);
        p.setHealth(5.0F);
        apple.getItem().finishUsingItem(apple, level, p);
        helper.assertTrue(UndyingApi.getForm(p) == Form.NORMAL, "apple restores a zombie");
        helper.assertTrue(UndyingApi.isCursed(p), "the curse is never removed");
        near(helper, 20.0, p.getMaxHealth(), "restored max health");
        near(helper, 20.0, p.getHealth(), "restored to full health");
        near(helper, 1.0, p.getAttributeValue(Attributes.ATTACK_DAMAGE), "zombie strength removed");
        helper.assertTrue(p.getMobType() == MobType.UNDEFINED, "no longer undead");
        helper.assertFalse(UndyingApi.isRpgSuspended(p), "RPGStats resumes");

        // Skeleton too.
        FormManager.setForm(p, Form.SKELETON, null);
        apple.getItem().finishUsingItem(apple, level, p);
        helper.assertTrue(UndyingApi.getForm(p) == Form.NORMAL, "apple restores a skeleton");
        done(helper, p);
    }

    @GameTest(template = EMPTY)
    public static void appleRecipeLoaded(GameTestHelper helper) {
        var recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(UndyingOne.MODID, "refleshing_apple"));
        helper.assertTrue(recipe.isPresent(), "Refleshing Apple recipe missing");
        ItemStack result = recipe.get().getResultItem(helper.getLevel().registryAccess());
        helper.assertTrue(result.is(ModItems.REFLESHING_APPLE.get()), "recipe result is " + result);
        var necklace = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(UndyingOne.MODID, "necklace_of_undying"));
        helper.assertTrue(necklace.isPresent(), "Necklace of Undying recipe missing");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void deathAlwaysReturnsAsGhost(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        for (Form diedAs : new Form[]{Form.NORMAL, Form.ZOMBIE, Form.SKELETON, Form.GHOST}) {
            if (diedAs != Form.NORMAL) {
                FormManager.setForm(p, diedAs, null);
            }
            p.kill();
            p = helper.getLevel().getServer().getPlayerList().respawn(p, false);
            helper.assertTrue(UndyingApi.getForm(p) == Form.GHOST, "died as " + diedAs + " but respawned as " + UndyingApi.getForm(p));
            helper.assertTrue(UndyingApi.isCursed(p), "curse survives death");
            near(helper, 6.0, p.getMaxHealth(), "ghost max health after respawn");
            near(helper, 6.0, p.getHealth(), "ghost health after respawn");
            helper.assertTrue(p.getAbilities().mayfly, "ghost flight after respawn");
            helper.assertTrue(UndyingApi.isRpgSuspended(p), "RPGStats suspended after respawn");
        }
        done(helper, p);
    }

    @GameTest(template = EMPTY)
    public static void formSurvivesSaveAndDimensionChange(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        FormManager.setForm(p, Form.SKELETON, null);

        CompoundTag saved = new CompoundTag();
        p.saveWithoutId(saved);
        helper.assertTrue(saved.getCompound("ForgeCaps").contains(UndyingData.ID.toString()), "curse saved in player NBT");
        UndyingData reloaded = new UndyingData();
        reloaded.load(saved.getCompound("ForgeCaps").getCompound(UndyingData.ID.toString()));
        helper.assertTrue(reloaded.form() == Form.SKELETON && reloaded.isCursed(), "curse reloads from NBT");

        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        helper.assertTrue(nether != null, "nether exists");
        p.teleportTo(nether, 0.5, 64, 0.5, 0.0F, 0.0F);
        helper.assertTrue(UndyingApi.getForm(p) == Form.SKELETON, "form kept across dimensions");
        near(helper, 20.0, p.getMaxHealth(), "skeleton health in the nether");
        helper.assertTrue(p.getMobType() == MobType.UNDEAD, "still undead in the nether");
        done(helper, p);
    }

    @GameTest(template = EMPTY)
    public static void rpgStatsBonusesSuspendedAndRestored(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        UUID strength = UUID.randomUUID();
        UUID vigor = UUID.randomUUID();
        p.getAttribute(Attributes.ATTACK_DAMAGE).addPermanentModifier(
                new AttributeModifier(strength, "RPGStats Strength", 5.0, AttributeModifier.Operation.ADDITION));
        p.getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(
                new AttributeModifier(vigor, "rpgstats vigor", 10.0, AttributeModifier.Operation.ADDITION));
        near(helper, 6.0, p.getAttributeValue(Attributes.ATTACK_DAMAGE), "living damage with RPG bonus");

        FormManager.setForm(p, Form.GHOST, null);
        near(helper, 6.0, p.getMaxHealth(), "ghost health ignores RPG vigor");
        near(helper, 1.0, p.getAttributeValue(Attributes.ATTACK_DAMAGE), "ghost damage ignores RPG strength");

        FormManager.setForm(p, Form.ZOMBIE, null);
        near(helper, 3.0, p.getAttributeValue(Attributes.ATTACK_DAMAGE), "zombie damage ignores RPG strength");

        FormManager.setForm(p, Form.NORMAL, null);
        near(helper, 6.0, p.getAttributeValue(Attributes.ATTACK_DAMAGE), "RPG strength back");
        near(helper, 30.0, p.getMaxHealth(), "RPG vigor back");
        near(helper, 30.0, p.getHealth(), "full health with RPG vigor");
        helper.assertTrue(p.getAttribute(Attributes.ATTACK_DAMAGE).getModifier(strength) != null, "RPG modifier never removed");
        helper.assertTrue(p.getAttribute(Attributes.MAX_HEALTH).getModifier(vigor) != null, "RPG modifier never removed");
        helper.assertTrue(p.getAttribute(Attributes.ATTACK_DAMAGE).getModifiers().size() == 1, "no leftover modifiers");
        done(helper, p);
    }

    @GameTest(template = EMPTY, batch = "night")
    public static void ghostPhasesAtNightAndIsFreedAtDawn(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        FormManager.setForm(p, Form.GHOST, null);
        p.getAbilities().flying = true;

        helper.getLevel().setDayTime(18000L);
        GhostAbilities.tick(p, data(p));
        helper.assertTrue(data(p).isPhasing(), "ghost phases at night");

        // Bury the ghost in stone, then let the sun rise.
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 2, 2), Blocks.STONE);
        helper.assertTrue(GhostAbilities.isEmbedded(p), "ghost is inside stone");
        helper.getLevel().setDayTime(1000L);
        GhostAbilities.tick(p, data(p));
        helper.assertTrue(data(p).isPhasing(), "dawn grace: still phasing while inside stone");

        helper.assertTrue(GhostAbilities.moveOutOfBlocks(p, false), "ghost is moved to free space");
        helper.assertFalse(GhostAbilities.isEmbedded(p), "ghost no longer inside stone");
        GhostAbilities.tick(p, data(p));
        helper.assertFalse(data(p).isPhasing(), "no phasing by day once free");
        done(helper, p);
    }

    @GameTest(template = EMPTY, batch = "sun", timeoutTicks = 200)
    public static void undeadBurnInSunUnlessHelmeted(GameTestHelper helper) {
        ServerPlayer p = player(helper);
        helper.getLevel().setWeatherParameters(6000, 0, false, false);
        helper.getLevel().setDayTime(6000L);
        // Give the level a few ticks to update its sky darkness for the new time.
        helper.runAfterDelay(10, () -> {
            // Game test areas are roofed; stand in open sky above the world instead.
            p.teleportTo(p.getX(), helper.getLevel().getMaxBuildHeight() - 10, p.getZ());
            BlockPos eyes = BlockPos.containing(p.getX(), p.getEyeY(), p.getZ());
            String where = "day=" + helper.getLevel().isDay() + " light=" + p.getLightLevelDependentMagicValue()
                    + " sky=" + helper.getLevel().canSeeSky(eyes) + " at " + eyes;
            helper.assertTrue(helper.getLevel().isDay() && helper.getLevel().canSeeSky(eyes)
                    && p.getLightLevelDependentMagicValue() > 0.5F, "test needs open daylight: " + where);
            FormManager.setForm(p, Form.ZOMBIE, null);
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            for (int i = 0; i < 600; i++) {
                UndeadAbilities.tick(p, Form.ZOMBIE, null);
            }
            helper.assertFalse(p.isOnFire(), "helmet protects from the sun");
            helper.assertTrue(p.getItemBySlot(EquipmentSlot.HEAD).getDamageValue() > 0, "helmet wears out instead");

            p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            for (int i = 0; i < 600 && !p.isOnFire(); i++) {
                UndeadAbilities.tick(p, Form.SKELETON, null);
            }
            helper.assertTrue(p.isOnFire(), "bare-headed undead burn in daylight (light "
                    + p.getLightLevelDependentMagicValue() + ", day " + helper.getLevel().isDay() + ")");

            p.clearFire();
            FormManager.setForm(p, Form.NORMAL, null);
            for (int i = 0; i < 600; i++) {
                FormManager.tick(p);
            }
            helper.assertFalse(p.isOnFire(), "the living do not burn");
            done(helper, p);
        });
    }
}
