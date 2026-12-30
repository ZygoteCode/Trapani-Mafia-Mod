package it.trapanimafia.vehicles;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * The keys of a vehicle. The first use binds them to the player; every use calls the vehicle next to the player
 * (the previous one, if it is still loaded somewhere, is taken away first: one vehicle per pair of keys).
 */
public final class VehicleKeyItem extends Item {
	private final VehicleType kind;

	public VehicleKeyItem(Properties properties, VehicleType kind) {
		super(properties);
		this.kind = kind;
	}

	public VehicleType kind() {
		return kind;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer sp) {
			if (!sp.isShiftKeyDown() && risponde(sp, player.getItemInHand(hand))) {
				return InteractionResult.SUCCESS;
			}
			return summon(sp, player.getItemInHand(hand)) != null ? InteractionResult.SUCCESS : InteractionResult.FAIL;
		}
		return InteractionResult.SUCCESS;
	}

	/** From how near the vehicle answers its keys instead of coming, and from how near there is no need to. */
	private static final double BIP = 48, ACCANTO = 5;

	/** The vehicle is near: it blinks and beeps, and the player finds it. Crouching, it is called all the same. */
	private static boolean risponde(ServerPlayer p, ItemStack stack) {
		String id = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr("vehicle", "");
		try {
			if (id.isEmpty() || !(((ServerLevel) p.level()).getEntity(UUID.fromString(id)) instanceof VehicleEntity v) || !p.getUUID().equals(v.owner()) || v.distanceTo(p) > BIP || v.distanceTo(p) < ACCANTO) {
				return false;
			}
			v.bip();
			p.sendOverlayMessage(Component.translatable("trapani_mafia.vehicle.bip", Math.round(v.distanceTo(p))).withStyle(ChatFormatting.AQUA));
			return true;
		} catch (IllegalArgumentException ignored) {
			return false; // malformed id in an edited item
		}
	}

	/** Calls the vehicle of these keys three blocks in front of the player. @return the vehicle, or null */
	public static VehicleEntity summon(ServerPlayer p, ItemStack stack) {
		if (!(stack.getItem() instanceof VehicleKeyItem key) || !(p.level() instanceof ServerLevel level)) {
			return null;
		}
		CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		String ownerId = tag.getStringOr("owner", "");
		if (!ownerId.isEmpty() && !ownerId.equals(p.getUUID().toString())) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.vehicle.not_yours").withStyle(ChatFormatting.RED));
			return null;
		}
		BlockPos at = freeSpot(level, p);
		if (at == null) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.vehicle.no_space").withStyle(ChatFormatting.RED));
			return null;
		}
		if (Math.hypot(p.getX() + 38_750, p.getZ() - 4_350) < 5_500) { // the island without cars (phase 12 [AE 25])
			p.sendSystemMessage(Component.translatable("trapani_mafia.vehicle.marettimo").withStyle(ChatFormatting.AQUA));
			return null;
		}
		String old = tag.getStringOr("vehicle", "");
		Registro.Mezzo before = null;
		if (!old.isEmpty()) {
			try {
				UUID id = UUID.fromString(old);
				if (Rimozione.TOWED.containsKey(id)) { // the pound does not give it back to a pair of keys
					p.sendSystemMessage(Component.translatable("trapani_mafia.vehicle.in_depositeria", it.trapanimafia.economy.Money.format(Rimozione.FEE)).withStyle(ChatFormatting.GOLD));
					return null;
				}
				Entity e = level.getEntity(id);
				if (e instanceof VehicleEntity v) {
					Registro.osserva(v);
					before = Registro.mezzo(id);
					v.ejectPassengers();
					v.takeTriangle();
					v.discard();
				} else {
					before = Registro.mezzo(id);
				}
				Registro.togli(id, e != null || before != null && before.dove().equals(Registro.RIPOSTO));
			} catch (IllegalArgumentException ignored) {
				// malformed id in an edited item
			}
		}
		VehicleEntity v = VehiclesFeature.type(key.kind).create(level, EntitySpawnReason.EVENT);
		if (v == null) {
			return null;
		}
		int color = tag.contains("color") ? tag.getIntOr("color", 0) : p.getRandom().nextInt(VehicleType.COLORS);
		v.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot(), 0f);
		v.setYBodyRot(p.getYRot());
		v.setYHeadRot(p.getYRot());
		v.setColor(color);
		v.setOwner(p.getUUID());
		if (before != null) {
			v.eredita(before.litri(), before.stato());
		}
		if (!level.addFreshEntity(v)) {
			return null;
		}
		tag.putString("owner", p.getUUID().toString());
		tag.putInt("color", color);
		tag.putString("vehicle", v.getUUID().toString());
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		p.sendOverlayMessage(Component.translatable("trapani_mafia.vehicle.called", Component.translatable(key.kind.nameKey())).withStyle(ChatFormatting.AQUA));
		if (!Autoscuola.licensed(p, key.kind) && !AVVISATI.getOrDefault(p.getUUID() + "/" + key.kind, -1L).equals(day(level))) {
			AVVISATI.put(p.getUUID() + "/" + key.kind, day(level)); // once a day is enough for who knows it already
			// without the licence one may still drive, at one's risk: the checks fine heavily (phase 19 [UL-22])
			p.sendSystemMessage(Component.translatable("trapani_mafia.patente.avviso_chiavi", Component.translatable(key.kind.nameKey()), Autoscuola.NAME).withStyle(ChatFormatting.GOLD));
		}
		return v;
	}

	/** Who has been told today that they have no licence for a kind of vehicle. */
	private static final java.util.Map<String, Long> AVVISATI = new java.util.concurrent.ConcurrentHashMap<>();

	private static long day(ServerLevel level) {
		return it.trapanimafia.core.CityCalendar.day(level.getServer().overworld().getOverworldClockTime());
	}

	/** Three blocks ahead, else beside the player: a spot with room for the vehicle. */
	private static BlockPos freeSpot(ServerLevel level, ServerPlayer p) {
		Vec3 look = p.getLookAngle();
		Vec3 flat = new Vec3(look.x, 0, look.z);
		flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
		Vec3[] tries = {flat.scale(3), flat.scale(2), new Vec3(flat.z, 0, -flat.x).scale(2.5), new Vec3(-flat.z, 0, flat.x).scale(2.5)};
		for (Vec3 t : tries) {
			BlockPos base = BlockPos.containing(p.getX() + t.x, p.getY(), p.getZ() + t.z);
			for (int dy = 1; dy >= -3; dy--) {
				BlockPos pos = base.above(dy);
				if (roomAt(level, pos) && !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()) {
					return pos;
				}
			}
		}
		return null;
	}

	private static boolean roomAt(ServerLevel level, BlockPos pos) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				for (int dy = 0; dy <= 1; dy++) {
					BlockPos q = pos.offset(dx, dy, dz);
					if (!level.getBlockState(q).getCollisionShape(level, q).isEmpty()) {
						return false;
					}
				}
			}
		}
		return true;
	}
}
