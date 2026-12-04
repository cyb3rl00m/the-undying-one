package dev.cyb3rl00m.undying.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import dev.cyb3rl00m.undying.UndyingOne;
import dev.cyb3rl00m.undying.api.Form;
import dev.cyb3rl00m.undying.data.UndyingData;
import dev.cyb3rl00m.undying.form.FormManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;
import java.util.Locale;

/** Operator-only (level 2) testing tool: /undying info <player>, /undying form <players> <form>. */
@Mod.EventBusSubscriber(modid = UndyingOne.MODID)
public final class UndyingCommand {
    private UndyingCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        RequiredArgumentBuilder<CommandSourceStack, EntitySelector> targets = Commands.argument("targets", EntityArgument.players());
        for (Form form : Form.values()) {
            targets.then(Commands.literal(form.name().toLowerCase(Locale.ROOT)).executes(ctx -> {
                Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
                for (ServerPlayer player : players) {
                    FormManager.setForm(player, form, null);
                }
                ctx.getSource().sendSuccess(() -> Component.literal("Set " + players.size() + " player(s) to " + form), true);
                return players.size();
            }));
        }
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("undying")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("form").then(targets))
                .then(Commands.literal("info").then(Commands.argument("target", EntityArgument.player()).executes(ctx -> {
                    ServerPlayer player = EntityArgument.getPlayer(ctx, "target");
                    UndyingData data = UndyingData.get(player).orElse(null);
                    String text = data == null ? "no curse data"
                            : "cursed=" + data.isCursed() + " form=" + data.form() + " phasing=" + data.isPhasing();
                    ctx.getSource().sendSuccess(() -> Component.literal(player.getName().getString() + ": " + text), false);
                    return 1;
                })));
        event.getDispatcher().register(root);
    }
}
