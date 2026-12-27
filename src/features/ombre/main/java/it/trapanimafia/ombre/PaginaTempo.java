package it.trapanimafia.ombre;

import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** The page of the app «Tempo» (phase 30 [DD-43]). Pure. */
final class PaginaTempo {
	private static final String A = "trapani_mafia.phone.app.";
	/** The apps whose name is written somewhere else than under their own. */
	private static final Map<String, String> NOMI = Map.ofEntries(Map.entry("tele_drepano", "trapani_mafia.tv.nome"), Map.entry("partenze", "trapani_mafia.partenze.nome"), Map.entry("messaggi", A + "messages"), Map.entry("contatti", A + "contacts"), Map.entry("portafoglio", A + "wallet"),
			Map.entry("mappa", A + "map"), Map.entry("notizie", A + "news"), Map.entry("immobiliare", A + "homes"), Map.entry("missioni", A + "missions"), Map.entry("indagine", A + "case"), Map.entry("fascicolo", A + "record"));
	private static final Set<String> COSI = Set.of("agenda", "aiuto", "anticorpi", "caccia", "campagna", "carte", "chat", "comune", "concorsi", "diario", "documenti", "giornate", "gruppi", "guida", "mare", "memoria", "meteo", "mezzi", "pacchi", "piano_traffico", "pizzini", "primi_passi", "provincia", "salute", "stagioni", "stelle", "storia", "taxi", "tempo", "universita",
			"viabilita");

	private PaginaTempo() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(Tempo.T + key, args);
	}

	static Component nome(String app) {
		return app.isEmpty() ? t("schermata") : NOMI.containsKey(app) ? Component.translatable(NOMI.get(app)) : COSI.contains(app) ? Component.translatable(A + app) : t("altro");
	}

	static Component durata(int ticks) {
		int m = Sguardo.minuti(ticks);
		return Component.literal(m / 60 + ":" + (m % 60 < 10 ? "0" : "") + m % 60);
	}

	/** {@code now} the tick it is; {@code hint} which of the things one might do instead. */
	static Pagina di(Sguardo s, long now, int hint) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).dato(t("oggi"), durata(s.oggi())).disegno(giorni(s));
		for (Map.Entry<String, Integer> e : s.prime(4)) {
			w.dato(nome(e.getKey()), durata(e.getValue()));
		}
		w.riga().testo(t(s.attenzione() < 25 ? "poca" : s.fila() >= Sguardo.AVVISO ? "fila" : s.oggi() == 0 ? "niente" : "bene"));
		if (s.posato() > now) {
			w.buono(t("in_tasca", Sguardo.minuti((int) (s.posato() - now))));
		} else {
			w.piccolo(t("invece." + hint)).tasto(t("posa"), "tempo:posa");
		}
		if (s.riuscite() > 0) {
			w.dato(t("riuscite"), Component.literal(Integer.toString(s.riuscite())));
		}
		return w.riga().piccolo(t("nota")).pagina("tempo");
	}

	/** Seven columns, today the last one; over them a line at three hours; under them what is left of one's attention. */
	private static Disegno giorni(Sguardo s) {
		int w = Disegno.LARGO, floor = 58, top = 10;
		Disegno d = new Disegno(80).pieno(0, 0, w, 80, 0xEFF3F4);
		List<Integer> before = s.settimana();
		int most = Math.max(4 * Sguardo.ORA, Math.max(s.oggi(), before.stream().mapToInt(v -> v).max().orElse(0)));
		int line = floor - (floor - top) * Sguardo.AVVISO / most;
		for (int x = 8; x < w - 8; x += 6) {
			d.pieno(x, line, x + 3, line + 1, 0xC9A24C);
		}
		for (int k = 0; k < Sguardo.GIORNI; k++) {
			int ago = Sguardo.GIORNI - 1 - k, much = ago == 0 ? s.oggi() : ago - 1 < before.size() ? before.get(ago - 1) : 0, x = 13 + 23 * k, h = Math.round((floor - top) * (float) much / most);
			d.pieno(x, floor - Math.max(1, h), x + 15, floor, ago == 0 ? 0x5A62C8 : much == 0 ? 0xD5DBDE : 0xA7ADE2);
		}
		d.pieno(8, floor, w - 8, floor + 1, 0x7A8490);
		int full = w - 20, left = (int) Math.round(full * s.attenzione() / 100);
		d.pieno(10, 67, w - 10, 74, 0xD5DBDE);
		if (left > 0) {
			d.pieno(10, 67, 10 + left, 74, s.attenzione() < 25 ? 0xC8663A : s.attenzione() < 60 ? 0xE0A83A : 0x4F9A6E);
		}
		return d.cornice(10, 67, w - 11, 73, 0x7A8490);
	}
}
