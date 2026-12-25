package it.trapanimafia.provincia;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.core.provincia.Pendolari;
import it.trapanimafia.viaggi.Provincia;
import it.trapanimafia.world.signals.Linee;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The province in a world (phase 20 [PV-1, PV-43]): kept with the overworld, a day more every day, sent to who opens the app. */
public final class ProvinciaServer {
	static final AttachmentType<String> STATO = AttachmentRegistry.create(TrapaniIds.id("provincia"), b -> b.persistent(Codec.STRING));
	/** A province that could not be read, as it was written. */
	private static final AttachmentType<String> ILLEGGIBILE = AttachmentRegistry.create(TrapaniIds.id("provincia_non_letta"), b -> b.persistent(Codec.STRING));

	/** Client -> server: the app has been opened. */
	public record Chiedi() implements CustomPacketPayload {
		public static final Type<Chiedi> TYPE = new Type<>(TrapaniIds.id("provincia_chiedi"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Chiedi> CODEC = StreamCodec.unit(new Chiedi());

		@Override
		public Type<Chiedi> type() {
			return TYPE;
		}
	}

	/** Server -> client: how the province is ({@link StatoProvincia#scrivi}). */
	public record Vista(String stato) implements CustomPacketPayload {
		public static final Type<Vista> TYPE = new Type<>(TrapaniIds.id("provincia_vista"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Vista> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(262_144), Vista::stato, Vista::new);

		@Override
		public Type<Vista> type() {
			return TYPE;
		}
	}

	/** Server -> client: somebody shows a local paper. */
	public record Giornale(String testata) implements CustomPacketPayload {
		public static final Type<Giornale> TYPE = new Type<>(TrapaniIds.id("giornale_zona"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Giornale> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Giornale::testata, Giornale::new);

		@Override
		public Type<Giornale> type() {
			return TYPE;
		}
	}

	private static StatoProvincia state;
	private static MinecraftServer of;

	private ProvinciaServer() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Chiedi.TYPE, Chiedi.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Vista.TYPE, Vista.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Giornale.TYPE, Giornale.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Chiedi.TYPE, (c, context) -> send(context.player()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			state = null;
			of = null;
			known(null);
			ChiusureInStrada.aggiorna(server, null);
			Volontari.clear();
			GiroAutobotte.clear();
			CenaVicini.clear();
			Scuolabus.clear();
			Navetta.clear();
			AlMare.clear();
			PescaEgadi.clear();
			AcquaInPaese.aggiorna(server, null);
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 13) { // soon after midnight: others are waiting to know the new day
				today(server);
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			send(handler.player);
			if (server.overworld().hasAttached(ILLEGGIBILE)) {
				handler.player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("trapani_mafia.provincia.non_letta").withStyle(net.minecraft.ChatFormatting.GOLD));
			}
		});
		// what the others ask of the province: how late the coaches are, whether the railway is open, whether the ferry sails
		Pendolari.ritardo = comune -> LATE.getOrDefault(comune, 0);
		it.trapanimafia.world.live.CalendarSync.milo = day -> seen != null && seen.milo.stato == Milo.Stato.APERTA && day >= seen.milo.apertura;
		it.trapanimafia.world.live.treno.TreniMilo.aperta = it.trapanimafia.world.live.CalendarSync.milo;
		Linee.suspended = (line, day) -> line.instead() && seen != null && seen.milo.stato == Milo.Stato.APERTA;
		Provincia.sails = (comune, day) -> !comune.equals("pantelleria") || Mari.oggi(Mari.of("pantelleria"), day) == Mari.Esito.PARTE;
	}

	/** The province as this side knows it: that of the server, or the last one it sent. */
	public static volatile StatoProvincia seen;
	private static final Map<String, Integer> LATE = new ConcurrentHashMap<>();

	/** What the server has sent. In single player the server is in the same program, and what it knows is not to be covered by the copy it sent to the screen. */
	public static void ricevuta(StatoProvincia s) {
		if (state == null) {
			known(s);
		}
	}

	/** Something has changed: how late the coaches are is worked out again. Both sides. */
	public static void known(StatoProvincia s) {
		seen = s;
		LATE.clear();
		if (s != null && !s.chiusure.isEmpty()) {
			Mappa.Albero ways = Mappa.get().albero(Comuni.of("trapani"), Strade.chiuse(s));
			for (Comuni.Profilo c : Comuni.all()) {
				int late = Strade.ritardo(s, c, ways).minuti();
				if (late > 0) {
					LATE.put(c.id(), late);
				}
			}
		}
	}

	/** The province today: read, or begun, and brought to the day of the world. */
	public static StatoProvincia today(MinecraftServer server) {
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		if (state == null || of != server) {
			String saved = server.overworld().getAttached(STATO);
			state = saved == null ? null : StatoProvincia.leggi(saved);
			of = server;
			if (saved != null && state == null) { // never thrown away: it stays beside the new one, for who can mend it [NC3-303]
				server.overworld().setAttached(ILLEGGIBILE, saved);
				it.trapanimafia.TrapaniMafiaMod.LOGGER.error("Provincia non letta: il testo salvato ({} caratteri) è stato messo da parte e se ne comincia una nuova", saved.length());
			}
			if (state != null) {
				known(state);
				ChiusureInStrada.aggiorna(server, state);
				AcquaInPaese.aggiorna(server, state);
			}
		}
		if (state == null || state.giorno > day + 3) { // a clock put back by hand: one begins again
			state = StatoProvincia.nuovo(day);
			save(server);
		} else if (state.giorno < day) {
			state.fino(day);
			save(server);
		}
		return state;
	}

	/** Whoever changes something of the province says so: it is written down, and everybody knows. */
	public static void save(MinecraftServer server) {
		String shown = state.scriviPerTutti();
		server.overworld().setAttached(STATO, state.scrivi());
		known(state);
		ChiusureInStrada.aggiorna(server, state);
		AcquaInPaese.aggiorna(server, state);
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			ServerPlayNetworking.send(p, new Vista(shown));
		}
	}

	static void send(ServerPlayer p) {
		ServerPlayNetworking.send(p, new Vista(today(p.level().getServer()).scriviPerTutti()));
	}
}
