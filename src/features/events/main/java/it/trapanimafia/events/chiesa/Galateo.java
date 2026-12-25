package it.trapanimafia.events.chiesa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.guide.Messe;
import it.trapanimafia.world.guide.Messe.Comunita;
import it.trapanimafia.world.guide.Orari;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manners in church, and the great doors that are open only at their hours (phase 23 [CC-2]). Out of the hours the door stays shut for who is outside and opens for who is inside; the sexton of the day
 * has the key. Inside one walks slowly, the telephone does not ring and nobody lifts a hand on anybody. The hours are in {@link Messe#portone}. Server thread.
 */
public final class Galateo {
	private static final AttributeModifier PIANO = new AttributeModifier(TrapaniIds.id("in_chiesa"), -0.28, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	/** The church each building is, by the number of the building on the map; nobody's where it is none. */
	private static final Map<Long, Chiesa> EDIFICI = new ConcurrentHashMap<>();
	private static final Chiesa NESSUNA = new Chiesa(0, Comunita.NESSUNA, "", 0, 0, new int[] {0, 0}, 0);
	private static final Set<UUID> DENTRO = new HashSet<>();

	private Galateo() {
	}

	public static void register() {
		PhoneService.SILENZIO = p -> DENTRO.contains(p.getUUID());
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			EDIFICI.clear();
			DENTRO.clear();
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || level.dimension() != TrapaniWorld.LEVEL || !(level.getBlockState(hit.getBlockPos()).getBlock() instanceof DoorBlock)) {
				return InteractionResult.PASS;
			}
			return bussa(p, p.level(), hit.getBlockPos()) ? InteractionResult.FAIL : InteractionResult.PASS;
		});
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (!(player instanceof ServerPlayer p) || !DENTRO.contains(p.getUUID())) {
				return InteractionResult.PASS;
			}
			p.sendOverlayMessage(Component.translatable(PaginaParrocchia.K + "galateo.mani").withStyle(ChatFormatting.GRAY));
			return InteractionResult.FAIL;
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 10 == 3) {
				for (ServerPlayer p : level.players()) {
					passi(p, level);
					if (level.getGameTime() % 40 == 3) {
						portoni(level, p);
					}
				}
			}
		});
	}

	/** The church that stands on a column, or null. */
	public static Chiesa qui(int x, int z) {
		CityRepository.Loaded data = CityRepository.ready(x, z);
		if (data == null) {
			return null;
		}
		for (int b : data.index().buildings(x, z, x, z)) {
			var building = data.data().buildings().get(b);
			if (!building.shape().containsBlock(x, z)) {
				continue;
			}
			Chiesa c = EDIFICI.computeIfAbsent(building.osmRef(), ref -> chiesa(data, b));
			return c.comunita() == Comunita.NESSUNA ? null : c; // a museum in a church has hours of its own
		}
		return null;
	}

	private static Chiesa chiesa(CityRepository.Loaded data, int b) {
		var shape = data.data().buildings().get(b).shape();
		Chiesa best = NESSUNA;
		for (int k : data.index().pois(Math.floorDiv(shape.minX, 10) - 2, Math.floorDiv(shape.minZ, 10) - 2, Math.floorDiv(shape.maxX, 10) + 2, Math.floorDiv(shape.maxZ, 10) + 2)) {
			Poi p = data.data().pois().get(k);
			if (p.kind() == PoiKind.PLACE_OF_WORSHIP && p.building() == b) {
				Chiesa c = Parrocchie.di(data, p);
				best = best == NESSUNA || best.comunita() == Comunita.NESSUNA ? c : best; // a chapel inside is of the church
			}
		}
		return best;
	}

	/** Somebody at a door. @return whether it stays shut */
	private static boolean bussa(ServerPlayer p, ServerLevel city, BlockPos at) {
		Chiesa c = qui(at.getX(), at.getZ());
		if (c == null || qui(p.getBlockX(), p.getBlockZ()) == c && !sulla_porta(p, at)) {
			return false; // who is inside goes out when they like
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Sacrestia mine = Canonica.turno(p, day);
		if (Messe.aperta(c.comunita(), c.ref(), day, hour) || mine != null && mine.parrocchia() == c.ref() || p.isCreative()) {
			return false;
		}
		double again = Messe.riapre(c.comunita(), c.ref(), day, hour), mass = Messe.prossima(c.comunita(), c.ref(), day, hour);
		city.playSound(null, at, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 0.6f, 0.7f);
		p.sendOverlayMessage((again < 24 ? Component.translatable(PaginaParrocchia.K + (mass > 0 ? "galateo.chiusa_messa" : "galateo.chiusa"), Orari.clock(again), Orari.clock(Math.max(0, mass)))
				: Component.translatable(PaginaParrocchia.K + "galateo.chiusa_domani", Orari.clock(again % 24))).withStyle(ChatFormatting.GRAY));
		return true;
	}

	/** Whether one stands in the very doorway: that is not inside yet. */
	private static boolean sulla_porta(ServerPlayer p, BlockPos door) {
		return p.getBlockX() == door.getX() && p.getBlockZ() == door.getZ();
	}

	/** The way one walks: slowly while inside, as ever outside. */
	private static void passi(ServerPlayer p, ServerLevel city) {
		Chiesa c = p.isSpectator() || p.isPassenger() ? null : qui(p.getBlockX(), p.getBlockZ());
		boolean in = c != null && !city.canSeeSky(p.blockPosition().above());
		AttributeInstance pace = p.getAttribute(Attributes.MOVEMENT_SPEED);
		if (!in) {
			if (DENTRO.remove(p.getUUID()) && pace != null) {
				pace.removeModifier(PIANO.id());
			}
			return;
		}
		if (DENTRO.add(p.getUUID())) {
			if (pace != null) {
				pace.addOrUpdateTransientModifier(PIANO);
			}
			p.connection.send(new ClientboundStopSoundPacket(null, SoundSource.MUSIC));
			p.sendOverlayMessage(Component.translatable(PaginaParrocchia.K + "galateo.entra").withStyle(ChatFormatting.GRAY));
		}
		if (p.isSprinting()) {
			p.setSprinting(false);
		}
	}

	/** The leaves of the churches about: shut behind the last one when it is late, open while people go to mass. */
	private static void portoni(ServerLevel city, ServerPlayer near) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Chiesa c : Parrocchie.vicine(near.getX(), near.getZ(), 48)) {
			boolean open = Messe.aperta(c.comunita(), c.ref(), day, hour), going = open && (Messe.inCorso(c.comunita(), c.ref(), day, hour + 0.4) >= 0 && Messe.inCorso(c.comunita(), c.ref(), day, hour) < 0);
			if (open && !going) {
				continue;
			}
			BlockPos door = porta(city, c);
			BlockState leaf = door == null ? null : city.getBlockState(door);
			if (leaf == null || leaf.getValue(DoorBlock.OPEN) == going || !going && city.players().stream().anyMatch(p -> p.distanceToSqr(door.getX() + 0.5, door.getY(), door.getZ() + 0.5) < 6)) {
				continue;
			}
			((DoorBlock) leaf.getBlock()).setOpen(null, city, leaf, door, going);
		}
	}

	/** The door of a church in the world, its lower half; null where it has none that opens. */
	private static BlockPos porta(ServerLevel city, Chiesa c) {
		CityRepository.Loaded data = CityRepository.ready(c.x(), c.z());
		if (data == null) {
			return null;
		}
		for (int b : data.index().buildings(c.x(), c.z(), c.x(), c.z())) {
			var building = data.data().buildings().get(b);
			var lot = building.shape().containsBlock(c.x(), c.z()) ? Houses.nearestDoor(building, c.x(), c.z()) : null;
			if (lot == null || !city.isLoaded(new BlockPos(lot.doorX(), 64, lot.doorZ()))) {
				continue;
			}
			int floor = it.trapanimafia.world.CityTerrain.lotY(data.data(), data.index(), b, building.lots().indexOf(lot));
			for (int y = floor; y <= floor + 3; y++) {
				BlockPos at = new BlockPos(lot.doorX(), y, lot.doorZ());
				if (city.getBlockState(at).getBlock() instanceof DoorBlock) {
					return at;
				}
			}
		}
		return null;
	}
}
