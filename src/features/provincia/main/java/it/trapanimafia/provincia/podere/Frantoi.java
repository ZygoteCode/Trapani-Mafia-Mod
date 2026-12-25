package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.impresa.Imprese;
import it.trapanimafia.provincia.vendita.Quaderni;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.usi.Usi;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

/** One's own mill beside one's own olives (phase 25 [IT-43]): a pressing at a time, some tins for the house and for the stall, the rest to who buys it all. Server thread. */
final class Frantoi {
	static final String K = "trapani_mafia.frantoio_proprio.";

	private Frantoi() {
	}

	private static net.minecraft.network.chat.MutableComponent t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static void register() {
		Usi.on(Frantoi::porta, "frantoio_podere");
		Pagine.register("frantoio", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Podere o = Terreni.mio(p, about);
				return o == null || o.coltura() != Coltura.OLIVO ? null : di(o, Quaderni.etichetta(p), CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Podere o = Terreni.mio(p, about);
				if (o != null && o.coltura() == Coltura.OLIVO) {
					Frantoi.tasto(p, o, action);
				}
			}
		});
	}

	public static boolean porta(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		Particella q = Terreni.vicina(pos);
		if (q == null || Terreni.mio(p, q.id()) == null) {
			p.sendOverlayMessage(t("msg.odore"));
			return true;
		}
		Pagine.mostra(p, "frantoio:" + q.id());
		return true;
	}

	/** Pure. @param label how much more one's own label is worth, one for none */
	static Pagina di(Podere o, double label, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo", PaginaTerre.nome(o.dove())));
		Frantoio f = o.frantoio;
		if (f == null) {
			return w.testo(t("come", Tabella.intero("frantoio.lotto"), Tabella.intero("frantoio.latte"))).tasto(t("tasto.apri", Money.format(Tabella.cents("frantoio.apertura"))), "frantoio:apri").tasto(t("tasto.podere"), "frantoio:podere")
					.pagina("frantoio");
		}
		w.dato(t("olive"), PaginaTerre.t("chili", PaginaTerre.numero(o.cassette))).dato(t("pulizia"), Component.literal(f.pulizia + "%"));
		if (f.pulizia < 60) {
			w.avviso(t("sporco"));
		}
		if (f.pulizia < 95) {
			w.tasto(t("tasto.pulisci", Money.format(Tabella.cents("frantoio.pulizia"))), "frantoio:pulisci");
		}
		w.riga();
		if (!Frantoio.basta(o.cassette)) {
			w.testo(t("poche", Tabella.intero("frantoio.lotto") / 2));
		} else {
			for (boolean cold : new boolean[] {true, false}) {
				Frantoio.Molitura m = f.prova(o.cassette, o.qualita(day), cold, label);
				w.testo(t(cold ? "freddo" : "solito", m.chili(), m.litri()));
				w.piccolo(t("resta", m.latte(), Money.format(m.ricavo())));
				w.tasto(t(cold ? "tasto.freddo" : "tasto.solito"), cold ? "frantoio:freddo" : "frantoio:solito");
			}
		}
		return w.riga().tasto(t("tasto.podere"), "frantoio:podere").pagina("frantoio");
	}

	private static boolean paga(ServerPlayer p, String what) {
		long cost = Tabella.cents("frantoio." + what);
		if (EconomyService.pay(p, cost, "trapani_mafia.ledger.frantoio", "")) {
			return true;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cost)).withStyle(ChatFormatting.RED));
		return false;
	}

	private static void tasto(ServerPlayer p, Podere o, String what) {
		if (what.equals("podere")) {
			Pagine.apri(p, "podere:" + o.id);
			return;
		}
		if (o.frantoio == null) {
			if (what.equals("apri") && !o.dove().alCancello() && paga(p, "apertura")) {
				o.frantoio = new Frantoio();
				Terreni.cambiato(p.level().getServer());
			}
			return;
		}
		if (Math.hypot(p.getX() - o.dove().cx(), p.getZ() - o.dove().cz()) >= 90) {
			p.sendSystemMessage(t("msg.vieni").withStyle(ChatFormatting.GRAY));
			return;
		}
		switch (what) {
			case "pulisci" -> {
				if (o.frantoio.pulizia < 95 && paga(p, "pulizia")) {
					o.frantoio.pulizia = 100;
				}
			}
			case "freddo", "solito" -> {
				if (!Frantoio.basta(o.cassette)) {
					return;
				}
				long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
				Frantoio.Molitura m = o.frantoio.molisce(o.cassette, o.qualita(day), what.equals("freddo"), Quaderni.etichetta(p));
				o.cassette -= m.chili();
				o.consegne++;
				Raccolti.miei(p, "olio_nuovo", m.latte());
				Quaderni.buono(p, false, Frantoio.voto(o.qualita(day), o.frantoio.pulizia, what.equals("freddo")));
				Imprese.vende(p, m.ricavo(), "trapani_mafia.ledger.frantoio", "");
				p.level().playSound(null, p.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 0.8f, 0.6f);
				p.sendSystemMessage(t("msg.fatto", m.litri(), m.latte(), Money.format(m.ricavo())).withStyle(ChatFormatting.GREEN));
				Terreni.cambiato(p.level().getServer());
				return;
			}
			default -> {
				return;
			}
		}
		Terreni.salva(p.level().getServer());
	}
}
