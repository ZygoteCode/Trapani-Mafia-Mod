package it.trapanimafia.realestate;

import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.realestate.PropertyRegistry.Ownership;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Homes, businesses and salaries. The phone's "Immobiliare" app lists free homes nearby (real residential lots)
 * and the player's properties; lots owned by a player are protected from the others. See docs/ECONOMY.md.
 */
public final class RealEstateFeature implements ModInitializer {
	/** The blocks placed by players in a chunk of the city, packed positions (see {@link CityGuard}). */
	static final AttachmentType<List<Long>> PLACED = AttachmentRegistry.create(TrapaniIds.id("posati"),
			b -> b.persistent(com.mojang.serialization.Codec.LONG.listOf()));
	/** Who works in which business of a player (see {@link Dipendenti}): business key -> resident. */
	static final AttachmentType<Map<String, String>> EMPLOYEES = AttachmentRegistry.create(TrapaniIds.id("dipendenti"),
			b -> b.persistent(com.mojang.serialization.Codec.unboundedMap(com.mojang.serialization.Codec.STRING, com.mojang.serialization.Codec.STRING)));
	/** Who has the keys of whom (see {@link Ospiti}): owner -> guests. */
	static final AttachmentType<Map<String, List<String>>> GUESTS = AttachmentRegistry.create(TrapaniIds.id("ospiti"),
			b -> b.persistent(com.mojang.serialization.Codec.unboundedMap(com.mojang.serialization.Codec.STRING, com.mojang.serialization.Codec.STRING.listOf())));
	public static final AttachmentType<PropertyRegistry> PROPERTIES = AttachmentRegistry.create(TrapaniIds.id("properties"),
			b -> b.persistent(PropertyRegistry.CODEC));

	/** Client -> server: refresh the app, or act on a home ("affitta", "scheda", "apri", "pagina", "lascia"). */
	public record Action(String action, String key) implements CustomPacketPayload {
		public static final Type<Action> TYPE = new Type<>(TrapaniIds.id("home_action"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.of(
				(buf, a) -> {
					buf.writeUtf(a.action, 16);
					buf.writeUtf(a.key, 64);
				},
				buf -> new Action(buf.readUtf(16), buf.readUtf(64)));

		@Override
		public Type<Action> type() {
			return TYPE;
		}
	}

	/** One line of the app: a home on offer, or a property of the player. */
	public record Entry(String key, String kind, String label, int areaM2, long dailyCents, long priceCents) {
	}

	/** Server -> client: what the app shows. */
	public record Listing(List<Entry> mine, List<Entry> offers, it.trapanimafia.realestate.compra.Pagina scheda, String trattativa, boolean eredita) implements CustomPacketPayload {
		public static final Type<Listing> TYPE = new Type<>(TrapaniIds.id("home_listing"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Listing> CODEC = StreamCodec.of(Listing::write, Listing::read);

		private static void writeList(RegistryFriendlyByteBuf buf, List<Entry> list) {
			buf.writeVarInt(Math.min(12, list.size()));
			for (Entry e : list.subList(0, Math.min(12, list.size()))) {
				buf.writeUtf(e.key(), 64);
				buf.writeUtf(e.kind(), 16);
				buf.writeUtf(e.label(), 128);
				buf.writeVarInt(e.areaM2());
				buf.writeVarLong(e.dailyCents());
				buf.writeVarLong(e.priceCents());
			}
		}

		private static List<Entry> readList(RegistryFriendlyByteBuf buf) {
			int n = Math.min(12, buf.readVarInt());
			List<Entry> out = new ArrayList<>(n);
			for (int i = 0; i < n; i++) {
				out.add(new Entry(buf.readUtf(64), buf.readUtf(16), buf.readUtf(128), buf.readVarInt(), buf.readVarLong(), buf.readVarLong()));
			}
			return List.copyOf(out);
		}

		private static void write(RegistryFriendlyByteBuf buf, Listing l) {
			writeList(buf, l.mine);
			writeList(buf, l.offers);
			it.trapanimafia.realestate.compra.Pagina.CODEC.encode(buf, l.scheda);
			buf.writeUtf(l.trattativa, 128);
			buf.writeBoolean(l.eredita);
		}

		private static Listing read(RegistryFriendlyByteBuf buf) {
			return new Listing(readList(buf), readList(buf), it.trapanimafia.realestate.compra.Pagina.CODEC.decode(buf), buf.readUtf(128), buf.readBoolean());
		}

		@Override
		public Type<Listing> type() {
			return TYPE;
		}
	}

	@Override
	public void onInitialize() {
		// the taxi knows the way home
		it.trapanimafia.vehicles.TaxiService.addDestinations(p -> {
			java.util.Map.Entry<String, PropertyRegistry.Ownership> home = RealEstateService.home(p.level().getServer(), p.getUUID());
			var city = it.trapanimafia.world.CityRepository.get();
			return home == null || city != null && !city.data().inRegion(home.getValue().x(), home.getValue().z()) ? java.util.List.of() : java.util.List.of(new it.trapanimafia.vehicles.TaxiService.Destination("casa",
					"trapani_mafia.taxi.home", home.getValue().x(), home.getValue().z()));
		});
		// in the house of a player the lamps and the shutters are theirs
		it.trapanimafia.world.live.TownLife.owned((server, ref, lot) -> RealEstateService.registry(server).get("lot/" + ref + "/" + lot) != null);
		PayloadTypeRegistry.serverboundPlay().register(Action.TYPE, Action.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Listing.TYPE, Listing.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Action.TYPE, (payload, context) -> {
			ServerPlayer p = context.player();
			switch (payload.action()) {
				case "affitta" -> RealEstateService.take(p, payload.key());
				case "scheda" -> {
					it.trapanimafia.realestate.compra.Acquisti.scheda(p, payload.key());
					Pagine.apri(p, "compra");
				}
				case "apri" -> Pagine.apri(p, payload.key());
				case "pagina" -> Pagine.tasto(p, payload.key());
				case "lascia" -> RealEstateService.leave(p, payload.key());
				default -> {
				}
			}
			sendListing(p);
		});
		DialogueOptions.register(new BusinessOptions());

		// the morning settlement (rents, incomes, salaries), once per game day after 7:00
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 != 83) {
				return;
			}
			long clock = server.overworld().getOverworldClockTime();
			if (RoutinePlanner.hour(clock) >= 7) {
				RealEstateService.settle(server, RoutinePlanner.day(clock));
			}
		});

		CityGuard.register();
		Dipendenti.register();
		CasaPiena.register();
		Pagine.register();
		InServizio.register();
		it.trapanimafia.realestate.compra.Acquisti.register();
		it.trapanimafia.realestate.abitare.Abitare.register();
		it.trapanimafia.realestate.uso.UsoCase.register();
		it.trapanimafia.realestate.agente.Agenti.register();
		it.trapanimafia.realestate.vicini.Vicini.register();
		it.trapanimafia.realestate.palazzo.Palazzi.register();
		it.trapanimafia.realestate.arredo.Mobiliere.register();
		it.trapanimafia.realestate.vicini.Convivenza.register();
		it.trapanimafia.realestate.uso.StanzaTripla.register();
		it.trapanimafia.realestate.uso.CentroStorico.register();
		it.trapanimafia.realestate.bottega.Botteghe.register();
		it.trapanimafia.realestate.bottega.Locali.register();
		it.trapanimafia.realestate.uso.Eredi.register();
		// lots owned by a player are protected from everybody else
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			if (!(player instanceof ServerPlayer sp) || level.dimension() != TrapaniWorld.LEVEL) {
				return true;
			}
			return allowed(sp, pos);
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!(player instanceof ServerPlayer sp) || level.dimension() != TrapaniWorld.LEVEL
					|| !(player.getItemInHand(hand).getItem() instanceof BlockItem)) {
				return InteractionResult.PASS;
			}
			return allowed(sp, hit.getBlockPos().relative(hit.getDirection())) ? InteractionResult.PASS : InteractionResult.FAIL;
		});

		// a copy of the keys, from the hardware shop, given to somebody (phase 22 [CO-28])
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (!(player instanceof ServerPlayer sp) || !(entity instanceof ServerPlayer guest) || !net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(player.getItemInHand(hand).getItem()).equals(TrapaniIds.id("copia_chiavi"))) {
				return InteractionResult.PASS;
			}
			if (RealEstateService.home(sp.level().getServer(), sp.getUUID()) == null) {
				sp.sendSystemMessage(Component.translatable("trapani_mafia.home.none").withStyle(ChatFormatting.GRAY));
				return InteractionResult.FAIL;
			}
			boolean done = Ospiti.set(sp.level().getServer(), sp.getUUID(), guest.getUUID(), true);
			sp.sendSystemMessage(Component.translatable(done ? "trapani_mafia.casa.chiavi.date" : "trapani_mafia.casa.chiavi.gia", guest.getName()));
			if (done) {
				player.getItemInHand(hand).shrink(1);
				guest.sendSystemMessage(Component.translatable("trapani_mafia.casa.chiavi.ricevute", sp.getName()).withStyle(ChatFormatting.GREEN));
			}
			return InteractionResult.SUCCESS_SERVER;
		});

		// the doorbell: who has no keys does not open the doors of a home or shop of another player, they ring
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!(player instanceof ServerPlayer sp) || level.dimension() != TrapaniWorld.LEVEL || hand != net.minecraft.world.InteractionHand.MAIN_HAND) {
				return InteractionResult.PASS;
			}
			var state = level.getBlockState(hit.getBlockPos());
			if (!(state.getBlock() instanceof net.minecraft.world.level.block.DoorBlock) && !(state.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock)
					&& !(state.getBlock() instanceof net.minecraft.world.level.block.FenceGateBlock)) {
				return InteractionResult.PASS;
			}
			Ownership o = RealEstateService.lotOwnerAt(sp.level().getServer(), hit.getBlockPos().getX(), hit.getBlockPos().getZ());
			if (o == null || o.ownedBy(sp.getUUID()) || Ospiti.hasKeys(sp.level().getServer(), o.owner(), sp.getUUID())
					|| sp.isCreative() && TrapaniCommands.ADMIN.test(sp.createCommandSourceStack())) {
				return InteractionResult.PASS;
			}
			level.playSound(null, hit.getBlockPos(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1.3f);
			ServerPlayer owner = sp.level().getServer().getPlayerList().getPlayer(java.util.UUID.fromString(o.owner()));
			if (owner != null && owner != sp) {
				it.trapanimafia.phone.PhoneService.notify(owner, Component.translatable("trapani_mafia.casa.campanello.mittente"), "campanello",
						Component.translatable("trapani_mafia.casa.campanello.suona", sp.getName(), o.label()));
			}
			sp.sendOverlayMessage(Component.translatable("trapani_mafia.casa.campanello.suonato", o.label()).withStyle(ChatFormatting.GRAY));
			return InteractionResult.FAIL;
		});

		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("casa")
				.then(Commands.literal("chiavi").then(Commands.argument("giocatore", net.minecraft.commands.arguments.EntityArgument.player()).executes(c -> {
					ServerPlayer p = c.getSource().getPlayerOrException(), guest = net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "giocatore");
					boolean done = guest != p && Ospiti.set(p.level().getServer(), p.getUUID(), guest.getUUID(), true);
					p.sendSystemMessage(Component.translatable(done ? "trapani_mafia.casa.chiavi.date" : "trapani_mafia.casa.chiavi.gia", guest.getName()));
					if (done) {
						guest.sendSystemMessage(Component.translatable("trapani_mafia.casa.chiavi.ricevute", p.getName()).withStyle(ChatFormatting.GREEN));
					}
					return done ? 1 : 0;
				})))
				.then(Commands.literal("riprendi").then(Commands.argument("giocatore", net.minecraft.commands.arguments.EntityArgument.player()).executes(c -> {
					ServerPlayer p = c.getSource().getPlayerOrException(), guest = net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "giocatore");
					boolean done = Ospiti.set(p.level().getServer(), p.getUUID(), guest.getUUID(), false);
					p.sendSystemMessage(Component.translatable(done ? "trapani_mafia.casa.chiavi.riprese" : "trapani_mafia.casa.chiavi.nessuna", guest.getName()));
					return done ? 1 : 0;
				})))
				.then(Commands.literal("insieme").then(Commands.argument("giocatore", net.minecraft.commands.arguments.EntityArgument.player())
						.then(Commands.argument("parte", com.mojang.brigadier.arguments.IntegerArgumentType.integer(25, 50)).suggests((c, b) -> b.suggest(25).suggest(33).suggest(50).buildFuture()).executes(c -> {
					ServerPlayer p = c.getSource().getPlayerOrException();
					String wrong = it.trapanimafia.realestate.vicini.Convivenza.propone(p, net.minecraft.commands.arguments.EntityArgument.getPlayer(c, "giocatore"), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "parte"));
					p.sendSystemMessage(Component.translatable("trapani_mafia.convivenza." + (wrong == null ? "proposto" : wrong)).withStyle(wrong == null ? ChatFormatting.GREEN : ChatFormatting.GOLD));
					return wrong == null ? 1 : 0;
				}))))
				.then(Commands.literal("esco").executes(c -> {
					ServerPlayer p = c.getSource().getPlayerOrException();
					String key = it.trapanimafia.realestate.vicini.Convivenza.dove(p.level().getServer(), p.getUUID());
					if (key == null || !it.trapanimafia.realestate.vicini.Convivenza.esce(p.level().getServer(), key, p.getUUID())) {
						p.sendSystemMessage(Component.translatable("trapani_mafia.convivenza.con_nessuno").withStyle(ChatFormatting.GRAY));
						return 0;
					}
					return 1;
				}))
				.executes(c -> {
			ServerPlayer p = c.getSource().getPlayerOrException();
			if (!RealEstateService.goHome(p)) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.home.none").withStyle(ChatFormatting.GRAY));
				return 0;
			}
			return 1;
		})));
	}

	private static boolean allowed(ServerPlayer p, BlockPos pos) {
		Ownership o = RealEstateService.lotOwnerAt(p.level().getServer(), pos.getX(), pos.getZ());
		if (o == null || o.ownedBy(p.getUUID()) || Ospiti.hasKeys(p.level().getServer(), o.owner(), p.getUUID())
				|| p.isCreative() && TrapaniCommands.ADMIN.test(p.createCommandSourceStack())) {
			return true;
		}
		p.sendOverlayMessage(Component.translatable("trapani_mafia.home.protected", o.label()).withStyle(ChatFormatting.RED));
		return false;
	}

	public static void sendListing(ServerPlayer p) {
		List<Entry> mine = new ArrayList<>();
		for (Map.Entry<String, Ownership> e : RealEstateService.holdings(p.level().getServer(), p.getUUID())) {
			Ownership o = e.getValue();
			// for a mortgage: the daily instalment and the debt still open
			mine.add(new Entry(e.getKey(), o.kind(), o.label(), 0, o.dailyCents(), o.debt()));
		}
		List<Entry> offers = new ArrayList<>();
		for (RealEstateService.Offer o : RealEstateService.offers(p)) {
			// the price is the one of the advertisement
			offers.add(new Entry(o.key(), o.historic() ? "storico" : "", o.label(), o.areaM2(), o.rentCents(), it.trapanimafia.realestate.compra.Immobile.di(o.key(), o.areaM2(), o.priceCents(), o.levels(), o.historic(),
					it.trapanimafia.core.CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime())).prezzo()));
		}
		ServerPlayNetworking.send(p, new Listing(List.copyOf(mine), List.copyOf(offers), Pagine.di(p), it.trapanimafia.realestate.compra.Acquisti.trattativa(p), it.trapanimafia.realestate.uso.Eredi.di(p) != null));
	}
}
