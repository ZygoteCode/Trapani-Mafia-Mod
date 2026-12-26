package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Lidi;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What the sea gives in summer (phase 27 [OS-30]): a jellyfish for who swims, the spines of an urchin for who goes barefoot over the rocks, and at every lido the lifeguard with the first-aid box, who has
 * seen all of it before. How likely each is, is a rule of the game. Server thread, but for the odds, that are pure.
 */
final class Spiaggia {
	/** How often one is looked at, in ticks. */
	static final int OGNI = 40;
	private static final Oggi PUNTO = new Oggi("spiaggia_punto");
	/** What a lifeguard can see to by themselves. */
	static final Set<String> SUO = Set.of("medusa", "riccio", "botta", "scottatura", "ferita", "colpo_di_calore", "debolezza");

	private Spiaggia() {
	}

	/** How likely a jellyfish is every time one is looked at: nobody swims in winter, the currents of August bring more. Pure. */
	static double medusa(int month, double hour) {
		double k = switch (month) {
			case 6, 9 -> 0.5;
			case 7 -> 1;
			case 8 -> 1.35;
			default -> 0;
		};
		return hour >= 7 && hour < 20 ? k / 230 : 0;
	}

	/** How likely an urchin is for who walks barefoot over the rocks under water. Pure. */
	static double riccio(int month) {
		return month >= 5 && month <= 10 ? 1 / 70.0 : 1 / 160.0;
	}

	static void tick(ServerLevel city) {
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		int month = Tempo.mese(day);
		for (ServerPlayer p : city.players()) {
			if (!p.isInWater() || p.isCreative() || p.isSpectator() || p.isPassenger() || PUNTO.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day || SaluteServer.di(p).cosa() != null && !SaluteServer.di(p).curato()) {
				continue;
			}
			CityRepository.Loaded data = CityRepository.ready(p.getBlockX(), p.getBlockZ());
			if (data == null || CityTerrain.land(data.data(), p.getBlockX(), p.getBlockZ())) {
				continue; // a fountain, a trough: not the sea
			}
			BlockState under = city.getBlockState(p.getBlockPosBelowThatAffectsMyMovement());
			boolean rocks = p.onGround() && under.is(BlockTags.MINEABLE_WITH_PICKAXE) && p.getItemBySlot(EquipmentSlot.FEET).isEmpty() && Math.abs(p.getDeltaMovement().x) + Math.abs(p.getDeltaMovement().z) > 0.01;
			String what = rocks && p.getRandom().nextDouble() < riccio(month) ? "riccio" : p.isSwimming() || !p.onGround() ? p.getRandom().nextDouble() < medusa(month, CityCalendar.hour(clock)) ? "medusa" : "" : "";
			if (!what.isEmpty()) {
				PUNTO.put(p.getUUID(), day);
				SaluteServer.ammala(p, what);
				p.sendSystemMessage(Component.translatable("trapani_mafia.casi.mare.tuo." + what).withStyle(ChatFormatting.YELLOW));
			}
		}
	}

	/** The lido somebody watches over now, or null. */
	static Lidi.Stretch bagnino(CittadinoEntity e, Resident r) {
		List<Lidi.Stretch> all = r.onDuty ? Lidi.note(e.getBlockX(), e.getBlockZ()) : null;
		return all == null ? null : all.stream().filter(s -> s.post != null && s.post.x() == r.targetX && s.post.z() == r.targetZ).findFirst().orElse(null);
	}

	/** The first-aid box beside every lifeguard, in the season. */
	static List<SetUps.SetUp> cassette(long day, int x0, int z0, int side) {
		if (!Lidi.bathing(day)) {
			return List.of();
		}
		List<Lidi.Stretch> all = Lidi.note(x0 + side / 2, z0 + side / 2);
		if (all == null) {
			return null; // the beaches are being worked out: asked again
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Lidi.Stretch s : all) {
			if (s.post == null || s.post.x() < x0 || s.post.x() >= x0 + side || s.post.z() < z0 || s.post.z() >= z0 + side) {
				continue;
			}
			int way = s.way + 2 & 3, right = s.way + 1 & 3, px = s.post.x() + new int[] {0, 1, 0, -1}[right] * 2, pz = s.post.z() + new int[] {-1, 0, 1, 0}[right] * 2;
			out.add(new SetUps.SetUp(SetUps.FAR + "casi/cassetta/" + s.x + "/" + s.z, px, pz, Lidi.OPENS, Lidi.CLOSES, () -> uno(px, pz, way), List.of(() -> uno(px, pz + 1, way), () -> uno(px + 1, pz, way), () -> uno(px, pz - 1, way), () -> uno(px - 1, pz, way))));
		}
		return out;
	}

	private static Map<net.minecraft.core.BlockPos, BlockState> uno(int x, int z, int way) {
		return new Pieces().add("cassetta_soccorso", x, CityTerrain.standY(x, z), z, way).blocks();
	}
}
