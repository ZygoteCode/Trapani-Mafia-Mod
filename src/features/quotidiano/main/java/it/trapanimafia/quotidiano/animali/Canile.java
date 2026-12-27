package it.trapanimafia.quotidiano.animali;

import it.trapanimafia.core.Scelte;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.fauna.AnimaleEntity;
import it.trapanimafia.personaggi.fauna.AnimaleEntity.Atto;
import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.provincia.pompieri.Ospiti;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.animali.Rifugio.Cane;
import it.trapanimafia.quotidiano.animali.Rifugio.Domanda;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The shelter «Quattro Cucce» (phase 32 [AD-57]): four boxes, four dogs, two volunteers who know them well. One goes for a walk with one of them, or has the talk: five questions, and a dog that suits, or the honest advice to wait. Server thread.
 */
final class Canile {
	static final String LUOGO = "rifugio_quattro_cucce", FOGLIO = "rifugio", K = "trapani_mafia.rifugio.";
	private static final Map<Integer, Passo> CANI = new HashMap<>();
	private static final Map<Integer, Long> ABBAIATO = new HashMap<>();
	/** The dogs that have found a home, by their number; what each player has answered, for the day. */
	private static final Set<Integer> ANDATI = new HashSet<>();
	private static final Map<UUID, int[]> RISPOSTE = new HashMap<>();
	private static final Map<UUID, Long> QUANDO = new HashMap<>();
	/** When somebody has last been thanked for a walk. */
	private static final it.trapanimafia.core.Oggi PASSEGGIATO = new it.trapanimafia.core.Oggi("passeggio_rifugio");

	private Canile() {
	}

	static void clear() {
		CANI.clear();
		ABBAIATO.clear();
		ANDATI.clear();
		RISPOSTE.clear();
		QUANDO.clear();
	}

	static void register() {
		Giornate.gioco("rifugio", (p, m) -> Pagine.mostra(p, FOGLIO + ":"));
		Pagine.register(FOGLIO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return foglio(Rifugio.settimana(Vita.giorno(p) / 7), QUANDO.getOrDefault(p.getUUID(), -1L) == Vita.giorno(p) ? RISPOSTE.get(p.getUUID()) : null, Ospiti.di(p.level().getServer(), p.getUUID()).size() < 2, ANDATI);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("colloquio")) {
					Pagine.chiudi(p);
					chiede(p, 0, new int[Domanda.values().length]);
				} else if (action.startsWith("passeggio/")) {
					Pagine.chiudi(p);
					passeggio(p, Integer.parseInt(action.substring(10)));
				} else if (action.startsWith("adotta/")) {
					Pagine.chiudi(p);
					adotta(p, Integer.parseInt(action.substring(7)));
				}
			}
		});
	}

	private static Component nome(Cane c) {
		return Component.translatable("trapani_mafia.rifugio.nome." + c.nome());
	}

	/** The four of the week, what suits and what does not. Pure. */
	static Pagina foglio(List<Cane> all, int[] answers, boolean room, Set<Integer> gone) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo")).testo(Component.translatable(K + (answers == null ? "come" : "dopo")));
		for (Cane c : all) {
			w.riga().dato(nome(c), Component.translatable(K + "anni", c.anni()));
			if (gone.contains(c.id())) {
				w.buono(Component.translatable(K + "ha_casa"));
				continue;
			}
			w.piccolo(Component.translatable(K + "corre." + c.corre())).piccolo(Component.translatable(K + (c.bimbi() ? "bimbi_si" : "bimbi_no"))).piccolo(Component.translatable(K + (c.gatti() ? "gatti_si" : "gatti_no")));
			if (answers == null) {
				w.tasto(Component.translatable(K + "tasto.passeggio", nome(c)), FOGLIO + ":passeggio/" + c.id());
			} else if (Rifugio.adatto(c, answers) >= Rifugio.BASTA && Rifugio.intoppo(c, answers) != Domanda.GATTI && Rifugio.intoppo(c, answers) != Domanda.BIMBI) {
				w.buono(Component.translatable(K + "adatto"));
				if (room) {
					w.tasto(Component.translatable(K + "tasto.adotta", nome(c)), FOGLIO + ":adotta/" + c.id());
				}
			} else {
				w.avviso(Component.translatable(K + "intoppo." + Rifugio.intoppo(c, answers).id()));
			}
		}
		if (answers == null) {
			w.riga().tasto(Component.translatable(K + "tasto.colloquio"), FOGLIO + ":colloquio");
		} else if (!room) {
			w.riga().piccolo(Component.translatable(K + "due_bastano"));
		}
		return w.pagina(FOGLIO);
	}

	private static void chiede(ServerPlayer p, int k, int[] a) {
		if (k >= Domanda.values().length) {
			RISPOSTE.put(p.getUUID(), a);
			QUANDO.put(p.getUUID(), Vita.giorno(p));
			Pagine.mostra(p, FOGLIO + ":");
			return;
		}
		Domanda d = Domanda.values()[k];
		List<Scelte.Opzione> out = new ArrayList<>();
		for (int r = 0; r < d.risposte; r++) {
			int answer = r;
			out.add(new Scelte.Opzione(Component.translatable(K + "domanda." + d.id() + "." + r), who -> {
				int[] next = a.clone();
				next[k] = answer;
				chiede(who, k + 1, next);
			}));
		}
		Scelte.chiedi(p, Component.translatable(K + "titolo"), Component.translatable(K + "domanda." + d.id()), out);
	}

	private static Cane di(ServerPlayer p, int id) {
		return Rifugio.settimana(Vita.giorno(p) / 7).stream().filter(c -> c.id() == id && !ANDATI.contains(id)).findFirst().orElse(null);
	}

	private static void adotta(ServerPlayer p, int id) {
		Cane c = di(p, id);
		int[] a = RISPOSTE.get(p.getUUID());
		if (c == null || a == null || QUANDO.getOrDefault(p.getUUID(), -1L) != Vita.giorno(p) || Rifugio.adatto(c, a) < Rifugio.BASTA) {
			return;
		}
		if (Ospiti.adotta(p, Ospiti.CANE, c.manto(), String.valueOf(20 + c.nome()), "trapani") == null) {
			Vita.scrive(p, ChatFormatting.GOLD, "rifugio.serve_casa");
			return;
		}
		ANDATI.add(id);
		Vita.scrive(p, ChatFormatting.GREEN, "rifugio.adottato", nome(c));
		it.trapanimafia.quotidiano.voci.Gazzettino.fatto(p.level().getServer(), it.trapanimafia.phone.NewsDesk.Foglio.CRONACA, "rifugio", "rifugio", "trapani_mafia.rifugio.nome." + c.nome());
		Vita.suona(p, QuotidianoSuoni.ABBAIO, 1, 1.2f);
		Momento m = Momento.di(LUOGO);
		if (m != null) {
			for (CittadinoEntity e : Giornate.chi((ServerLevel) p.level(), m)) {
				Vita.dice(e, "rifugio.volontari." + p.getRandom().nextInt(3));
				Vita.affetto(p, e.resident(), 4);
			}
			Giornate.compiuta(p, LUOGO, Vita.giorno(p));
		}
	}

	/** Whether somebody is out with one of the dogs. */
	private static boolean fuori(ServerLevel city, Cane c) {
		return city.players().stream().anyMatch(q -> Compagno.fuori(q) != null && Compagno.fuori(q).prestato != null && Compagno.fuori(q).manto == c.manto());
	}

	private static void passeggio(ServerPlayer p, int id) {
		Cane c = di(p, id);
		if (c == null) {
			return;
		}
		if (fuori((ServerLevel) p.level(), c)) {
			Vita.sotto(p, ChatFormatting.GRAY, "rifugio.gia_fuori", nome(c));
			return;
		}
		if (!Compagno.presta(p, c.manto(), nome(c), who -> {
		})) {
			Vita.sotto(p, ChatFormatting.GRAY, "animale.uno_alla_volta");
			return;
		}
		Vita.scrive(p, ChatFormatting.AQUA, "rifugio.passeggio", nome(c));
	}

	/** Every second: the dogs in their boxes; whoever brings one back is thanked. */
	static void secondo(ServerLevel city, long day, double hour) {
		Momento m = Momento.di(LUOGO);
		Momento.Posto at = m == null ? null : m.posto();
		if (at == null) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			Compagno.Insieme out = Compagno.fuori(p);
			if (out != null && out.prestato != null && out.fatta && Math.hypot(p.getX() - at.x(), p.getZ() - at.z()) < 9) {
				Compagno.torna(p);
				Vita.scrive(p, ChatFormatting.GREEN, "rifugio.riportato", out.nome);
				if (PASSEGGIATO.getOrDefault(p.getUUID(), -1L) != day) { // the second walk of the day is for the dog
					PASSEGGIATO.put(p.getUUID(), day);
					for (CittadinoEntity e : Giornate.chi(city, m)) {
						Vita.affetto(p, e.resident(), 2);
					}
				}
				Giornate.compiuta(p, LUOGO, day);
			}
		}
		boolean near = city.players().stream().anyMatch(p -> Math.hypot(p.getX() - at.x(), p.getZ() - at.z()) < 60) && city.getChunkSource().getChunkNow(at.x() >> 4, at.z() >> 4) != null;
		if (!near) {
			CANI.values().forEach(w -> w.corpo.discard());
			CANI.clear();
			return;
		}
		List<Cane> four = Rifugio.settimana(day / 7);
		List<Momento.Pezzo> boxes = m.pezzi().stream().filter(z -> z.nome().equals("box_canile")).toList();
		for (int k = 0; k < Math.min(four.size(), boxes.size()); k++) {
			Cane c = four.get(k);
			boolean out = ANDATI.contains(c.id()) || fuori(city, c);
			Passo w = CANI.get(k);
			if (out) {
				if (w != null) {
					w.corpo.discard();
					CANI.remove(k);
				}
				continue;
			}
			double[] in = at.punto(boxes.get(k).u() + 0.5, boxes.get(k).v() - 0.45);
			if (w == null || w.corpo.isRemoved()) {
				AnimaleEntity body = PersonaggiFeature.CANE.create(city, EntitySpawnReason.EVENT);
				if (body == null) {
					continue;
				}
				double y = Passo.terra(in[0], in[1]) + 0.07;
				body.look(c.manto());
				body.snapTo(in[0], y, in[1], at.way() * 90f - 180f, 0);
				body.setCustomName(nome(c));
				city.addFreshEntity(body);
				w = new Passo(body, in[0], y, in[1]);
				CANI.put(k, w);
			}
			ServerPlayer visitor = city.getNearestPlayer(w.corpo, 9) instanceof ServerPlayer p ? p : null;
			if (visitor != null) {
				w.guarda(visitor.getX(), visitor.getZ());
				if (city.getGameTime() - ABBAIATO.getOrDefault(k, -9_999L) > 1_200) {
					ABBAIATO.put(k, city.getGameTime());
					city.playSound(null, w.corpo.blockPosition(), QuotidianoSuoni.ABBAIO, SoundSource.NEUTRAL, 0.9f, 0.85f + 0.12f * k);
				}
			}
			w.sta(visitor != null || (city.getGameTime() / 400 + k) % 3 == 0 ? Atto.RIPOSO : Atto.SDRAIATA);
		}
	}
}
