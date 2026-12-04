package dev.cyb3rl00m.undying.item;

import dev.cyb3rl00m.undying.compat.CuriosCompat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Worn in the Curios "necklace" slot (tag curios:necklace). Without Curios installed it works from the off hand.
 */
public class NecklaceOfUndyingItem extends Item {

    public NecklaceOfUndyingItem() {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    public static boolean isWorn(Player player) {
        Item necklace = ModItems.NECKLACE_OF_UNDYING.get();
        return ModList.get().isLoaded("curios")
                ? CuriosCompat.isWearing(player, necklace)
                : player.getOffhandItem().is(necklace);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.the_undying_one.necklace_of_undying.desc",
                Component.keybind("key.the_undying_one.astral_projection")).withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.translatable("item.the_undying_one.necklace_of_undying.desc2").withStyle(ChatFormatting.GRAY));
    }
}
