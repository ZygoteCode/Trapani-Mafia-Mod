package it.trapanimafia.viaggi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.world.live.funivia.Funivia;
import it.trapanimafia.world.live.funivia.Linea;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The tickets of the cableway (prices of 2026, for who lives in the province of Trapani: 4 euros up or down, 6.50 there and back) and the machines that sell them, in both
 * stations. The machine says whether the cableway runs today, its hours, and when the next cabins leave.
 */
public final class Biglietteria {
	/** In cents: one way, there and back. */
	public static final long ONE_WAY = 400, RETURN = 650;
	static Item ticket;

	/** What the screen of the machine shows: the state of the line, the hours of the day, the next departures, the prices. */
	public record Vista(String state, String hours, List<String> next, long oneWay, long both) implements CustomPacketPayload {
		public static final Type<Vista> TYPE = new Type<>(TrapaniIds.id("biglietteria_funivia"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Vista> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Vista::state, ByteBufCodecs.STRING_UTF8, Vista::hours,
				ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Vista::next, ByteBufCodecs.VAR_LONG, Vista::oneWay, ByteBufCodecs.VAR_LONG, Vista::both, Vista::new);

		@Override
		public Type<Vista> type() {
			return TYPE;
		}
	}

	/** What the player buys: true for there and back. */
	public record Compra(boolean both) implements CustomPacketPayload {
		public static final Type<Compra> TYPE = new Type<>(TrapaniIds.id("compra_funivia"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Compra> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Compra::both, Compra::new);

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
		ServerPlayNetworking.registerGlobalReceiver(Compra.TYPE, (c, context) -> buy(context.player(), c.both()));
		it.trapanimafia.usi.Usi.on((player, level, pos, state) -> {
			ServerPlayNetworking.send(player, view(level.getOverworldClockTime()));
			return true;
		}, "biglietteria_automatica");
	}

	/** What the machine says now. */
	static Vista view(long clock) {
		long day = CityCalendar.day(clock);
		Funivia.Stato state = Funivia.state(clock);
		double[] hours = Funivia.hours(day);
		String open = hours == null ? "" : time(hours[0]) + " – " + time(hours[1]);
		List<String> next = new ArrayList<>();
		if (state == Funivia.Stato.APERTA) {
			long ride = (long) Math.ceil(clock / Funivia.EVERY);
			for (int k = 0; k < 3; k++) {
				next.add(time(CityCalendar.hour((long) ((ride + k * 3) * Funivia.EVERY))));
			}
		}
		return new Vista(state.name().toLowerCase(Locale.ROOT), open, next, ONE_WAY, RETURN);
	}

	static String time(double hour) {
		int minutes = (int) Math.round(hour * 60) % (24 * 60);
		return String.format(Locale.ROOT, "%d:%02d", minutes / 60, minutes % 60);
	}

	/** Whether the player is near one of the two stations, where the machines are. */
	private static boolean atStation(ServerPlayer p) {
		return Math.hypot(p.getX() - Linea.VALLE_X, p.getZ() - Linea.VALLE_Z) < 40 || Math.hypot(p.getX() - Linea.MONTE_X, p.getZ() - Linea.MONTE_Z) < 40;
	}

	private static void buy(ServerPlayer p, boolean both) {
		if (!atStation(p)) {
			return;
		}
		long price = both ? RETURN : ONE_WAY;
		if (!EconomyService.pay(p, price, "trapani_mafia.funivia.spesa", "Funivia Trapani-Erice")) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.funivia.niente_soldi").withStyle(ChatFormatting.RED));
			return;
		}
		ItemStack tickets = new ItemStack(ticket, both ? 2 : 1);
		if (!p.getInventory().add(tickets)) {
			p.drop(tickets, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		p.sendSystemMessage(Component.translatable(both ? "trapani_mafia.funivia.comprati" : "trapani_mafia.funivia.comprato").withStyle(ChatFormatting.AQUA));
	}

	/** Stamps a ticket of the player as they get in; who plays in creative rides free. False, with the reason on the screen, when there is none. */
	static boolean punch(ServerPlayer p) {
		if (p.getAbilities().instabuild) {
			return true;
		}
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (s.is(ticket)) {
				s.shrink(1);
				return true;
			}
		}
		p.sendOverlayMessage(Component.translatable("trapani_mafia.funivia.senza_biglietto"));
		return false;
	}
}
