package it.trapanimafia.armi;

import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.justice.CrimeKind;
import it.trapanimafia.justice.JusticeFeature;
import it.trapanimafia.justice.Offence;
import it.trapanimafia.phone.PhoneService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * What a conviction does to a licence (phase 29 [AR-32]): the first in this matter puts it to sleep, the second takes it back, and so does any violence at once. What one has is to be handed over within three days. After some years one may ask again, from the
 * beginning: exam, visit, counters. Pure, but for the player at the end.
 */
final class Revoca {
	enum Misura {
		NIENTE, SOSPESA, REVOCATA
	}

	static final int CONDANNE, CICLI, CONSEGNA;
	private static final String T = "trapani_mafia.armi.revoca.";
	private static final Set<CrimeKind> VIOLENZA = EnumSet.of(CrimeKind.AGGRESSIONE, CrimeKind.RESISTENZA, CrimeKind.OMICIDIO, CrimeKind.ESTORSIONE);
	private static final Set<CrimeKind> MATERIA = EnumSet.of(CrimeKind.PORTO_ABUSIVO, CrimeKind.CESSIONE_ARMA, CrimeKind.SPARO_VIETATO, CrimeKind.RICHIAMO_VIETATO, CrimeKind.CACCIA_CHIUSA, CrimeKind.SPECIE_PROTETTA, CrimeKind.CACCIA_VIETATA);

	static {
		JsonObject r = Dati.leggi("vigilanza").getAsJsonObject("revoca");
		CONDANNE = r.get("condanne").getAsInt();
		CICLI = r.get("cicli").getAsInt();
		CONSEGNA = r.get("consegna").getAsInt();
	}

	private Revoca() {
	}

	/** What follows a conviction, when there have been so many in this matter before it. Pure. */
	static Misura per(CrimeKind what, int before) {
		return what == null ? Misura.NIENTE : VIOLENZA.contains(what) ? Misura.REVOCATA : !MATERIA.contains(what) ? Misura.NIENTE : before + 1 >= CONDANNE ? Misura.REVOCATA : Misura.SOSPESA;
	}

	/** The first day one may ask again. */
	static long finoA(long day) {
		return day + (long) CICLI * CityCalendar.CYCLE;
	}

	/** Every five seconds, for each player, in office hours. */
	static void tick(ServerPlayer p, long day, double hour) {
		if (hour < 9 || hour >= 19 || !Parte.MODULO.acceso()) {
			return;
		}
		Vigilato v = Carte.vigilato(p);
		Documenti d = Carte.di(p);
		boolean any = d.carte().containsKey(Documento.PORTO_CACCIA) || d.carte().containsKey(Documento.PORTO_SPORTIVO);
		Misura worst = Misura.NIENTE;
		int last = v.visto(), before = 0;
		for (Offence o : JusticeFeature.data(p).record()) {
			CrimeKind kind = CrimeKind.byId(o.kind());
			if (!Offence.CONVICTED.equals(o.status()) || kind == null) {
				continue;
			}
			if (o.id() > v.visto()) {
				Misura m = per(kind, before);
				worst = m.ordinal() > worst.ordinal() ? m : worst;
				last = Math.max(last, o.id());
			}
			before += MATERIA.contains(kind) ? 1 : 0;
		}
		if (last != v.visto()) {
			Carte.salva(p, v = v.visto(last));
			if (worst == Misura.REVOCATA && (any || !d.armi().isEmpty())) {
				Carte.salva(p, d.revoca(finoA(day)));
				if (!d.armi().isEmpty()) {
					Carte.salva(p, v = v.consegna(day + CONSEGNA));
				}
				PhoneService.notify(p, Component.translatable(T + "questore"), "questura", Component.translatable(T + (d.armi().isEmpty() ? "revocata" : "revocata_consegna"), CONSEGNA));
			} else if (worst == Misura.SOSPESA && any) {
				Carte.salva(p, d.sospendi(day + CityCalendar.CYCLE));
				PhoneService.notify(p, Component.translatable(T + "questore"), "questura", Component.translatable(T + "sospesa", CityCalendar.CYCLE));
			}
			return;
		}
		if (v.consegna() >= 0 && d.armi().isEmpty()) {
			Carte.salva(p, v.consegna(-1));
		} else if (v.consegna() >= 0 && day > v.consegna()) { // they come for them
			for (Documenti.Detenuta one : List.copyOf(d.armi())) {
				Custodia.togli(p, one.matricola());
				Carte.salva(p, Carte.di(p).lascia(one.matricola()));
				Carte.salva(p, Carte.fascicolo(p).deposita(one.matricola(), one.arma(), day, "sequestro", false));
			}
			Carte.salva(p, v.consegna(-1));
			Provvedimenti.denuncia(p, CrimeKind.INOTTEMPERANZA, 2, 40_000, day);
			PhoneService.notify(p, Component.translatable(T + "questore"), "questura", Component.translatable(T + "ritirate"));
		}
		if (day == Carte.di(p).divieto() && RICORDATO.getOrDefault(p.getUUID(), -1L) != day) {
			RICORDATO.put(p.getUUID(), day);
			PhoneService.notify(p, Component.translatable(T + "questore"), "questura", Component.translatable(T + "riabilitato"));
		}
	}

	private static final it.trapanimafia.core.Oggi RICORDATO = new it.trapanimafia.core.Oggi("armi_riabilitato");

	/** Everything one has is left at the counter: it stays in the store, and is one's own as soon as one may have it again. */
	static void consegna(ServerPlayer p) {
		long day = Carte.giorno(p);
		int n = 0;
		for (Documenti.Detenuta one : List.copyOf(Carte.di(p).armi())) {
			Custodia.togli(p, one.matricola());
			Carte.salva(p, Carte.di(p).lascia(one.matricola()));
			Carte.salva(p, Carte.fascicolo(p).deposita(one.matricola(), one.arma(), day, "consegna", true));
			n++;
		}
		Carte.salva(p, Carte.vigilato(p).consegna(-1));
		p.sendSystemMessage(Component.translatable(T + "consegnate", n).withStyle(ChatFormatting.GREEN));
	}
}
