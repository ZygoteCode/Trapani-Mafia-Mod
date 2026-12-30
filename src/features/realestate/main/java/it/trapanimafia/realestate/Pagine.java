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
	/** What the page each of us has before them offers, as it was sent the last time: nothing else is listened to, whatever a client may say (phase 32). */
	private static final Map<UUID, java.util.Set<String>> OFFERTE = new HashMap<>();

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

	/** Client -> server: an app of the phone made of pages has been opened (no action), or one of its buttons touched; the words written in its field may be at the end of the action. */
	public record Tocca(String libro, String azione) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
		public static final Type<Tocca> TYPE = new Type<>(it.trapanimafia.core.TrapaniIds.id("app_tocca"));
		public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, Tocca> CODEC = net.minecraft.network.codec.StreamCodec.composite(
				net.minecraft.network.codec.ByteBufCodecs.stringUtf8(32), Tocca::libro, net.minecraft.network.codec.ByteBufCodecs.stringUtf8(400), Tocca::azione, Tocca::new);

		@Override
		public Type<Tocca> type() {
			return TYPE;
		}
	}

	/** Server -> client: what an app of the phone shows now. */
	public record Schermo(String libro, Pagina pagina) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
		public static final Type<Schermo> TYPE = new Type<>(it.trapanimafia.core.TrapaniIds.id("app_schermo"));
		public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, Schermo> CODEC = net.minecraft.network.codec.StreamCodec.composite(
				net.minecraft.network.codec.ByteBufCodecs.stringUtf8(32), Schermo::libro, Pagina.CODEC, Schermo::pagina, Schermo::new);

		@Override
		public Type<Schermo> type() {
			return TYPE;
		}
	}

	/** Server -> client: the number on the square of an app of the phone. */
	public record Numero(String libro, int quanti) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
		public static final Type<Numero> TYPE = new Type<>(it.trapanimafia.core.TrapaniIds.id("app_numero"));
		public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, Numero> CODEC = net.minecraft.network.codec.StreamCodec.composite(
				net.minecraft.network.codec.ByteBufCodecs.stringUtf8(32), Numero::libro, net.minecraft.network.codec.ByteBufCodecs.VAR_INT, Numero::quanti, Numero::new);

		@Override
		public Type<Numero> type() {
			return TYPE;
		}
	}

	/** Server -> client: the navigator takes there. */
	public record Portami(net.minecraft.network.chat.Component nome, int x, int z) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
		public static final Type<Portami> TYPE = new Type<>(it.trapanimafia.core.TrapaniIds.id("pagina_portami")); // «portami» is that of the guide: two with one name stop the game at its start
		public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, Portami> CODEC = net.minecraft.network.codec.StreamCodec.composite(
				net.minecraft.network.chat.ComponentSerialization.STREAM_CODEC, Portami::nome, net.minecraft.network.codec.ByteBufCodecs.INT, Portami::x, net.minecraft.network.codec.ByteBufCodecs.INT, Portami::z, Portami::new);

		@Override
		public Type<Portami> type() {
			return TYPE;
		}
	}

	/** The navigator of a player takes them to a place. */
	public static void portami(ServerPlayer p, net.minecraft.network.chat.Component name, int x, int z) {
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new Portami(name, x, z));
		p.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("trapani_mafia.app.portami", name));
	}

	private static final java.util.Set<String> APP = new java.util.HashSet<>();

	/** A book that is an app of the phone: its first page is that about nothing. */
	public static void app(String kind, Libro book) {
		register(kind, book);
		APP.add(kind);
	}

	/** The app is open and something has changed: it shows it. */
	public static void rinfresca(ServerPlayer p, String kind) {
		String open = APERTE.get(p.getUUID());
		if (open != null && kind(open).equals(kind) && APP.contains(kind)) {
			net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new Schermo(kind, di(p)));
		}
	}

	private static void tocca(ServerPlayer p, Tocca q) {
		if (!APP.contains(q.libro())) {
			return;
		}
		if (q.azione().isEmpty()) {
			apri(p, q.libro() + ":");
		} else {
			tasto(p, q.azione());
		}
		rinfresca(p, q.libro());
	}

	/** Shows a page on a sheet: from a board, from a counter. */
	public static void mostra(ServerPlayer p, String name) {
		apri(p, name);
		Pagina page = di(p);
		if (!page.voci().isEmpty()) {
			net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new Foglio(page));
		}
	}

	/**
	 * A page nobody has asked for (a letter, somebody who writes, a notice about a lost dog): it does not come before the eyes of who is walking, driving, talking. It leaves a line with a button to
	 * press when one has the time.
	 */
	public static void quandoVuole(ServerPlayer p, String name) {
		net.minecraft.network.chat.Component open = it.trapanimafia.core.Scelte.pulsante(p, net.minecraft.network.chat.Component.translatable("trapani_mafia.scelta.apri"),
				net.minecraft.network.chat.Component.translatable("trapani_mafia.scelta.apri.nota"), q -> mostra(q, name));
		p.sendSystemMessage(net.minecraft.network.chat.Component.translatable("trapani_mafia.scelta.da_leggere", open).withStyle(net.minecraft.ChatFormatting.GOLD));
	}

	static void register() {
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay().register(Foglio.TYPE, Foglio.CODEC);
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.serverboundPlay().register(Preme.TYPE, Preme.CODEC);
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.serverboundPlay().register(Tocca.TYPE, Tocca.CODEC);
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay().register(Schermo.TYPE, Schermo.CODEC);
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay().register(Numero.TYPE, Numero.CODEC);
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay().register(Portami.TYPE, Portami.CODEC);
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(Tocca.TYPE, (q, context) -> tocca(context.player(), q));
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(Preme.TYPE, (q, context) -> {
			tasto(context.player(), q.azione());
			if (APERTE.containsKey(context.player().getUUID())) { // else the button has led to a screen of its own
				net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(context.player(), new Foglio(di(context.player())));
			}
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			APERTE.clear();
			OFFERTE.clear();
		});
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> chiudi(handler.player));
	}

	/** A name is of one book only: two with the same one, and the page of the first would open that of the second without anybody noticing. */
	public static void register(String kind, Libro book) {
		Libro old = LIBRI.put(kind, book);
		if (old != null && old.getClass() != book.getClass()) { // the same one again is a feature that starts twice, as in the tests
			throw new IllegalStateException("there is already a page called " + kind + ": " + old.getClass().getName() + ", " + book.getClass().getName());
		}
	}

	public static void apri(ServerPlayer p, String name) {
		if (LIBRI.containsKey(kind(name))) {
			APERTE.put(p.getUUID(), name);
		}
	}

	/** The sheet is put away: what its button has opened stays in front. */
	public static void chiudi(ServerPlayer p) {
		APERTE.remove(p.getUUID());
		OFFERTE.remove(p.getUUID());
	}

	private static String kind(String name) {
		int k = name.indexOf(':');
		return k < 0 ? name : name.substring(0, k);
	}

	private static String about(String name) {
		int k = name.indexOf(':');
		return k < 0 ? "" : name.substring(k + 1);
	}

	/** A button of the open page, as it was last sent: one that is not on it is not listened to. */
	static void tasto(ServerPlayer p, String action) {
		String open = APERTE.get(p.getUUID());
		if (open == null) {
			return;
		}
		String mine = kind(open);
		if (action.equals(mine + ":indietro") || Pagina.offre(OFFERTE.getOrDefault(p.getUUID(), java.util.Set.of()), action)) {
			LIBRI.get(mine).tasto(p, about(open), comando(mine, action));
		}
	}

	/** What is said to a book: the action without the name of the book. One that was written without it is said as it is (until phase 32 nobody listened to those: the builder's firm, the exam for the licence, the civil service). Pure. */
	static String comando(String book, String action) {
		return action.startsWith(book + ":") ? action.substring(book.length() + 1) : action;
	}

	/** The names of all the books there are: for the test in the game that opens them one after the other. */
	public static java.util.List<String> libri() {
		return LIBRI.keySet().stream().sorted().toList();
	}

	static Pagina di(ServerPlayer p) {
		String open = APERTE.get(p.getUUID());
		Pagina page = open == null ? null : LIBRI.get(kind(open)).pagina(p, about(open));
		if (page == null) {
			page = Pagina.VUOTA;
		}
		OFFERTE.put(p.getUUID(), page.azioni());
		return page;
	}
}
