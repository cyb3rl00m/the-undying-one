package dev.cyb3rl00m.undying.ghost;

import dev.cyb3rl00m.undying.UndyingConfig;
import dev.cyb3rl00m.undying.UndyingOne;
import dev.cyb3rl00m.undying.data.UndyingData;
import dev.cyb3rl00m.undying.network.UndyingNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Ghost flight and night phasing. Everything here runs on the server; the client only mirrors the
 * phasing flag it receives (see FormEvents#onLivingTick).
 */
public final class GhostAbilities {
    private static final int SEARCH_RADIUS = 8;
    private static final int SEARCH_HEIGHT = 16;

    private GhostAbilities() {
    }

    /** Grants creative-style flight without touching the game mode. */
    public static void grantFlight(ServerPlayer player) {
        if (UndyingConfig.get(UndyingConfig.COMMON.ghostFlight, true) && !player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
        }
    }

    /** Called only when leaving Ghost form: hands abilities back to the player's game mode. */
    public static void revokeFlight(ServerPlayer player) {
        if (!player.isCreative() && !player.isSpectator()) {
            player.gameMode.getGameModeForPlayer().updatePlayerAbilities(player.getAbilities());
            player.onUpdateAbilities();
        }
    }

    public static void tick(ServerPlayer player, UndyingData data) {
        // Re-assert every tick: game mode changes and other mods may reset mayfly.
        grantFlight(player);

        boolean wasPhasing = data.isPhasing();
        boolean embedded = isEmbedded(player);
        boolean night = UndyingConfig.get(UndyingConfig.COMMON.ghostNightPhasing, true)
                && UndyingConfig.get(UndyingConfig.COMMON.ghostFlight, true)
                && isNight(player.level());

        if (night) {
            data.setPhasing(true);
            data.setDawnGraceTicks(UndyingConfig.get(UndyingConfig.COMMON.dawnGraceSeconds, 10) * 20);
        } else if (wasPhasing) {
            if (!embedded) {
                data.setPhasing(false);
            } else if (data.dawnGraceTicks() > 0) {
                int left = data.dawnGraceTicks() - 1;
                data.setDawnGraceTicks(left);
                if (left % 20 == 0) {
                    player.displayClientMessage(Component.translatable("message.the_undying_one.dawn", left / 20)
                            .withStyle(ChatFormatting.GOLD), true);
                }
            } else if (player.level().getGameTime() % 20L == 0L && moveOutOfBlocks(player, false)) {
                data.setPhasing(false);
                player.displayClientMessage(Component.translatable("message.the_undying_one.dawn_rescued")
                        .withStyle(ChatFormatting.GOLD), true);
            }
            // If no safe spot was found the ghost keeps phasing and we retry each second: never trapped.
        }

        if (data.isPhasing()) {
            if (embedded && !player.getAbilities().flying) {
                // Inside a block with flight switched off would mean sinking through the world.
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            }
            keepInsideWorld(player);
        }

        if (wasPhasing != data.isPhasing()) {
            UndyingOne.debug("{} phasing={}", player.getName().getString(), data.isPhasing());
            UndyingNetwork.syncToAll(player);
        }
    }

    public static boolean isNight(Level level) {
        if (level.dimensionType().hasFixedTime()) {
            return UndyingConfig.get(UndyingConfig.COMMON.phaseInTimelessDimensions, true);
        }
        long time = Math.floorMod(level.getDayTime(), 24000L);
        int start = UndyingConfig.get(UndyingConfig.COMMON.nightStartTick, 13000);
        int end = UndyingConfig.get(UndyingConfig.COMMON.nightEndTick, 23000);
        return start <= end ? time >= start && time < end : time >= start || time < end;
    }

    public static boolean isEmbedded(ServerPlayer player) {
        return !player.level().noCollision(player, player.getBoundingBox().deflate(1.0E-3));
    }

    /**
     * Moves the player to the nearest free space if they are inside blocks.
     * @param lastResort when no free space is near, go to the top of the column instead of failing
     * @return true if the player is now free
     */
    public static boolean moveOutOfBlocks(ServerPlayer player, boolean lastResort) {
        if (!isEmbedded(player)) {
            return true;
        }
        Vec3 spot = findFreeSpot(player);
        if (spot == null && lastResort && !player.level().dimensionType().hasCeiling()) {
            BlockPos at = player.blockPosition();
            int top = player.level().getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ());
            spot = new Vec3(at.getX() + 0.5, top, at.getZ() + 0.5);
        }
        if (spot == null) {
            return false;
        }
        player.teleportTo(spot.x, spot.y, spot.z);
        player.resetFallDistance();
        UndyingOne.debug("{} moved out of blocks to {}", player.getName().getString(), spot);
        return true;
    }

    @Nullable
    private static Vec3 findFreeSpot(ServerPlayer player) {
        Level level = player.level();
        BlockPos origin = player.blockPosition();
        Vec3 best = null;
        double bestDistance = Double.MAX_VALUE;
        int minY = level.getMinBuildHeight();
        int maxY = topLimit(level) - 2;
        for (int dy = -SEARCH_HEIGHT; dy <= SEARCH_HEIGHT; dy++) {
            int y = origin.getY() + dy;
            if (y < minY || y > maxY) {
                continue;
            }
            for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx++) {
                for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz++) {
                    double distance = dx * dx + dy * dy + dz * dz;
                    if (distance >= bestDistance) {
                        continue;
                    }
                    Vec3 feet = new Vec3(origin.getX() + dx + 0.5, y, origin.getZ() + dz + 0.5);
                    AABB box = player.getDimensions(Pose.STANDING).makeBoundingBox(feet);
                    if (level.getWorldBorder().isWithinBounds(box) && level.noCollision(player, box)) {
                        best = feet;
                        bestDistance = distance;
                    }
                }
            }
        }
        return best;
    }

    /** No escaping the world border, the bottom of the world, or above a ceiling dimension's roof. */
    private static void keepInsideWorld(ServerPlayer player) {
        Level level = player.level();
        WorldBorder border = level.getWorldBorder();
        double x = Mth.clamp(player.getX(), border.getMinX() + 0.5, border.getMaxX() - 0.5);
        double z = Mth.clamp(player.getZ(), border.getMinZ() + 0.5, border.getMaxZ() - 0.5);
        double maxY = level.dimensionType().hasCeiling() ? topLimit(level) - player.getBbHeight() : Double.MAX_VALUE;
        double y = Mth.clamp(player.getY(), level.getMinBuildHeight(), maxY);
        if (x != player.getX() || y != player.getY() || z != player.getZ()) {
            player.teleportTo(x, y, z);
        }
    }

    private static int topLimit(Level level) {
        return level.dimensionType().hasCeiling()
                ? level.getMinBuildHeight() + level.dimensionType().logicalHeight()
                : level.getMaxBuildHeight();
    }
}
