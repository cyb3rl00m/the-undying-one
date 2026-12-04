package dev.cyb3rl00m.undying.astral;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.UUID;

/**
 * The body left behind during an astral projection. It looks like its owner (skin and a visual copy of
 * their equipment; the real items stay with the player and the copies never drop). Right-click by its
 * owner returns the spirit to it. If it is destroyed, its owner dies.
 */
public class PlayerBodyEntity extends LivingEntity {
    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(PlayerBodyEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private final NonNullList<ItemStack> hands = NonNullList.withSize(2, ItemStack.EMPTY);
    private final NonNullList<ItemStack> armor = NonNullList.withSize(4, ItemStack.EMPTY);
    private long lastWarning;

    public PlayerBodyEntity(EntityType<? extends PlayerBodyEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(OWNER, Optional.empty());
    }

    public void copyOwner(ServerPlayer owner) {
        moveTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), owner.getXRot());
        yBodyRot = owner.yBodyRot;
        yHeadRot = owner.getYHeadRot();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(owner.getMaxHealth());
        setHealth(owner.getHealth());
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setItemSlot(slot, owner.getItemBySlot(slot).copy());
        }
        entityData.set(OWNER, Optional.of(owner.getUUID()));
        setCustomName(Component.translatable("entity.the_undying_one.player_body.named", owner.getName()));
    }

    public Optional<UUID> owner() {
        return entityData.get(OWNER);
    }

    public boolean isOwnedBy(Player player) {
        return owner().map(player.getUUID()::equals).orElse(false);
    }

    private ServerPlayer onlineOwner() {
        return owner().map(id -> level().getServer().getPlayerList().getPlayer(id)).orElse(null);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!isOwnedBy(player)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer owner && AstralProjection.owns(owner, this)) {
            AstralProjection.returnToBody(owner, "astral.return");
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void tick() {
        super.tick();
        // A body whose owner is online but no longer projecting into it is a leftover: let it go.
        if (!level().isClientSide && tickCount % 20 == 0) {
            ServerPlayer owner = onlineOwner();
            if (owner != null && !AstralProjection.owns(owner, this)) {
                discard();
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && isAlive()) {
            ServerPlayer owner = onlineOwner();
            if (owner != null && AstralProjection.owns(owner, this)) {
                AstralProjection.bodyHurt(owner, this, level().getGameTime() - lastWarning > 40);
                lastWarning = level().getGameTime();
            }
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            ServerPlayer owner = onlineOwner();
            if (owner != null && AstralProjection.owns(owner, this)) {
                AstralProjection.bodyDestroyed(owner);
            }
        }
    }

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return armor;
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return slot.getType() == EquipmentSlot.Type.HAND ? hands.get(slot.getIndex()) : armor.get(slot.getIndex());
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
        if (slot.getType() == EquipmentSlot.Type.HAND) {
            hands.set(slot.getIndex(), stack);
        } else {
            armor.set(slot.getIndex(), stack);
        }
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        owner().ifPresent(id -> tag.putUUID("Owner", id));
        tag.put("Hands", saveItems(hands));
        tag.put("Armor", saveItems(armor));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) {
            entityData.set(OWNER, Optional.of(tag.getUUID("Owner")));
        }
        loadItems(tag.getList("Hands", Tag.TAG_COMPOUND), hands);
        loadItems(tag.getList("Armor", Tag.TAG_COMPOUND), armor);
    }

    private static ListTag saveItems(NonNullList<ItemStack> items) {
        ListTag list = new ListTag();
        for (ItemStack stack : items) {
            list.add(stack.save(new CompoundTag()));
        }
        return list;
    }

    private static void loadItems(ListTag list, NonNullList<ItemStack> items) {
        for (int i = 0; i < items.size() && i < list.size(); i++) {
            items.set(i, ItemStack.of(list.getCompound(i)));
        }
    }
}
