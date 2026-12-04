package dev.cyb3rl00m.undying.data;

import dev.cyb3rl00m.undying.UndyingOne;
import dev.cyb3rl00m.undying.api.Form;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** Per-player curse state, saved with the player (NBT) and copied across death and End travel. */
public final class UndyingData {
    public static final Capability<UndyingData> CAP = CapabilityManager.get(new CapabilityToken<>() {
    });
    public static final ResourceLocation ID = new ResourceLocation(UndyingOne.MODID, "curse");

    // Saved.
    private boolean cursed;
    private Form form = Form.NORMAL;
    // Runtime only: recomputed by the server every tick and synced.
    private boolean phasing;
    private int dawnGraceTicks;
    private long nextArrowTick;
    private Form formBeforeDeath = Form.NORMAL;

    public static Optional<UndyingData> get(Player player) {
        return player.getCapability(CAP).resolve();
    }

    public boolean isCursed() {
        return cursed;
    }

    public void setCursed(boolean cursed) {
        this.cursed = cursed;
    }

    public Form form() {
        return form;
    }

    public void setForm(Form form) {
        this.form = form;
    }

    public boolean isPhasing() {
        return phasing;
    }

    public void setPhasing(boolean phasing) {
        this.phasing = phasing;
    }

    public int dawnGraceTicks() {
        return dawnGraceTicks;
    }

    public void setDawnGraceTicks(int ticks) {
        this.dawnGraceTicks = ticks;
    }

    public long nextArrowTick() {
        return nextArrowTick;
    }

    public void setNextArrowTick(long tick) {
        this.nextArrowTick = tick;
    }

    public Form formBeforeDeath() {
        return formBeforeDeath;
    }

    public void setFormBeforeDeath(Form form) {
        this.formBeforeDeath = form;
    }

    public void copyFrom(UndyingData other) {
        this.cursed = other.cursed;
        this.form = other.form;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Cursed", cursed);
        tag.putString("Form", form.name());
        return tag;
    }

    public void load(CompoundTag tag) {
        cursed = tag.getBoolean("Cursed");
        try {
            form = Form.valueOf(tag.getString("Form"));
        } catch (IllegalArgumentException missingOrUnknown) {
            form = Form.NORMAL;
        }
        if (form.isUndead()) {
            cursed = true;
        }
    }

    public static final class Provider implements ICapabilitySerializable<CompoundTag> {
        private final UndyingData data = new UndyingData();
        private final LazyOptional<UndyingData> optional = LazyOptional.of(() -> data);

        @Override
        public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
            return CAP.orEmpty(cap, optional);
        }

        public void invalidate() {
            optional.invalidate();
        }

        @Override
        public CompoundTag serializeNBT() {
            return data.save();
        }

        @Override
        public void deserializeNBT(CompoundTag tag) {
            data.load(tag);
        }
    }
}
