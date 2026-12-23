package it.trapanimafia.realestate.compra;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.Mortgage;
import it.trapanimafia.realestate.compra.Immobile.Difetto;
import it.trapanimafia.realestate.compra.Immobile.Documento;
import it.trapanimafia.realestate.compra.Immobile.Raggiro;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One home somebody is thinking of buying, from the advertisement to the keys (phase 21 [CI-3 to CI-10, CI-38 to CI-42]). What has been found out, what has been signed, what has been paid.
 * The time is in hours since the first midnight of the world. It never changes: every step gives a new one. Pure.
 */
public record Acquisto(Casa casa, Fase fase, double visita, boolean vista, Map<String, Double> carte, int offerte, long offerta, double risposta, long prezzo, long caparra, double limite, boolean trascritto,
					   double perizia, double denuncia) {
	/** Where one is. */
	public enum Fase {
		/** Looking at it: nothing is signed. */
		CERCA,
		/** An offer has been made and the seller is thinking. */
		ATTESA,
		/** The seller wants a price in between. */
		RILANCIO,
		/** Agreed on a price: now the preliminary. */
		ACCORDO,
		/** The preliminary is signed and the deposit paid: the deed within so many days. */
		PRELIMINARE,
		/** The deposit is gone, or stuck: who sold was no owner, or sold twice. */
		RAGGIRATO,
		/** It has been reported. */
		DENUNCIATO
	}

	/** The home, as it was advertised on the day it was looked at. */
	public record Casa(String key, String label, int metri, long base, int livelli, boolean storico, long giorno, int x, int z, int bancaX, int bancaZ) {
		public static final Codec<Casa> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("key").forGetter(Casa::key), Codec.STRING.fieldOf("label").forGetter(Casa::label), Codec.INT.fieldOf("metri").forGetter(Casa::metri),
				Codec.LONG.fieldOf("base").forGetter(Casa::base), Codec.INT.fieldOf("livelli").forGetter(Casa::livelli), Codec.BOOL.fieldOf("storico").forGetter(Casa::storico), Codec.LONG.fieldOf("giorno").forGetter(Casa::giorno),
				Codec.INT.fieldOf("x").forGetter(Casa::x), Codec.INT.fieldOf("z").forGetter(Casa::z), Codec.INT.fieldOf("banca_x").forGetter(Casa::bancaX), Codec.INT.fieldOf("banca_z").forGetter(Casa::bancaZ)).apply(i, Casa::new));

		public Immobile immobile() {
			return Immobile.di(key, metri, base, livelli, storico, giorno);
		}
	}

	public static final Codec<Acquisto> CODEC = RecordCodecBuilder.create(i -> i.group(Casa.CODEC.fieldOf("casa").forGetter(Acquisto::casa),
			Codec.STRING.xmap(Fase::valueOf, Fase::name).fieldOf("fase").forGetter(Acquisto::fase), Codec.DOUBLE.optionalFieldOf("visita", 0.0).forGetter(Acquisto::visita), Codec.BOOL.optionalFieldOf("vista", false).forGetter(Acquisto::vista),
			Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).optionalFieldOf("carte", Map.of()).forGetter(Acquisto::carte), Codec.INT.optionalFieldOf("offerte", 0).forGetter(Acquisto::offerte),
			Codec.LONG.optionalFieldOf("offerta", 0L).forGetter(Acquisto::offerta), Codec.DOUBLE.optionalFieldOf("risposta", 0.0).forGetter(Acquisto::risposta), Codec.LONG.optionalFieldOf("prezzo", 0L).forGetter(Acquisto::prezzo),
			Codec.LONG.optionalFieldOf("caparra", 0L).forGetter(Acquisto::caparra), Codec.DOUBLE.optionalFieldOf("limite", 0.0).forGetter(Acquisto::limite), Codec.BOOL.optionalFieldOf("trascritto", false).forGetter(Acquisto::trascritto),
			Codec.DOUBLE.optionalFieldOf("perizia", 0.0).forGetter(Acquisto::perizia), Codec.DOUBLE.optionalFieldOf("denuncia", 0.0).forGetter(Acquisto::denuncia)).apply(i, Acquisto::new));

	/** How long the seller thinks, how long whoever shows the home waits, in hours. */
	public static final double PENSA = 3, ASPETTA = 2.5;
	/** Within how many days one has to sign the preliminary, and then the deed. */
	public static final int GIORNI_ACCORDO = 5, GIORNI_ROGITO = 14;
	/** How long the surveyor of the bank and the complaint take, in days. */
	static final int GIORNI_PERIZIA = 2, GIORNI_DENUNCIA = 5;

	public static Acquisto nuovo(Casa home) {
		return new Acquisto(home, Fase.CERCA, 0, false, Map.of(), 0, 0, 0, 0, 0, 0, false, 0, 0);
	}

	public Immobile immobile() {
		return casa.immobile();
	}

	private Acquisto con(Fase f, int offers, long offer, double answer, long price) {
		return new Acquisto(casa, f, visita, vista, carte, offers, offer, answer, price, caparra, limite, trascritto, perizia, denuncia);
	}

	// ------------------------------------------------------------------ going to see it

	/** Whether homes are shown at an hour: from Monday to Saturday, morning and afternoon. */
	public static boolean siVisita(long day, double hour) {
		return CityCalendar.weekday(day) < 6 && !CityCalendar.holiday(day) && (hour >= 9 && hour < 13 || hour >= 16 && hour < 19);
	}

	/** The next appointment there is from an hour on: at ten or at half past four, and never sooner than in an hour. */
	public static double appuntamento(double now) {
		for (long day = (long) Math.floor(now / 24); ; day++) {
			for (double h : new double[] {10, 16.5}) {
				if (day * 24 + h >= now + 1 && siVisita(day, h)) {
					return day * 24 + h;
				}
			}
		}
	}

	/** Asks for a visit; null when nobody will show the home. */
	public Acquisto prenota(double now) {
		return immobile().raggiro() == Raggiro.FANTASMA ? null : new Acquisto(casa, fase, appuntamento(now), vista, carte, offerte, offerta, risposta, prezzo, caparra, limite, trascritto, perizia, denuncia);
	}

	/** Whether somebody is before the door with the keys. */
	public boolean attende(double now) {
		return visita > 0 && !vista && now >= visita - 0.25 && now < visita + ASPETTA;
	}

	public Acquisto visitata() {
		return new Acquisto(casa, fase, 0, true, carte, offerte, offerta, risposta, prezzo, caparra, limite, trascritto, perizia, denuncia);
	}

	/** The appointment went by and nobody came. */
	public Acquisto saltata() {
		return new Acquisto(casa, fase, 0, vista, carte, offerte, offerta, risposta, prezzo, caparra, limite, trascritto, perizia, denuncia);
	}

	// ------------------------------------------------------------------ the papers

	public Acquisto chiede(Documento paper, double now) {
		Map<String, Double> all = new HashMap<>(carte);
		all.putIfAbsent(paper.name(), now + paper.giorni * 24.0);
		return new Acquisto(casa, fase, visita, vista, Map.copyOf(all), offerte, offerta, risposta, prezzo, caparra, limite, trascritto, perizia, denuncia);
	}

	/** Whether a paper has come. */
	public boolean ha(Documento paper, double now) {
		return carte.getOrDefault(paper.name(), Double.MAX_VALUE) <= now;
	}

	/** What one knows to be wrong with the home by now. */
	public List<Difetto> noti(double now) {
		Immobile h = immobile();
		List<Difetto> out = new ArrayList<>(vista ? h.visibili() : List.of());
		for (Documento paper : Documento.values()) {
			if (ha(paper, now)) {
				out.addAll(h.mostra(paper));
			}
		}
		return out;
	}

	/** Whether the papers say that who sells may not. */
	public boolean smascherato(double now) {
		Raggiro r = immobile().raggiro();
		return r.carta != null && ha(r.carta, now);
	}

	// ------------------------------------------------------------------ the bargaining

	public Acquisto offre(long offer, double now) {
		return fase == Fase.CERCA || fase == Fase.RILANCIO ? con(Fase.ATTESA, offerte + 1, offer, now + PENSA, 0) : this;
	}

	/** What the seller answers when the time has come. */
	public Acquisto risponde(double now) {
		if (fase != Fase.ATTESA || now < risposta) {
			return this;
		}
		Immobile h = immobile();
		if (h.raggiro() != Raggiro.NESSUNO) { // who only wants the deposit finds every price good
			return con(Fase.ACCORDO, offerte, offerta, 0, offerta).scade(now);
		}
		Trattativa.Risposta r = Trattativa.risponde(h, offerta, noti(now), offerte - 1);
		return switch (r.esito()) {
			case ACCETTA -> con(Fase.ACCORDO, offerte, offerta, 0, offerta).scade(now);
			case RILANCIA -> con(Fase.RILANCIO, offerte, offerta, 0, r.prezzo());
			case RIFIUTA -> con(Fase.CERCA, offerte, offerta, 0, 0);
		};
	}

	/** Takes the price in between. */
	public Acquisto accetta(double now) {
		return fase == Fase.RILANCIO ? con(Fase.ACCORDO, offerte, prezzo, 0, prezzo).scade(now) : this;
	}

	private Acquisto scade(double now) {
		return limite(now + GIORNI_ACCORDO * 24.0);
	}

	private Acquisto limite(double when) {
		return new Acquisto(casa, fase, visita, vista, carte, offerte, offerta, risposta, prezzo, caparra, when, trascritto, perizia, denuncia);
	}

	// ------------------------------------------------------------------ the preliminary and the bank

	/** What the preliminary costs now. */
	public long firma(boolean entered) {
		return Imposte.caparra(prezzo) + (entered ? Imposte.trascrizione(prezzo) : 0);
	}

	/** Signs the preliminary. The deposit has been paid. */
	public Acquisto preliminare(boolean entered, double now) {
		return fase != Fase.ACCORDO ? this : new Acquisto(casa, Fase.PRELIMINARE, visita, vista, carte, offerte, offerta, 0, prezzo, Imposte.caparra(prezzo), now + GIORNI_ROGITO * 24.0, entered, perizia, denuncia);
	}

	/** Whether the trick comes to light now: the day after the deposit nobody answers any more. A preliminary that is in the registers is safe from who sells twice. */
	public boolean scoperto(double now) {
		Raggiro r = immobile().raggiro();
		return fase == Fase.PRELIMINARE && r != Raggiro.NESSUNO && !(r == Raggiro.DOPPIA_VENDITA && trascritto) && now >= limite - GIORNI_ROGITO * 24.0 + 20;
	}

	public Acquisto raggirato() {
		return con(Fase.RAGGIRATO, offerte, offerta, 0, prezzo);
	}

	public Acquisto denuncia(double now) {
		return new Acquisto(casa, Fase.DENUNCIATO, 0, vista, carte, offerte, offerta, 0, prezzo, caparra, limite, trascritto, perizia, now + GIORNI_DENUNCIA * 24.0);
	}

	/** What comes back of the deposit when the complaint has been worked on: three times out of five a part, never all. */
	public long recupero() {
		return Math.floorMod(casa.key.hashCode() * 31L + casa.giorno, 5L) < 3 ? caparra * 6 / 10 : 0;
	}

	public Acquisto chiedePerizia(double now) {
		return new Acquisto(casa, fase, visita, vista, carte, offerte, offerta, risposta, prezzo, caparra, limite, trascritto, now + GIORNI_PERIZIA * 24.0, denuncia);
	}

	/** Whether the bank has answered, and whether it lends: not on what nobody can put right. */
	public boolean periziata(double now) {
		return perizia > 0 && now >= perizia;
	}

	public boolean finanziabile() {
		return !immobile().difetti().contains(Difetto.SOPRAELEVAZIONE);
	}

	public Mortgage.Terms mutuo() {
		return Mortgage.of(prezzo, immobile().perizia());
	}

	// ------------------------------------------------------------------ the deed

	/** Whether the notary is at the bank: from Monday to Friday. */
	public static boolean notaio(long day, double hour) {
		return CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day) && (hour >= 9 && hour < 13 || hour >= 15 && hour < 18);
	}

	/** What one pays on the day of the deed: the rest of the price, or of what the bank does not lend, the taxes and the fees, the veranda put right. */
	public long saldo(boolean mortgage, boolean first) {
		Immobile h = immobile();
		long price = mortgage ? mutuo().downCents() : prezzo;
		return Math.max(0, price - caparra) + Imposte.di(prezzo, first, !h.agenzia().isEmpty()).totale() + (h.difetti().contains(Difetto.VERANDA) ? h.sanatoria() : 0);
	}
}
