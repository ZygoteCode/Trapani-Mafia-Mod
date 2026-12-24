package it.trapanimafia.vehicles.net;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/** Packets of the "Taxi" phone app. */
public final class TaxiPayloads {
	private TaxiPayloads() {
	}

	/** Client -> server: "aggiorna" (refresh), "chiama" a taxi to a destination id, "annulla" the ride. */
	public record Request(String action, String id) implements CustomPacketPayload {
		public static final Type<Request> TYPE = new Type<>(TrapaniIds.id("taxi_request"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.of(
				(buf, r) -> {
					buf.writeUtf(r.action, 16);
					buf.writeUtf(r.id, 32);
				},
				buf -> new Request(buf.readUtf(16), buf.readUtf(32)));

		@Override
		public Type<Request> type() {
			return TYPE;
		}
	}

	/** A destination with its estimated fare. The label is a translation key when it starts with "trapani_mafia.". */
	public record Option(String id, String label, long estimateCents) {
	}

	/** Server -> client: the state of the ride (none, coda with the place in the queue as the distance, dispatch, coming, waiting, riding, leaving) and where one can go. */
	public record View(String phase, String destination, long meterCents, int distance, List<Option> options) implements CustomPacketPayload {
		public static final Type<View> TYPE = new Type<>(TrapaniIds.id("taxi_view"));
		public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = StreamCodec.of(View::write, View::read);

		private static void write(RegistryFriendlyByteBuf buf, View v) {
			buf.writeUtf(v.phase, 16);
			buf.writeUtf(v.destination, 128);
			buf.writeVarLong(v.meterCents);
			buf.writeVarInt(v.distance);
			int n = Math.min(24, v.options.size());
			buf.writeVarInt(n);
			for (Option o : v.options.subList(0, n)) {
				buf.writeUtf(o.id(), 32);
				buf.writeUtf(o.label(), 128);
				buf.writeVarLong(o.estimateCents());
			}
		}

		private static View read(RegistryFriendlyByteBuf buf) {
			String phase = buf.readUtf(16);
			String destination = buf.readUtf(128);
			long meter = buf.readVarLong();
			int distance = buf.readVarInt();
			int n = Math.min(24, buf.readVarInt());
			List<Option> options = new ArrayList<>(n);
			for (int i = 0; i < n; i++) {
				options.add(new Option(buf.readUtf(32), buf.readUtf(128), buf.readVarLong()));
			}
			return new View(phase, destination, meter, distance, List.copyOf(options));
		}

		@Override
		public Type<View> type() {
			return TYPE;
		}
	}
}
