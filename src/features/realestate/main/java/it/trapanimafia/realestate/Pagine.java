package it.trapanimafia.realestate;

import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Which page of the property app a player has open, and who writes it (phase 21). The name of a page is its book and what it is about: {@code casa:lot/12/0}. Server thread. */
public final class Pagine {
	/** Who writes the pages of a kind and listens to their buttons. */
	public interface Libro {
		Pagina pagina(ServerPlayer p, String about);

		void tasto(ServerPlayer p, String about, String action);
	}

	private static final Map<String, Libro> LIBRI = new HashMap<>();
	private static final Map<UUID, String> APERTE = new HashMap<>();

	private Pagine() {
	}

	/** Server -> client: a page read on a sheet of its own, not on the phone: a notice board, a counter (phase 23). */
	public record Foglio(Pagina pagina) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
		public static final Type<Foglio> TYPE = new Type<>(it.trapanimafia.core.TrapaniIds.id("foglio"));
		public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, Foglio> CODEC = net.minecraft.network.codec.StreamCodec.composite(Pagina.CODEC, Foglio::pagina, Foglio::new);

		@Override
		public Type<Foglio> type() {
			return TYPE;
		}
	}

	/** Client -> server: a button of the sheet. */
	public record Preme(String azione) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
		public static final Type<Preme> TYPE = new Type<>(it.trapanimafia.core.TrapaniIds.id("foglio_preme"));
		public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, Preme> CODEC = net.minecraft.network.codec.StreamCodec.composite(net.minecraft.network.codec.ByteBufCodecs.stringUtf8(64), Preme::azione, Preme::new);

		@Override
		public Type<Preme> type() {
			return TYPE;
		}
	}

	/** Shows a page on a sheet: from a board, from a counter. */
	public static void mostra(ServerPlayer p, String name) {
		apri(p, name);
		Pagina page = di(p);
		if (!page.voci().isEmpty()) {
			net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new Foglio(page));
		}
	}

	static void register() {
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay().register(Foglio.TYPE, Foglio.CODEC);
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.serverboundPlay().register(Preme.TYPE, Preme.CODEC);
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(Preme.TYPE, (q, context) -> {
			tasto(context.player(), q.azione());
			if (APERTE.containsKey(context.player().getUUID())) { // else the button has led to a screen of its own
				net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(context.player(), new Foglio(di(context.player())));
			}
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> APERTE.clear());
	}

	public static void register(String kind, Libro book) {
		LIBRI.put(kind, book);
	}

	public static void apri(ServerPlayer p, String name) {
		if (LIBRI.containsKey(kind(name))) {
			APERTE.put(p.getUUID(), name);
		}
	}

	/** The sheet is put away: what its button has opened stays in front. */
	public static void chiudi(ServerPlayer p) {
		APERTE.remove(p.getUUID());
	}

	private static String kind(String name) {
		int k = name.indexOf(':');
		return k < 0 ? name : name.substring(0, k);
	}

	private static String about(String name) {
		int k = name.indexOf(':');
		return k < 0 ? "" : name.substring(k + 1);
	}

	/** A button of the open page: {@code kind:action}. One of another page is not listened to. */
	static void tasto(ServerPlayer p, String action) {
		String open = APERTE.get(p.getUUID());
		if (open != null && kind(open).equals(kind(action))) {
			LIBRI.get(kind(open)).tasto(p, about(open), about(action));
		}
	}

	static Pagina di(ServerPlayer p) {
		String open = APERTE.get(p.getUUID());
		Pagina page = open == null ? null : LIBRI.get(kind(open)).pagina(p, about(open));
		return page == null ? Pagina.VUOTA : page;
	}
}
