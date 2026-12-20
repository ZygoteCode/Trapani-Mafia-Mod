package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The ZTL of the old town in the game (phase 19 [UL-26]): at each of its gates near a player the gate with its sign and camera stands at the kerb, put
 * there once; who drives into the zone in its hours without a permit hears the beep of the gate and gets the ticket at home (Verbali), once a day; the
 * tickets are paid at the post office, the clerk at the counter.
 */
final class VarchiZtl implements DialogueOptions.Provider {
	static final Codec<List<Long>> PLACED = Codec.LONG.listOf();
	static final int NEAR = 48;

	private static List<int[]> gates;
	private static Object gatesOf;
	private static final Map<UUID, Long> TICKETED = new HashMap<>();

	private VarchiZtl() {
	}

	static void register() {
		DialogueOptions.register(new VarchiZtl());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() != it.trapanimafia.world.TrapaniWorld.LEVEL) {
				return;
			}
			if (level.getGameTime() % 40 == 29) {
				enforce(level);
			}
			if (level.getGameTime() % 200 == 59) {
				place(level);
			}
		});
	}

	private static synchronized List<int[]> gates() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return List.of();
		}
		if (gatesOf != city.data()) {
			gatesOf = city.data();
			gates = ZTL.gates(city.data());
		}
		return gates;
	}

	/** The gates near the players, put at the kerb once. */
	private static void place(ServerLevel city) {
		List<Long> placed = new ArrayList<>(city.getServer().overworld().getAttachedOrElse(CivicFeature.ZTL_VARCHI, List.of()));
		Block block = ArrediInterni.all().get("varco_ztl");
		if (!(block instanceof MultiArredoBlock gate)) {
			return;
		}
		CityRepository.Loaded data = CityRepository.get();
		boolean changed = false;
		for (int[] g : gates()) {
			long key = (long) g[0] << 32 | (g[1] & 0xFFFFFFFFL);
			if (placed.contains(key) || city.getChunkSource().getChunkNow(g[0] >> 4, g[1] >> 4) == null
					|| city.getNearestPlayer(g[0], CityTerrain.standY(g[0], g[1]), g[1], NEAR, false) == null) {
				continue;
			}
			placed.add(key);
			changed = true;
			BlockPos at = kerb(city, data, g[0], g[1]);
			if (at != null) {
				CityLocator.StreetHit hit = CityLocator.nearestStreet(data, at.getX() + 0.5, at.getZ() + 0.5, 8);
				Direction facing = hit == null ? Direction.NORTH : Direction.getApproximateNearest(hit.x() - at.getX(), 0, hit.z() - at.getZ());
				gate.placeWhole(city, at, facing.getAxis().isHorizontal() ? facing : Direction.NORTH, Block.UPDATE_ALL);
			}
		}
		if (changed) {
			city.getServer().overworld().setAttached(CivicFeature.ZTL_VARCHI, List.copyOf(placed));
		}
	}

	/** A free cell at the kerb by a point of the streets: three to five blocks from the middle of the street, on firm ground, under the sky. */
	private static BlockPos kerb(ServerLevel city, CityRepository.Loaded data, int x, int z) {
		for (int r = 2; r <= 8; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					CityLocator.StreetHit hit = CityLocator.nearestStreet(data, x + dx + 0.5, z + dz + 0.5, 8);
					if (hit == null || hit.distance() < 3.2 || hit.distance() > 5.5) {
						continue;
					}
					BlockPos cell = new BlockPos(x + dx, CityTerrain.standY(x + dx, z + dz) + 1, z + dz);
					if (city.getBlockState(cell).isAir() && city.getBlockState(cell.above()).isAir() && city.canSeeSky(cell)
							&& city.getBlockState(cell.below()).isFaceSturdy(city, cell.below(), Direction.UP)) {
						return cell;
					}
				}
			}
		}
		return null;
	}

	/** Who drives into the zone in its hours without a permit: the beep and the ticket, once a day. */
	private static void enforce(ServerLevel city) {
		CityRepository.Loaded data = CityRepository.get();
		if (data == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (!ZTL.active(day, hour)) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			if (!(p.getVehicle() instanceof VehicleEntity v) || v.getControllingPassenger() != p || TICKETED.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
				continue;
			}
			CityLocator.StreetHit hit = CityLocator.nearestStreet(data, p.getX(), p.getZ(), 5);
			if (hit == null || !ZTL.inside(hit.road().flags(), hit.name())) {
				continue;
			}
			Resident mother = Acqua.mother(p);
			boolean resident = mother != null && insideAt(data, mother.home().doorX(), mother.home().doorZ());
			if (ZTL.allowed(v.kind().name(), resident, hour)) {
				continue;
			}
			TICKETED.put(p.getUUID(), day);
			city.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.NEUTRAL, 0.8f, 1.6f);
			p.sendOverlayMessage(Component.translatable("trapani_mafia.ztl.varco").withStyle(ChatFormatting.RED));
			Verbali.issue(p, "ztl", hit.name() == null ? "" : hit.name(), ZTL.FINE);
		}
	}

	/** Whether a door is in the zone: the street in front of it. */
	private static boolean insideAt(CityRepository.Loaded data, int x, int z) {
		CityLocator.StreetHit hit = CityLocator.nearestStreet(data, x, z, 12);
		return hit != null && ZTL.inside(hit.road().flags(), hit.name());
	}

	// ------------------------------------------------------------------ the post office

	private static boolean counter(Resident r) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || r.work() == null || r.work().poiRef() == 0) {
			return false;
		}
		for (Poi p : city.data().pois()) {
			if (p.osmRef() == r.work().poiRef()) {
				return p.kind() == PoiKind.POST_OFFICE;
			}
		}
		return false;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		int open = Verbali.of((ServerLevel) p.level(), p.getUUID()).size();
		if (open > 0 && counter(r)) {
			out.add(new DialogueOptions.Option("verbali_paga", Component.translatable("trapani_mafia.verbali.paga", open), 45));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"verbali_paga".equals(id)) {
			return null;
		}
		int paid = Verbali.pay(p);
		String key = paid > 0 ? "trapani_mafia.verbali.risposta" : "trapani_mafia.verbali.risposta_soldi";
		String ital = it.trapanimafia.core.ModLang.text("it_it", key), eng = it.trapanimafia.core.ModLang.text("en_us", key),
				sic = it.trapanimafia.core.ModLang.text("scn_it", key);
		String main = switch (it.trapanimafia.core.TrapaniConfig.get().dialogue.language) {
			case "it" -> ital;
			case "en" -> eng;
			default -> sic;
		};
		return DialogueOptions.Reply.of(new Spoken(main, ital, eng, "comune"));
	}
}
