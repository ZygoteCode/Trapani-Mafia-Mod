package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Allerte.Livello;
import it.trapanimafia.core.provincia.Allerte.Motivo;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.provincia.Allagamenti;
import it.trapanimafia.provincia.Allagamenti.Porta;
import it.trapanimafia.provincia.Allagamenti.Pozza;
import it.trapanimafia.provincia.Volontari;
import it.trapanimafia.provincia.pompieri.Posto;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.usi.quartiere.Banco;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Where the water comes (phase 28 [FA-33]): with an orange or a red alert a lorry of the regiment beside the street, four who pass the bags along, a pump with one of the volunteers; afterwards the mud, that whoever has two hands shovels away.
 * On the evening of the 5th of November, before the doors of the low streets of the city, some candles: in 1976 the water took people away, and here one only remembers it. Server thread.
 */
final class Pioggia implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.forze.pioggia.";
	private static final double VEDE = 70;
	/** The day of the cycle and the hours of the candles; how many heaps of mud a street is left with, and how many one shovels before one is thanked. */
	static final int RICORDO = 24, FANGO = 5, ABBASTANZA = 4;
	static final double SERA = 17, MATTINA = 14;
	private static final Oggi SIRENA = new Oggi("pioggia_sirena");
	private static final Map<String, UUID> CAMION = new HashMap<>();
	private static final Map<UUID, Integer> SPALATI = new HashMap<>();
	private static long giorno = Long.MIN_VALUE;

	private Pioggia() {
	}

	static void clear() {
		CAMION.clear();
		SPALATI.clear();
		giorno = Long.MIN_VALUE;
	}

	/** Whether it is bad enough for the regiment to come. */
	static boolean esercito(long day) {
		Allerte.Allerta a = Allerte.di(day);
		return a.motivo() == Motivo.PIOGGIA && a.almeno(Livello.ARANCIONE);
	}

	/** Where the pump stands: on the pavement, a few steps before the water, on the other side of the street from the heap of bags. */
	static int[] pompa(Pozza p, long day) {
		return p.cell(-(Allagamenti.fin(day) + 5), -(p.half() + 1.4));
	}

	/** Where who sees to the pump stands: beside it, on the dry side. */
	static int[] pompiere(Pozza p, long day) {
		return p.cell(-(Allagamenti.fin(day) + 7.4), -(p.half() + 1.2));
	}

	/** Where the k-th of who passes the bags is: from the heap towards the doors, two steps from one another; out in the street where the pavement is not wide enough. */
	static int[] catena(CityRepository.Loaded city, Pozza p, long day, int k) {
		for (double q : new double[] {p.half() + 1.2, p.half() + 0.3, p.half() - 0.8}) {
			int[] at = p.cell(Allagamenti.fin(day) + 4.6 - 1.9 * k, q);
			if (libero(city, at)) {
				return at;
			}
		}
		return p.cell(Allagamenti.fin(day) + 4.6 - 1.9 * k, 0);
	}

	/** Where the k-th heap of mud lies: in the street, that may bend; null where there is a house all across. */
	static int[] fango(CityRepository.Loaded city, Pozza p, long day, int k) {
		double along = (k - (FANGO - 1) / 2.0) * Allagamenti.fin(day) * 0.42, wide = Math.max(0, p.half() - 1.6), side = (CityHash.at(p.x() + k, p.z(), 0xFA) % 100 / 50.0 - 1) * wide;
		for (double q : new double[] {side, 0, wide, -wide}) {
			int[] at = p.cell(along, q);
			if (libero(city, at)) {
				return at;
			}
		}
		return null;
	}

	private static boolean libero(CityRepository.Loaded city, int[] at) {
		return CityLocator.buildingAt(city, at[0], at[1]) < 0;
	}

	/** What there is in a square of the province. */
	static List<SetUps.SetUp> cose(long day, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		if (!Sistema.EMERGENZE.acceso()) {
			return out;
		}
		double[] now = Allagamenti.ore(day), before = Allagamenti.ore(day - 1);
		boolean memory = CityCalendar.cycleDay(day) == RICORDO;
		if (now == null && before == null && !memory) {
			return out;
		}
		CityRepository.Loaded data = Allagamenti.attesa ? CityRepository.at(x0 + side / 2, z0 + side / 2) : CityRepository.ready(x0 + side / 2, z0 + side / 2);
		if (data == null) {
			return null;
		}
		if (now != null) {
			Pozza p = Allagamenti.oggi(x0 + side / 2.0, z0 + side / 2.0, day);
			if (p != null && esercito(day)) {
				int[] at = pompa(p, day);
				out.add(new SetUps.SetUp(SetUps.FAR + "pioggia/pompa/" + p.x() + "," + p.z(), at[0], at[1], Math.max(6, now[0] - 1), Math.min(24, now[1] + 1), () -> new Pieces().add("idrovora", at[0], CityTerrain.standY(at[0], at[1]), at[1], p.looks(1)).blocks()).vicino(3));
			}
			if (p != null) {
				fango(out, data, p, day, now[1], 24);
			}
		}
		if (before != null) {
			Pozza p = Allagamenti.oggi(x0 + side / 2.0, z0 + side / 2.0, day - 1);
			if (p != null) {
				fango(out, data, p, day - 1, 0, MATTINA);
			}
		}
		if (memory) {
			Pozza p = Allagamenti.basso(data, x0, z0);
			Comuni.Profilo c = p == null ? null : Comuni.at(p.x(), p.z());
			if (c != null && c.id().equals("trapani")) {
				List<Porta> doors = Allagamenti.porte(data, p, day);
				for (Porta d : doors.subList(0, Math.min(3, doors.size()))) {
					int dx = d.outX() - d.x(), dz = d.outZ() - d.z(), x = d.outX() - dz, z = d.outZ() + dx;
					out.add(new SetUps.SetUp(SetUps.FAR + "lumino/" + d.id(), x, z, SERA, 24, () -> new Pieces().add("lumino_votivo", x, CityTerrain.streetStandY(x, z), z, 0).blocks()).vicino(1));
				}
			}
		}
		return out;
	}

	private static void fango(List<SetUps.SetUp> out, CityRepository.Loaded city, Pozza p, long day, double from, double to) {
		for (int k = 0; k < FANGO && from < to; k++) {
			int[] at = fango(city, p, day, k);
			if (at == null) {
				continue;
			}
			out.add(SetUps.SetUp.loose(SetUps.FAR + "fango/" + p.x() + "," + p.z() + "/" + k, at[0], at[1], from, to, () -> new Pieces().add("fango_vvf", at[0] - 1, CityTerrain.streetStandY(at[0], at[1]), at[1] + 1, 0).blocks()));
		}
	}

	static void register() {
		DialogueOptions.register(new Pioggia());
		SetUps.register((SetUps.Around) Pioggia::cose);
		Usi.on(Pioggia::spala, "fango_vvf");
		Usi.on((p, city, pos, state) -> {
			if (CityCalendar.cycleDay(CityCalendar.day(city.getOverworldClockTime())) != RICORDO || SetUps.count(SetUps.FAR + "lumino/") == 0) {
				return false;
			}
			p.sendOverlayMessage(Component.translatable(K + "lumino"));
			return true;
		}, "lumino_votivo");
	}

	/** The streets with water near the players, now. */
	private static List<Pozza> vicine(ServerLevel city, long day) {
		Map<String, Pozza> out = new HashMap<>();
		for (ServerPlayer p : city.players()) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					Pozza a = Allagamenti.oggi(p.getX() + dx * 64, p.getZ() + dz * 64, day);
					if (a != null && Math.hypot(a.x() - p.getX(), a.z() - p.getZ()) < VEDE) {
						out.put(a.x() + "," + a.z(), a);
					}
				}
			}
		}
		return List.copyOf(out.values());
	}

	/** Every two seconds. */
	static void tick(ServerLevel city, long day, double hour) {
		if (day != giorno) {
			giorno = day;
			SPALATI.clear();
		}
		Set<String> now = new HashSet<>();
		if (esercito(day) && Allagamenti.lavorano(day, hour)) {
			for (Pozza p : vicine(city, day)) {
				String id = p.x() + "," + p.z();
				CityRepository.Loaded data = CityRepository.ready(p.x(), p.z());
				if (data == null) {
					continue;
				}
				now.add("pioggia/catena/" + id);
				now.add("pioggia/pompa/" + id);
				int[] first = catena(data, p, day, 0), pump = pompa(p, day);
				Volontari.tiene(city, "pioggia/catena/" + id, first[0], first[1], 4, true, 9_000, r -> r.profession() == Profession.MILITARE && r.identity().age() < 46, (e, k) -> {
					int[] at = catena(data, p, day, k);
					e.setTarget(at[0], at[1], e.activity(), 0);
					CitizenAccessories.part(e, Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, k == 0 ? Accessorio.BADILE : null, null, k == 0 ? Gesto.SPALA : Gesto.PORTA);
				});
				Volontari.tiene(city, "pioggia/pompa/" + id, pump[0], pump[1], 1, true, 2_500, r -> r.identity().age() >= 20 && r.identity().age() <= 60, (e, k) -> {
					int[] at = pompiere(p, day);
					e.setTarget(at[0], at[1], e.activity(), 0);
					Volontari.veste(e, Accessorio.CAPPELLINO_BLU, null, Gesto.CHIACCHIERA);
				});
				BlockPos engine = SetUps.dove(SetUps.FAR + "pioggia/pompa/" + id);
				if (engine != null && city.getGameTime() % 80 < 40) {
					city.playSound(null, engine, ForzeSuoni.POMPA, SoundSource.BLOCKS, 0.7f, 1f);
				}
				camion(city, id, p, day);
			}
		}
		Volontari.soltanto("pioggia/", now);
		for (Map.Entry<String, UUID> e : Map.copyOf(CAMION).entrySet()) {
			if (!now.contains("pioggia/catena/" + e.getKey())) {
				CAMION.remove(e.getKey());
				if (city.getEntity(e.getValue()) instanceof VehicleEntity v) {
					v.discard();
				}
			}
		}
		if (Volontariato.emergenza(day)) {
			double[] rain = Allerte.pioggia(day);
			for (ServerPlayer p : city.players()) {
				if (rain != null && hour >= Math.max(7, rain[0] - 1) && hour < rain[1] && SIRENA.getOrDefault(p.getUUID(), -1L) != day) {
					SIRENA.put(p.getUUID(), day);
					Comuni.Profilo c = Comuni.at(p.getX(), p.getZ());
					if (c != null && c.id().equals("trapani")) {
						city.playSound(null, p.blockPosition().offset(60, 20, 60), ForzeSuoni.SIRENA, SoundSource.RECORDS, 1.4f, 1f);
						p.sendSystemMessage(Component.translatable(K + "sirena").withStyle(ChatFormatting.RED));
					}
				}
			}
		}
	}

	/** The lorry they have come with, by the kerb, out of the water. */
	private static void camion(ServerLevel city, String id, Pozza p, long day) {
		UUID there = CAMION.get(id);
		if (there != null && city.getEntity(there) != null) {
			return;
		}
		int[] near = p.cell(Allagamenti.fin(day) + 16, 0);
		CityRepository.Loaded data = CityRepository.ready(near[0], near[1]);
		double[] park = data == null ? null : Posto.accosto(data, near[0], near[1], 24, 40);
		if (park == null || Math.hypot(park[0] - p.x(), park[1] - p.z()) < Allagamenti.fin(day) + 5 || city.getChunkSource().getChunkNow((int) Math.floor(park[0]) >> 4, (int) Math.floor(park[1]) >> 4) == null
				|| city.players().stream().anyMatch(q -> Math.hypot(q.getX() - park[0], q.getZ() - park[1]) < 16)) {
			return;
		}
		VehicleEntity v = VehiclesFeature.type(VehicleType.CAMION_TELONATO).create(city, EntitySpawnReason.EVENT);
		if (v == null) {
			return;
		}
		v.setParked(true);
		v.setColor(0);
		v.snapTo(park[0], CityTerrain.surfaceY(city, park[0], park[1]), park[1], (float) park[2], 0f);
		v.setYBodyRot((float) park[2]);
		v.setYHeadRot((float) park[2]);
		if (city.addFreshEntity(v)) {
			CAMION.put(id, v.getUUID());
		}
	}

	/** A heap of mud shovelled away. */
	private static boolean spala(ServerPlayer p, ServerLevel city, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		for (long d = day; d >= day - 1; d--) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					Pozza a = Allagamenti.oggi(pos.getX() + dx * 64, pos.getZ() + dz * 64, d);
					for (int k = 0; a != null && k < FANGO; k++) {
						String id = SetUps.FAR + "fango/" + a.x() + "," + a.z() + "/" + k;
						int[] at = SetUps.up(id) ? fango(CityRepository.at(a.x(), a.z()), a, d, k) : null;
						if (at != null && Math.abs(at[0] - pos.getX()) <= 1 && Math.abs(at[1] - pos.getZ()) <= 1) {
							SetUps.toglie(id);
							city.playSound(null, pos, Banco.SCOPA, SoundSource.PLAYERS, 0.9f, 0.7f);
							int done = SPALATI.merge(p.getUUID(), 1, Integer::sum);
							p.sendOverlayMessage(Component.translatable(K + "spalato", done));
							if (done == ABBASTANZA) {
								ProtezioneCivile.aiutato(p, 2);
								p.sendSystemMessage(Component.translatable(K + "fango.grazie").withStyle(ChatFormatting.GRAY));
							}
							return true;
						}
					}
				}
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ talking

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String key = Volontari.posto("pioggia/", r.id());
		if (key != null && !InCorso.occupato(p)) {
			out.add(new DialogueOptions.Option(key.startsWith("pioggia/pompa") ? "pioggia_pompa" : "pioggia_catena", Component.translatable(K + (key.startsWith("pioggia/pompa") ? "chiedi.pompa" : "chiedi.catena")), 0));
		}
		if (key != null) {
			out.add(new DialogueOptions.Option("pioggia_parla", Component.translatable(K + "chiedi.parla"), 2));
		}
		if (r.identity().age() >= 58 && CityCalendar.cycleDay(CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime())) == RICORDO) {
			out.add(new DialogueOptions.Option("pioggia_ricordo", Component.translatable(K + "chiedi.ricordo"), 5));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("pioggia_")) {
			return null;
		}
		long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime()), who = CityHash.mix(r.id().getLeastSignificantBits() ^ day);
		String key = Volontari.posto("pioggia/", r.id());
		switch (id) {
			case "pioggia_ricordo" -> {
				return DialogueOptions.Reply.of(Spoken.key(K + "ricordo." + Math.floorMod(who, 5L)));
			}
			case "pioggia_parla" -> {
				return DialogueOptions.Reply.of(Spoken.key(K + (key != null && key.startsWith("pioggia/pompa") ? "volontario." : "militare.") + Math.floorMod(who, 4L)));
			}
			case "pioggia_pompa", "pioggia_catena" -> {
				if (!InCorso.occupato(p)) {
					boolean pump = id.equals("pioggia_pompa");
					InCorso.comincia(p, pump ? new Lavoro.Fogli(p, p.getX(), p.getZ(), Quesiti.Serie.POMPA, who ^ p.getUUID().getLeastSignificantBits()) : new Lavoro.Ritmo(p, p.getX(), p.getZ(), new int[] {40, 34, 30, 28, 26, 26, 24, 24, 22, 22}, "sacchi"),
							(q, city, w, vote, points) -> ProtezioneCivile.aiutato(q, vote));
					if (pump) {
						Pagine.mostra(p, "quesito:");
					}
				}
				return new DialogueOptions.Reply(null, true);
			}
			default -> {
				return null;
			}
		}
	}
}
