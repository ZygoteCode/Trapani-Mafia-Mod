package it.trapanimafia.phone;

import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Phone feature: the smartphone item, messages, contacts and city news. */
public final class PhoneFeature implements ModInitializer {
	public static final AttachmentType<PhoneData> PHONE = AttachmentRegistry.create(TrapaniIds.id("phone"),
			b -> b.persistent(PhoneData.CODEC).copyOnDeath().syncWith(PhoneData.STREAM_CODEC, AttachmentSyncPredicate.targetOnly()));
	public static Item TELEFONO;

	/** Client -> server phone actions (e.g. messages read). Only whitelisted actions are accepted. */
	public record Action(String action) implements CustomPacketPayload {
		public static final Type<Action> TYPE = new Type<>(TrapaniIds.id("phone_action"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.of(
				(buf, a) -> buf.writeUtf(a.action, 32), buf -> new Action(buf.readUtf(32)));

		@Override
		public Type<Action> type() {
			return TYPE;
		}
	}

	/** Client -> server: a text message to another player (by UUID). */
	public record Send(String to, String text) implements CustomPacketPayload {
		public static final Type<Send> TYPE = new Type<>(TrapaniIds.id("phone_send"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Send> CODEC = StreamCodec.of(
				(buf, m) -> {
					buf.writeUtf(m.to, 36);
					buf.writeUtf(m.text, PhoneService.MAX_TEXT * 4);
				},
				buf -> new Send(buf.readUtf(36), buf.readUtf(PhoneService.MAX_TEXT * 4)));

		@Override
		public Type<Send> type() {
			return TYPE;
		}
	}

	/** One reachable player in the phone book: id, name, phone number. */
	public record Entry(String id, String name, String number) {
	}

	/** Server -> client: the players who can be reached now (online), and the outcome of the last message sent. */
	public record Directory(java.util.List<Entry> entries, String outcome) implements CustomPacketPayload {
		public static final Type<Directory> TYPE = new Type<>(TrapaniIds.id("phone_directory"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Directory> CODEC = StreamCodec.of(
				(buf, d) -> {
					int n = Math.min(64, d.entries.size());
					buf.writeVarInt(n);
					for (Entry e : d.entries.subList(0, n)) {
						buf.writeUtf(e.id(), 36);
						buf.writeUtf(e.name(), 32);
						buf.writeUtf(e.number(), 32);
					}
					buf.writeUtf(d.outcome, 64);
				},
				buf -> {
					int n = Math.min(64, buf.readVarInt());
					java.util.List<Entry> list = new java.util.ArrayList<>(n);
					for (int i = 0; i < n; i++) {
						list.add(new Entry(buf.readUtf(36), buf.readUtf(32), buf.readUtf(32)));
					}
					return new Directory(java.util.List.copyOf(list), buf.readUtf(64));
				});

		@Override
		public Type<Directory> type() {
			return TYPE;
		}
	}

	/** Client -> server: call a contact of the phone (a resident id). Answered by the dialogue feature. */
	public record Call(String residentId) implements CustomPacketPayload {
		public static final Type<Call> TYPE = new Type<>(TrapaniIds.id("phone_call"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Call> CODEC = StreamCodec.of(
				(buf, c) -> buf.writeUtf(c.residentId, 64), buf -> new Call(buf.readUtf(64)));

		@Override
		public Type<Call> type() {
			return TYPE;
		}
	}

	/**
	 * Server -> client: how a call went. {@code outcome} is "answered" (with the line in the speaker's language and
	 * its Italian and English subtitles), "no_answer" or "unreachable".
	 */
	public record CallView(String name, String outcome, String line, String italian, String english) implements CustomPacketPayload {
		public static final Type<CallView> TYPE = new Type<>(TrapaniIds.id("phone_call_view"));
		public static final StreamCodec<RegistryFriendlyByteBuf, CallView> CODEC = StreamCodec.of(
				(buf, v) -> {
					buf.writeUtf(v.name, 64);
					buf.writeUtf(v.outcome, 16);
					buf.writeUtf(v.line, 512);
					buf.writeUtf(v.italian, 512);
					buf.writeUtf(v.english, 512);
				},
				buf -> new CallView(buf.readUtf(64), buf.readUtf(16), buf.readUtf(512), buf.readUtf(512), buf.readUtf(512)));

		@Override
		public Type<CallView> type() {
			return TYPE;
		}
	}

	static void sendDirectory(ServerPlayer p, String outcome) {
		java.util.List<Entry> entries = new java.util.ArrayList<>();
		for (ServerPlayer other : p.level().getServer().getPlayerList().getPlayers()) {
			entries.add(new Entry(other.getUUID().toString(), other.getName().getString(), PhoneService.data(other).number()));
		}
		ServerPlayNetworking.send(p, new Directory(entries, outcome == null ? "" : outcome));
	}

	@Override
	public void onInitialize() {
		Fatti.register();
		TELEFONO = TrapaniItems.register("telefono", Item::new, new Item.Properties().stacksTo(1));
		PayloadTypeRegistry.serverboundPlay().register(Action.TYPE, Action.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Send.TYPE, Send.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Directory.TYPE, Directory.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Call.TYPE, Call.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CallView.TYPE, CallView.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Action.TYPE, (payload, context) -> {
			if ("read".equals(payload.action())) {
				PhoneService.markAllRead(context.player());
			} else if ("directory".equals(payload.action())) {
				sendDirectory(context.player(), null);
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(Send.TYPE, (payload, context) -> {
			java.util.UUID to;
			try {
				to = java.util.UUID.fromString(payload.to());
			} catch (IllegalArgumentException e) {
				return;
			}
			String refusal = PhoneService.sendToPlayer(context.player(), to, payload.text());
			sendDirectory(context.player(), refusal == null ? "sent" : refusal);
		});
		ServerPlayNetworking.registerGlobalReceiver(Call.TYPE, (payload, context) -> PhoneService.call(context.player(), payload.residentId()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> PhoneService.forget(handler.player.getUUID()));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> PhoneService.data(handler.player));
		TrapaniEvents.RESIDENT_INTRODUCED.register((player, resident, name, professionKey) ->
				PhoneService.addContact(player, resident.toString(), name, professionKey));
		TrapaniEvents.CITY_ENTERED.register((player, first) -> {
			if (first) {
				givePhone(player);
				// the useful numbers, already in the phone
				PhoneService.addContact(player, it.trapanimafia.core.Numeri.EMERGENZA, "112 · Numero unico di emergenza", "trapani_mafia.numeri.112");
				PhoneService.addContact(player, it.trapanimafia.core.Numeri.ANTIRACKET, "Sportello Antiracket", "trapani_mafia.numeri.antiracket");
				PhoneService.addContact(player, it.trapanimafia.core.Numeri.SOCCORSO, "Soccorso stradale", "trapani_mafia.numeri.soccorso");
				PhoneData d = PhoneService.data(player);
				PhoneService.notify(player, Component.literal("Trinacria Mobile"), "operator",
						Component.translatable("trapani_mafia.phone.welcome", d.number()));
			}
		});
		Schermo.register();
		Scambio.register();
		Agenda.register();
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("telefono").executes(c -> {
			ServerPlayer p = c.getSource().getPlayerOrException();
			givePhone(p);
			PhoneData d = PhoneService.data(p);
			c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.phone.info", d.number(), d.unread(), d.contacts().size()), false);
			return 1;
		})));
	}

	/** Gives the phone if the player does not carry one already. */
	public static void givePhone(ServerPlayer player) {
		if (!player.getInventory().contains(new ItemStack(TELEFONO))) {
			player.getInventory().add(new ItemStack(TELEFONO));
		}
	}
}
