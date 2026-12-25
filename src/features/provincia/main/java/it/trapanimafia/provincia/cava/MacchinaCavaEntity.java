package it.trapanimafia.provincia.cava;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A machine of the quarry (phase 20 [PV-23]): the one that pulls the wire, the excavator at the foot of the step, the loader that goes to and fro with a block. It stands where the quarry wants it
 * while a player is about; in the hours of the men the renderer has it work. Never saved, gone when nobody keeps it.
 */
public final class MacchinaCavaEntity extends Entity {
	public static final int FILO = 0, ESCAVATORE = 1, PALA = 2;
	/** How far the loader goes with its block before it turns back, in blocks, and how long it takes to go and to come back, in ticks. */
	public static final double CORSA = 11;
	public static final int GIRO = 560;

	public static final EntityType<MacchinaCavaEntity> TIPO = tipo();

	private static EntityType<MacchinaCavaEntity> tipo() {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("macchina_cava"));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<MacchinaCavaEntity>of(MacchinaCavaEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune().sized(2.2f, 2.6f)
				.clientTrackingRange(10).updateInterval(20).build(key));
	}

	private static final EntityDataAccessor<Integer> QUALE = SynchedEntityData.defineId(MacchinaCavaEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> LAVORA = SynchedEntityData.defineId(MacchinaCavaEntity.class, EntityDataSerializers.BOOLEAN);
	private int kept;

	public MacchinaCavaEntity(EntityType<? extends MacchinaCavaEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(QUALE, FILO);
		builder.define(LAVORA, false);
	}

	public int quale() {
		return entityData.get(QUALE);
	}

	public boolean lavora() {
		return entityData.get(LAVORA);
	}

	void set(int which, boolean working) {
		entityData.set(QUALE, which);
		entityData.set(LAVORA, working);
		kept = tickCount;
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && tickCount - kept > 200) {
			discard();
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 180 * 180;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
