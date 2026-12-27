package it.trapanimafia.silvestro;

import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Children with a sparkler (phase 31 [CB-20]): from half past eight to ten, in the squares and on the Corso, always with their own mother or father a step away; when the grown-up is not there, there is no light and there are no children. Six
 * years old at least. Server thread.
 */
final class Bambini implements DialogueOptions.Provider {
	static final double DALLE = 20.5, ALLE = 22.2;
	private static final int ETA = 6, FINO = 11;
	/** In Trapani: the Corso, Via Garibaldi, by the gardens of the Villa; in the towns, by their square. */
	static final int[][] TRAPANI = {{-535, 198}, {-113, 11}, {300, -62}};
	/** The family of each place, this year: the grown-up first. */
	private static final Map<String, List<UUID>> FAMIGLIE = new HashMap<>();
	private static final Map<String, Long> DETTO = new HashMap<>();

	static void clear() {
		FAMIGLIE.clear();
		DETTO.clear();
	}

	static void register() {
		DialogueOptions.register(new Bambini());
	}

	/** Whether children are about with their lights. Pure. */
	static boolean ora(long day, double hour) {
		return SanSilvestro.vigilia(day) && hour >= DALLE && hour < ALLE;
	}

	static void tick(ServerLevel city, long day, double hour) {
		if (!ora(day, hour)) {
			FAMIGLIE.clear();
			return;
		}
		for (int k = 0; k < TRAPANI.length; k++) {
			posto(city, "corso" + k, TRAPANI[k][0], TRAPANI[k][1], day);
		}
		for (Piazza p : Piazza.TUTTE) {
			int[] at = Palchi.luogo(p);
			if (at != null) {
				posto(city, p.comune(), at[0] + 14, at[1] + 10, day);
			}
		}
	}

	private static void posto(ServerLevel city, String name, int x, int z, long day) {
		if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - x, p.getZ() - z) < 60)) {
			return;
		}
		List<UUID> family = FAMIGLIE.computeIfAbsent(name, k -> famiglia(x, z, day));
		if (family.isEmpty()) {
			return;
		}
		List<int[]> room = it.trapanimafia.armi.Largo.di(x, z, family.size(), 18, it.trapanimafia.armi.Largo.mondo(city));
		if (room.size() < family.size()) {
			return;
		}
		int[] first = room.getFirst();
		Resident parent = chi(family.getFirst());
		CittadinoEntity adult = parent == null ? null : Custodi.tieni(city, "stelline/" + name + 0, parent, first[0], first[1], first[2], first[3], null, null, null, null);
		if (adult == null) {
			return; // nobody grown up: no lights
		}
		for (int k = 1; k < family.size(); k++) {
			int[] q = room.get(k);
			Resident child = chi(family.get(k));
			if (child != null && Math.hypot(q[0] - first[0], q[2] - first[2]) <= 4.5) {
				Custodi.tieni(city, "stelline/" + name + k, child, q[0], q[1], q[2], q[3], null, null, Accessorio.STELLINA, Gesto.CERCHIO_LUCE);
			}
		}
		long now = city.getGameTime();
		if (now - DETTO.getOrDefault(name, -9_999L) > 260) {
			DETTO.put(name, now);
			Mezzanotte.dice(adult, "genitori." + (int) Math.floorMod(now / 260 + name.hashCode(), 5L));
			adult.gesture(Gesto.INDICA);
		}
	}

	private static Resident chi(UUID id) {
		Resident r = Paesani.get(id);
		Census all = ResidentsFeature.census();
		return r != null ? r : all == null ? null : all.get(id);
	}

	/** Somebody who lives about, with one, two or three children of the right age: the grown-up first. */
	private static List<UUID> famiglia(int x, int z, long day) {
		List<Resident> parents = Paesani.neighbours(x, z, 900, r -> r.identity().age() >= 24 && !r.profession().lawEnforcement() && r.faction.isEmpty() && !figli(r).isEmpty(), 60);
		return parents.stream().min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ Diario.anno(day) * 31 ^ x))).map(r -> {
			List<UUID> out = new ArrayList<>();
			out.add(r.id());
			figli(r).stream().limit(3).forEach(c -> out.add(c.id()));
			return List.copyOf(out);
		}).orElse(List.of());
	}

	private static List<Resident> figli(Resident r) {
		return r.family().children().stream().map(Bambini::chi).filter(c -> c != null && c.alive && c.identity().age() >= ETA && c.identity().age() <= FINO).toList();
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String key = Custodi.chiave(r.id());
		if (key != null && key.startsWith("stelline/")) {
			out.add(new DialogueOptions.Option("stelline_ciao", Component.translatable("trapani_mafia.silvestro.bambini.dico"), 0));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String key = id.equals("stelline_ciao") ? Custodi.chiave(r.id()) : null;
		if (key == null || !key.startsWith("stelline/")) {
			return null;
		}
		boolean child = r.identity().age() <= FINO;
		return new DialogueOptions.Reply(Spoken.key("trapani_mafia.silvestro.bambini." + (child ? "piccolo." : "grande.") + (int) Math.floorMod(r.id().getLeastSignificantBits(), 3L)), true);
	}
}
