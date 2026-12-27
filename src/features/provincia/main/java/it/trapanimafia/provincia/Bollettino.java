package it.trapanimafia.provincia;

import it.trapanimafia.core.provincia.Allerte;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** What «Radio Ficodindia» says of the roads (phase 20 [PV-13]): the words only, the same on the air and in the app. Pure. */
public final class Bollettino {
	private static final String KEY = "trapani_mafia.radio_ficodindia.";

	private Bollettino() {
	}

	/** What the speaker says today: the roads out of order, the sea, and something to end with. */
	public static List<Component> di(StatoProvincia s) {
		List<Component> out = new ArrayList<>();
		out.add(Component.translatable(KEY + "apre"));
		// the weather alert before anything else: that of today, or that of tomorrow
		Allerte.Allerta now = Allerte.di(s.giorno), next = Allerte.di(s.giorno + 1);
		if (now.almeno(Allerte.Livello.GIALLA)) {
			out.add(Component.translatable(KEY + "allerta.oggi", AllerteMeteo.titolo(Racconto.SCHERMO, now), AllerteMeteo.consiglio(Racconto.SCHERMO, now)));
		} else if (next.almeno(Allerte.Livello.GIALLA)) {
			out.add(Component.translatable(KEY + "allerta.domani", AllerteMeteo.titolo(Racconto.SCHERMO, next), AllerteMeteo.consiglio(Racconto.SCHERMO, next)));
		}
		it.trapanimafia.provincia.fuoco.Rischio.Livello fire = it.trapanimafia.provincia.fuoco.Rischio.livello(it.trapanimafia.provincia.fuoco.Rischio.di(s.giorno));
		if (fire.ordinal() >= 2) {
			out.add(Component.translatable(KEY + "incendi." + fire.name().toLowerCase(java.util.Locale.ROOT)));
		}
		int n = 0;
		for (Strade.Chiusura c : s.chiusure) {
			if (n++ < 4) {
				Tratte.Tratta t = Tratte.of(c.tratta);
				out.add(Racconto.SCHERMO.di(new StatoProvincia.Fatto(s.giorno, t.comune(), c.chiusa ? "strada_chiusa" : "strada_alternata",
						List.of(t.strada(), t.da(), t.a(), c.causa.name().toLowerCase(java.util.Locale.ROOT), String.valueOf(Math.max(1, c.previsto - s.giorno))))));
			}
		}
		if (n == 0) {
			out.add(Component.translatable(KEY + "libere"));
		}
		// the queues of the summer, on the way to the sea: the two towns with the longest ones
		it.trapanimafia.core.provincia.Comuni.all().stream().filter(c -> it.trapanimafia.core.provincia.Folla.coda(c, s.giorno, 10.5) > 0)
				.sorted(java.util.Comparator.comparingInt(c -> -it.trapanimafia.core.provincia.Folla.coda(c, s.giorno, 10.5))).limit(2)
				.forEach(c -> out.add(Component.translatable(KEY + "coda", c.nome(), it.trapanimafia.core.provincia.Folla.coda(c, s.giorno, 10.5))));
		if (Mari.oggi(Mari.of("egadi"), s.giorno) != Mari.Esito.PARTE) {
			out.add(Component.translatable(KEY + "mare"));
		}
		if (it.trapanimafia.core.DailyEvents.bathing(s.giorno) && out.size() < 7) { // the flags of the beaches (phase 32 [AD-21]), when there is nothing worse to say: a bulletin is short
			out.add(Component.translatable(KEY + "bandiera." + it.trapanimafia.world.live.Lidi.bandiera(s.giorno).name().toLowerCase(java.util.Locale.ROOT)));
		}
		out.add(Component.translatable(KEY + "chiude." + Math.floorMod(s.giorno, 4L)));
		return out;
	}
}
