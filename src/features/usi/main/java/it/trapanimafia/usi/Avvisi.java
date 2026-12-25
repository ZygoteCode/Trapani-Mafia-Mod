package it.trapanimafia.usi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.NameDays;
import it.trapanimafia.personaggi.giornale.Gazzetta;
import it.trapanimafia.usi.Bacheca.Foglio;
import it.trapanimafia.world.guide.Oggi;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** What is written in the town (I-14, I-46, I-82…I-84): the notice boards, each with the sheets of its place, the newspaper on the tables, the calendar and the clock on the wall. */
final class Avvisi {
	/** How many sheets there are for each place ("trapani_mafia.avviso.&lt;place&gt;.&lt;n&gt;": the title, a line down, the text). */
	static final Map<Luogo, Integer> SHEETS = new EnumMap<>(Map.of(Luogo.STRADA, 8, Luogo.CONDOMINIO, 7, Luogo.CIRCOLO, 4, Luogo.MUNICIPIO, 5, Luogo.UFFICI, 4, Luogo.CASERMA, 4, Luogo.ANTIRACKET, 4, Luogo.BOTTEGA, 4));
	private static final int ON_BOARD = 6, DAYS_AHEAD = 7, LINES = 5;

	private Avvisi() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Bacheca.TYPE, Bacheca.CODEC);
		Usi.on(Avvisi::board, "bacheca");
		Usi.on(Avvisi::blackboard, "lavagna_bottega_*");
		// the board of the parish and the box by the door of the church (phase 23)
		Usi.on((p, level, pos, state) -> {
			level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.PLAYERS, 0.5f, 0.9f);
			return it.trapanimafia.events.chiesa.Caritas.bacheca(p, pos.getX(), pos.getZ());
		}, "bacheca_parrocchia");
		Usi.on((p, level, pos, state) -> {
			it.trapanimafia.events.chiesa.Caritas.offerta(p, pos.getX(), pos.getZ(), 200);
			return true;
		}, "cassetta_offerte");
		Usi.on((p, level, pos, state) -> it.trapanimafia.events.chiesa.Canonica.spazza(p, level, pos), "foglie_sagrato");
		Usi.on((p, level, pos, state) -> it.trapanimafia.events.chiesa.Solidale.gioca(p, pos) ? it.trapanimafia.events.chiesa.Solidale.balilla(p, level, pos) : it.trapanimafia.usi.calcetto.CalcettoGioco.comincia(p, level, pos), "calcio_balilla");
		for (String crib : new String[] {"presepe_paese", "presepe_mare", "presepe_pane"}) {
			Usi.on((p, level, pos, state) -> it.trapanimafia.events.chiesa.Ricorrenze.presepe(p, level, pos, crib), crib);
		}
		Usi.on((p, level, pos, state) -> it.trapanimafia.events.chiesa.Ricorrenze.te(p, level, pos), "tavolino_te");
		Usi.on((p, level, pos, state) -> it.trapanimafia.events.chiesa.Solidale.pentola(p, pos), "pentolone_sagra");
		Usi.on((p, level, pos, state) -> {
			level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.PLAYERS, 0.8f, 1);
			Gazzetta.read(p);
			return true;
		}, "pila_giornali", "set_tavolo_bar", "menabo");
		Usi.on(Avvisi::calendar, "calendario");
		Usi.on(Avvisi::clock, "orologio_parete");
	}

	/** The blackboard before a shop (phase 22 [CO-2]): its name, its hours of today, why it is shut; before a pharmacy, which one is on duty. */
	private static boolean blackboard(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		var near = it.trapanimafia.world.guide.Luoghi.vicini(pos.getX(), pos.getZ(), 22, k -> it.trapanimafia.world.guide.Orari.kept(k) && k != it.trapanimafia.world.city.CityEnums.PoiKind.ATM);
		var data = it.trapanimafia.world.CityRepository.ready(pos.getX(), pos.getZ());
		if (near.isEmpty() || data == null) {
			return false;
		}
		var shop = near.getFirst();
		long day = CityCalendar.day(level.getOverworldClockTime());
		var g = it.trapanimafia.world.guide.Bottega.di(shop.kind(), shop.osmRef(), day);
		String name = data.data().string(shop.name()), hours = g.scritto();
		String k = "trapani_mafia.bottega.";
		p.sendSystemMessage(Component.literal(name == null ? "" : name).withStyle(net.minecraft.ChatFormatting.GOLD));
		if (g.motivo() != it.trapanimafia.world.guide.Bottega.Motivo.NESSUNO) {
			p.sendSystemMessage(Component.translatable(k + g.motivo().key()));
		}
		if (g.motivo() != it.trapanimafia.world.guide.Bottega.Motivo.TURNO) {
			p.sendSystemMessage(hours.isEmpty() ? Component.translatable(k + "chiuso") : Component.translatable(k + "orario", hours));
		}
		int off = it.trapanimafia.world.live.Lavagnette.sconto(shop.osmRef(), day);
		if (off > 0 && (shop.kind() == it.trapanimafia.world.city.CityEnums.PoiKind.CLOTHES || shop.kind() == it.trapanimafia.world.city.CityEnums.PoiKind.SHOES || shop.kind() == it.trapanimafia.world.city.CityEnums.PoiKind.GIFT)) {
			p.sendSystemMessage(Component.translatable(k + "saldi", off).withStyle(net.minecraft.ChatFormatting.RED));
		}
		level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.PLAYERS, 0.5f, 1.3f);
		return true;
	}

	private static boolean board(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		long clock = level.getOverworldClockTime();
		ServerPlayNetworking.send(p, new Bacheca(of(Luogo.of(pos), CityCalendar.day(clock), CityCalendar.hour(clock), pos.asLong(), Classifica.best(level.getServer(), LINES), TorneoCircolo.albo(level.getServer()))));
		level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.PLAYERS, 0.5f, 0.8f);
		return true;
	}

	/** What hangs on a board: the programme of the week, the ranking at the club, and the notices of the place, which change every three days. */
	static List<Foglio> of(Luogo place, long day, double hour, long seed, List<Classifica.Voce> best) {
		return of(place, day, hour, seed, best, List.of());
	}

	static List<Foglio> of(Luogo place, long day, double hour, long seed, List<Classifica.Voce> best, List<String> cups) {
		List<Foglio> out = new ArrayList<>();
		out.add(new Foglio(0, Component.translatable("trapani_mafia.avviso.programma"), programme(day, hour)));
		if (place == Luogo.CIRCOLO) {
			List<Component> lines = new ArrayList<>();
			for (int k = 0; k < best.size(); k++) {
				Classifica.Voce v = best.get(k);
				lines.add(Component.literal((k + 1) + ". " + v.name() + "  " + v.total()));
			}
			out.add(new Foglio(2, Component.translatable("trapani_mafia.avviso.classifica"), lines.isEmpty() ? List.of(Component.translatable("trapani_mafia.avviso.classifica.vuota")) : lines));
		}
		if (place == Luogo.CIRCOLO && !cups.isEmpty()) {
			out.add(new Foglio(2, Component.translatable("trapani_mafia.avviso.torneo"), cups.stream().map(n -> (Component) Component.literal("\u2605 " + n)).toList()));
		}
		List<String> keys = new ArrayList<>();
		notices(place, keys);
		Random r = new Random(seed * 31 + Math.floorDiv(day, 3L) * 7919);
		Collections.shuffle(keys, r);
		if (place == Luogo.CONDOMINIO || place == Luogo.CIRCOLO || place == Luogo.BOTTEGA) { // and one from the street
			List<String> street = new ArrayList<>();
			notices(Luogo.STRADA, street);
			keys.addFirst(street.get(r.nextInt(street.size())));
		}
		int papers = r.nextInt(3);
		for (String key : keys) {
			if (out.size() >= ON_BOARD) {
				break;
			}
			int paper = new int[] {1, 3, 0, 2}[(papers + out.size()) % 4];
			out.add(new Foglio(paper, Component.translatable(key + ".titolo"), List.of(Component.translatable(key))));
		}
		return out;
	}

	private static void notices(Luogo place, List<String> keys) {
		for (int n = 1; n <= SHEETS.getOrDefault(place, 0); n++) {
			keys.add("trapani_mafia.avviso." + place.name().toLowerCase(java.util.Locale.ROOT) + "." + n);
		}
	}

	/** The days to come that have something: what, and when. */
	static List<Component> programme(long day, double hour) {
		List<Component> out = new ArrayList<>();
		for (int k = 0; k < DAYS_AHEAD && out.size() < LINES; k++) {
			Component when = k == 0 ? Component.translatable("trapani_mafia.avviso.oggi") : k == 1 ? Component.translatable("trapani_mafia.avviso.domani") : Component.translatable("trapani_mafia.giorno." + CityCalendar.weekday(day + k));
			List<String> what = new ArrayList<>();
			int cycle = CityCalendar.cycleDay(day + k);
			if (cycle == CityCalendar.MISTERI_DAY) {
				what.add("trapani_mafia.avviso.giorno.misteri");
			} else if (cycle == CityCalendar.MEMORIA_DAY) {
				what.add("trapani_mafia.avviso.giorno.memoria");
			} else if (cycle == CityCalendar.SANT_ALBERTO_DAY) {
				what.add("trapani_mafia.avviso.giorno.sant_alberto");
			} else if (cycle == CityCalendar.FESTA_DAY) {
				what.add("trapani_mafia.avviso.giorno.festa");
			}
			for (Oggi.Voce v : Oggi.of(day + k, k == 0 ? hour : 0)) {
				if (!v.id().equals("natale") || k == 0 || !DailyEvents.christmas(day + k - 1)) { // the huts of Christmas once, not every day
					what.add(v.key());
				}
			}
			for (String w : what) {
				if (out.size() < LINES) {
					out.add(Component.translatable("trapani_mafia.avviso.riga", when, Component.translatable(w)));
				}
			}
		}
		return out.isEmpty() ? List.of(Component.translatable("trapani_mafia.avviso.niente")) : out;
	}

	/** The day as the calendar of the butcher has it: the weekday, the date, whose name day it is. */
	private static boolean calendar(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		long day = CityCalendar.day(level.getOverworldClockTime());
		int cycle = CityCalendar.cycleDay(day);
		var date = java.time.LocalDate.ofYearDay(2025, NameDays.dayOfYear(cycle) + 1);
		Component what = Component.translatable("trapani_mafia.calendario.data", Component.translatable("trapani_mafia.giorno." + CityCalendar.weekday(day)), date.getDayOfMonth(), Component.translatable("trapani_mafia.mese." + date.getMonthValue()));
		List<String> names = NameDays.names(cycle);
		p.sendOverlayMessage(names.isEmpty() ? what : Component.translatable("trapani_mafia.calendario.onomastico", what, String.join(", ", names.subList(0, Math.min(4, names.size())))));
		return true;
	}

	private static boolean clock(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		double hour = CityCalendar.hour(level.getOverworldClockTime());
		String time = String.format("%02d:%02d", (int) hour, (int) (hour % 1 * 60));
		String part = hour >= 13.5 && hour < 16 ? "controra" : hour < 5 ? "notte" : hour < 12 ? "mattina" : hour < 13.5 ? "pranzo" : hour < 20 ? "sera" : "cena";
		Usi.tell(p, "clock." + part, time);
		level.playSound(null, pos, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 0.3f, 1.8f);
		return true;
	}
}
