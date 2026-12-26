package it.trapanimafia.forze;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Ruolo;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.justice.JusticeService;
import it.trapanimafia.justice.PatrolDirector;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The evening patrols of «Strade sicure» (phase 28 [FA-32]): one of the police and two of the regiment, up and down a street of the centre, by the station, where the young ones go; at Erice, Marsala and Petrosino on some evenings. Who speaks,
 * asks and decides is always the one of the police. Somebody wants a photograph, somebody asks the way, somebody does not see why it should be their turn. Server thread; where and when is pure.
 */
final class StradeSicure implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.forze.strade.";
	private static final double VEDE = 105, PERDE = 140, SCENA = 28;

	/** A place: which town it is of, about where, the days of the week. */
	record Luogo(String id, String comune, int[] dove, List<Integer> giorni) {
		int[] centro() {
			return dove != null ? dove : Piazze.centro(comune);
		}
	}

	private static List<Luogo> luoghi;
	private static double dalle, alle;
	private static boolean verificato;

	/** Three who walk. */
	private static final class Ronda {
		final UUID agente;
		final List<UUID> militari;
		final List<double[]> via;
		int punto, verso = 1;
		/** What is going on with somebody they have met: who, which scene, since when, how much of it has been said. */
		UUID passante;
		int scena, detto;
		long da, prossima;

		Ronda(UUID agente, List<UUID> militari, List<double[]> via) {
			this.agente = agente;
			this.militari = militari;
			this.via = via;
		}

		List<UUID> tutti() {
			List<UUID> all = new ArrayList<>(List.of(agente));
			all.addAll(militari);
			return all;
		}
	}

	private static final Map<String, Ronda> RONDE = new HashMap<>();
	private static final Map<String, Long> RIPROVA = new HashMap<>();

	private StradeSicure() {
	}

	static void clear() {
		RONDE.clear();
		RIPROVA.clear();
	}

	private static synchronized void leggi() {
		if (luoghi != null) {
			return;
		}
		try (InputStream in = StradeSicure.class.getResourceAsStream("/data/trapani_mafia/forze/strade_sicure.json")) {
			JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			List<Luogo> out = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("luoghi")) {
				JsonObject l = e.getAsJsonObject();
				JsonArray at = l.getAsJsonArray("dove");
				out.add(new Luogo(l.get("id").getAsString(), l.get("comune").getAsString(), at == null ? null : new int[] {at.get(0).getAsInt(), at.get(1).getAsInt()}, l.getAsJsonArray("giorni").asList().stream().map(JsonElement::getAsInt).toList()));
			}
			dalle = o.get("dalle").getAsDouble();
			alle = o.get("alle").getAsDouble();
			verificato = o.get("verificato").getAsBoolean();
			luoghi = List.copyOf(out);
		} catch (IOException | NullPointerException e) {
			throw new IllegalStateException("strade_sicure.json", e);
		}
	}

	static List<Luogo> luoghi() {
		leggi();
		return luoghi;
	}

	static boolean verificato() {
		leggi();
		return verificato;
	}

	/** The evening a moment belongs to: that of the day before until two in the morning; -1 when nobody is out. */
	static long sera(long day, double hour) {
		leggi();
		return hour >= dalle ? day : hour < alle - 24 ? day - 1 : -1;
	}

	/** Whether there is a patrol somewhere now. */
	static boolean fuori(Luogo l, long day, double hour) {
		long evening = sera(day, hour);
		return evening >= 0 && l.giorni.contains(CityCalendar.weekday(evening));
	}

	static void register() {
		DialogueOptions.register(new StradeSicure());
		var before = Ruolo.of;
		Ruolo.of = id -> {
			String role = before.apply(id);
			return role != null || RONDE.values().stream().noneMatch(r -> r.militari.contains(id)) ? role : K + "ruolo";
		};
	}

	/** The two of the regiment for a place on an evening: under forty-five, not those who are out for their own pleasure. */
	static List<Resident> militari(List<Resident> regiment, Luogo l, long evening) {
		return regiment.stream().skip(1).filter(r -> r.alive && r.identity().age() < 45).sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ evening * 0x6A09E667L ^ l.id.hashCode()))).limit(6).toList();
	}

	// ------------------------------------------------------------------ out

	/** Every two seconds. */
	static void tick(ServerLevel city, long day, double hour) {
		for (Luogo l : luoghi()) {
			Ronda r = RONDE.get(l.id);
			int[] at = l.centro();
			boolean near = city.players().stream().anyMatch(p -> Math.hypot(p.getX() - at[0], p.getZ() - at[1]) < (r == null ? VEDE : PERDE) && JusticeService.heat(p) == 0);
			if (r != null && (!near || !fuori(l, day, hour) || ResidentsFeature.director().entityOf(r.agente) == null)) {
				lascia(r);
				RONDE.remove(l.id);
				RIPROVA.put(l.id, city.getGameTime() + 400);
			} else if (r != null) {
				cammina(city, r);
			} else if (near && fuori(l, day, hour) && city.getGameTime() >= RIPROVA.getOrDefault(l.id, 0L)) {
				RIPROVA.put(l.id, city.getGameTime() + 200);
				Ronda out = esce(city, l, sera(day, hour));
				if (out != null) {
					RONDE.put(l.id, out);
				}
			}
		}
	}

	private static Ronda esce(ServerLevel city, Luogo l, long evening) {
		int[] at = l.centro();
		CityRepository.Loaded data = CityRepository.ready(at[0], at[1]);
		List<double[]> way = data == null ? null : PatrolDirector.giro(data, at[0], at[1]);
		if (way == null) {
			return null;
		}
		double[] s = way.getFirst();
		Resident agent = Custodi.scegli("strade/" + l.id + "/" + evening, s[0], s[1], 9_000, r -> r.profession().patrols() && r.identity().age() < 58);
		List<Resident> two = militari(Organico.di(ZoneMilitari.di(CasermeAperte.ZONA)), l, evening).stream().filter(r -> ResidentsFeature.director().entityOf(r.id()) == null && LiberaUscita.gruppo(r.id(), evening) < 0).limit(2).toList();
		BlockPos start = BlockPos.containing(s[0], CityTerrain.streetStandY(s[0], s[1]), s[1]);
		if (agent == null || two.size() < 2 || ResidentsFeature.director().materializeAt(city, agent, start, 600) == null) {
			return null; // never the two of the regiment by themselves
		}
		for (Resident r : two) {
			ResidentsFeature.director().materializeAt(city, r, start, 600);
		}
		Ronda out = new Ronda(agent.id(), two.stream().map(Resident::id).toList(), way);
		out.prossima = city.getGameTime() + 500;
		return out;
	}

	private static void lascia(Ronda r) {
		for (UUID id : r.tutti()) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(id);
			if (e != null) {
				e.stopFollowing();
				e.pinnedUntil = Long.MIN_VALUE;
				CitizenAccessories.release(e);
			}
		}
	}

	private static void cammina(ServerLevel city, Ronda r) {
		CittadinoEntity agent = ResidentsFeature.director().entityOf(r.agente);
		long now = city.getGameTime();
		for (UUID id : r.militari) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(id);
			if (e != null) {
				e.pinnedUntil = Math.max(e.pinnedUntil, now + 300);
				CitizenAccessories.part(e, Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, null, null, r.passante != null ? Gesto.MANI_DIETRO : null);
				e.follow(agent, 0.9, 80);
			}
		}
		agent.pinnedUntil = Math.max(agent.pinnedUntil, now + 300);
		if (r.passante != null) {
			scena(r, agent, now);
			return;
		}
		double[] to = r.via.get(r.punto);
		if (agent.distanceToSqr(to[0], agent.getY(), to[1]) < 2.5 * 2.5) {
			if (r.punto + r.verso < 0 || r.punto + r.verso >= r.via.size()) {
				r.verso = -r.verso;
			}
			r.punto += r.verso;
			to = r.via.get(r.punto);
		}
		if (now >= r.prossima && city.players().stream().anyMatch(p -> p.distanceTo(agent) < SCENA)) {
			incontra(city, r, agent, now);
			if (r.passante != null) {
				return;
			}
		}
		agent.setTarget((int) Math.floor(to[0]), (int) Math.floor(to[1]), Activity.WORK, 0);
	}

	// ------------------------------------------------------------------ whom they meet

	/** How many scenes of each kind there are: a photograph, the way, a document, somebody who will not have it. */
	static final int[] SCENE = {4, 3, 5, 4};
	private static final int BATTUTA = 70;

	private static void incontra(ServerLevel city, Ronda r, CittadinoEntity agent, long now) {
		CittadinoEntity who = city.getEntitiesOfClass(CittadinoEntity.class, agent.getBoundingBox().inflate(9), e -> e.resident() != null && !r.tutti().contains(e.residentId()) && e.resident().identity().age() >= 17 && !e.resident().profession().lawEnforcement()
				&& e.resident().profession() != it.trapanimafia.residents.model.Profession.MILITARE && !e.seated() && e.following() == null && e.occasion() == null && Custodi.chiave(e.residentId()) == null).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(agent))).orElse(null);
		r.prossima = now + 700;
		if (who == null) {
			return;
		}
		long h = CityHash.mix(who.residentId().getLeastSignificantBits() ^ now / 700);
		int kind = (int) Math.floorMod(h, 4L);
		r.passante = who.residentId();
		r.scena = kind * 10 + (int) Math.floorMod(h >>> 8, (long) SCENE[kind]);
		r.da = now;
		r.detto = 0;
		who.pinnedUntil = Math.max(who.pinnedUntil, now + 4 * BATTUTA + 60);
		who.getNavigation().stop();
		who.setTarget(who.getBlockX(), who.getBlockZ(), who.activity(), 0);
		agent.setTarget(agent.getBlockX(), agent.getBlockZ(), Activity.WORK, 0);
	}

	/** Three lines: who begins, the answer, how it ends. In the photograph and on the way it is the passer-by who begins; with a document it is the one of the police. */
	private static void scena(Ronda r, CittadinoEntity agent, long now) {
		CittadinoEntity who = ResidentsFeature.director().entityOf(r.passante);
		int due = (int) ((now - r.da) / BATTUTA);
		if (who == null || due > 3) {
			if (who != null) {
				who.pinnedUntil = Long.MIN_VALUE;
			}
			r.passante = null;
			return;
		}
		if (r.detto < 3 && due >= r.detto) {
			int kind = r.scena / 10;
			boolean passer = (r.detto % 2 == 0) == (kind < 2);
			CittadinoEntity speaks = passer ? who : agent, other = passer ? agent : who;
			speaks.face(other, BATTUTA);
			other.face(speaks, BATTUTA);
			Spoken.key(K + "scena." + kind + "." + r.scena % 10 + "." + r.detto).aloud(speaks, BATTUTA - 6);
			r.detto++;
		}
	}

	// ------------------------------------------------------------------ whoever plays

	private static Ronda ronda(UUID who) {
		return RONDE.values().stream().filter(r -> r.tutti().contains(who)).findFirst().orElse(null);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Ronda patrol = ronda(r.id());
		if (patrol != null) {
			out.add(new DialogueOptions.Option("strade_sera", Component.translatable(K + "chiedi.sera"), 1));
			out.add(new DialogueOptions.Option("strade_via", Component.translatable(K + "chiedi.via"), 2));
			out.add(new DialogueOptions.Option("strade_segnala", Component.translatable(K + "chiedi.segnala"), 3));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Ronda patrol = id.startsWith("strade_") ? ronda(r.id()) : null;
		if (patrol == null) {
			return null;
		}
		boolean soldier = patrol.militari.contains(r.id());
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ p.level().getGameTime() / 1_200);
		return switch (id) {
			case "strade_sera" -> DialogueOptions.Reply.of(Spoken.key(K + (soldier ? "militare." : "agente.") + Math.floorMod(h, 5L)));
			case "strade_via" -> DialogueOptions.Reply.of(via(npc, h));
			// whoever serves in the army sends one to the police, who takes note: it is not for them to judge
			case "strade_segnala" -> DialogueOptions.Reply.of(Spoken.key(K + (soldier ? "segnala.militare" : "segnala.agente." + Math.floorMod(h, 3L))));
			default -> null;
		};
	}

	/** Which way one of the places everybody asks for is, from here; out of the city they are as lost as whoever asks. */
	private static Spoken via(CittadinoEntity npc, long h) {
		Enti.Meta to = Enti.mete().get((int) Math.floorMod(h, (long) Enti.mete().size()));
		double dx = to.x() - npc.getX(), dz = to.z() - npc.getZ(), far = Math.hypot(dx, dz);
		return far > 2_500 ? Spoken.key(K + "via.fuori") : Spoken.key(K + "via", "trapani_mafia.forze.quesito.meta." + to.id(), "trapani_mafia.forze.quesito.verso." + QuesitiCivili.verso(dx, dz), Math.max(1, Math.round(far / 75)));
	}
}
