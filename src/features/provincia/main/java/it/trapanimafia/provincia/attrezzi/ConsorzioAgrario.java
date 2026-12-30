package it.trapanimafia.provincia.attrezzi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.provincia.impresa.Laboratorio;
import it.trapanimafia.provincia.orto.Lotti;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * The shop of the farmers' consortium (phase 25 [IT-54]): one in every town with garden plots, near them; tools and their mending, planters, tanks, a word on what the month asks for. Its name is
 * invented. Server thread, but for where it stands.
 */
public final class ConsorzioAgrario {
	/** How far from the garden plots the shop can be. */
	private static final int VICINO = 170;
	private static final double APRE = 8, PRANZO = 13, RIAPRE = 15.5, CHIUDE = 18.5;

	private ConsorzioAgrario() {
	}

	static void register() {
		SetUps.register((day, x0, z0, side) -> {
			List<SetUps.SetUp> out = new ArrayList<>();
			for (Comuni.Profilo c : Comuni.all()) {
				List<int[]> plots = Lotti.di(c); // the map is looked at only near them
				if (plots.stream().noneMatch(p -> p[0] >= x0 - VICINO && p[0] < x0 + side + VICINO && p[1] >= z0 - VICINO && p[1] < z0 + side + VICINO)) {
					continue;
				}
				if (!Laboratorio.noti(c.id())) {
					return null; // one is still looking for the room
				}
				SetUps.SetUp shop = di(c.id());
				if (shop != null && shop.x() >= x0 && shop.x() < x0 + side && shop.z() >= z0 && shop.z() < z0 + side) {
					out.add(shop);
				}
			}
			return out;
		});
		Usi.on(ConsorzioAgrario::banco, "consorzio_agrario");
		Pagine.register("consorzio", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return PaginaAttrezzi.consorzio(about, giorno(p), Attrezzi.consumati(p).size(), aperto(giorno(p), ora(p)));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("cooperativa") && Comuni.IDS.contains(about)) {
					Pagine.apri(p, "cooperativa:" + about);
					return;
				}
				ConsorzioAgrario.tasto(p, action.split(":"));
			}
		});
		Riparo.mondo(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 60 == 23 && aperto(CityCalendar.day(level.getOverworldClockTime()), CityCalendar.hour(level.getOverworldClockTime()))) {
				dietro(level);
			}
		});
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	/** Whether there is somebody at the counter. Pure. */
	public static boolean aperto(long day, double hour) {
		return CityCalendar.weekday(day) != 6 && !CityCalendar.holiday(day) && (hour >= APRE && hour < PRANZO || hour >= RIAPRE && hour < CHIUDE);
	}

	static String nome(String town) {
		return SetUps.FAR + "consorzio_agrario/" + town;
	}

	/** Where the shop of a town is, as far as one knows: where it stands, or the first of its places. */
	public static int[] dove(String town) {
		BlockPos up = SetUps.posto(nome(town));
		SetUps.SetUp s = up != null || Lotti.di(Comuni.of(town)).isEmpty() ? null : di(town);
		return up != null ? new int[] {up.getX(), up.getZ()} : s == null ? null : new int[] {s.x(), s.z()};
	}

	/** The shop of a town, or null where there is no room for it. */
	public static SetUps.SetUp di(String town) {
		List<int[]> spots = Laboratorio.consorzio(town);
		return spots.isEmpty() ? null : Laboratorio.pezzo(nome(town), "consorzio_agrario", town, spots);
	}

	/** Where who serves stands: before the counter, on its left, as one does who has come out for a word. */
	private static int[] davanti(BlockPos first, int way) {
		var facing = Pieces.way(way);
		BlockPos at = first.relative(facing, 3).relative(facing.getClockWise(), 2);
		return new int[] {at.getX(), at.getZ()};
	}

	private static void dietro(ServerLevel city) {
		for (ServerPlayer p : city.players()) {
			Comuni.Profilo c = Comuni.at(p.getX(), p.getZ());
			BlockPos shop = c == null ? null : SetUps.posto(nome(c.id()));
			if (shop != null && Math.hypot(p.getX() - shop.getX(), p.getZ() - shop.getZ()) < 60) {
				int[] at = davanti(shop, Laboratorio.verso(c.id(), shop.getX(), shop.getZ()));
				InServizio.tiene(city, "consorzio_agrario/" + c.id(), at[0], at[1], Abito.CONTADINO, Accessorio.ZAPPA);
			}
		}
	}

	public static boolean banco(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		Comuni.Profilo c = Comuni.at(pos.getX(), pos.getZ());
		Pagine.mostra(p, "consorzio:" + (c == null ? "trapani" : c.id()));
		return true;
	}

	private static void tasto(ServerPlayer p, String[] w) {
		if (!aperto(giorno(p), ora(p))) {
			return;
		}
		String item = null;
		long cost = 0;
		if (w[0].equals("ripara")) {
			Pagine.apri(p, "attrezzi:");
			return;
		} else if (w[0].equals("attrezzo") && w.length > 1 && Attrezzo.di(w[1]) != null) {
			item = w[1];
			cost = Attrezzo.di(w[1]).prezzo();
		} else if (w[0].equals("pezzo") && w.length > 1 && PaginaAttrezzi.CORTILE.contains(w[1])) {
			item = w[1];
			cost = PaginaAttrezzi.prezzo(w[1]);
		}
		if (item == null) {
			return;
		}
		if (!EconomyService.pay(p, cost, "trapani_mafia.ledger.attrezzi", "")) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cost)).withStyle(ChatFormatting.RED));
			return;
		}
		Attrezzi.da(p, item, 0);
		p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f, 1);
	}
}
