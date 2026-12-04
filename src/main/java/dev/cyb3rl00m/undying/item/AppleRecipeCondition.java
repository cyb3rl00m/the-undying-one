package dev.cyb3rl00m.undying.item;

import com.google.gson.JsonObject;
import dev.cyb3rl00m.undying.UndyingConfig;
import dev.cyb3rl00m.undying.UndyingOne;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.crafting.conditions.IConditionSerializer;

/** Recipe condition "the_undying_one:apple_recipe_enabled", backed by the common config. */
public final class AppleRecipeCondition implements ICondition {
    public static final ResourceLocation ID = new ResourceLocation(UndyingOne.MODID, "apple_recipe_enabled");
    public static final AppleRecipeCondition INSTANCE = new AppleRecipeCondition();

    private AppleRecipeCondition() {
    }

    @Override
    public ResourceLocation getID() {
        return ID;
    }

    @Override
    public boolean test(IContext context) {
        return UndyingConfig.get(UndyingConfig.COMMON.appleRecipeEnabled, true);
    }

    public static final class Serializer implements IConditionSerializer<AppleRecipeCondition> {
        public static final Serializer INSTANCE = new Serializer();

        @Override
        public void write(JsonObject json, AppleRecipeCondition value) {
        }

        @Override
        public AppleRecipeCondition read(JsonObject json) {
            return AppleRecipeCondition.INSTANCE;
        }

        @Override
        public ResourceLocation getID() {
            return ID;
        }
    }
}
