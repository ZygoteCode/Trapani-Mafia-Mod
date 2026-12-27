package it.trapanimafia.silvestro;

import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.SanSilvestro.Fase;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.events.processioni.Percorso;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.silvestro.Bilancio.Che;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.vehicles.SpazzatriceEntity;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.OpenGround.Where;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.SetUps.SetUp;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * The morning after (phase 31 [CB-34, CB-35]): the Corso, Via Fardella and the squares are full of paper; from half past six the sweeper goes along them and three people on foot, one with a blower and two with a broom, clean what is in the
 * corners; by ten one would say nothing had happened. Whoever picks something up saves them a stoop. Server thread, but for looking for the ways.
 */
final class Mattino implements DialogueOptions.Provider {
	private static final String T = "trapani_mafia.silvestro.mattino.";
	/** The three ways that are swept in Trapani, written as those of the processions are. */
	static final Map<String, List<String>> VIE = Map.of("corso", List.of("@-842,84", "Corso Vittorio Emanuele", "@-350,230"), "garibaldi", List.of("@138,-85", "Via Giuseppe Garibaldi", "@-250,70"),
			"fardella", List.of("@344,-97", "Via Giovanbattista Fardella", "@1500,-130"));
	private static final Map<String, CompletableFuture<Percorso>> STRADE = new HashMap<>();
	/** What lies where, and what has been picked up. */
	private static final Map<Long, Resto> TUTTI = new HashMap<>();
	private static final Set<String> VIA = new HashSet<>();
	private static long anno = Long.MIN_VALUE;

	/** Three of them, and what they are busy with. */
	private static final class Squadra {
		private Resto su;
		private long da;
	}

	private static final Map<Integer, Squadra> SQUADRE = new HashMap<>();
	private static final Map<String, SpazzatriceEntity> MEZZI = new HashMap<>();

	private Mattino() {
	}

	static void clear() {
		STRADE.clear();
		TUTTI.clear();
		VIA.clear();
		SQUADRE.clear();
		MEZZI.clear();
		anno = Long.MIN_VALUE;
	}

	static void register() {
		DialogueOptions.register(new Mattino());
		SetUps.register(Mattino::intorno);
		Usi.on((p, level, pos, state) -> {
			Resto r = TUTTI.get(chiave(pos.getX(), pos.getZ()));
			if (r == null || !VIA.add(r.id())) {
				return false;
			}
			SetUps.toglie(r.id());
			int many = 2 + r.quale() % 2;
			Resti.raccoglie(p, many);
			Annali.cambia(p, d -> d.raccolto(many));
			Bilancio.segna(p.level().getServer(), Libretto.giorno(p), Che.RACCOLTO, many);
			return true;
		}, "resti_botti_1", "resti_botti_2", "resti_botti_3", "resti_botti_4");
	}

	private static long chiave(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	/** One of the ways, once it has been found; null before, and where the map has none. */
	static Percorso strada(String name) {
		CityRepository.Loaded l = CityRepository.get();
		if (l == null) {
			return null;
		}
		CompletableFuture<Percorso> f = STRADE.computeIfAbsent(name, k -> CompletableFuture.supplyAsync(() -> Percorso.lungo(l, VIE.get(k)), Util.backgroundExecutor()).exceptionally(e -> null));
		return f.isDone() ? f.join() : null;
	}

	private static boolean cercano() {
		return STRADE.size() < VIE.size() || STRADE.values().stream().anyMatch(f -> !f.isDone());
	}

	/** Whether there is anything to sweep on a day. Pure. */
	static boolean giorno(long day) {
		return SanSilvestro.di(day) == Fase.PRIMO;
	}

	/** What lies along a way. */
	static List<Resto> lungo(CityRepository.Loaded l, String name, Percorso way, int many, long year) {
		List<Resto> out = new ArrayList<>();
		for (int k = 0; k < many; k++) {
			double at = way.length() * (k + 0.5) / many;
			Resto one = null;
			for (double off = 2.6; one == null && off < 14; off += 2.4) { // from the middle of a lane to the pavement of an avenue
				double[] q = way.point(at, k % 2 == 0 ? off : -off);
				one = Resto.vicino(l.data(), l.index(), SetUps.FAR + "resti/" + name + "/" + k, q[0], q[1], 2.2, year * 31 + k * 7_919L + name.hashCode(), (k + 0.5) / many, Where.PEOPLE);
			}
			if (one != null) {
				out.add(one);
			}
		}
		return out;
	}

	static List<SetUp> intorno(long day, int x0, int z0, int side) {
		if (!giorno(day)) {
			return List.of();
		}
		if (anno != Diario.anno(day)) {
			anno = Diario.anno(day);
			TUTTI.clear();
			VIA.clear();
		}
		List<Resto> all = new ArrayList<>();
		int lit = Bilancio.noto(day).accesi();
		boolean quiet = Esposti.tranquilla();
		CityRepository.Loaded trapani = CityRepository.get();
		if (trapani != null && trapani.data().inRegion(x0 + side / 2, z0 + side / 2)) {
			for (String name : VIE.keySet()) {
				Percorso way = strada(name);
				if (way != null) {
					all.addAll(lungo(trapani, name, way, Resto.quanti(way.length(), Ordinanza.regola("trapani", day), quiet, lit), anno));
				}
			}
			if (cercano()) {
				return null; // asked again in a moment
			}
			int[] sea = Marina.dove();
			if (sea != null) {
				all.addAll(Resto.intorno(trapani.data(), trapani.index(), "marina", sea[0], sea[1] - 14, 30, Resto.quanti(420, Ordinanza.Regola.NESSUNA, quiet, lit), anno * 13, Where.ANYWHERE));
			}
		}
		for (Piazza p : Piazza.TUTTE) {
			int[] middle = p.scelta() != null ? p.scelta() : it.trapanimafia.provincia.Piazze.centro(p.comune());
			if (middle[0] < x0 - 700 || middle[0] >= x0 + side + 700 || middle[1] < z0 - 700 || middle[1] >= z0 + side + 700) {
				continue;
			}
			int[] at = Palchi.luogo(p);
			CityRepository.Loaded l = at == null ? null : CityRepository.ready(at[0], at[1]);
			if (l == null) {
				return null;
			}
			all.addAll(Resto.intorno(l.data(), l.index(), p.comune(), at[0], at[1], 24, Resto.quanti(260, Ordinanza.regola(p.comune(), day), quiet, lit), anno * 17 + p.comune().hashCode(), Where.PEOPLE));
		}
		List<SetUp> out = new ArrayList<>();
		for (Resto r : all) {
			if (r.x() >= x0 && r.x() < x0 + side && r.z() >= z0 && r.z() < z0 + side && !VIA.contains(r.id())) {
				TUTTI.put(chiave(r.x(), r.z()), r);
				out.add(r.pezzo());
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ who sweeps

	/** How far along a way the sweeper is at an hour, from 0 to 1; less than nothing before it starts. Pure. */
	static double passa(double hour) {
		return hour < Resto.SPAZZANO ? -1 : (hour - Resto.SPAZZANO) / (Resto.PULITO - Resto.SPAZZANO);
	}

	/** Every tick: the green sweeper, where somebody sees it. */
	static void passo(ServerLevel city, long day, double hour) {
		double k = giorno(day) ? passa(hour) : -1;
		if (k < 0 || k > 1) {
			if (!MEZZI.isEmpty()) {
				MEZZI.values().forEach(SpazzatriceEntity::discard);
				MEZZI.clear();
			}
			return;
		}
		for (String name : VIE.keySet()) {
			Percorso way = strada(name);
			if (way == null) {
				continue;
			}
			double[] at = way.point(way.length() * k, 0);
			SpazzatriceEntity e = MEZZI.get(name);
			boolean seen = city.players().stream().anyMatch(p -> Math.hypot(p.getX() - at[0], p.getZ() - at[1]) < 96) && city.getChunkSource().getChunkNow((int) Math.floor(at[0]) >> 4, (int) Math.floor(at[1]) >> 4) != null;
			if (!seen) {
				if (e != null) {
					e.discard();
					MEZZI.remove(name);
				}
				continue;
			}
			double y = CityTerrain.streetStandY(at[0], at[1]);
			float yaw = way.yaw(way.length() * k);
			if (e == null || e.isRemoved()) {
				e = VehiclesFeature.SPAZZATRICE.create(city, EntitySpawnReason.EVENT);
				if (e == null) {
					continue;
				}
				e.keep(at[0], y, at[1], yaw);
				city.addFreshEntity(e);
				e.open(true);
				MEZZI.put(name, e);
			}
			e.keep(at[0], y, at[1], yaw);
			if (city.getGameTime() % 10 == 0) {
				city.sendParticles(ParticleTypes.SPLASH, at[0], y + 0.1, at[1], 6, 0.6, 0.02, 0.6, 0.05);
			}
			if (city.getGameTime() % 30 == 0) {
				city.playSound(null, e.blockPosition(), SoundEvents.BRUSH_GENERIC, SoundSource.NEUTRAL, 0.8f, 0.7f);
			}
		}
	}

	/** Every second: those on foot. */
	static void tick(ServerLevel city, long day, double hour) {
		if (!giorno(day) || hour < Resto.SPAZZANO || hour >= Resto.PULITO) {
			for (int id : SQUADRE.keySet()) {
				for (int k = 0; k < 3; k++) {
					Custodi.lascia("scopa/" + id + "-" + k);
				}
			}
			SQUADRE.clear();
			return;
		}
		long now = city.getGameTime();
		List<ServerPlayer> done = new ArrayList<>();
		for (ServerPlayer p : city.players()) {
			if (done.stream().anyMatch(q -> q.distanceToSqr(p) < 50 * 50)) {
				continue; // one team for those who are together
			}
			done.add(p);
			Squadra s = SQUADRE.computeIfAbsent(p.getId(), k -> new Squadra());
			if (s.su == null || !SetUps.up(s.su.id()) || Math.hypot(s.su.x() - p.getX(), s.su.z() - p.getZ()) > 44) {
				double sx = s.su == null ? p.getX() : s.su.x(), sz = s.su == null ? p.getZ() : s.su.z();
				s.su = TUTTI.values().stream().filter(r -> Math.hypot(r.x() - p.getX(), r.z() - p.getZ()) < 38 && SetUps.up(r.id())).min(java.util.Comparator.comparingDouble(r -> Math.hypot(r.x() - sx, r.z() - sz))).orElse(null);
				s.da = now;
			}
			if (s.su == null) {
				continue;
			}
			squadra(city, p.getId(), s, now);
		}
	}

	private static void squadra(ServerLevel city, int id, Squadra s, long now) {
		int[][] about = {{1, 0}, {-1, 0}, {0, 2}};
		boolean there = false;
		for (int k = 0; k < 3; k++) {
			int x = s.su.x() + about[k][0], z = s.su.z() + about[k][1];
			CittadinoEntity e = Custodi.tiene(city, "scopa/" + id + "-" + k, 14_000, r -> Custodi.ADULTI.test(r) && r.identity().age() < 62, x, CityTerrain.standY(x, z), z, it.trapanimafia.armi.Largo.verso(s.su.x() - x, s.su.z() - z), Abito.PORTUALE, null,
					k == 2 ? Accessorio.SOFFIATORE : Accessorio.SCOPA, k == 2 ? null : Gesto.SPAZZA);
			there |= e != null && e.distanceToSqr(x + 0.5, e.getY(), z + 0.5) < 3;
		}
		if (!there) {
			s.da = Math.max(s.da, now - 40); // they are still on their way
			if (now - s.da < 400) {
				return;
			}
		}
		BlockPos at = new BlockPos(s.su.x(), CityTerrain.standY(s.su.x(), s.su.z()), s.su.z());
		if (now % 40 < 20) {
			city.playSound(null, at, SilvestroSuoni.SOFFIATORE, SoundSource.NEUTRAL, 0.7f, 1);
			city.sendParticles(ParticleTypes.CLOUD, at.getX() + 0.5, at.getY() + 0.15, at.getZ() + 0.5, 3, 0.4, 0.03, 0.4, 0.02);
		}
		if (now - s.da > 130) { // into the sack, and on
			VIA.add(s.su.id());
			SetUps.toglie(s.su.id());
			for (BottoEntity b : Posa.finiti()) { // and what whoever plays has left there
				if (b.distanceToSqr(at.getX(), at.getY(), at.getZ()) < 12 * 12) {
					b.discard();
				}
			}
			s.da = now;
		}
	}

	// ------------------------------------------------------------------ somebody gives them a hand

	/** Takes from somebody what they have picked up. @return how many pieces */
	static int consegna(ServerPlayer p) {
		int many = 0;
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			if (p.getInventory().getItem(k).is(SilvestroFeature.RESTI)) {
				many += p.getInventory().getItem(k).getCount();
				p.getInventory().setItem(k, ItemStack.EMPTY);
			}
		}
		return many;
	}

	static boolean porta(ServerPlayer p) {
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			if (p.getInventory().getItem(k).is(SilvestroFeature.RESTI)) {
				return true;
			}
		}
		return false;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (Custodi.ruolo(r.id()).equals("scopa")) {
			if (porta(p)) {
				out.add(new DialogueOptions.Option("scopa/tenga", Component.translatable(T + "tenga"), 0));
			}
			out.add(new DialogueOptions.Option("scopa/quanto", Component.translatable(T + "quanto"), 1));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("scopa/") || !Custodi.ruolo(r.id()).equals("scopa")) {
			return null;
		}
		if (id.equals("scopa/tenga") && consegna(p) > 0) {
			r.relation(p.getUUID()).changeAffinity(5);
			it.trapanimafia.residents.ResidentsFeature.markDirty();
			npc.gesture(Gesto.SALUTA);
			return new DialogueOptions.Reply(Spoken.key(T + "tenga.grazie"), true);
		}
		return DialogueOptions.Reply.of(Spoken.key(T + "quanto." + Math.floorMod(r.id().getLeastSignificantBits(), 3L)));
	}
}
