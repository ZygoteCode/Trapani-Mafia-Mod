package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.arredi.ScrittaEntity;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.sportelli.Fila.Posto;
import it.trapanimafia.quotidiano.sportelli.Sede.Tipo;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The offices with a queue, while somebody is about (phase 32 [AD-7, AD-8]): the people who wait are people of the town, the first ones on the chairs; a chime, a number over the window, who has it stands up and goes there. The first
 * window has its card out at the hour of the coffee. A player takes a number like everybody, may go for a walk meanwhile, and finds the page of the office open when it is their turn. Server thread.
 */
public final class Uffici implements DialogueOptions.Provider, Usi.Numeri {
	/** A window: where the clerk stands, where one stands before it, the block of the glass. */
	record Sportello(Spot dietro, Spot davanti, BlockPos vetro) {
	}

	/** An office on a day. */
	static final class Aperto {
		final Sede sede;
		final long giorno;
		Fila fila;
		List<Sportello> sportelli = List.of();
		List<Spot> sedie = List.of();
		boolean letto;
		/** Which chair who waits has, by their number. */
		final Map<Integer, Integer> posti = new HashMap<>();
		final Map<Integer, Integer> scritti = new HashMap<>();
		final Set<Integer> dentro = new HashSet<>();
		int detto;
		UUID alCaffe;

		Aperto(Sede sede, long giorno) {
			this.sede = sede;
			this.giorno = giorno;
		}

		double lontano(double x, double z) {
			return sportelli.stream().mapToDouble(s -> Math.hypot(s.vetro.getX() + 0.5 - x, s.vetro.getZ() + 0.5 - z)).min().orElse(Math.hypot(sede.x() - x, sede.z() - z));
		}
	}

	private static final String T = "trapani_mafia.fila.", IMPIEGATO = "impiegato", CODA = "coda";
	private static final int VEDE = 64, SENTE = 18;
	private static final Map<String, Aperto> APERTI = new HashMap<>();
	/** In which office a player has a number; who they are there. */
	private static final Map<UUID, String> DOVE = new HashMap<>();
	private static final Map<UUID, Integer> CHI = new HashMap<>();
	private static final Map<UUID, Messaggi.InFila> MANDATO = new HashMap<>();
	private static int prossimo = -1;

	private Uffici() {
	}

	static void clear() {
		APERTI.clear();
		DOVE.clear();
		CHI.clear();
		MANDATO.clear();
		Furbi.clear();
		prossimo = -1;
	}

	static void register() {
		Uffici one = new Uffici();
		Usi.numeri = one;
		DialogueOptions.register(one);
		Usi.AL_LAVORO.add(e -> Custodi.ruolo(e.residentId()).equals(IMPIEGATO));
		Usi.SPORTELLO.add((p, level, pos, state) -> {
			Aperto a = presso(pos);
			return a != null && a.sede.tipo() != Tipo.ANAGRAFE && apre(p, a);
		});
		Usi.COMUNE.add(p -> { // the last of those who have something to do at the window of a town hall
			Aperto a = presso(p.blockPosition());
			return a != null && a.sede.tipo() == Tipo.ANAGRAFE && apre(p, a);
		});
		Programme.register((r, day, hour) -> {
			for (Aperto a : APERTI.values()) {
				if (a.alCaffe != null && a.alCaffe.equals(r.id()) && a.fila.caffe(0, hour)) {
					return new Programme.Duty(Activity.BAR, r.habits().barX(), r.habits().barZ());
				}
			}
			return null;
		});
	}

	private static boolean apre(ServerPlayer p, Aperto a) {
		Pagine.mostra(p, a.sede.tipo().key() + "_sportello:");
		return true;
	}

	private static int chi(ServerPlayer p) {
		return CHI.computeIfAbsent(p.getUUID(), k -> prossimo--);
	}

	/** The office whose windows are about a place, or null. */
	private static Aperto presso(BlockPos at) {
		Aperto best = null;
		for (Aperto a : APERTI.values()) {
			if (a.sportelli.stream().anyMatch(s -> Math.abs(s.vetro.getY() - at.getY()) <= 4) && a.lontano(at.getX() + 0.5, at.getZ() + 0.5) < 26 && (best == null || a.lontano(at.getX(), at.getZ()) < best.lontano(at.getX(), at.getZ()))) {
				best = a;
			}
		}
		return best;
	}

	/** The office of a kind at one of whose windows a player is being looked after now, or null. */
	static Sede allo(ServerPlayer p, Tipo t) {
		Aperto a = DOVE.containsKey(p.getUUID()) ? APERTI.get(DOVE.get(p.getUUID())) : null;
		Posto mine = a == null || a.sede.tipo() != t ? null : a.fila.di(chi(p));
		return mine == null || !mine.presente || a.lontano(p.getX(), p.getZ()) > 6 ? null : a.sede;
	}

	/** Who is behind the glass a player is at, or null. */
	static CittadinoEntity impiegato(ServerPlayer p) {
		return p.level().getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(4, 2, 4), e -> e.resident() != null && (Custodi.ruolo(e.residentId()).equals(IMPIEGATO) || e.activity() == Activity.WORK && e.occasion() == null)).stream()
				.min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
	}

	/** Those who wait now where a player waits: their people, the next one first. */
	static List<CittadinoEntity> compagni(ServerPlayer p) {
		Aperto a = DOVE.containsKey(p.getUUID()) ? APERTI.get(DOVE.get(p.getUUID())) : null;
		return a == null ? List.of() : a.fila.attesa().stream().filter(q -> !q.giocatore()).map(q -> Vita.al(chiave(a, q))).filter(java.util.Objects::nonNull).toList();
	}

	static Aperto dove(ServerPlayer p) {
		return DOVE.containsKey(p.getUUID()) ? APERTI.get(DOVE.get(p.getUUID())) : null;
	}

	static int mio(ServerPlayer p) {
		return chi(p);
	}

	static String chiave(Aperto a, Posto q) {
		return CODA + "/" + a.sede.id() + "/" + a.giorno + "/" + q.chi;
	}

	// ------------------------------------------------------------------ the machine and the windows

	@Override
	public boolean numero(ServerPlayer p, ServerLevel level, BlockPos machine) {
		Aperto a = presso(machine);
		if (a == null) {
			return false;
		}
		double hour = Vita.ora(p);
		int me = chi(p);
		Posto mine = a.fila.di(me);
		if (mine == null) {
			if (!a.fila.aperto(hour)) {
				Vita.sotto(p, ChatFormatting.GRAY, "fila.chiuso");
				return true;
			}
			mine = a.fila.prende(me, hour);
			if (mine == null) {
				Vita.sotto(p, ChatFormatting.GOLD, "fila.finiti");
				return true;
			}
			String other = DOVE.put(p.getUUID(), a.sede.id());
			if (other != null && !other.equals(a.sede.id()) && APERTI.get(other) != null) { // one place at a time, and only once there is another
				APERTI.get(other).fila.lascia(me);
			}
			level.playSound(null, machine, QuotidianoSuoni.BIGLIETTO, SoundSource.BLOCKS, 0.8f, 1);
		}
		int before = a.fila.davantiA(me);
		Vita.sotto(p, ChatFormatting.WHITE, before < 0 ? "fila.tocca" : before == 0 ? "fila.numero.prossimo" : "fila.numero", mine.numero, before < 0 ? mine.sportello + 1 : before, a.fila.minuti(me));
		return true;
	}

	@Override
	public Usi.Turno turno(ServerPlayer p, ServerLevel level, BlockPos window) {
		Aperto a = presso(window);
		if (a == null) {
			return Usi.Turno.ALTROVE;
		}
		double hour = Vita.ora(p);
		int me = chi(p);
		Posto mine = a.fila.di(me);
		if (mine == null && a.fila.attesa().isEmpty() && a.fila.distribuisce(hour) && libero(a, hour)) { // nobody: one is waved forward
			mine = a.fila.prende(me, hour);
			DOVE.put(p.getUUID(), a.sede.id());
			a.fila.avanza(hour + 0.034);
		}
		if (mine == null) {
			return Usi.Turno.SENZA;
		}
		if (mine.sportello < 0) {
			return Usi.Turno.ASPETTA;
		}
		if (mine.sportello < a.sportelli.size()) {
			BlockPos theirs = a.sportelli.get(mine.sportello).vetro;
			boolean another = a.sportelli.stream().anyMatch(s -> s.vetro.distSqr(window) < theirs.distSqr(window));
			if (another) {
				Vita.sotto(p, ChatFormatting.GOLD, "fila.altro", mine.sportello + 1);
				return Usi.Turno.ASPETTA;
			}
		}
		a.fila.presenta(me);
		return Usi.Turno.MIO;
	}

	private static boolean libero(Aperto a, double hour) {
		for (int k = 0; k < a.fila.sportelli(); k++) {
			if (a.fila.allo(k) == null && !a.fila.caffe(k, hour)) {
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean inFila(ServerPlayer p) {
		Aperto a = dove(p);
		return a != null && a.fila.di(chi(p)) != null;
	}

	@Override
	public boolean tocca(ServerPlayer p) {
		Aperto a = dove(p);
		Posto mine = a == null ? null : a.fila.di(chi(p));
		if (mine == null || mine.sportello < 0) {
			return false;
		}
		a.fila.lascia(chi(p));
		return true;
	}

	// ------------------------------------------------------------------ every second

	static void tick(ServerLevel city, long day, double hour) {
		for (ServerPlayer p : city.players()) {
			for (Sede s : Sede.vicine(p.getX(), p.getZ(), VEDE)) {
				double[] h = s.ore(day);
				if (!APERTI.containsKey(s.id()) && h.length > 0 && hour >= h[0] - 0.4 && hour < h[h.length - 1] + 1) {
					APERTI.put(s.id(), new Aperto(s, day));
				}
			}
		}
		for (Aperto a : List.copyOf(APERTI.values())) {
			boolean kept = DOVE.containsValue(a.sede.id());
			boolean seen = city.players().stream().anyMatch(p -> Math.hypot(p.getX() - a.sede.x(), p.getZ() - a.sede.z()) < VEDE * 1.6);
			double[] h = a.sede.ore(day);
			if (a.giorno != day || !seen && !kept || h.length == 0 || hour > h[h.length - 1] + 1.3) {
				chiude(a);
				continue;
			}
			if (!a.letto && !legge(city, a)) {
				continue;
			}
			a.fila.avanza(hour);
			if (seen) {
				gente(city, a, day, hour);
				cartelli(city, a, hour);
			}
		}
		for (ServerPlayer p : city.players()) {
			mio(p, hour);
			Furbi.tick(p, dove(p), hour);
		}
	}

	private static void chiude(Aperto a) {
		APERTI.remove(a.sede.id());
		DOVE.values().removeIf(a.sede.id()::equals);
	}

	/** Reads where the windows and the chairs are, once the plan of the building is there. */
	private static boolean legge(ServerLevel city, Aperto a) {
		Premises.Place in = Premises.at(a.sede.x(), a.sede.z(), Util.backgroundExecutor());
		if (in == null || in.posts().stream().anyMatch(s -> city.getChunkSource().getChunkNow(s.x() >> 4, s.z() >> 4) == null)) {
			return false;
		}
		List<Sportello> windows = new ArrayList<>();
		Set<Long> before = new HashSet<>();
		for (Spot s : in.posts()) {
			BlockPos glass = new BlockPos(s.x() + s.dx(), s.y(), s.z() + s.dz());
			if (BuiltInRegistries.BLOCK.getKey(city.getBlockState(glass).getBlock()).getPath().equals("sportello")) {
				Spot front = new Spot(s.x() + 2 * s.dx(), s.y(), s.z() + 2 * s.dz(), s.way() + 2 & 3, false);
				if (windows.size() < a.sede.tipo().regola().sportelli()) { // the row knows only as many windows as this kind of office opens: the others stay shut
					windows.add(new Sportello(s, front, glass));
				}
				before.add(BlockPos.asLong(front.x(), 0, front.z()));
			}
		}
		a.sportelli = List.copyOf(windows);
		a.sedie = in.guests().stream().filter(s -> !before.contains(BlockPos.asLong(s.x(), 0, s.z()))).sorted(Comparator.comparing((Spot s) -> !s.seat()).thenComparingDouble(s -> a.lontano(s.x() + 0.5, s.z() + 0.5))).limit(26).toList();
		a.fila = a.sede.fila(a.giorno, Math.max(1, windows.size()));
		a.letto = true;
		return true;
	}

	/** Who may be one of those who wait. */
	static Predicate<Resident> puo(Tipo t, int which, long day) {
		return switch (t) {
			case POSTA -> Math.floorMod(which * 37, 100) < Pensioni.pensionati(day) ? r -> r.profession() == Profession.PENSIONATO && r.faction.isEmpty() && (which % 4 == 0 || Pensioni.oggi(r.identity().lastName(), day)) : Custodi.ADULTI;
			case CAF -> which % 3 == 0 ? r -> r.profession() == Profession.PENSIONATO && r.faction.isEmpty() : Custodi.ADULTI;
			case IMPIEGO -> r -> r.profession() == Profession.DISOCCUPATO && r.faction.isEmpty() && r.identity().age() >= 18;
			case ANAGRAFE -> which % 4 == 1 ? r -> r.profession() == Profession.PENSIONATO && r.faction.isEmpty() : Custodi.ADULTI;
		};
	}

	private static void gente(ServerLevel city, Aperto a, long day, double hour) {
		boolean open = a.fila.aperto(hour);
		for (int k = 0; k < a.sportelli.size(); k++) { // behind the glass: who works there, or somebody of ours
			Sportello s = a.sportelli.get(k);
			String key = IMPIEGATO + "/" + a.sede.id() + "/" + k;
			if (DietroIlVetro.finestra(a.sede.id()) == k) { // a player sits there this morning
				Custodi.lascia(key);
				continue;
			}
			boolean coffee = a.fila.caffe(k, hour);
			List<CittadinoEntity> real = city.getEntitiesOfClass(CittadinoEntity.class, new AABB(new BlockPos(s.dietro.x(), s.dietro.y(), s.dietro.z())).inflate(1.1, 1, 1.1), e -> e.resident() != null && e.activity() == Activity.WORK
					&& !Custodi.ruolo(e.residentId()).equals(IMPIEGATO));
			if (coffee) {
				a.alCaffe = a.alCaffe == null && !real.isEmpty() ? real.getFirst().residentId() : a.alCaffe;
				Custodi.lascia(key);
			} else if (!open) {
				Custodi.lascia(key);
			} else if (real.isEmpty()) {
				Posto with = a.fila.allo(k);
				Custodi.tiene(city, key, 6_000, r -> r.profession() == Profession.IMPIEGATO && Custodi.ADULTI.test(r), s.dietro.x(), s.dietro.y(), s.dietro.z(), s.dietro.way(), null, null, null,
						with == null ? Gesto.LEGGE : city.getGameTime() / 90 % 3 == 0 ? Gesto.TIMBRA : city.getGameTime() / 90 % 3 == 1 ? Gesto.SCRIVE : Gesto.BATTE_A_MACCHINA);
			}
		}
		Set<Integer> now = new HashSet<>();
		int shown = 0;
		for (Posto q : a.fila.attesa()) {
			if (q.giocatore() || shown >= a.sedie.size() || shown >= 14) {
				continue;
			}
			shown++;
			now.add(q.chi);
			Integer seat = a.posti.get(q.chi);
			if (seat == null) {
				seat = 0;
				while (a.posti.containsValue(seat)) {
					seat++;
				}
				if (seat >= a.sedie.size()) {
					continue;
				}
				a.posti.put(q.chi, seat);
			}
			Spot at = a.sedie.get(seat);
			int mood = Math.floorMod(q.chi * 7 + (int) (city.getGameTime() / 200), 6);
			Custodi.tiene(city, chiave(a, q), 1_100, puo(a.sede.tipo(), q.chi, day), at.x(), at.y(), at.z(), at.way(), null, null, q.chi % 3 == 0 ? Accessorio.FASCICOLO : null,
					mood == 0 ? Gesto.GUARDA_OROLOGIO : mood == 1 ? Gesto.TELEFONO : mood == 2 ? Gesto.CHIACCHIERA : mood == 3 && it.trapanimafia.realestate.abitare.Utenze.estate(day) ? Gesto.SVENTOLA : null);
		}
		for (int k = 0; k < a.sportelli.size() && k < a.fila.sportelli(); k++) {
			Posto q = a.fila.allo(k);
			if (q != null && !q.giocatore()) {
				now.add(q.chi);
				a.posti.remove(q.chi);
				Spot at = a.sportelli.get(k).davanti;
				CittadinoEntity e = Custodi.tiene(city, chiave(a, q), 1_100, puo(a.sede.tipo(), q.chi, day), at.x(), at.y(), at.z(), at.way(), null, null, null, null);
				if (e != null && !e.speaking() && e.getRandom().nextInt(9) == 0) {
					Vita.dice(e, "fila.pratica." + a.sede.tipo().key() + "." + a.fila.pratica(q.chi, PRATICHE));
				}
			}
		}
		for (int gone : List.copyOf(a.dentro)) {
			if (!now.contains(gone)) {
				Custodi.lascia(CODA + "/" + a.sede.id() + "/" + a.giorno + "/" + gone);
				a.posti.remove(gone);
				a.dentro.remove(gone);
			}
		}
		a.dentro.addAll(now);
	}

	/** How many things there are to come for at each kind of office. */
	static final int PRATICHE = 6;

	/** The number over each window, the card of who is at the bar, the chime. */
	private static void cartelli(ServerLevel city, Aperto a, double hour) {
		double[] h = a.sede.ore(a.giorno);
		for (int k = 0; k < a.sportelli.size(); k++) {
			Sportello s = a.sportelli.get(k);
			String id = "numero/" + a.sede.id() + "/" + k;
			if (!SetUps.up(id)) {
				SetUps.add(new SetUps.SetUp(id, s.vetro.getX(), s.vetro.getZ(), h[0] - 0.3, h[h.length - 1] + 1.2, () -> new Pieces().add("display_sportello", s.vetro.getX(), s.vetro.getY() + 2, s.vetro.getZ(), s.dietro.way()).blocks()));
			}
			Posto q = a.fila.allo(k);
			int number = q == null ? a.scritti.getOrDefault(k, 0) : q.numero;
			if (number > 0 && city.getBlockEntity(s.vetro.above(2)) instanceof ScrittaEntity words && !words.lines().equals(List.of(String.valueOf(number)))) {
				words.write(List.of(String.valueOf(number)), 0, "");
				a.scritti.put(k, number);
			}
		}
		String card = "caffe/" + a.sede.id();
		if (a.fila.caffe(0, hour) && !a.sportelli.isEmpty() && !SetUps.up(card)) {
			Spot at = a.sportelli.getFirst().davanti;
			double[] c = a.sede.tipo().regola().caffe();
			SetUps.add(new SetUps.SetUp(card, at.x(), at.z(), c[0], c[0] + c[1] / 60, () -> new Pieces().add("cartello_torno_subito", at.x(), at.y() + 1, at.z(), at.way() + 2 & 3).blocks()));
		}
		if (a.fila.chiamato() != a.detto) {
			a.detto = a.fila.chiamato();
			int window = 0;
			for (int k = 0; k < a.fila.sportelli(); k++) {
				window = a.fila.allo(k) != null && a.fila.allo(k).numero == a.detto ? k : window;
			}
			if (!a.sportelli.isEmpty()) {
				city.playSound(null, a.sportelli.get(Math.min(window, a.sportelli.size() - 1)).vetro.above(2), QuotidianoSuoni.CAMPANELLO, SoundSource.BLOCKS, 0.7f, 1);
			}
			for (ServerPlayer p : city.players()) {
				if (a.lontano(p.getX(), p.getZ()) < SENTE && a.sportelli.stream().anyMatch(s -> Math.abs(s.vetro.getY() - p.getY()) < 4) && !inFilaQui(p, a)) {
					Vita.sotto(p, ChatFormatting.GRAY, "fila.chiama", a.detto, window + 1);
				}
			}
		}
	}

	private static boolean inFilaQui(ServerPlayer p, Aperto a) {
		return a.sede.id().equals(DOVE.get(p.getUUID()));
	}

	/** What a player with a number has to know, on the ticket at the top of the screen. */
	private static void mio(ServerPlayer p, double hour) {
		Aperto a = dove(p);
		Posto mine = a == null || a.fila == null ? null : a.fila.di(chi(p));
		Messaggi.InFila was = MANDATO.get(p.getUUID());
		if (mine == null) {
			if (DOVE.remove(p.getUUID()) != null && was != null && was.sportello() > 0 && !was.presente()) {
				Vita.scrive(p, ChatFormatting.GOLD, "fila.passato", was.numero());
			}
			if (was != null) {
				MANDATO.remove(p.getUUID());
				manda(p, Messaggi.InFila.NIENTE);
			}
			return;
		}
		if (mine.sportello >= 0 && !mine.presente && (was == null || was.sportello() == 0)) {
			Vita.suona(p, QuotidianoSuoni.CAMPANELLO, 0.8f, 1.12f);
			Vita.scrive(p, ChatFormatting.GREEN, "fila.tocca", mine.numero, mine.sportello + 1);
		}
		if (mine.presente && a.lontano(p.getX(), p.getZ()) > 7) { // they have done, or have had enough
			a.fila.lascia(chi(p));
			return;
		}
		Messaggi.InFila now = new Messaggi.InFila(mine.numero, a.fila.chiamato(), Math.max(0, a.fila.davantiA(chi(p))), mine.sportello >= 0 ? 0 : a.fila.minuti(chi(p)), mine.sportello + 1, mine.presente);
		if (!now.equals(was)) {
			MANDATO.put(p.getUUID(), now);
			manda(p, now);
		}
	}

	private static void manda(ServerPlayer p, Messaggi.InFila what) {
		if (ServerPlayNetworking.canSend(p, Messaggi.InFila.TYPE)) {
			ServerPlayNetworking.send(p, what);
		}
	}

	// ------------------------------------------------------------------ a word with who is behind the glass

	static Aperto aperto(String id) {
		return APERTI.get(id);
	}

	static Aperto lavora(CittadinoEntity npc) {
		if (!Custodi.ruolo(npc.residentId()).equals(IMPIEGATO) && (npc.activity() != Activity.WORK || npc.occasion() != null)) {
			return null;
		}
		Aperto a = presso(npc.blockPosition());
		return a != null && a.sportelli.stream().anyMatch(s -> Math.hypot(s.dietro.x() + 0.5 - npc.getX(), s.dietro.z() + 0.5 - npc.getZ()) < 1.6) ? a : null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Aperto a = lavora(npc);
		if (a != null) {
			out.add(new DialogueOptions.Option("ufficio/serve", Component.translatable(T + "opzione.serve"), 20));
			return;
		}
		if (Custodi.ruolo(npc.residentId()).equals(CODA)) {
			out.add(new DialogueOptions.Option("ufficio/aspetta", Component.translatable(T + "opzione.aspetta"), 20));
			Aperto here = dove(p);
			Posto mine = here == null ? null : here.fila.di(chi(p));
			if (mine != null && mine.sportello < 0 && r.identity().age() >= 60 && dietro(here, mine, r.id()) != null) {
				out.add(new DialogueOptions.Option("ufficio/scambia", Component.translatable(T + "opzione.scambia", mine.numero), 21));
			}
			if (mine != null && mine.sportello < 0 && here.fila.davantiA(mine.chi) > 0 && !Furbi.provato(p)) {
				out.add(new DialogueOptions.Option("ufficio/furbo", Component.translatable(T + "opzione.furbo"), 22));
			}
		}
	}

	/** Who waits behind a player, if it is this one. */
	private static Posto dietro(Aperto a, Posto mine, UUID who) {
		for (Posto q : a.fila.attesa()) {
			if (!q.giocatore() && q.numero > mine.numero && who.equals(Custodi.chi(chiave(a, q)))) {
				return q;
			}
		}
		return null;
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		switch (id) {
			case "ufficio/serve" -> {
				Aperto a = lavora(npc);
				if (a == null) {
					return null;
				}
				Sportello s = a.sportelli.stream().min(Comparator.comparingDouble(q -> Math.hypot(q.dietro.x() + 0.5 - npc.getX(), q.dietro.z() + 0.5 - npc.getZ()))).orElseThrow();
				Usi.Turno t = new Uffici().turno(p, p.level(), s.vetro);
				if (t != Usi.Turno.MIO) {
					return DialogueOptions.Reply.of(Spoken.key(T + (t == Usi.Turno.SENZA ? "serve.numero" : "serve.aspetti")));
				}
				apre(p, a);
				return new DialogueOptions.Reply(Spoken.key(T + "serve.prego"), true);
			}
			case "ufficio/aspetta" -> {
				Aperto a = presso(npc.blockPosition());
				int which = a == null ? 0 : a.fila.attesa().stream().filter(q -> r.id().equals(Custodi.chi(chiave(a, q)))).findFirst().map(q -> a.fila.pratica(q.chi, PRATICHE)).orElse(0);
				if (a != null && a.sede.tipo() == Tipo.POSTA && r.profession() == Profession.PENSIONATO && !Pensioni.oggi(r.identity().lastName(), a.giorno)) {
					return DialogueOptions.Reply.of(Spoken.key(T + "pensione.sbagliato", String.valueOf(Pensioni.iniziale(r.identity().lastName())), "trapani_mafia.giorno." + CityCalendar.weekday(Pensioni.prossimo(r.identity().lastName(), a.giorno))));
				}
				return DialogueOptions.Reply.of(Spoken.key(T + "aspetta." + which));
			}
			case "ufficio/furbo" -> {
				Spoken said = Furbi.prova(p, npc);
				return said == null ? null : DialogueOptions.Reply.of(said);
			}
			case "ufficio/scambia" -> {
				Aperto a = dove(p);
				Posto mine = a == null ? null : a.fila.di(chi(p)), theirs = mine == null ? null : dietro(a, mine, r.id());
				if (theirs == null || !a.fila.scambia(chi(p), theirs.chi)) {
					return null;
				}
				Vita.affetto(p, r, 4);
				npc.gesture(Gesto.STRETTA_DI_MANO);
				return DialogueOptions.Reply.of(Spoken.key(T + "scambiato", theirs.numero));
			}
			default -> {
				return null;
			}
		}
	}
}
