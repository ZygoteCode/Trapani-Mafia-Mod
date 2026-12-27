package it.trapanimafia.quotidiano.sport;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.sport.Filo.Basta;
import it.trapanimafia.quotidiano.sport.Filo.Fare;
import it.trapanimafia.quotidiano.sport.Filo.Modo;
import it.trapanimafia.quotidiano.sport.Filo.Palla;
import it.trapanimafia.quotidiano.sport.Filo.Quadro;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Carrozzine;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityTerrain;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * A match at a pitch (phase 32 [NC3-103]): every place is held by somebody of the census who lives near and is free at that hour; a player asks one of them for their place, and gives it back by going away. The one who gave it stays beside
 * the line and looks on. What the ball does, each game says for itself; here is who plays, what is seen of it and how one comes in and goes out. Server thread.
 */
abstract class Incontro {
	/** From how far a match is alive; how far beyond the lines one may go before one has left; from how far one is told the count. */
	static final double LONTANO = 84, FUORI = 8, GUARDA = 24;
	private static final int PAUSA = 20 * 8;
	private static final double VICINI = 1_700;

	/** One of the places. */
	final class Posto {
		final int n;
		/** Who of us holds it, or null. */
		ServerPlayer p;
		/** Who lives here and holds it, or has given it. */
		CittadinoEntity e;
		Gesto abitudine;
		private long lontano = -1;
		private Quadro detto;

		Posto(int n) {
			this.n = n;
		}

		String nome() {
			return p != null ? p.getGameProfile().name() : e == null || e.resident() == null ? "…" : e.resident().identity().firstName();
		}

		boolean pronto() {
			return p != null || e != null && !e.isRemoved();
		}
	}

	final Campi.Voce voce;
	final Campo campo;
	final Posto[] posti;
	private final Map<Integer, Palla> palle = new HashMap<>();
	private final Set<UUID> sanno = new HashSet<>();
	/** Which three hours of the day it is: with them the people change. */
	private String turno = "";
	private ServerLevel citta;
	private long riprende = 0;
	/** Since when one of us has been waiting for somebody who does not come; for how long one waits. */
	private long manca = -1;
	private static final int PAZIENZA = 400;
	private boolean aperta;
	/** What there is to know now, and until when. */
	private Component parola = Component.empty();
	private long parolaFino;
	private List<String> detti = List.of();

	Incontro(Campi.Voce voce, Campo campo, int places) {
		this.voce = voce;
		this.campo = campo;
		posti = new Posto[places];
		for (int k = 0; k < places; k++) {
			posti[k] = new Posto(k);
		}
	}

	// ------------------------------------------------------------------ what each game says

	/** It begins, or begins again. */
	abstract void avvia(ServerLevel city, long now);

	/** A tick of it. */
	abstract void passo(ServerLevel city, long now);

	/** Where somebody is: x, height of the feet, z on the map, and which way they look. */
	abstract double[] dove(int n, long now);

	/** Where they wait before it begins, in the measures of the pitch. */
	abstract double[] casa(int n);

	/** Which side has won, or -1. */
	abstract int vince();

	/** On which side a place is. */
	abstract int parte(int n);

	/** The count of a side as one calls it. */
	abstract String punti(int side);

	/** What the keys do now for who holds a place, and when. */
	abstract Quadro quadro(int n, long now);

	abstract void tasto(int n, Filo.Tasto key, long now);

	abstract Abito abito(int n);

	Accessorio inMano(int n) {
		return null;
	}

	/** Who may play it. */
	boolean adatto(Resident r) {
		int age = r.identity().age();
		return age >= voce.sport().giovane && age <= voce.sport().vecchio && !Carrozzine.usa(r);
	}

	/** By the name under which it is remembered. */
	String gioco() {
		return voce.sport().id();
	}

	/** It is over: what more there is to say to a player who has played. */
	void dopo(ServerPlayer p, boolean won) {
	}

	// ------------------------------------------------------------------ the tools of the games

	double[] mondo(double u, double v, double high, double du, double dv) {
		double[] at = campo.mondo(u, v);
		return new double[] {at[0], piano(at[0], at[1]) + high, at[1], campo.verso(du, dv)};
	}

	/** How high the feet are at a point: on the ground of the town, unless one plays under a roof. */
	double piano(double x, double z) {
		return CityTerrain.standY((int) Math.floor(x), (int) Math.floor(z));
	}

	/** Somebody does something once. */
	void fa(int n, Gesto what) {
		Posto p = posti[n];
		if (p.p != null) {
			Corpo.fa(p.p, what);
		} else if (p.e != null) {
			p.e.gesture(what);
		}
	}

	/** From now on, until something else. */
	void tiene(int n, Gesto what) {
		Posto p = posti[n];
		if (p.abitudine != what) {
			p.abitudine = what;
			if (p.p == null && p.e != null) {
				p.e.habit(what);
			}
		}
		if (p.p != null) {
			Corpo.tiene(p.p, what);
		}
	}

	/** The number of the body that holds a place; -1 when there is none. */
	int corpo(int n) {
		return posti[n].p != null ? posti[n].p.getId() : posti[n].e != null ? posti[n].e.getId() : -1;
	}

	/** A ball of the match is so from now on: told to who is near, when it is news. */
	void palla(ServerLevel city, int number, String thing, Modo how, int holder, Volo flight) {
		Palla p = new Palla(voce.id(), number, thing, how, holder, flight);
		if (!p.equals(palle.put(number, p))) {
			for (UUID id : sanno) {
				if (city.getPlayerByUUID(id) instanceof ServerPlayer who) {
					ServerPlayNetworking.send(who, p);
				}
			}
		}
	}

	void suona(ServerLevel city, SoundEvent what, double u, double v, float loud, float pitch) {
		double[] at = campo.mondo(u, v);
		city.playSound(null, at[0], campo.y() + 1, at[1], what, SoundSource.NEUTRAL, loud, pitch * (0.96f + city.getRandom().nextFloat() * 0.08f));
	}

	/** A word in the middle, for who plays: for two seconds. */
	void parola(long now, String key, Object... args) {
		parola = Component.translatable("trapani_mafia.sport." + key, args);
		parolaFino = now + 40;
	}

	Component parola(long now) {
		return now < parolaFino ? parola : Component.empty();
	}

	List<String> nomi() {
		List<String> out = new ArrayList<>();
		for (int side = 0; side < 2; side++) {
			StringBuilder s = new StringBuilder();
			int many = 0;
			for (Posto p : posti) {
				if (parte(p.n) == side && many++ < 2) {
					s.append(s.isEmpty() ? "" : ", ").append(p.nome());
				}
			}
			out.add(many > 2 ? s + "…" : s.toString());
		}
		return out;
	}

	Quadro quadro(int n, Fare what, long now, double u, double v, long when, float wide) {
		double[] at = campo.mondo(u, v);
		return new Quadro(voce.id(), voce.sport(), n, what, nomi(), List.of(punti(0), punti(1)), parola(now), at[0], campo.y(), at[1], when, wide);
	}

	/** How good somebody who lives here is: as good as the player before them needs; among themselves, each as they are. */
	double grado(int n) {
		double g = 0;
		int many = 0;
		for (Posto p : posti) {
			if (p.p != null && parte(p.n) != parte(n)) {
				g += Carriera.grado(p.p, gioco());
				many++;
			}
		}
		if (many > 0) {
			return g / many;
		}
		Resident r = posti[n].e == null ? null : posti[n].e.resident();
		return 0.42 + (r == null ? 0 : Math.floorMod(r.id().getLeastSignificantBits() >> 5, 30L) / 100.0);
	}

	// ------------------------------------------------------------------ who is there

	boolean conGiocatori() {
		for (Posto p : posti) {
			if (p.p != null) {
				return true;
			}
		}
		return false;
	}

	int posto(ServerPlayer who) {
		for (Posto p : posti) {
			if (p.p == who) {
				return p.n;
			}
		}
		return -1;
	}

	/** The place somebody who lives here holds, or -1. */
	int posto(CittadinoEntity who) {
		for (Posto p : posti) {
			if (p.e == who) {
				return p.n;
			}
		}
		return -1;
	}

	/** Free of an evening, or of an afternoon: whoever is not at work, at school, in bed. */
	private static boolean libero(Resident r) {
		return r.faction.isEmpty() && (r.activity == Activity.HOME || r.activity == Activity.PASSEGGIATA || r.activity == Activity.FRESCO || r.activity == Activity.BAR || r.activity == Activity.MARE);
	}

	/** Every second: the bodies in their places. */
	void secondo(ServerLevel city, long day, double hour) {
		citta = city;
		String now = day % 100 + "-" + (int) (hour / 3);
		if (!conGiocatori() && (turno.isEmpty() || !turno.equals(now) && !aperta)) {
			turno = now;
		} else if (turno.isEmpty()) {
			turno = now;
		}
		for (Posto p : posti) {
			double[] home = p.p == null ? casa(p.n) : bordo(p.n);
			double[] at = campo.mondo(home[0], home[1]);
			int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]);
			int way = Math.floorMod(Math.round((campo.verso(-home[0], -home[1]) + 180) / 90), 4);
			CittadinoEntity e = Custodi.tiene(city, "gioca/" + voce.id() + "/" + p.n + "/" + turno, VICINI, r -> adatto(r) && libero(r), x, piano(x, z), z, way, abito(p.n), null, p.p == null ? inMano(p.n) : null,
					p.p == null ? p.abitudine : Gesto.BRACCIA_CONSERTE);
			if (e != p.e && p.e != null && !p.e.isRemoved()) {
				p.e.sciolto();
			}
			p.e = e;
		}
		// whoever has come near is told where the balls are, and the count
		Set<UUID> near = new HashSet<>();
		for (ServerPlayer who : city.players()) {
			if (Math.hypot(who.getX() - campo.x(), who.getZ() - campo.z()) < LONTANO) {
				near.add(who.getUUID());
				if (sanno.add(who.getUUID())) {
					palle.values().forEach(b -> ServerPlayNetworking.send(who, b));
				}
			}
		}
		for (UUID id : Set.copyOf(sanno)) {
			if (!near.contains(id)) {
				sanno.remove(id);
				if (city.getPlayerByUUID(id) instanceof ServerPlayer who) {
					ServerPlayNetworking.send(who, new Basta(voce.id()));
				}
			}
		}
		List<String> count = List.of(punti(0), punti(1));
		if (aperta && !count.equals(detti) || aperta && city.getGameTime() % 60 < 20) {
			detti = count;
			for (ServerPlayer who : city.players()) {
				if (posto(who) < 0 && Math.hypot(who.getX() - campo.x(), who.getZ() - campo.z()) < Math.max(GUARDA, campo.mezzo() + 10) && Partite.di(who) == null) {
					ServerPlayNetworking.send(who, quadro(-1, Fare.NIENTE, city.getGameTime(), 0, 0, 0, 0));
				}
			}
		}
	}

	/** Where who has given their place looks on from: beside the line, on their side. */
	private double[] bordo(int n) {
		return new double[] {(parte(n) == 0 ? -1 : 1) * (campo.mezzo() * 0.3 + 1.6 * n), campo.largo() + 2.2};
	}

	void tick(ServerLevel city, long now) {
		boolean ready = true;
		for (Posto p : posti) {
			if (p.p != null && fuori(p, now)) {
				esce(p, true);
			}
			ready &= p.pronto();
		}
		if (!ready) {
			manca = !conGiocatori() ? -1 : manca < 0 ? now : manca;
			if (aperta && now % 40 == 0 && !conGiocatori()) {
				chiudi(now);
			} else if (manca >= 0 && now - manca > PAZIENZA) { // nobody to play with today: one is not held there
				manca = -1;
				for (Posto p : posti) {
					if (p.p != null) {
						ServerPlayer who = p.p;
						esce(p, false);
						Vita.scrive(who, ChatFormatting.GOLD, "sport.manca_gente");
					}
				}
			}
			return;
		}
		manca = -1;
		if (!aperta) {
			if (now < riprende) {
				return;
			}
			aperta = true;
			avvia(city, now);
		}
		passo(city, now);
		for (Posto p : posti) {
			if (p.p == null) {
				double[] at = dove(p.n, now);
				p.e.condotto(at[0], at[1], at[2], (float) at[3]);
			} else {
				Quadro q = quadro(p.n, now);
				if (!Objects.equals(q, p.detto)) {
					p.detto = q;
					ServerPlayNetworking.send(p.p, q);
				}
			}
		}
		if (vince() >= 0) {
			finita(city, now);
		}
	}

	/** Whether a player has left: gone, dead, on something, far from the lines for two seconds. */
	private boolean fuori(Posto p, long now) {
		if (p.p.isRemoved() || p.p.hasDisconnected() || !p.p.isAlive() || p.p.isPassenger() || p.p.isSpectator() || p.p.level().dimension() != it.trapanimafia.world.TrapaniWorld.LEVEL) {
			return true;
		}
		double[] at = campo.campo(p.p.getX(), p.p.getZ());
		if (campo.dentro(at[0], at[1], FUORI) && Math.abs(p.p.getY() - campo.y()) < 6) {
			p.lontano = -1;
			return false;
		}
		p.lontano = p.lontano < 0 ? now : p.lontano;
		return now - p.lontano > 40;
	}

	/** A player takes a place: it begins again from nothing. */
	void entra(ServerPlayer who, int n, long now) {
		Posto p = posti[n];
		p.p = who;
		p.detto = null;
		p.lontano = -1;
		if (p.e != null) {
			p.e.sciolto();
			p.e.habit(Gesto.BRACCIA_CONSERTE);
			Vita.dice(p.e, "sport.pigghia_u_me_postu");
		}
		Accessorio lent = inMano(n);
		Corpo.presta(who, lent == null ? null : lent.id());
		chiudi(now);
		riprende = now + 50;
		Vita.scrive(who, ChatFormatting.GREEN, "sport.dentro." + gioco());
		parola(now, "si_comincia");
	}

	/** They give it back. */
	void esce(Posto p, boolean told) {
		ServerPlayer who = p.p;
		p.p = null;
		p.detto = null;
		p.abitudine = null;
		long now = campoOra(who);
		if (!who.hasDisconnected()) {
			Corpo.libera(who);
			ServerPlayNetworking.send(who, new Basta(voce.id()));
			sanno.remove(who.getUUID());
			if (told) {
				Vita.sotto(who, ChatFormatting.GRAY, "sport.uscito");
			}
		}
		if (p.e != null && !p.e.isRemoved()) {
			Vita.dice(p.e, "sport.torno_io");
		}
		chiudi(now);
		riprende = now + 80;
	}

	private static long campoOra(ServerPlayer who) {
		return who.level().getGameTime();
	}

	private void chiudi(long now) {
		aperta = false;
		for (Posto p : posti) {
			p.abitudine = null;
			if (p.e != null && !p.e.isRemoved()) {
				p.e.sciolto();
			}
		}
		if (citta != null) {
			for (Palla b : List.copyOf(palle.values())) {
				palla(citta, b.numero(), b.cosa(), Modo.VIA, -1, b.volo());
			}
		}
	}

	/** The last whistle. */
	private void finita(ServerLevel city, long now) {
		int won = vince();
		for (Posto p : posti) {
			boolean mine = parte(p.n) == won;
			fa(p.n, mine ? Gesto.APPLAUDE : Gesto.BRACCIA_CONSERTE);
			if (p.p == null) {
				continue;
			}
			Carriera.giocata(p.p, gioco(), mine);
			it.trapanimafia.quotidiano.voci.Gazzettino.partita(p.p, gioco(), mine, punti(parte(p.n)), punti(1 - parte(p.n)), Partite.dove(voce));
			Vita.scrive(p.p, mine ? ChatFormatting.GREEN : ChatFormatting.YELLOW, mine ? "sport.vinta" : "sport.persa", punti(parte(p.n)), punti(1 - parte(p.n)));
			for (Posto o : posti) { // whoever has played with somebody likes them a little more, whoever won
				if (o != p && o.p == null && o.e != null) {
					Vita.affetto(p.p, o.e.resident(), mine ? 1 : 2);
				}
			}
			for (Posto o : posti) {
				if (parte(o.n) != parte(p.n) && o.p == null) {
					Vita.dice(o.e, mine ? "sport.bravo" : "sport.offri_a_granita");
					break;
				}
			}
			dopo(p.p, mine);
			p.detto = null;
			ServerPlayNetworking.send(p.p, quadro(p.n, Fare.NIENTE, now, 0, 0, 0, 0));
		}
		aperta = false;
		riprende = now + PAUSA;
		for (Posto p : posti) {
			p.abitudine = null;
			if (p.e != null) {
				p.e.habit(null);
			}
		}
	}

	/** Nobody is near any more. */
	void via(ServerLevel city) {
		for (Posto p : posti) {
			if (p.p != null) {
				esce(p, false);
			}
			if (p.e != null && !p.e.isRemoved()) {
				p.e.sciolto();
			}
			Custodi.lascia("gioca/" + voce.id() + "/" + p.n + "/" + turno);
		}
		for (UUID id : sanno) {
			if (city.getPlayerByUUID(id) instanceof ServerPlayer who) {
				ServerPlayNetworking.send(who, new Basta(voce.id()));
			}
		}
		sanno.clear();
	}

	/** Whether it is being played now. */
	boolean aperta() {
		return aperta;
	}

	BlockPos centro() {
		return BlockPos.containing(campo.x(), campo.y(), campo.z());
	}

	long giorno(ServerLevel city) {
		return CityCalendar.day(city.getServer().overworld().getOverworldClockTime());
	}
}
