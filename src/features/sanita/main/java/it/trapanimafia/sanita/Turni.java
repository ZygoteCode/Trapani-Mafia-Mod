package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Seating;
import it.trapanimafia.sanita.Personale.Addetto;
import it.trapanimafia.sanita.Personale.Ruolo;
import it.trapanimafia.sanita.Reparti.Posto;
import it.trapanimafia.sanita.Reparti.Sala;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;
import it.trapanimafia.world.guide.Bottega;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The people of the hospitals (phase 27 [OS-8, OS-12, OS-13, NC2-22]): who works there, always the same at the same place and in the same shift; who waits on the benches; who lies in the beds. They are
 * people of the town, there while a player is near enough to see them. Server thread.
 */
public final class Turni {
	/** How near a player must be, on the same storey; how many people at the most are kept for each hospital. */
	private static final double VICINO = 30, PIANO = 5;
	private static final int MASSIMO = 20, LETTI = 6, LASCIA = 110;

	/** Somebody who is in a hospital: what for, where, since when nobody has asked for them. */
	private static final class Persona {
		final UUID chi;
		final String presidio;
		Ruolo ruolo;
		Storie storia;
		boolean degente, visita, nascita;
		long visto;
		BarellaEntity letto;

		Persona(UUID who, String hospital) {
			chi = who;
			presidio = hospital;
		}
	}

	private static final Map<String, Persona> PRESENTI = new HashMap<>();
	/** Who has each place, by hospital: worked out once for all of them, so that it does not depend on which is asked for first. */
	private static final Map<String, Map<String, UUID>> ORGANICO = new HashMap<>();
	private static final Map<String, List<Addetto>> POSTI = new HashMap<>();
	private static final Map<String, Integer> CODE = new HashMap<>();

	private record Intorno(long quando, List<Resident> chi) {
	}

	private static final Map<String, Intorno> GENTE = new HashMap<>();

	private Turni() {
	}

	static void clear() {
		PRESENTI.clear();
		ORGANICO.clear();
		POSTI.clear();
		CODE.clear();
		GENTE.clear();
		DETTO.clear();
		chiamata = 0;
	}

	// ------------------------------------------------------------------ who is who

	/** What somebody does in a hospital now, or null. */
	public static Ruolo ruolo(UUID who) {
		Persona p = di(who);
		return p == null ? null : p.ruolo;
	}

	static Storie storia(UUID who) {
		Persona p = di(who);
		return p == null ? null : p.storia;
	}

	/** Whether somebody has come to see somebody. */
	static boolean visita(UUID who) {
		Persona p = di(who);
		return p != null && p.visita;
	}

	/** Whether somebody is there for a child just born. */
	static boolean nascita(UUID who) {
		Persona p = di(who);
		return p != null && p.nascita;
	}

	static boolean degente(UUID who) {
		Persona p = di(who);
		return p != null && p.degente;
	}

	/** In which hospital somebody is now, or null. */
	static Presidio presidio(UUID who) {
		Persona p = di(who);
		return p == null ? null : Presidio.di(p.presidio);
	}

	private static Persona di(UUID who) {
		for (Persona p : PRESENTI.values()) {
			if (p.chi.equals(who)) {
				return p;
			}
		}
		return null;
	}

	/** Whoever does something in a hospital, the nearest to a point: null when nobody is there. */
	static CittadinoEntity addetto(Presidio p, Ruolo role, double x, double z) {
		CittadinoEntity best = null;
		double near = 40;
		for (Persona o : PRESENTI.values()) {
			CittadinoEntity e = o.ruolo == role && o.presidio.equals(p.id()) ? ResidentsFeature.director().entityOf(o.chi) : null;
			double d = e == null ? 99 : Math.hypot(e.getX() - x, e.getZ() - z);
			if (d < near) {
				near = d;
				best = e;
			}
		}
		return best;
	}

	/** The places of work of a hospital, when its rooms are known. */
	static List<Addetto> posti(Presidio p) {
		List<Sala> rooms = Reparti.sale(p);
		return rooms.isEmpty() ? List.of() : POSTI.computeIfAbsent(p.id(), k -> Personale.tutti(rooms));
	}

	// ------------------------------------------------------------------ giving them a face

	private static final Predicate<Resident> LIBERI = r -> r.faction.isEmpty() && !r.profession().lawEnforcement();

	/** Who has every place of a hospital in every shift: whoever has the trade first, then whoever else is of an age to work. */
	private static Map<String, UUID> organico(Presidio p) {
		Map<String, UUID> known = ORGANICO.get(p.id());
		if (known != null) {
			return known;
		}
		List<Addetto> places = posti(p);
		List<Resident> pool = places.isEmpty() ? List.of() : Paesani.neighbours(p.x(), p.z(), 7_000, r -> LIBERI.test(r) && r.identity().age() >= 24 && r.identity().age() <= 72, 1_600);
		if (pool.size() < 60) {
			return Map.of();
		}
		Map<String, UUID> out = new HashMap<>();
		Set<UUID> taken = new HashSet<>();
		for (Addetto a : places) {
			for (int shift = 0; shift < 3; shift++) {
				String key = a.chiave(p.id(), shift);
				Resident best = null;
				double least = Double.MAX_VALUE;
				for (Resident r : pool) {
					boolean retired = r.identity().age() > 66;
					if (taken.contains(r.id()) || retired != (a.ruolo() == Ruolo.VOLONTARIO) && a.ruolo() != Ruolo.VOLONTARIO || a.ruolo() == Ruolo.CAPPELLA && r.identity().female()) {
						continue;
					}
					double worth = Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ key.hashCode() * 0x9E3779B97F4A7C15L), 1000L) / 1000.0 + (r.profession() == a.ruolo().mestiere() ? 0 : 1);
					if (worth < least) {
						least = worth;
						best = r;
					}
				}
				if (best != null) {
					taken.add(best.id());
					out.put(key, best.id());
				}
			}
		}
		ORGANICO.put(p.id(), out);
		return out;
	}

	/** Those who live about a hospital and may be found in it as patients: looked up again every half a minute, not for every chair. */
	private static List<Resident> gente(ServerLevel city, Presidio p) {
		long now = city.getGameTime();
		Intorno had = GENTE.get(p.id());
		if (had == null || now - had.quando > 600 || now < had.quando) {
			Set<UUID> work = new HashSet<>(organico(p).values());
			had = new Intorno(now, Paesani.neighbours(p.x(), p.z(), 5_000, r -> LIBERI.test(r) && !work.contains(r.id()), 900));
			GENTE.put(p.id(), had);
		}
		return had.chi;
	}

	/** Somebody of the town for a chair or a bed: the same for the whole day, never one of those who work there. */
	private static Resident paziente(ServerLevel city, Presidio p, String key, Predicate<Resident> fit) {
		Persona had = PRESENTI.get(key);
		if (had != null) {
			Resident r = Paesani.get(had.chi);
			CittadinoEntity e = ResidentsFeature.director().entityOf(had.chi);
			return e != null ? e.resident() : r;
		}
		return gente(city, p).stream().filter(r -> r.alive && fit.test(r) && di(r.id()) == null).min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ key.hashCode() * 31L))).orElse(null);
	}

	/** Whether a player would see somebody go from where they are. */
	private static boolean visto(ServerLevel city, CittadinoEntity e) {
		return city.players().stream().anyMatch(q -> q.distanceToSqr(e) < 400 && q.hasLineOfSight(e));
	}

	/** Keeps somebody at a place indoors, whatever the storey. @return their entity, null when they could not come */
	private static CittadinoEntity tiene(ServerLevel city, String key, Presidio p, Resident r, Posto at, Abito dress, Gesto habit) {
		boolean chair = Seating.height(city.getBlockState(new BlockPos(at.x(), at.y(), at.z()))) > 0;
		Premises.Spot spot = new Premises.Spot(at.x(), at.y(), at.z(), at.way(), chair);
		CittadinoEntity e = ResidentsFeature.director().entityOf(r.id());
		if (e == null) {
			e = ResidentsFeature.director().placeAt(city, r, spot, 400);
		} else if (e.distanceToSqr(at.x() + 0.5, at.y(), at.z() + 0.5) > 400 || Math.abs(e.getY() - at.y()) > 2.5) {
			if (visto(city, e)) {
				return null; // they are out in the street, before one's eyes: later
			}
			e.stopRiding();
			e.snapTo(at.x() + 0.5, at.y(), at.z() + 0.5, spot.yaw(), 0f);
		}
		if (e == null) {
			return null;
		}
		Persona o = PRESENTI.computeIfAbsent(key, k -> new Persona(r.id(), p.id()));
		o.visto = city.getGameTime();
		e.pinnedUntil = Math.max(e.pinnedUntil, city.getGameTime() + 200);
		if (!spot.equals(e.place())) {
			e.settle(spot);
		}
		CitizenAccessories.part(e, dress, null, null, null, habit);
		return e;
	}

	/** Lays somebody in a bed. */
	private static void corica(ServerLevel city, String key, Presidio p, Resident r, Posto bed) {
		Persona o = PRESENTI.get(key);
		CittadinoEntity e = ResidentsFeature.director().entityOf(r.id());
		if (o != null && o.letto != null && !o.letto.isRemoved() && e != null && e.getVehicle() == o.letto) {
			o.letto.resta();
			o.visto = city.getGameTime();
			e.pinnedUntil = Math.max(e.pinnedUntil, city.getGameTime() + 200);
			return;
		}
		if (e != null && visto(city, e)) {
			return;
		}
		BarellaEntity under = letto(city, bed);
		if (under == null) {
			return;
		}
		if (e == null) {
			e = ResidentsFeature.director().carry(city, r, under, 400);
		} else {
			e.stopRiding();
			e.snapTo(under.getX(), under.getY(), under.getZ(), under.getYRot(), 0f);
			e.setTarget(bed.x(), bed.z(), r.activity, 2); // whatever place they had is no longer theirs
			e.pinnedUntil = Math.max(e.pinnedUntil, city.getGameTime() + 400);
			e.startRiding(under, true, true);
		}
		if (e == null) {
			under.discard();
			return;
		}
		Persona q = o == null ? new Persona(r.id(), p.id()) : o;
		if (q.letto != null) {
			q.letto.discard();
		}
		q.degente = true;
		q.visto = city.getGameTime();
		q.letto = under;
		PRESENTI.put(key, q);
		CitizenAccessories.part(e, Abito.DEGENTE, null, null, null, null);
	}

	/** The nothing one lies on in a bed: its middle, the head towards the wall. */
	static BarellaEntity letto(ServerLevel city, Posto bed) {
		BarellaEntity out = BarellaEntity.TIPO.create(city, EntitySpawnReason.EVENT);
		if (out == null) {
			return null;
		}
		double[] m = Coricato.mezzo(bed);
		out.snapTo(m[0], bed.y(), m[1], Coricato.yaw(bed), 0);
		out.come(BarellaEntity.Come.LETTO);
		out.resta();
		city.addFreshEntity(out);
		return out;
	}

	// ------------------------------------------------------------------ every two seconds

	static void tick(ServerLevel city) {
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Presidio p : Presidio.tutti()) {
			List<ServerPlayer> near = city.players().stream().filter(q -> Math.hypot(q.getX() - p.x(), q.getZ() - p.z()) < 170).toList();
			if (near.isEmpty() || Reparti.sale(p).isEmpty()) {
				continue;
			}
			lavorano(city, p, near, day, hour);
			aspettano(city, p, near, day, hour);
			giacciono(city, p, near, day, hour);
			palestra(city, p, near, day, hour);
			fuoriOrario(city, p, near, hour);
			chiama(city, p, near);
		}
		for (Iterator<Persona> i = PRESENTI.values().iterator(); i.hasNext(); ) {
			Persona o = i.next();
			if (city.getGameTime() - o.visto > LASCIA) {
				CittadinoEntity e = ResidentsFeature.director().entityOf(o.chi);
				if (e != null) {
					e.stopRiding();
					e.pinnedUntil = Long.MIN_VALUE;
					CitizenAccessories.release(e);
				}
				if (o.letto != null) {
					o.letto.discard();
				}
				i.remove();
			}
		}
	}

	private static double lontano(List<ServerPlayer> near, double x, double y, double z) {
		double best = Double.MAX_VALUE;
		for (ServerPlayer q : near) {
			if (Math.abs(q.getY() - y) < PIANO) {
				best = Math.min(best, Math.hypot(q.getX() - x, q.getZ() - z));
			}
		}
		return best;
	}

	private static void lavorano(ServerLevel city, Presidio p, List<ServerPlayer> near, long day, double hour) {
		Map<String, UUID> names = organico(p);
		int shift = Personale.turno(hour), weekday = CityCalendar.weekday(day);
		Set<Sala> asked = Accoglienza.servono(p);
		List<Addetto> now = new ArrayList<>(posti(p).stream().filter(a -> (a.ruolo().diTurno(a.numero(), hour, weekday) || asked.contains(a.sala())) && lontano(near, a.posto().x(), a.posto().y(), a.posto().z()) < VICINO).toList());
		now.sort(Comparator.comparingDouble(a -> lontano(near, a.posto().x(), a.posto().y(), a.posto().z())));
		for (Addetto a : now.subList(0, Math.min(MASSIMO, now.size()))) {
			String key = a.chiave(p.id(), shift);
			UUID who = names.get(key);
			CittadinoEntity known = who == null ? null : ResidentsFeature.director().entityOf(who);
			Resident r = known != null ? known.resident() : who == null ? null : persona(who);
			if (r == null) {
				continue;
			}
			CittadinoEntity e = tiene(city, key, p, r, a.posto(), a.ruolo().abito(), a.ruolo().gesto(hour));
			if (e != null) {
				PRESENTI.get(key).ruolo = a.ruolo();
				if (a.ruolo() == Ruolo.CHIRURGO) {
					CitizenAccessories.part(e, a.ruolo().abito(), it.trapanimafia.personaggi.Accessorio.CUFFIA_SALA, null, null, a.ruolo().gesto(hour));
				}
			}
		}
	}

	private static Resident persona(UUID id) {
		Resident r = Paesani.get(id);
		var census = ResidentsFeature.census();
		return r != null ? r : census == null ? null : census.get(id);
	}

	/** Who sits and waits: as many as the queue says, never on the last two chairs. */
	private static void aspettano(ServerLevel city, Presidio p, List<ServerPlayer> near, long day, double hour) {
		Sala room = Reparti.prima(p, Stanza.ATTESA_PS);
		if (room == null || lontano(near, room.x(), room.y(), room.z()) > VICINO) {
			return;
		}
		int slot = (int) (hour * 4);
		String queue = p.id() + "/" + day + "/" + slot;
		Integer many = CODE.get(queue);
		if (many == null) {
			CODE.keySet().removeIf(k -> k.startsWith(p.id() + "/"));
			many = TriageSala.presenti(p.id(), day, hour);
			CODE.put(queue, many);
		}
		List<Posto> seats = room.sedie().stream().filter(s -> !s.pezzo().isEmpty()).toList();
		int full = Math.min(many + 1, Math.max(0, seats.size() - 2));
		for (int k = 0; k < full; k++) {
			Posto at = seats.get(Math.floorMod(k * 5 + (int) (day % seats.size()), seats.size()));
			Storie story = Storie.di(p.id(), day, k, Bottega.estate(day));
			String key = p.id() + "/attesa/" + day + "/" + k;
			Resident r = paziente(city, p, key, story.chi);
			CittadinoEntity e = r == null ? null : tiene(city, key, p, r, at, story.abito, story.gesto);
			if (e != null) {
				PRESENTI.get(key).storia = story;
			}
		}
	}

	/** Who lies in the beds: some of them, the nearest; never the one a player is given. */
	private static void giacciono(ServerLevel city, Presidio p, List<ServerPlayer> near, long day, double hour) {
		record Letto(Sala sala, Posto bed, double far) {
		}
		List<Letto> beds = new ArrayList<>();
		Set<Posto> kept = Accoglienza.occupati(p);
		kept.addAll(ricoverati(city, p, near, kept));
		for (Sala s : Reparti.sale(p)) {
			boolean ward = s.stanza() == Stanza.DEGENZA && !s.reparto().equals("pediatria");
			if (!ward && s.stanza() != Stanza.OSSERVAZIONE && s.stanza() != Stanza.UTIC || lontano(near, s.x(), s.y(), s.z()) > 18) {
				continue;
			}
			for (Posto bed : s.pezzi("letto_ospedale")) {
				long roll = Math.floorMod(CityHash.mix(bed.x() * 73_856_093L ^ bed.z() * 19_349_663L ^ bed.y() * 83_492_791L ^ day / 3), 100L);
				if (roll < (ward ? 58 : 45) && !kept.contains(bed)) {
					beds.add(new Letto(s, bed, lontano(near, bed.x(), bed.y(), bed.z())));
				}
			}
		}
		beds.sort(Comparator.comparingDouble(Letto::far));
		for (Letto l : beds.subList(0, Math.min(LETTI, beds.size()))) {
			String key = p.id() + "/letto/" + day / 3 + "/" + l.bed.x() + "," + l.bed.y() + "," + l.bed.z();
			boolean birth = l.sala.reparto().equals("ostetricia");
			Resident r = paziente(city, p, key, q -> birth ? q.identity().female() && q.identity().age() >= 20 && q.identity().age() <= 42 : q.identity().age() >= 40);
			if (r != null) {
				corica(city, key, p, r, l.bed);
				if (Degenza.visita(hour) && l.sala.stanza() == Stanza.DEGENZA) {
					visitano(city, p, l.sala, l.bed, day);
				}
			}
		}
	}

	/** In the gym, in the mornings: those who are learning to walk again, some days after they have gone home (phase 27 [OS-23]). */
	private static void palestra(ServerLevel city, Presidio p, List<ServerPlayer> near, long day, double hour) {
		Sala room = hour >= 9 && hour < 12.5 && CityCalendar.weekday(day) < 6 ? Reparti.prima(p, Stanza.PALESTRA) : null;
		if (room == null || lontano(near, room.x(), room.y(), room.z()) > VICINO) {
			return;
		}
		List<Posto> places = new ArrayList<>(room.pezzi("cyclette"));
		room.pezzi("spalliera_palestra").forEach(s -> places.add(new Posto("", s.davanti(1)[0], s.y(), s.davanti(1)[1], s.way() + 2 & 3)));
		int k = 0;
		for (Ricoveri.Ricovero o : Ricoveri.tornati(p, Ricoveri.ora(city.getServer()))) {
			Resident r = ResidentsFeature.resident(o.chi());
			if (r == null || k >= Math.min(2, places.size())) {
				continue;
			}
			Posto at = places.get(k++);
			String key = p.id() + "/palestra/" + o.chi();
			CittadinoEntity e = tiene(city, key, p, r, new Posto("", at.x(), at.y(), at.z(), at.way()), null, null);
			if (e != null) {
				PRESENTI.get(key).visita = true;
			}
		}
	}

	/** Those of the town who have really been taken in: each in the same bed until they go home. @return the beds they have */
	private static Set<Posto> ricoverati(ServerLevel city, Presidio p, List<ServerPlayer> near, Set<Posto> kept) {
		Set<Posto> out = new HashSet<>();
		for (Ricoveri.Ricovero o : Ricoveri.dentro(p, Ricoveri.ora(city.getServer()))) {
			Condizione c = o.cosa();
			Resident r = c == null ? null : ResidentsFeature.resident(o.chi());
			if (r == null) {
				continue;
			}
			Stanza watched = c.rete().equals("cuore") ? Stanza.UTIC : c.rete().equals("ictus") ? Stanza.STROKE : Stanza.DEGENZA;
			boolean kind = Reparti.sale(p).stream().anyMatch(s -> s.stanza() == watched);
			List<Posto> beds = (c.giorni() > 0 ? watched != Stanza.DEGENZA && kind ? Reparti.sale(p).stream().filter(s -> s.stanza() == watched) : Reparti.reparto(p, Percorso.reparto(c, p)).stream().filter(s -> s.stanza() == Stanza.DEGENZA) : Reparti.sale(p).stream().filter(s -> s.stanza() == Stanza.OSSERVAZIONE)).flatMap(s -> s.pezzi("letto_ospedale").stream())
					.filter(b -> !kept.contains(b) && !out.contains(b)).toList();
			if (beds.isEmpty()) {
				continue;
			}
			Posto bed = beds.get(Math.floorMod(CityHash.mix(o.chi().getLeastSignificantBits()), beds.size()));
			out.add(bed);
			if (lontano(near, bed.x(), bed.y(), bed.z()) < 22) {
				corica(city, p.id() + "/ricovero/" + o.chi(), p, r, bed);
				if (o.condizione().equals("travaglio")) {
					parenti(city, p, r, bed);
				}
			}
		}
		return out;
	}

	/** Beside who has just had a child, at the hours of the visits: the father with the flowers, a grandmother with the pastries (phase 27 [OS-21]). */
	private static void parenti(ServerLevel city, Presidio p, Resident mother, Posto bed) {
		if (!Degenza.visita(CityCalendar.hour(city.getServer().overworld().getOverworldClockTime()))) {
			return;
		}
		List<UUID> who = new ArrayList<>();
		if (mother.family().spouse() != null) {
			who.add(mother.family().spouse());
		}
		mother.family().parents().stream().limit(1).forEach(who::add);
		int[][] at = {bed.davanti(2), bed.davanti(3)};
		for (int k = 0; k < Math.min(2, who.size()); k++) {
			Resident r = ResidentsFeature.resident(who.get(k));
			if (r == null || !r.alive || !it.trapanimafia.residents.sim.PopulationDirector.walkable(city, new BlockPos(at[k][0], bed.y(), at[k][1]))) {
				continue;
			}
			String key = p.id() + "/nascita/" + who.get(k);
			CittadinoEntity e = tiene(city, key, p, r, new Posto("", at[k][0], bed.y(), at[k][1], bed.way() + 2 & 3), null, null);
			if (e != null) {
				PRESENTI.get(key).nascita = true;
				CitizenAccessories.part(e, null, null, k == 0 ? it.trapanimafia.personaggi.Accessorio.BOUQUET : it.trapanimafia.personaggi.Accessorio.GUANTIERA_DOLCI, null, null);
			}
		}
	}

	/** Two at the most beside a bed at the hours of the visits: one on the chair of the room, one standing at the foot of the bed. */
	private static void visitano(ServerLevel city, Presidio p, Sala room, Posto bed, long day) {
		long roll = CityHash.mix(bed.x() * 31L + bed.z() * 17L + bed.y() + day * 977L);
		int many = (int) Math.floorMod(roll, (long) Degenza.visitatori() + 1);
		int[] foot = bed.davanti(2);
		List<Posto> places = new ArrayList<>();
		if (it.trapanimafia.residents.sim.PopulationDirector.walkable(city, new BlockPos(foot[0], bed.y(), foot[1]))) {
			places.add(new Posto("", foot[0], bed.y(), foot[1], bed.way() + 2 & 3));
		}
		room.sedie().stream().filter(s -> !s.pezzo().isEmpty()).findFirst().ifPresent(places::add);
		for (int k = 0; k < Math.min(many, places.size()); k++) {
			Posto at = places.get(k);
			String key = p.id() + "/visita/" + day + "/" + at.x() + "," + at.y() + "," + at.z();
			Resident r = paziente(city, p, key, q -> q.identity().age() >= 18 && q.identity().age() <= 78);
			CittadinoEntity e = r == null ? null : tiene(city, key, p, r, at, null, k == 0 ? Gesto.CHIACCHIERA : Gesto.GINOCCHIA);
			if (e != null) {
				PRESENTI.get(key).visita = true;
			}
		}
	}

	/** Until when a nurse has told each player that it is not the hour. */
	private static final Map<UUID, Long> DETTO = new HashMap<>();
	private static long chiamata;

	/** Whoever goes round the wards when they are shut is told so, kindly and once: nobody puts them out. */
	private static void fuoriOrario(ServerLevel city, Presidio p, List<ServerPlayer> near, double hour) {
		if (Degenza.visita(hour)) {
			return;
		}
		for (ServerPlayer q : near) {
			if (Accoglienza.inCorso(q) || DETTO.getOrDefault(q.getUUID(), Long.MIN_VALUE) > city.getGameTime() || q.isSpectator()) {
				continue;
			}
			CittadinoEntity nurse = addetto(p, Ruolo.INFERMIERE, q.getX(), q.getZ());
			if (nurse != null && nurse.distanceTo(q) < 7 && Math.abs(nurse.getY() - q.getY()) < 2 && nurse.hasLineOfSight(q)) {
				DETTO.put(q.getUUID(), city.getGameTime() + 4_800);
				String key = "trapani_mafia.ospedale.fuori_orario." + Math.floorMod(q.getUUID().hashCode() + city.getGameTime() / 4_800, 3);
				nurse.say(it.trapanimafia.core.ModLang.text(it.trapanimafia.core.ModLang.SICILIAN, key), it.trapanimafia.core.ModLang.text(it.trapanimafia.core.ModLang.ITALIAN, key), it.trapanimafia.core.ModLang.text(it.trapanimafia.core.ModLang.ENGLISH, key), 90);
				nurse.face(q, 80);
			}
		}
	}

	/** Every now and then a number is called in the waiting room: somebody else's. */
	private static void chiama(ServerLevel city, Presidio p, List<ServerPlayer> near) {
		Sala room = Reparti.prima(p, Stanza.ATTESA_PS);
		if (room == null || city.getGameTime() < chiamata) {
			return;
		}
		chiamata = city.getGameTime() + 900 + city.getRandom().nextInt(700);
		for (ServerPlayer q : near) {
			if (Math.hypot(q.getX() - room.x(), q.getZ() - room.z()) < 14 && Math.abs(q.getY() - room.y()) < 4) {
				Accoglienza.suono(q, SanitaSuoni.CHIAMATA, 0.35f);
				if (!Accoglienza.inCorso(q)) {
					q.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("trapani_mafia.ospedale.annuncio", TriageSala.numero(CityCalendar.hour(city.getServer().overworld().getOverworldClockTime()), city.getRandom().nextInt(40)), 1 + city.getRandom().nextInt(2)));
				}
			}
		}
	}

	static boolean estate(long day) {
		return Bottega.estate(day);
	}
}
