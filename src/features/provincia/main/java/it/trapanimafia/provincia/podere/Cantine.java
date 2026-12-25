package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.impresa.Imprese;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.usi.Usi;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One's own cellar beside one's own vines (phase 25 [IT-20]): one treads the grapes, looks at the must every day, racks it in time, and then it is wine; or it ages for years. It is sold a barrel at a time
 * to who bottles it; six bottles always stay at home. Server thread.
 */
public final class Cantine {
	private static final String K = PaginaCantina.K;
	/** How many bottles of a barrel are for the house. */
	private static final int CASA = 6;

	private Cantine() {
	}

	static void register() {
		Usi.on(Cantine::porta, "cantina_podere");
		Pagine.register("cantina", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Podere o = Terreni.mio(p, about);
				return o == null || o.coltura() != Coltura.VITE ? null : PaginaCantina.di(o, giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Podere o = Terreni.mio(p, about);
				if (o != null && o.coltura() == Coltura.VITE) {
					Cantine.tasto(p, o, action.split(":"));
				}
			}
		});
	}

	/** The best barrel a player has ready, among all their cellars, as good as that at least; taken away and paid so much more than here. @return the money, or -1 when there is none */
	public static long parte(ServerPlayer p, double least, double more) {
		long day = giorno(p);
		Podere from = null;
		Botte best = null;
		for (Podere o : Terreni.di(p)) {
			for (Botte b : o.cantina == null ? java.util.List.<Botte>of() : o.cantina.botti) {
				if (b.vino(day) && b.qualita >= least && (best == null || b.qualita > best.qualita)) {
					from = o;
					best = b;
				}
			}
		}
		if (best == null) {
			return -1;
		}
		long cents = Math.round(PaginaCantina.ricavo(best, day) * more);
		from.cantina.botti.remove(best);
		Terreni.salva(p.level().getServer());
		return cents;
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	/** The door of a cellar: for whom it is of, its sheet; for the others the smell. */
	public static boolean porta(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		Particella q = Terreni.vicina(pos);
		if (q == null || Terreni.mio(p, q.id()) == null) {
			p.sendOverlayMessage(Component.translatable(K + "msg.odore"));
			return true;
		}
		Pagine.mostra(p, "cantina:" + q.id());
		return true;
	}

	private static boolean paga(ServerPlayer p, String what) {
		long cost = Tabella.cents("cantina." + what);
		if (EconomyService.pay(p, cost, "trapani_mafia.ledger.cantina", "")) {
			return true;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cost)).withStyle(ChatFormatting.RED));
		return false;
	}

	private static void tasto(ServerPlayer p, Podere o, String[] w) {
		MinecraftServer server = p.level().getServer();
		long day = giorno(p);
		o.fino(day);
		Cantina c = o.cantina;
		if (w[0].equals("podere")) {
			Pagine.apri(p, "podere:" + o.id);
			return;
		}
		if (c == null) {
			if (w[0].equals("apri") && paga(p, "apertura")) {
				o.cantina = new Cantina();
				Terreni.cambiato(server);
			}
			return;
		}
		boolean near = Math.hypot(p.getX() - o.dove().cx(), p.getZ() - o.dove().cz()) < 90;
		if (!near) { // one does not make wine on the telephone
			p.sendSystemMessage(Component.translatable(K + "msg.vieni").withStyle(ChatFormatting.GRAY));
			return;
		}
		int k = w.length > 1 && w[1].matches("\\d") ? Integer.parseInt(w[1]) : -1;
		Botte b = k >= 0 && k < c.botti.size() ? c.botti.get(k) : null;
		switch (w[0]) {
			case "botte" -> {
				if (c.posti < Cantina.massimo() && paga(p, "botte")) {
					c.posti++;
				}
			}
			case "pigia" -> {
				int n = c.pigia(o, day);
				if (n > 0) {
					suona(p, SoundEvents.SLIME_SQUISH, 0.7f);
					p.sendSystemMessage(Component.translatable(K + "msg.pigiato", n).withStyle(ChatFormatting.GREEN));
				}
			}
			case "cura" -> {
				if (c.cura(day) > 0) {
					suona(p, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 1);
					p.sendOverlayMessage(Component.translatable(K + "msg.cura"));
				}
			}
			case "mosto" -> {
				long year = Math.floorDiv(day, (long) CityCalendar.CYCLE);
				if (c.mosto != year && c.botti.stream().anyMatch(x -> x.fase.equals(Botte.FERMENTA) && day - x.dal <= 1)) {
					c.mosto = year;
					Raccolti.miei(p, "mostarda", 4);
					p.sendOverlayMessage(Component.translatable(K + "msg.mosto"));
				}
			}
			case "fermo" -> {
				if (b != null && b.travasa(day, false)) {
					suona(p, SoundEvents.BOTTLE_FILL, 0.7f);
				}
			}
			case "liquoroso" -> {
				if (b != null && b.siTravasa(day) && paga(p, "acquavite")) {
					b.travasa(day, true);
					suona(p, SoundEvents.BOTTLE_FILL, 0.5f);
				}
			}
			case "assaggio" -> {
				if (b != null && !b.assaggiato && b.vino(day) && paga(p, "assaggio")) {
					b.assaggia(day, o.dove().comune());
					p.sendSystemMessage(Component.translatable(K + (b.denominazione ? "msg.promosso" : "msg.bocciato"), Math.round(b.qualita)).withStyle(b.denominazione ? ChatFormatting.GREEN : ChatFormatting.GOLD));
				}
			}
			case "vendi" -> {
				if (b == null || !b.fase.equals(Botte.ACETO) && !b.vino(day)) {
					return;
				}
				c.botti.remove(k);
				if (b.fase.equals(Botte.ACETO)) {
					Imprese.vende(p, PaginaCantina.ACETO, "trapani_mafia.ledger.cantina", "");
				} else {
					Raccolti.miei(p, b.oggetto(), CASA);
					it.trapanimafia.provincia.vendita.Quaderni.buono(p, true, b.qualita);
					Imprese.vende(p, Math.round(PaginaCantina.ricavo(b, day) * it.trapanimafia.provincia.vendita.Quaderni.etichetta(p)), "trapani_mafia.ledger.cantina", "");
					p.sendSystemMessage(Component.translatable(K + "msg.venduto", PaginaCantina.nome(b, day), CASA).withStyle(ChatFormatting.GREEN));
				}
			}
			default -> {
				return;
			}
		}
		Terreni.salva(server);
	}

	private static void suona(ServerPlayer p, Object sound, float pitch) {
		var one = sound instanceof net.minecraft.core.Holder<?> h ? (net.minecraft.sounds.SoundEvent) h.value() : (net.minecraft.sounds.SoundEvent) sound;
		p.level().playSound(null, p.blockPosition(), one, SoundSource.PLAYERS, 0.9f, pitch);
	}
}
