package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ShopCommittee;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.StatoProvincia.Paese;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.List;

/**
 * The antibodies of every town, told before anything else is said of it (phase 12 [MP 2, 5, 6]): the shops that do not pay and say so, what has been reported, the places given back, the places of the
 * memory. The app «Anticorpi» adds them up for the whole province; whoever gives a hand in one of those places, or reports, sees them grow. No group and no name is ever told of here.
 */
public final class Anticorpi implements Pagine.Libro {
	private static final String K = "trapani_mafia.anticorpi.";
	/** At first a shop every so many inhabitants; as many as there can be. */
	static final int ALL_INIZIO = 3_500, AL_MASSIMO = 260;

	static void register() {
		Pagine.app("anticorpi", new Anticorpi());
	}

	// ------------------------------------------------------------------ how they grow

	private static int tetto(Comuni.Profilo c) {
		return Math.max(3, c.abitanti() / AL_MASSIMO);
	}

	/** A day more: some shop joins, more easily where others have and where somebody has just reported; now and then somebody reports; what is older than a year is no longer counted. Pure. */
	static void avanza(StatoProvincia s, long day) {
		for (Comuni.Profilo c : Comuni.all()) {
			Paese p = s.paesi.get(c.id());
			if (p == null) {
				continue;
			}
			if (p.liberi < 0) {
				p.liberi = 1 + c.abitanti() / ALL_INIZIO;
			}
			if (p.denunce == null) {
				p.denunce = new java.util.ArrayList<>();
			}
			p.denunce.removeIf(d -> day - d >= CityCalendar.CYCLE);
			long h = CityHash.mix(c.id().hashCode() * 131L + day * 9973L);
			int recent = (int) p.denunce.stream().filter(d -> day - d < 7).count();
			if (Math.floorMod(h, 1000L) < 14 + 3L * Math.min(12, p.liberi) + c.abitanti() / 4_000) {
				p.denunce.add(day);
				recent++;
			}
			if (Math.floorMod(h >>> 12, 1000L) < 35 + 60L * Math.min(4, recent) && p.liberi < tetto(c)) {
				p.liberi++;
			}
		}
	}

	/** Somebody has reported, and it is known: a shop or two follow. */
	public static void denuncia(MinecraftServer server, String comune) {
		StatoProvincia s = ProvinciaServer.today(server);
		Paese p = s.paesi.get(comune);
		if (p != null) {
			p.denunce.add(s.giorno);
			p.liberi = Math.min(tetto(Comuni.of(comune)), Math.max(0, p.liberi) + 2);
			ProvinciaServer.save(server);
		}
	}

	/** Somebody has given a hand where it counts: one shop more puts the sticker up. */
	public static void aderisce(MinecraftServer server, String comune) {
		StatoProvincia s = ProvinciaServer.today(server);
		Paese p = s.paesi.get(comune);
		if (p != null && p.liberi < tetto(Comuni.of(comune))) {
			p.liberi = Math.max(0, p.liberi) + 1;
			ProvinciaServer.save(server);
		}
	}

	static int liberi(StatoProvincia s, Comuni.Profilo c) {
		Paese p = s.paesi.get(c.id());
		return (p == null ? 0 : Math.max(0, p.liberi)) + (c.id().equals("trapani") ? ShopCommittee.quanti.getAsInt() : 0);
	}

	/** What of the town is an antibody: the places of the memory, those given back, those where one stands up for something. */
	static List<Momento> presidi(String comune) {
		return Momento.tutti().values().stream().filter(m -> m.comune().equals(comune) && m.posto() != null && (m.memoria() || m.premio().giustizia() > 0 || m.fare().scelte().stream().anyMatch(q -> q.giustizia() > 0)))
				.sorted(Comparator.comparing(m -> !m.memoria())).toList();
	}

	// ------------------------------------------------------------------ the pages

	@Override
	public Pagina pagina(ServerPlayer p, String about) {
		StatoProvincia s = ProvinciaServer.today(p.level().getServer());
		Comuni.Profilo c = about.isEmpty() ? null : Comuni.of(about);
		if (c != null) {
			return paese(s, c);
		}
		Pagina first = prima(s);
		if (!it.trapanimafia.provincia.usura.Usure.ha(p)) {
			return first;
		}
		List<Pagina.Voce> all = new java.util.ArrayList<>(first.voci()); // who has something of their own to get out of sees it here (phase 25 [IT-49])
		all.add(2, new Pagina.Voce(Pagina.Tipo.TASTO, Component.translatable("trapani_mafia.usura.tasto.apri"), Component.empty(), "anticorpi:debito"));
		return new Pagina(first.id(), List.copyOf(all.subList(0, Math.min(all.size(), Pagina.MASSIMO))));
	}

	/** A bar of ten. */
	private static String barra(int full) {
		return "\u25A0".repeat(Math.clamp(full, 0, 10)) + "\u25A1".repeat(10 - Math.clamp(full, 0, 10));
	}

	/** Pure. */
	static Pagina prima(StatoProvincia s) {
		int shops = 0, towns = 0, told = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			int n = liberi(s, c);
			shops += n;
			towns += n > 0 ? 1 : 0;
			told += s.paesi.get(c.id()) == null ? 0 : s.paesi.get(c.id()).denunce.size();
		}
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo")).testo(Component.translatable(K + "che"));
		w.riga().dato(Component.translatable(K + "liberi"), Component.literal(String.valueOf(shops))).dato(Component.translatable(K + "comuni"), Component.literal(towns + "/" + Comuni.all().size()));
		w.dato(Component.translatable(K + "denunce"), Component.literal(String.valueOf(told))).buono(Component.literal(barra(told / 3))).piccolo(Component.translatable(K + "termometro." + (told < 8 ? "freddo" : told < 18 ? "tiepido" : "caldo")));
		w.riga();
		Comuni.all().stream().sorted(Comparator.comparingInt((Comuni.Profilo c) -> -liberi(s, c)).thenComparing(Comuni.Profilo::nome)).forEach(c -> w.tasto(Component.translatable(K + "riga", c.nome(), liberi(s, c), presidi(c.id()).size()), "anticorpi:" + c.id()));
		return w.pagina("anticorpi");
	}

	/** Pure. */
	static Pagina paese(StatoProvincia s, Comuni.Profilo c) {
		Paese p = s.paesi.get(c.id());
		int told = p == null ? 0 : p.denunce.size();
		Pagina.Penna w = new Pagina.Penna().titolo(Component.literal(c.nome())).dato(Component.translatable(K + "liberi"), Component.literal(String.valueOf(liberi(s, c)))).dato(Component.translatable(K + "denunce"), Component.literal(String.valueOf(told)))
				.buono(Component.literal(barra(told)));
		List<Momento> here = presidi(c.id());
		w.riga().titolo(Component.translatable(K + "presidi"));
		if (here.isEmpty()) {
			w.testo(Component.translatable(K + "nessuno"));
		}
		for (Momento m : here) {
			w.testo(Component.translatable(m.chiave("nome"))).tasto(Component.translatable("trapani_mafia.giornate.tasto.portami"), "anticorpi:vai/" + m.id());
		}
		return w.riga().piccolo(Component.translatable(K + "come")).tasto(Component.translatable("trapani_mafia.giornate.tasto.indietro"), "anticorpi:indietro").pagina("anticorpi/paese");
	}

	@Override
	public void tasto(ServerPlayer p, String about, String action) {
		if (action.equals("debito")) {
			Pagine.mostra(p, "usura:");
		} else if (action.equals("indietro")) {
			Pagine.apri(p, "anticorpi:");
		} else if (action.startsWith("vai/")) {
			Momento m = Momento.di(action.substring(4));
			if (m != null && m.posto() != null) {
				Pagine.portami(p, Component.translatable(m.chiave("nome")), m.posto().x(), m.posto().z());
			}
		} else if (Comuni.of(action) != null) {
			Pagine.apri(p, "anticorpi:" + action);
		}
	}
}
