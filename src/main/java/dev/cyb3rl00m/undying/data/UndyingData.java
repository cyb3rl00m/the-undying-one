package dev.cyb3rl00m.undying.data;

import dev.cyb3rl00m.undying.UndyingOne;
import dev.cyb3rl00m.undying.api.Form;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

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
    // Saved: which creature was possessed (its look), and the Necklace of Undying state.
    @Nullable
    private ResourceLocation possessed;
    private long lastNecklaceDay = Long.MIN_VALUE;
    private boolean projecting;
    @Nullable
    private UUID bodyId;
    private ResourceLocation bodyDimension = new ResourceLocation("overworld");
    private Vec3 bodyPos = Vec3.ZERO;
    private float bodyYaw;
    private float bodyPitch;
    private float bodyHealth = 20.0F;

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

    @Nullable
    public ResourceLocation possessed() {
        return possessed;
    }

    public void setPossessed(@Nullable ResourceLocation entityType) {
        this.possessed = entityType;
    }

    public long lastNecklaceDay() {
        return lastNecklaceDay;
    }

    public void setLastNecklaceDay(long day) {
        this.lastNecklaceDay = day;
    }

    public boolean isProjecting() {
        return projecting;
    }

    @Nullable
    public UUID bodyId() {
        return bodyId;
    }

    public ResourceLocation bodyDimension() {
        return bodyDimension;
    }

    public Vec3 bodyPos() {
        return bodyPos;
    }

    public float bodyYaw() {
        return bodyYaw;
    }

    public float bodyPitch() {
        return bodyPitch;
    }

    public float bodyHealth() {
        return bodyHealth;
    }

    public void setBodyHealth(float health) {
        this.bodyHealth = health;
    }

    public void startProjection(UUID body, ResourceLocation dimension, Vec3 pos, float yaw, float pitch, float health) {
        projecting = true;
        bodyId = body;
        bodyDimension = dimension;
        bodyPos = pos;
        bodyYaw = yaw;
        bodyPitch = pitch;
        bodyHealth = health;
    }

    public void endProjection() {
        projecting = false;
        bodyId = null;
    }

    public void copyFrom(UndyingData other) {
        this.cursed = other.cursed;
        this.form = other.form;
        this.possessed = other.possessed;
        this.lastNecklaceDay = other.lastNecklaceDay;
        this.projecting = other.projecting;
        this.bodyId = other.bodyId;
        this.bodyDimension = other.bodyDimension;
        this.bodyPos = other.bodyPos;
        this.bodyYaw = other.bodyYaw;
        this.bodyPitch = other.bodyPitch;
        this.bodyHealth = other.bodyHealth;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Cursed", cursed);
        tag.putString("Form", form.name());
        if (possessed != null) {
            tag.putString("Possessed", possessed.toString());
        }
        tag.putLong("LastNecklaceDay", lastNecklaceDay);
        if (projecting && bodyId != null) {
            CompoundTag body = new CompoundTag();
            body.putUUID("Id", bodyId);
            body.putString("Dimension", bodyDimension.toString());
            body.putDouble("X", bodyPos.x);
            body.putDouble("Y", bodyPos.y);
            body.putDouble("Z", bodyPos.z);
            body.putFloat("Yaw", bodyYaw);
            body.putFloat("Pitch", bodyPitch);
            body.putFloat("Health", bodyHealth);
            tag.put("Body", body);
        }
        return tag;
    }

    public void load(CompoundTag tag) {
        cursed = tag.getBoolean("Cursed");
        try {
            form = Form.valueOf(tag.getString("Form"));
        } catch (IllegalArgumentException missingOrUnknown) {
            form = Form.NORMAL;
        }
        possessed = tag.contains("Possessed") ? ResourceLocation.tryParse(tag.getString("Possessed")) : null;
        lastNecklaceDay = tag.contains("LastNecklaceDay") ? tag.getLong("LastNecklaceDay") : Long.MIN_VALUE;
        projecting = tag.contains("Body");
        if (projecting) {
            CompoundTag body = tag.getCompound("Body");
            ResourceLocation dimension = ResourceLocation.tryParse(body.getString("Dimension"));
            startProjection(body.getUUID("Id"), dimension != null ? dimension : new ResourceLocation("overworld"),
                    new Vec3(body.getDouble("X"), body.getDouble("Y"), body.getDouble("Z")),
                    body.getFloat("Yaw"), body.getFloat("Pitch"), body.getFloat("Health"));
        }
        // An astral projection is a ghost by choice, not by the curse.
        if (form.isUndead() && !projecting) {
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
