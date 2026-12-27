package it.trapanimafia.quotidiano.circoli;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Draughts under the trees (phase 32 [AD-43, NC3-114]): two tables at the Villa, and before each somebody who has been sitting there since before the trees. One touches a man, then where it goes; what has to be taken lights up by itself. The other
 * thinks as long as somebody of that age thinks, and is as good as one deserves: whoever wins finds them more awake the next time. Server thread, but for the board.
 */
public final class InDama {
	/** A match: the board, which man has been touched (or −1), what the other is thinking, until when they pretend to. */
	private static final class Partita {
		final Dama d = new Dama();
		final Momento m;
		final double x, z;
		int scelta = -1;
		long risponde;
		CompletableFuture<Dama.Mossa> pensa;
		String detto = "";
		Dama.Mossa ultima;

		Partita(Momento m, double x, double z) {
			this.m = m;
			this.x = x;
			this.z = z;
		}
	}

	static final String FOGLIO = "dama", K = "trapani_mafia.dama.";
	/** How large a square is on the sheet; where the board begins. */
	private static final int LATO = 13, DA = (Disegno.LARGO - 8 * LATO) / 2;
	private static final int LONTANO = 7;
	/** How many matches one has won of the last ones: they decide how much the other sees. */
	private static final AttachmentType<Integer> GRADO = AttachmentRegistry.create(TrapaniIds.id("dama_grado"), b -> b.persistent(Codec.INT).copyOnDeath());
	private static final Map<UUID, Partita> PARTITE = new HashMap<>();

	private InDama() {
	}

	public static void clear() {
		PARTITE.clear();
	}

	/** How awake the other is after so many won: from who looks at the pigeons to who has not lost since 1987. Pure. */
	static double grado(int won) {
		return Math.clamp(0.25 + won * 0.15, 0.1, 1);
	}

	public static void register() {
		GRADO.identifier();
		Giornate.gioco(FOGLIO, (p, m) -> {
			PARTITE.put(p.getUUID(), new Partita(m, p.getX(), p.getZ()));
			Pagine.mostra(p, FOGLIO + ":");
		});
		Pagine.register(FOGLIO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Partita g = PARTITE.get(p.getUUID());
				return g == null ? null : foglio(g.d, g.scelta, g.detto, g.ultima);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Partita g = PARTITE.get(p.getUUID());
				if (g == null) {
					return;
				}
				if (action.equals("basta")) {
					PARTITE.remove(p.getUUID());
					Pagine.chiudi(p);
					if (g.d.vince < 0) { // not whoever has played it to the end
						Vita.scrive(p, ChatFormatting.GRAY, "dama.lasciata");
					}
				} else if (action.matches("[0-9]{1,2}") && g.d.tocca == 0 && g.d.vince < 0) {
					tocca(p, g, Integer.parseInt(action));
				}
			}
		});
	}

	private static void tocca(ServerPlayer p, Partita g, int square) {
		List<Dama.Mossa> all = g.d.mosse();
		if (square < 0 || square > 31) {
			return;
		}
		Dama.Mossa m = g.scelta < 0 ? null : all.stream().filter(o -> o.da() == g.scelta && o.a() == square).findFirst().orElse(null);
		if (m != null) {
			g.d.gioca(m);
			g.ultima = m;
			g.scelta = -1;
			g.detto = "";
			if (g.d.vince < 0) {
				double grade = grado(p.getAttachedOrElse(GRADO, 0));
				Random r = new Random(p.getRandom().nextLong());
				g.risponde = p.level().getGameTime() + 24 + p.getRandom().nextInt(26);
				g.pensa = CompletableFuture.supplyAsync(() -> g.d.pensa(grade > 0.7 ? 5 : 4, grade, r), Util.backgroundExecutor());
			} else {
				finita(p, g);
			}
		} else if (all.stream().anyMatch(o -> o.da() == square)) {
			g.scelta = square;
			g.detto = "";
		} else if (Dama.parte(g.d.tavola[square]) == 0) {
			g.scelta = -1;
			g.detto = all.getFirst().prese().length > 0 ? "obbligo" : "ferma"; // there is something to be taken, and it is not with that one
		}
	}

	/** The board, the men, what may be touched. Pure. */
	static Pagina foglio(Dama d, int chosen, String said, Dama.Mossa last) {
		String now = d.vince == 0 ? "vinto" : d.vince == 1 ? "perso" : d.vince == 2 ? "patta" : !said.isEmpty() ? said : d.tocca == 1 ? "pensa" : chosen >= 0 ? "dove" : "tocca";
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo")).piccolo(Component.translatable(K + "conto", d.pezzi(0), d.pezzi(1))).disegno(tavola(d, chosen, last));
		if (d.vince == 0) {
			w.buono(Component.translatable(K + now));
		} else {
			w.testo(Component.translatable(K + now));
		}
		return w.tasto(Component.translatable(K + (d.vince < 0 ? "basta" : "chiudi")), FOGLIO + ":basta").pagina(FOGLIO);
	}

	static Disegno tavola(Dama d, int chosen, Dama.Mossa last) {
		int side = 8 * LATO;
		Disegno out = new Disegno(side + 8).pieno(DA - 4, 0, DA + side + 4, side + 8, 0x7A5A36).pieno(DA, 4, DA + side, 4 + side, 0xEFE3C6);
		Set<Integer> from = new HashSet<>(), to = new HashSet<>();
		if (d.tocca == 0 && d.vince < 0) {
			for (Dama.Mossa m : d.mosse()) {
				from.add(m.da());
				if (m.da() == chosen) {
					to.add(m.a());
				}
			}
		}
		for (int s = 0; s < 32; s++) {
			int x = DA + (7 - Dama.colonna(s)) * LATO, y = 4 + (7 - Dama.riga(s)) * LATO; // one's own men below, and the dark corner on the right: so the board is laid in Italy
			boolean was = last != null && (last.da() == s || last.a() == s);
			out.pieno(x, y, x + LATO, y + LATO, s == chosen ? 0xD9A640 : to.contains(s) ? 0x5E9C48 : was ? 0x9C7A50 : 0x86623C);
			byte b = d.tavola[s];
			if (b != Dama.VUOTA) {
				boolean mine = Dama.parte(b) == 0;
				int c = mine ? 0xF7F1E2 : 0x2E2A2C, edge = mine ? 0xC9BFA6 : 0x141214;
				out.pieno(x + 3, y + 2, x + LATO - 3, y + LATO - 2, edge).pieno(x + 2, y + 3, x + LATO - 2, y + LATO - 3, edge).pieno(x + 3, y + 3, x + LATO - 3, y + LATO - 4, c);
				if (Dama.dama(b)) {
					out.pieno(x + 5, y + 5, x + LATO - 5, y + LATO - 6, 0xC2302C);
				}
			} else if (to.contains(s)) {
				out.pieno(x + 5, y + 5, x + LATO - 5, y + LATO - 5, 0xBFE0A8);
			}
			if (from.contains(s) || to.contains(s) || Dama.parte(b) == 0 && d.tocca == 0 && d.vince < 0) {
				out.tocca(x, y, x + LATO, y + LATO, FOGLIO + ":" + s);
			}
		}
		return out;
	}

	/** Every second: the other answers; whoever gets up has given in. */
	public static void secondo(ServerLevel city) {
		long now = city.getGameTime();
		for (Map.Entry<UUID, Partita> e : Map.copyOf(PARTITE).entrySet()) {
			Partita g = e.getValue();
			if (!(city.getPlayerByUUID(e.getKey()) instanceof ServerPlayer p) || Math.hypot(p.getX() - g.x, p.getZ() - g.z) > LONTANO) {
				PARTITE.remove(e.getKey());
				continue;
			}
			if (g.d.tocca != 1 || g.d.vince >= 0 || g.pensa == null || !g.pensa.isDone() || now < g.risponde) {
				continue;
			}
			Dama.Mossa m = g.pensa.isCompletedExceptionally() ? null : g.pensa.join();
			g.pensa = null;
			if (m == null) {
				PARTITE.remove(e.getKey());
				continue;
			}
			int taken = m.prese().length;
			g.d.gioca(m);
			g.ultima = m;
			List<CittadinoEntity> here = Giornate.chi(city, g.m);
			if (!here.isEmpty()) {
				here.getFirst().gesture(Gesto.GIOCA_CARTA);
				if (taken > 1 || taken == 1 && p.getRandom().nextInt(3) == 0) {
					Vita.dice(here.getFirst(), "dama.dice.mangia." + p.getRandom().nextInt(3));
				} else if (p.getRandom().nextInt(7) == 0) {
					Vita.dice(here.get(p.getRandom().nextInt(here.size())), "dama.dice.intanto." + p.getRandom().nextInt(4));
				}
			}
			Pagine.mostra(p, FOGLIO + ":");
			if (g.d.vince >= 0) {
				finita(p, g);
			}
		}
	}

	private static void finita(ServerPlayer p, Partita g) {
		int won = p.getAttachedOrElse(GRADO, 0);
		p.setAttached(GRADO, Math.clamp(won + (g.d.vince == 0 ? 1 : g.d.vince == 1 ? -1 : 0), 0, 6));
		Vita.scrive(p, g.d.vince == 0 ? ChatFormatting.GREEN : ChatFormatting.YELLOW, "dama.fine." + (g.d.vince == 0 ? "vinta" : g.d.vince == 1 ? "persa" : "patta"));
		List<CittadinoEntity> here = Giornate.chi((ServerLevel) p.level(), g.m);
		if (!here.isEmpty()) {
			Vita.dice(here.getFirst(), "dama.dice.fine." + (g.d.vince == 0 ? "vinta" : "persa"));
			Vita.affetto(p, here.getFirst().resident(), 2);
		}
		Giornate.compiuta(p, g.m.id(), Vita.giorno(p));
	}
}
