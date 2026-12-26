package it.trapanimafia.armi;

import it.trapanimafia.armi.Catalogo.Arma;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.UUID;

/** A clay in the air (phase 29 [AR-15]): where it is follows from how it left ({@link Volo}), the same on the server and on the screen; hit, it is dust; not hit, it breaks on the ground. */
public final class PiattelloEntity extends Entity implements Sparo.Colpibile {
	/** How it left: so much to the east, up and to the south for each tick, before the air slows it down. */
	private static final EntityDataAccessor<Vector3fc> VIA = SynchedEntityData.defineId(PiattelloEntity.class, EntityDataSerializers.VECTOR3);
	private Vec3 bocca;
	private int eta;
	/** Whose series it belongs to. */
	UUID di;

	public PiattelloEntity(EntityType<? extends PiattelloEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	/** Sends one off. */
	static PiattelloEntity lancia(ServerLevel city, Vec3 from, Vector3f way, UUID whose) {
		PiattelloEntity e = new PiattelloEntity(ArmiFeature.PIATTELLO, city);
		e.snapTo(from.x, from.y, from.z, 0, 0);
		e.entityData.set(VIA, way);
		e.di = whose;
		city.addFreshEntity(e);
		return e;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(VIA, new Vector3f());
	}

	@Override
	public void tick() {
		super.tick();
		if (bocca == null) {
			bocca = position();
		}
		eta++;
		Vector3fc v = entityData.get(VIA);
		double run = Volo.corsa(eta);
		setPos(bocca.x + v.x() * run, bocca.y + v.y() * run - Volo.cala(eta), bocca.z + v.z() * run);
		if (level() instanceof ServerLevel city && (eta > Volo.DURA || !level().getBlockState(blockPosition()).getCollisionShape(level(), blockPosition()).isEmpty())) {
			rompe(city, false);
		}
	}

	/** In pieces: a puff of orange dust. */
	private void rompe(ServerLevel city, boolean hit) {
		city.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ArmiFeature.PIATTELLO_COSA), getX(), getY() + 0.1, getZ(), hit ? 26 : 8, hit ? 0.25 : 0.12, 0.1, hit ? 0.25 : 0.12, hit ? 0.12 : 0.03);
		if (hit) {
			city.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 3, 0.15, 0.1, 0.15, 0.01);
		}
		city.playSound(null, getX(), getY(), getZ(), ArmiSuoni.PIATTELLO, SoundSource.NEUTRAL, hit ? 2.4f : 0.7f, hit ? 1 : 0.8f);
		Piattelli.finito(city, this, hit);
		discard();
	}

	/** One of the members has hit it. */
	void disfa(ServerLevel city) {
		if (!isRemoved()) {
			rompe(city, true);
		}
	}

	@Override
	public void colpito(ServerPlayer by, Arma a) {
		if (level() instanceof ServerLevel city && !isRemoved()) {
			rompe(city, by.getUUID().equals(di));
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput out) {
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double far) {
		return far < 110 * 110;
	}
}
