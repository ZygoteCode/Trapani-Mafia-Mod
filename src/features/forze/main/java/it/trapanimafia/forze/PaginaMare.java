package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** The app «Mare» (phase 28 [FA-39, FA-40]): what the sea is like today, the 1530, when the ship is in, how long a fish must be. Pure. */
final class PaginaMare {
	private static final String K = InMare.K + "pagina.";

	private PaginaMare() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static Pagina mare(long day, double hour, long ship) {
		CityWeather.Wind wind = CityWeather.of(day);
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).dato(t("oggi"), t("vento." + wind.name().toLowerCase(java.util.Locale.ROOT))).testo(t("consiglio." + wind.name().toLowerCase(java.util.Locale.ROOT)));
		w.riga().testo(t("numero")).tasto(t("chiama"), "chiama");
		w.riga();
		if (ship == day) {
			double next = NaveInPorto.prossima(hour);
			w.avviso(t("nave.oggi")).piccolo(NaveInPorto.visite(day, hour) ? t("nave.aperta") : next < 0 ? t("nave.finita") : t("nave.dopo", CityCalendar.clock(next)));
		} else {
			w.dato(t("nave"), ship < 0 ? t("nave.mai") : Agenda.data(ship));
		}
		return w.riga().tasto(t("misure"), "misure").pagina("mare");
	}

	/** What does one see? */
	static Pagina chiama() {
		Pagina.Penna w = new Pagina.Penna().titolo(t("chiama.titolo")).testo(t("chiama.testo"));
		for (GuardiaCostiera.Caso c : GuardiaCostiera.Caso.values()) {
			w.tasto(Component.translatable(InMare.K + "vedo." + c.id()), "vedo_" + c.id());
		}
		return w.tasto(Component.translatable(InMare.K + "vedo.altro"), "vedo_altro").riga().tasto(t("indietro"), "mare").pagina("mare/chiama");
	}

	static Pagina misure() {
		Pagina.Penna w = new Pagina.Penna().titolo(t("misure")).piccolo(t("misure.testo"));
		for (QuesitiMare.Pesce f : QuesitiMare.PESCI) {
			w.dato(Component.translatable("trapani_mafia.forze.quesito.pesce." + f.id()), t("misure.cm", f.minimo()));
		}
		return w.riga().tasto(t("indietro"), "mare").pagina("mare/misure");
	}
}
