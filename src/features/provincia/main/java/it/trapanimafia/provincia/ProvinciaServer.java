package it.trapanimafia.provincia;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** The province in a world (phase 20 [PV-1, PV-43]): kept with the overworld, a day more every day, sent to who opens the app. */
public final class ProvinciaServer {
	static final AttachmentType<String> STATO = AttachmentRegistry.create(TrapaniIds.id("provincia"), b -> b.persistent(Codec.STRING));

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

	private static StatoProvincia state;
	private static MinecraftServer of;

	private ProvinciaServer() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Chiedi.TYPE, Chiedi.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Vista.TYPE, Vista.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Chiedi.TYPE, (c, context) -> send(context.player()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			state = null;
			of = null;
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 73) {
				today(server);
			}
		});
	}

	/** The province today: read, or begun, and brought to the day of the world. */
	public static StatoProvincia today(MinecraftServer server) {
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		if (state == null || of != server) {
			String saved = server.overworld().getAttached(STATO);
			state = saved == null ? null : StatoProvincia.leggi(saved);
			of = server;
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

	/** Whoever changes something of the province says so: it is written down. */
	public static void save(MinecraftServer server) {
		server.overworld().setAttached(STATO, state.scrivi());
	}

	static void send(ServerPlayer p) {
		ServerPlayNetworking.send(p, new Vista(today(p.level().getServer()).scrivi()));
	}
}
