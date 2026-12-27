package it.trapanimafia.quotidiano.tempo;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather.Wind;
import it.trapanimafia.core.provincia.Allerte.Livello;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.tempo.Previsione.Giorno;
import it.trapanimafia.quotidiano.tempo.Previsione.Quarto;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Locale;

/** The five days on the telephone (phase 32 [NC3-121]), each with how sure they are of it; and who does without, because the knee has told them. Server thread, but for the page. */
final class AppMeteo implements DialogueOptions.Provider {
	static final String APP = "meteo", T = "trapani_mafia.meteo.";
	private static final int[] COLORE = {0x3E8F52, 0xE8C22E, 0xE07B2C, 0xC2352B};

	private AppMeteo() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	static void register() {
		DialogueOptions.register(new AppMeteo());
		Pagine.app(APP, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return AppMeteo.pagina(Vita.giorno(p), Vita.ora(p), it.trapanimafia.quotidiano.voci.Lunario.imparati(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				// nothing to touch: one looks up
			}
		});
	}

	/** The picture of a day: sun, clouds, drops, the lines of the wind, the band of the alert. */
	private static void cielo(Disegno d, int x, int y, Giorno g, String name) {
		boolean rain = g.pioggia() >= 2, storm = g.pioggia() >= 28;
		d.pieno(x, y, x + 33, y + 62, rain ? 0xC4D0DA : g.vento() == Wind.SCIROCCO ? 0xEBCFA0 : 0xBFE0F0).pieno(x, y + 58, x + 33, y + 62, COLORE[g.livello().ordinal()]);
		if (!storm) {
			d.poligono(0xF4C542, x + 10, y + 14, x + 13, y + 9, x + 19, y + 7, x + 25, y + 9, x + 27, y + 14, x + 25, y + 19, x + 19, y + 21, x + 13, y + 19);
		}
		if (rain || g.vento() == Wind.MAESTRALE) {
			int cloud = storm ? 0x5E6B7A : rain ? 0x8C9BA8 : 0xF4F7FA;
			d.poligono(cloud, x + 5, y + 25, x + 6, y + 20, x + 12, y + 18, x + 16, y + 14, x + 23, y + 15, x + 26, y + 19, x + 30, y + 21, x + 30, y + 25);
		}
		for (int k = 0; rain && k < (storm ? 6 : 3); k++) {
			d.linea(0x3A6FB4, x + 8 + 4 * k, y + 28, x + 6 + 4 * k, y + 34);
		}
		if (storm) {
			d.linea(0xF4C542, x + 19, y + 25, x + 15, y + 31, x + 20, y + 31, x + 16, y + 38);
		}
		if (g.vento() != Wind.CALMO) {
			int c = g.vento() == Wind.SCIROCCO ? 0xB5713C : 0x4A7FA8;
			for (int k = 0; k < 2; k++) {
				int high = y + (rain ? 37 : 34) + 4 * k;
				d.linea(c, x + 4, high, x + 24 - 4 * k, high, x + 28 - 4 * k, high - 2);
			}
		}
		d.parola(x + 3, y + 50, g.massima() + "°", 0x24262B).parola(x + 3, y + 6, name, 0x24262B);
	}

	private static String chiave(Enum<?> e) {
		return e.name().toLowerCase(Locale.ROOT);
	}

	/** Today by its quarters, then the days after, then what the almanac says; {@code learnt} how many of its sayings one knows. Pure. */
	static Pagina pagina(long day, double hour, int learnt) {
		Disegno d = new Disegno(66).pieno(0, 0, Disegno.LARGO, 66, 0xF3F6F8);
		String[] short_ = {"L", "M", "M", "G", "V", "S", "D"};
		for (int k = 0; k < Previsione.GIORNI; k++) {
			cielo(d, 2 + 36 * k, 2, Previsione.di(day, k), short_[CityCalendar.weekday(day + k)]);
		}
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).disegno(d);
		if (Previsione.sbagliata(day)) {
			w.piccolo(t("scusa." + Math.floorMod(day, 3L)));
		}
		w.riga().titolo(t("oggi"));
		for (Quarto q : Previsione.quarti(day)) {
			if (hour < q.da() + 6) {
				w.dato(t("quarto." + q.da() / 6), t(q.pioggia() > 0 ? "piove" : "asciutto", t("vento." + chiave(q.vento())), t("mare." + q.mare().key())));
			}
		}
		if (it.trapanimafia.core.DailyEvents.bathing(day)) {
			w.dato(t("bandiera"), t("bandiera." + chiave(it.trapanimafia.world.live.Lidi.bandiera(day))));
		}
		w.riga();
		for (int k = 1; k < Previsione.GIORNI; k++) {
			Giorno g = Previsione.di(day, k);
			w.dato(Component.translatable("trapani_mafia.giorno." + CityCalendar.weekday(g.day())), t("riga", g.massima(), t("vento." + chiave(g.vento())), t("mare." + g.mare().key())));
			Component sure = t("fiducia", g.fiducia());
			if (g.livello() != Livello.VERDE) {
				w.avviso(t("allerta", Component.translatable("trapani_mafia.allerta.livello." + chiave(g.livello())), Component.translatable("trapani_mafia.allerta.motivo." + chiave(g.motivo())))).piccolo(sure);
			} else {
				w.piccolo(g.pioggia() >= 2 ? t("pioggia", g.pioggia(), sure) : sure);
			}
		}
		it.trapanimafia.quotidiano.voci.Lunario.scrive(w, day, learnt);
		return w.riga().piccolo(t("nota")).pagina(APP);
	}

	// ------------------------------------------------------------------ who does without

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.profession() == Profession.PESCATORE || r.profession() == Profession.SALINARO || r.profession() == Profession.CONTADINO || r.profession() == Profession.PENSIONATO && r.identity().age() >= 74) {
			out.add(new DialogueOptions.Option("meteo/domani", t("opzione"), 62));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("meteo/domani")) {
			return null;
		}
		Giorno g = Previsione.di(Vita.giorno(p), 1);
		String what = g.pioggia() >= 2 ? "pioggia" : g.vento() == Wind.CALMO ? "sereno" : chiave(g.vento());
		return DialogueOptions.Reply.of(Spoken.key(T + "dice." + what + "." + Math.floorMod(r.id().getLeastSignificantBits(), 2L)));
	}
}
