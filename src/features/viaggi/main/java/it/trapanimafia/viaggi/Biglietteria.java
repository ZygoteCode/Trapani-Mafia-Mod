package it.trapanimafia.viaggi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.world.live.funivia.Funivia;
import it.trapanimafia.world.live.mare.Navigazione;
import it.trapanimafia.world.live.mare.Viaggio;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The tickets of what runs to its timetable, and the machines that sell them: the cableway of Erice (the prices of 2026 for who lives in the province of Trapani: 4
 * euros a way, 6.50 there and back) in its two stations, and the day on the Egadi (there and back by hydrofoil, a price of its kind) in the terminal of the port.
 * The machine says whether it runs today, its hours, and when the next ones leave.
 */
public final class Biglietteria {
	/** What a machine sells: its ticket, the price of one way and of there and back, in cents (0 for what is not sold). */
	public enum Linea {
		FUNIVIA("biglietto_funivia", 400, 650),
		EGADI("biglietto_egadi", 0, 2500),
		TRENO("biglietto_treno", 230, 460);

		public final String item;
		public final long oneWay, both;

		Linea(String item, long oneWay, long both) {
			this.item = item;
			this.oneWay = oneWay;
			this.both = both;
		}

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	static final Map<Linea, Item> TICKETS = new EnumMap<>(Linea.class);
	/** The terminal of the ferries and the hydrofoils, on the quay of Via Ammiraglio Staiti. */
	private static final double PORT_X = -170, PORT_Z = 456;
	/** The stations of Trapani and of Paceco. */
	private static final double[][] STATIONS = {{466, 88}, {3235, 3007}};

	/** What the screen of the machine shows: which line, the state of the day, its hours, the next departures, the prices. */
	public record Vista(String line, String state, String hours, List<String> next, long oneWay, long both) implements CustomPacketPayload {
		public static final Type<Vista> TYPE = new Type<>(TrapaniIds.id("biglietteria"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Vista> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Vista::line, ByteBufCodecs.STRING_UTF8, Vista::state,
				ByteBufCodecs.STRING_UTF8, Vista::hours, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Vista::next, ByteBufCodecs.VAR_LONG, Vista::oneWay, ByteBufCodecs.VAR_LONG, Vista::both,
				Vista::new);

		@Override
		public Type<Vista> type() {
			return TYPE;
		}
	}

	/** What the player buys: which line, and whether there and back. */
	public record Compra(String line, boolean both) implements CustomPacketPayload {
		public static final Type<Compra> TYPE = new Type<>(TrapaniIds.id("compra_biglietto"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Compra> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Compra::line, ByteBufCodecs.BOOL, Compra::both, Compra::new);

		@Override
		public Type<Compra> type() {
			return TYPE;
		}
	}

	private Biglietteria() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Vista.TYPE, Vista.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Compra.TYPE, Compra.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Compra.TYPE, (c, context) -> {
			for (Linea l : Linea.values()) {
				if (l.key().equals(c.line())) {
					buy(context.player(), l, c.both());
				}
			}
		});
		it.trapanimafia.usi.Usi.on((player, level, pos, state) -> {
			ServerPlayNetworking.send(player, view(at(pos), level.getOverworldClockTime()));
			return true;
		}, "biglietteria_automatica");
	}

	/** Which line a machine sells: the one of the place it stands in. */
	static Linea at(BlockPos pos) {
		for (double[] s : STATIONS) {
			if (Math.hypot(pos.getX() - s[0], pos.getZ() - s[1]) < 80) {
				return Linea.TRENO;
			}
		}
		return Math.hypot(pos.getX() - PORT_X, pos.getZ() - PORT_Z) < 120 ? Linea.EGADI : Linea.FUNIVIA;
	}

	static String time(double hour) {
		int minutes = (int) Math.round(hour * 60) % (24 * 60);
		return String.format(Locale.ROOT, "%d:%02d", minutes / 60, minutes % 60);
	}

	/** What the machine of a line says now. */
	static Vista view(Linea line, long clock) {
		long day = CityCalendar.day(clock);
		List<String> next = new ArrayList<>();
		if (line == Linea.FUNIVIA) {
			Funivia.Stato state = Funivia.state(clock);
			double[] hours = Funivia.hours(day);
			if (state == Funivia.Stato.APERTA) {
				long ride = (long) Math.ceil(clock / Funivia.EVERY);
				for (int k = 0; k < 3; k++) {
					next.add(time(CityCalendar.hour((long) ((ride + k * 3) * Funivia.EVERY))));
				}
			}
			return new Vista(line.key(), state.name().toLowerCase(Locale.ROOT), hours == null ? "" : time(hours[0]) + " – " + time(hours[1]), next, line.oneWay, line.both);
		}
		if (line == Linea.TRENO) {
			List<Double> leaving = it.trapanimafia.world.live.treno.Treni.departures(day);
			for (double at : leaving) {
				if (at > clock && next.size() < 3) {
					next.add(time(CityCalendar.hour((long) at)));
				}
			}
			String hours = time(CityCalendar.hour(leaving.getFirst().longValue())) + " – " + time(CityCalendar.hour(leaving.getLast().longValue()));
			return new Vista(line.key(), next.isEmpty() ? "chiusa" : "aperta", hours, next, line.oneWay, line.both);
		}
		List<Viaggio> today = Navigazione.hydrofoils(day);
		if (today.isEmpty()) {
			return new Vista(line.key(), "vento", "", next, line.oneWay, line.both);
		}
		for (Viaggio v : today) {
			if (v.leaves > clock && next.size() < 3) {
				next.add(time(CityCalendar.hour((long) v.leaves)));
			}
		}
		String hours = time(CityCalendar.hour((long) today.getFirst().leaves)) + " – " + time(CityCalendar.hour((long) today.getLast().leaves));
		return new Vista(line.key(), next.isEmpty() ? "chiusa" : "aperta", hours, next, line.oneWay, line.both);
	}

	/** Whether the player is near where the machines of a line are. */
	private static boolean near(ServerPlayer p, Linea line) {
		if (line == Linea.TRENO) {
			for (double[] s : STATIONS) {
				if (Math.hypot(p.getX() - s[0], p.getZ() - s[1]) < 90) {
					return true;
				}
			}
			return false;
		}
		if (line == Linea.EGADI) {
			return Math.hypot(p.getX() - PORT_X, p.getZ() - PORT_Z) < 120;
		}
		return Math.hypot(p.getX() - it.trapanimafia.world.live.funivia.Linea.VALLE_X, p.getZ() - it.trapanimafia.world.live.funivia.Linea.VALLE_Z) < 40
				|| Math.hypot(p.getX() - it.trapanimafia.world.live.funivia.Linea.MONTE_X, p.getZ() - it.trapanimafia.world.live.funivia.Linea.MONTE_Z) < 40;
	}

	private static void buy(ServerPlayer p, Linea line, boolean both) {
		long price = both ? line.both : line.oneWay;
		if (!near(p, line) || price <= 0) {
			return;
		}
		if (!EconomyService.pay(p, price, "trapani_mafia.biglietto.spesa." + line.key(), line == Linea.FUNIVIA ? "Funivia Trapani-Erice" : line == Linea.TRENO ? "Treni regionali" : "Aliscafi per le Egadi")) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.funivia.niente_soldi").withStyle(ChatFormatting.RED));
			return;
		}
		ItemStack tickets = new ItemStack(TICKETS.get(line), line != Linea.EGADI && both ? 2 : 1);
		if (!p.getInventory().add(tickets)) {
			p.drop(tickets, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.biglietto.comprato." + line.key() + (both ? "_ar" : "")).withStyle(ChatFormatting.AQUA));
	}

	/** Stamps a ticket of the player as they get on; who plays in creative travels free. False, with the reason on the screen, when there is none. */
	static boolean punch(ServerPlayer p, Linea line) {
		if (p.getAbilities().instabuild) {
			return true;
		}
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (s.is(TICKETS.get(line))) {
				s.shrink(1);
				return true;
			}
		}
		p.sendOverlayMessage(Component.translatable("trapani_mafia.biglietto.manca." + line.key()));
		return false;
	}
}
