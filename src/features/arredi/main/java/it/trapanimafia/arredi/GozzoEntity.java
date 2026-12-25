package it.trapanimafia.arredi;

import it.trapanimafia.core.CityCalendar;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * A gozzo of Trapani (E-57): the fishermen's boat pointed at both ends, five metres of painted planks, rowed. It goes like
 * every boat of the game, only heavier; each colour is a kind of its own, as the woods are for the others.
 * <p>
 * The one the shipwright has made for somebody (phase 25 [IT-46]) also has a name on its bow, a sign, and the hand of who has helped him: the better it was made the better it goes; every year it wants its pitch.
 */
public final class GozzoEntity extends Boat {
	/** The colours of the hull, in the order of {@link ArrediFeature#GOZZI}; a texture each (tools/gen_arredi_textures.py). */
	public static final String[] COLOURS = Gozzo.COLORI;
	/** The push of the oars of the game, a tick. */
	private static final double REMI = 0.04;
	/** Whether a boat made for somebody is still the one its owner has: one that was given up for lost and made again goes away. */
	public static volatile Predicate<GozzoEntity> vero = b -> true;

	private static final EntityDataAccessor<Integer> SEGNO = SynchedEntityData.defineId(GozzoEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> MANO = SynchedEntityData.defineId(GozzoEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> ACQUA = SynchedEntityData.defineId(GozzoEntity.class, EntityDataSerializers.BOOLEAN);

	/** Whose it is and which one («» for the others); the day of the last pitch. */
	private String serie = "";
	private long pece = -1;

	GozzoEntity(EntityType<? extends Boat> type, Level level, Supplier<Item> item) {
		super(type, level, item);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SEGNO, 0);
		builder.define(MANO, 0);
		builder.define(ACQUA, false);
	}

	@Override
	protected double rideHeight(EntityDimensions dimensions) {
		return 0.42; // on the thwarts, not on the bottom
	}

	@Override
	protected int getMaxPassengers() {
		return 3;
	}

	@Override
	public boolean hasEnoughSpaceFor(Entity entity) {
		return entity.getBbWidth() < getBbWidth();
	}

	/** It is the one of somebody. */
	public void suMisura(String series, int sign, int hand, long pitch) {
		serie = series;
		pece = pitch;
		entityData.set(SEGNO, Math.floorMod(sign, Gozzo.SEGNI));
		entityData.set(MANO, Math.clamp(hand, 0, Gozzo.MASSIMA));
	}

	public String serie() {
		return serie;
	}

	public int segno() {
		return entityData.get(SEGNO);
	}

	/** Whether it takes in water: the pitch is to be done again. */
	public boolean faAcqua() {
		return entityData.get(ACQUA);
	}

	public void impeciato(long day) {
		pece = day;
		entityData.set(ACQUA, false);
	}

	/** Its paint, as a place in {@link #COLOURS}. */
	public int colore() {
		return Math.max(0, ArrediFeature.GOZZI.indexOf(getType()));
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel city && !serie.isEmpty() && tickCount % 100 == 20) {
			if (!vero.test(this)) {
				discard();
				return;
			}
			entityData.set(ACQUA, CityCalendar.day(city.getServer().overworld().getOverworldClockTime()) - pece > Gozzo.PECE);
		}
		// who rows moves it, and only there: both oars in the water are the boat going ahead
		double more = REMI * Gozzo.spinta(entityData.get(MANO), entityData.get(ACQUA));
		if (more != 0 && isLocalInstanceAuthoritative() && level().isClientSide() && isVehicle() && getPaddleState(PADDLE_LEFT) && getPaddleState(PADDLE_RIGHT)) {
			double yaw = Math.toRadians(getYRot());
			setDeltaMovement(getDeltaMovement().add(-Math.sin(yaw) * more, 0, Math.cos(yaw) * more));
		}
	}

	/** Taken out of the water it is still the same one: its name, its sign, who has made it. */
	@Override
	public void destroy(ServerLevel level, Item item) {
		if (serie.isEmpty()) {
			super.destroy(level, item);
			return;
		}
		kill(level);
		if (level.getGameRules().get(GameRules.ENTITY_DROPS)) {
			ItemStack stack = new ItemStack(item);
			CompoundTag tag = new CompoundTag();
			tag.putString("serie", serie);
			tag.putInt("segno", segno());
			tag.putInt("mano", entityData.get(MANO));
			tag.putLong("pece", pece);
			stack.set(DataComponents.ENTITY_DATA, TypedEntityData.of(getType(), tag));
			stack.set(DataComponents.CUSTOM_NAME, getCustomName());
			spawnAtLocation(level, stack);
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		if (!serie.isEmpty()) {
			output.putString("serie", serie);
			output.putInt("segno", segno());
			output.putInt("mano", entityData.get(MANO));
			output.putLong("pece", pece);
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		String series = input.getStringOr("serie", "");
		if (!series.isEmpty()) {
			suMisura(series, input.getIntOr("segno", 0), input.getIntOr("mano", 0), input.getLongOr("pece", -1));
		}
	}
}
