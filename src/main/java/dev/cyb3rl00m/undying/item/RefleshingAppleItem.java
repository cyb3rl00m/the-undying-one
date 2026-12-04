package dev.cyb3rl00m.undying.item;

import dev.cyb3rl00m.undying.api.Form;
import dev.cyb3rl00m.undying.api.UndyingApi;
import dev.cyb3rl00m.undying.form.FormManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The only item that gives a Zombie or Skeleton their living body back. A Ghost cannot eat it,
 * and for the living it is just food: it never lifts the curse.
 */
public class RefleshingAppleItem extends Item {

    public RefleshingAppleItem() {
        super(new Item.Properties()
                .rarity(Rarity.EPIC)
                .food(new FoodProperties.Builder().nutrition(6).saturationMod(1.2F).alwaysEat().build()));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (UndyingApi.getForm(player) == Form.GHOST) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.the_undying_one.apple_ghost")
                        .withStyle(ChatFormatting.DARK_AQUA), true);
            }
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        return super.use(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        // Decided on the server when the eating finishes; one finished use = one restoration.
        boolean restore = !level.isClientSide && entity instanceof ServerPlayer
                && UndyingApi.getForm((ServerPlayer) entity).hasUndeadBody();
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (restore) {
            FormManager.setForm((ServerPlayer) entity, Form.NORMAL, null);
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.the_undying_one.refleshing_apple.desc").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
