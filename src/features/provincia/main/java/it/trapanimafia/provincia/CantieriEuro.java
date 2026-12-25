package it.trapanimafia.provincia;

import com.mojang.serialization.Codec;
import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.CaseAntiche.Vecchia;
import it.trapanimafia.provincia.Rinascita.Casa;
import it.trapanimafia.provincia.Rinascita.Fase;
import it.trapanimafia.realestate.PropertyRegistry.Ownership;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The houses for one euro where they stand (phase 20 [PV-17]): whoever comes to the door may take one from the phone, leaves the deposit, orders the project, carries the rubble out with
 * their own hands or pays who does it, and has roof, pipes and plaster done one after the other while two masons of the town work there. New people do the same with theirs, whether
 * or not somebody is looking. The blocks follow ({@link Restauro}), the street too ({@link Cantiere}); the neighbours, who had seen many come and go, end up inviting to dinner
 * ({@link CenaVicini}).
 */
public final class CantieriEuro implements DialogueOptions.Provider {
	static final String KEY = "trapani_mafia.euro.";
	private static final SoundEvent CALCINACCI = it.trapanimafia.core.TrapaniSounds.register("calcinacci"), CASSONE = it.trapanimafia.core.TrapaniSounds.register("calcinacci_cassone");
	/** How the houses have been left, by their key among the properties. */
	static final AttachmentType<Map<String, Restauro.Stato>> CASE = AttachmentRegistry.create(TrapaniIds.id("case_euro"), b -> b.persistent(Codec.unboundedMap(Codec.STRING, Restauro.Stato.CODEC)));
	/** How near one must be to take a house, for its blocks to be put right, and for the works to be looked after. */
	private static final double DAVANTI = 40, VISTA = 90, PAESE = 780;
	/** How many buckets one carries at once. */
	private static final int SECCHI = 3;

	/** Client -> server: what somebody does with one of the houses. */
	public record Mossa(String comune, int quale, String che, int colore) implements CustomPacketPayload {
		public static final Type<Mossa> TYPE = new Type<>(TrapaniIds.id("casa_euro"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Mossa> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(40), Mossa::comune, ByteBufCodecs.VAR_INT, Mossa::quale, ByteBufCodecs.stringUtf8(16), Mossa::che,
				ByteBufCodecs.VAR_INT, Mossa::colore, Mossa::new);

		@Override
		public Type<Mossa> type() {
			return TYPE;
		}
	}

	private CantieriEuro() {
	}

	static void register() {
		TrapaniIds.id(CASE.identifier().getPath()); // the register of the attachments is asked for now, before a world is read
		PayloadTypeRegistry.serverboundPlay().register(Mossa.TYPE, Mossa.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Mossa.TYPE, (m, context) -> mossa(context.player(), m));
		RealEstateService.riservata = CaseAntiche::riservata;
		DialogueOptions.register(new CantieriEuro());
		SetUps.register(CantieriEuro::intorno);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() != TrapaniWorld.LEVEL) {
				return;
			}
			if (level.getGameTime() % 20 == 11) {
				tick(level);
			}
			if (level.getGameTime() % 100 == 57) {
				conti(level.getServer(), level);
			}
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && level instanceof ServerLevel city && city.dimension() == TrapaniWorld.LEVEL
				? tocca(city, p, hit.getBlockPos()) : InteractionResult.PASS);
	}

	private static List<Comuni.Profilo> paesi() {
		return Comuni.all().stream().filter(Rinascita::adatto).toList();
	}

	private static String label(Vecchia v) {
		return v.via() + ", " + Comuni.of(v.fronte().paese()).nome();
	}

	// ------------------------------------------------------------------ what stands before them

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		StatoProvincia s = ProvinciaServer.seen;
		if (s == null) {
			return null;
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Comuni.Profilo c : paesi()) {
			int[] at = Piazze.centro(c.id());
			if (s.rinascita.uscite.getOrDefault(c.id(), 0) == 0 || Math.abs(at[0] - x0 - side / 2) > PAESE || Math.abs(at[1] - z0 - side / 2) > PAESE) {
				continue;
			}
			List<Vecchia> all = CaseAntiche.di(c.id());
			if (all == null) {
				return null;
			}
			for (Vecchia v : all) {
				Fase f = Rinascita.fase(s, c.id(), v.quale());
				if (f != null && v.x() >= x0 && v.x() < x0 + side && v.z() >= z0 && v.z() < z0 + side) {
					out.addAll(Cantiere.cose(v, f));
				}
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ the blocks and the masons

	private static Restauro.Mondo mondo(ServerLevel city) {
		return new Restauro.Mondo() {
			@Override
			public BlockState guarda(BlockPos at) {
				return city.getBlockState(at);
			}

			@Override
			public void metti(BlockPos at, BlockState state) {
				city.setBlock(at, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
			}
		};
	}

	private static boolean near(ServerLevel city, double x, double z, double within) {
		return city.players().stream().anyMatch(p -> Math.abs(p.getX() - x) < within && Math.abs(p.getZ() - z) < within);
	}

	private static void tick(ServerLevel city) {
		StatoProvincia s = ProvinciaServer.seen;
		if (s == null || city.players().isEmpty()) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Set<String> working = new HashSet<>();
		boolean done = false;
		for (Comuni.Profilo c : paesi()) {
			int[] at = Piazze.centro(c.id());
			if (s.rinascita.uscite.getOrDefault(c.id(), 0) == 0 || !near(city, at[0], at[1], PAESE)) {
				continue;
			}
			List<Vecchia> all = CaseAntiche.di(c.id());
			for (Vecchia v : all == null ? List.<Vecchia>of() : all) {
				Fase f = Rinascita.fase(s, c.id(), v.quale());
				if (f == null || !near(city, v.x(), v.z(), VISTA)) {
					continue;
				}
				Casa h = Rinascita.casa(s, c.id(), v.quale());
				done = done || sistema(city, v, f, h == null || h.colore < 0 ? (int) Math.floorMod(v.fronte().seme() >> 8, (long) Rinascita.COLORI) : h.colore);
				if (h != null && h.fino != null && lavora(day, hour)) {
					String key = "cantiere/" + v.chiave();
					working.add(key);
					muratori(city, key, v, f);
				}
				if (h != null) {
					CenaVicini.tick(city, s, c, v, h, day, hour);
				}
			}
		}
		Volontari.soltanto("cantiere/", working);
	}

	/** The hours of a building site, with the lunch hour; never on a Sunday nor on a feast. */
	static boolean lavora(long day, double hour) {
		return CityCalendar.weekday(day) != 6 && !CityCalendar.holiday(day) && (hour >= 7.5 && hour < 12.5 || hour >= 13.5 && hour < 16.5);
	}

	/** Brings the blocks of a house as far as the province says it is; one at a time, when all of it is there and nobody is in the way. @return whether something was done */
	private static boolean sistema(ServerLevel city, Vecchia v, Fase f, int paint) {
		Map<String, Restauro.Stato> all = city.getServer().overworld().getAttachedOrElse(CASE, Map.of());
		Restauro.Stato now = all.get(v.chiave());
		int to = Restauro.fase(f);
		boolean ruin = now == null || to == Restauro.ROVINA && now.fatto() > Restauro.ROVINA;
		if (!ruin && now.fatto() >= to) {
			return false;
		}
		int x = v.x(), z = v.z();
		for (int cx = x - 20 >> 4; cx <= x + 20 >> 4; cx++) {
			for (int cz = z - 20 >> 4; cz <= z + 20 >> 4; cz++) {
				if (city.getChunkSource().getChunkNow(cx, cz) == null) {
					return false;
				}
			}
		}
		CityRepository.Loaded data = CaseAntiche.dati(v.fronte().paese(), false);
		if (data == null) {
			return false;
		}
		// whoever is inside is asked to step out while the masons put things back
		for (ServerPlayer p : city.players()) {
			if (CaseAntiche.dentro(data, v, p.getBlockX(), p.getBlockZ())) {
				p.sendOverlayMessage(Component.translatable(KEY + "esci").withStyle(ChatFormatting.YELLOW));
				return false;
			}
		}
		Restauro.Mondo world = mondo(city);
		if (ruin) {
			if (now != null) {
				Restauro.comEra(world, now);
			}
			now = Restauro.rovina(world, data, v);
		}
		now = Restauro.porta(world, now, to, paint);
		Map<String, Restauro.Stato> next = new HashMap<>(all);
		next.put(v.chiave(), now);
		city.getServer().overworld().setAttached(CASE, Map.copyOf(next));
		return true;
	}

	private static final SoundEvent[] COLPI = new SoundEvent[2];

	/** Two of the town at work before the house, each with what the day asks for. */
	private static void muratori(ServerLevel city, String key, Vecchia v, Fase f) {
		int x = v.x() + v.fronte().dx() * 2, z = v.z() + v.fronte().dz() * 2;
		Accessorio[] hands = switch (f) {
			case PROGETTO -> new Accessorio[] {Accessorio.TACCUINO};
			case SGOMBERO -> new Accessorio[] {Accessorio.SECCHIO_CALCINACCI, Accessorio.BADILE};
			case FINITURE -> new Accessorio[] {Accessorio.PENNELLO, Accessorio.SECCHIO_CALCINACCI};
			default -> new Accessorio[] {Accessorio.BADILE, Accessorio.SECCHIO_CALCINACCI};
		};
		Volontari.tiene(city, key, x, z, hands.length, true, (e, k) -> CitizenAccessories.part(e, f == Fase.PROGETTO ? null : Abito.MURATORE, Accessorio.ELMETTO_CANTIERE, hands[Math.min(k, hands.length - 1)], null, null));
		if (f != Fase.PROGETTO && city.getRandom().nextInt(5) == 0) {
			if (COLPI[0] == null) {
				COLPI[0] = SoundEvent.createVariableRangeEvent(TrapaniIds.id("martello_cantiere"));
				COLPI[1] = SoundEvent.createVariableRangeEvent(TrapaniIds.id("sega_cantiere"));
			}
			city.playSound(null, x + 0.5, v.fronte().livello() + 3, z + 0.5, COLPI[f == Fase.TETTO && city.getRandom().nextInt(3) == 0 ? 1 : 0], SoundSource.BLOCKS, 1f, 0.95f + city.getRandom().nextFloat() * 0.1f);
		}
	}

	// ------------------------------------------------------------------ what a player does

	private static void mossa(ServerPlayer p, Mossa m) {
		MinecraftServer server = p.level().getServer();
		Comuni.Profilo c = Comuni.of(m.comune());
		StatoProvincia s = ProvinciaServer.today(server);
		Casa h = c == null ? null : Rinascita.casa(s, c.id(), m.quale());
		List<Vecchia> all = c == null ? null : CaseAntiche.di(c.id());
		if (h == null || all == null || m.quale() >= all.size() || p.level().dimension() != TrapaniWorld.LEVEL) {
			dice(p, "riprova", ChatFormatting.GRAY);
			return;
		}
		Vecchia v = all.get(m.quale());
		String me = p.getUUID().toString();
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		switch (m.che()) {
			case "prendi" -> {
				if (h.fase != Fase.LIBERA) {
					dice(p, "presa", ChatFormatting.RED);
				} else if (Math.hypot(p.getX() - v.x(), p.getZ() - v.z()) > DAVANTI) {
					dice(p, "vai_a_vederla", ChatFormatting.YELLOW, label(v));
				} else if (Rinascita.inCorso(s, me) != null) {
					dice(p, "una_per_volta", ChatFormatting.RED);
				} else if (paga(p, Rinascita.PREZZO + Rinascita.CAUZIONE, "trapani_mafia.ledger.euro_cauzione", v)) {
					Rinascita.prende(h, me, p.getName().getString(), day);
					s.nota(day, c.id(), "euro_tua", p.getName().getString());
					RealEstateService.euro(p, v.chiave(), label(v), v.x(), v.z());
					sms(p, c, "sms.presa", v.via(), String.valueOf(Rinascita.PROGETTO_ENTRO), String.valueOf(Rinascita.LAVORI_ENTRO));
					p.level().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 0.6f, 1f);
				}
			}
			case "atto" -> { // before the notary, who comes to the town hall on the mornings the counter is open
				int[] hall = Piazze.municipio(c.id());
				if (!h.di(me) || !Rinascita.mancaAtto(h) || hall == null) {
					return;
				}
				if (Math.hypot(p.getX() - hall[0], p.getZ() - hall[1]) > Municipio.VICINO || !Pratica.aperto(day, CityCalendar.hour(p.level().getOverworldClockTime()))) {
					dice(p, "atto_dove", ChatFormatting.YELLOW, c.nome());
				} else if (paga(p, Rinascita.ATTO, "trapani_mafia.ledger.euro_atto", v)) {
					h.atto = true;
					dice(p, "atto_legge", ChatFormatting.GRAY);
					dice(p, "atto_firma", ChatFormatting.GREEN, label(v), it.trapanimafia.economy.Money.format(Rinascita.ATTO));
					p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.8f);
					it.trapanimafia.core.TrapaniScheduler.later(14, later -> p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_SNARE.value(), SoundSource.PLAYERS, 0.9f, 0.7f));
				}
			}
			case "paga" -> {
				if (h.di(me) && Rinascita.mancaAtto(h)) {
					dice(p, "atto_prima", ChatFormatting.YELLOW, c.nome());
				} else if (h.di(me) && h.fino == null && h.fase != Fase.FINITA && paga(p, Rinascita.costo(h.fase, v.metri()), "trapani_mafia.ledger.euro_lavori", v)) {
					Fase was = h.fase;
					Rinascita.paga(h, day);
					sms(p, c, "sms.pagato." + was.name().toLowerCase(Locale.ROOT), v.via(), String.valueOf(was.giorni));
				}
			}
			case "colore" -> {
				if (h.di(me) && h.fase == Fase.FINITURE && h.fino == null) {
					h.colore = Math.floorMod(m.colore(), Rinascita.COLORI);
				}
			}
			case "rinuncia" -> {
				if (h.di(me) && h.fase != Fase.FINITA) {
					Rinascita.rinuncia(h, day);
					RealEstateService.euroPersa(server, v.chiave());
					dice(p, "rinunciato", ChatFormatting.GRAY, label(v));
				}
			}
			default -> {
				return;
			}
		}
		ProvinciaServer.save(server);
		SetUps.again();
	}

	private static boolean paga(ServerPlayer p, long cents, String reason, Vecchia v) {
		if (EconomyService.pay(p, cents, reason, label(v))) {
			return true;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cents)).withStyle(ChatFormatting.RED));
		return false;
	}

	private static void dice(ServerPlayer p, String what, ChatFormatting colour, Object... args) {
		p.sendSystemMessage(Component.translatable(KEY + what, args).withStyle(colour));
	}

	static void sms(ServerPlayer p, Comuni.Profilo c, String what, Object... args) {
		PhoneService.notify(p, Component.translatable(KEY + "mittente", c.nome()), "comune", Component.translatable(KEY + what, args));
	}

	/** Whose house a block of rubble is in, or before whose door a skip stands: of those of a player. */
	private static Vecchia mia(StatoProvincia s, ServerPlayer p, BlockPos at, double within) {
		String me = p.getUUID().toString();
		for (Map.Entry<String, List<Casa>> e : s.rinascita.paesi.entrySet()) {
			for (Casa h : e.getValue()) {
				List<Vecchia> all = h.di(me) && h.fase == Fase.SGOMBERO ? CaseAntiche.di(e.getKey()) : null;
				if (all != null && h.quale < all.size() && Math.hypot(all.get(h.quale).x() - at.getX(), all.get(h.quale).z() - at.getZ()) < within) {
					return all.get(h.quale);
				}
			}
		}
		return null;
	}

	/** A hand on a heap fills a bucket; the buckets are emptied into the skip. */
	private static InteractionResult tocca(ServerLevel city, ServerPlayer p, BlockPos at) {
		BlockState there = city.getBlockState(at);
		boolean heap = Restauro.macerie(there), skip = there.is(ArrediInterni.all().get("cassone_macerie"));
		StatoProvincia s = heap || skip ? ProvinciaServer.today(city.getServer()) : null;
		Vecchia v = s == null ? null : mia(s, p, at, skip ? 18 : 26);
		if (v == null) {
			return InteractionResult.PASS;
		}
		Comuni.Profilo c = Comuni.of(v.fronte().paese());
		Casa h = Rinascita.casa(s, c.id(), v.quale());
		Restauro.Stato state = city.getServer().overworld().getAttachedOrElse(CASE, Map.of()).get(v.chiave());
		if (h.fino != null || state == null) {
			p.sendOverlayMessage(Component.translatable(KEY + "ci_pensano_loro").withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		ItemStack held = p.getMainHandItem();
		var bucket = PersonaggiFeature.item(Accessorio.SECCHIO_CALCINACCI);
		if (heap) {
			if (!state.macerie().contains(at.asLong()) || !held.isEmpty() && !held.is(bucket)) {
				p.sendOverlayMessage(Component.translatable(KEY + "mani_libere").withStyle(ChatFormatting.GRAY));
				return InteractionResult.SUCCESS;
			}
			if (held.getCount() >= SECCHI && !held.isEmpty()) {
				p.sendOverlayMessage(Component.translatable(KEY + "pesano").withStyle(ChatFormatting.YELLOW));
				return InteractionResult.SUCCESS;
			}
			city.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, there), at.getX() + 0.5, at.getY() + 0.4, at.getZ() + 0.5, 22, 0.3, 0.2, 0.3, 0.03);
			city.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			city.playSound(null, at, CALCINACCI, SoundSource.BLOCKS, 1f, 0.92f + city.getRandom().nextFloat() * 0.16f);
			if (held.isEmpty()) {
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(bucket));
			} else {
				held.grow(1);
			}
			p.causeFoodExhaustion(0.6f);
			p.sendOverlayMessage(Component.translatable(KEY + "secchio", Restauro.restano(city::getBlockState, state)).withStyle(ChatFormatting.GOLD));
			return InteractionResult.SUCCESS;
		}
		int buckets = held.is(bucket) ? held.getCount() : 0, left = Restauro.restano(city::getBlockState, state);
		if (buckets == 0 && left > 0) {
			p.sendOverlayMessage(Component.translatable(KEY + "cassone", left).withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		if (buckets > 0) {
			p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			city.playSound(null, at, CASSONE, SoundSource.BLOCKS, 1f, 0.92f + city.getRandom().nextFloat() * 0.16f);
			city.sendParticles(ParticleTypes.POOF, at.getX() + 0.5, at.getY() + 1.1, at.getZ() + 0.5, 10, 0.5, 0.1, 0.4, 0.01);
		}
		if (Rinascita.scarica(s, c, h, buckets, left == 0, CityCalendar.day(city.getOverworldClockTime()))) {
			dice(p, "sgombra", ChatFormatting.GREEN, v.via());
			SetUps.again();
		} else {
			p.sendOverlayMessage(Component.translatable(KEY + "nel_cassone", left).withStyle(ChatFormatting.GOLD));
		}
		ProvinciaServer.save(city.getServer());
		return InteractionResult.SUCCESS;
	}

	// ------------------------------------------------------------------ the accounts

	/** What has changed for who has a house: the stages that are over, the deposit that comes back, a house that has gone back to the town. */
	private static void conti(MinecraftServer server, ServerLevel city) {
		StatoProvincia s = ProvinciaServer.seen;
		if (s == null) {
			return;
		}
		boolean changed = false;
		for (Map.Entry<String, List<Casa>> e : s.rinascita.paesi.entrySet()) {
			Comuni.Profilo c = Comuni.of(e.getKey());
			for (Casa h : e.getValue()) {
				ServerPlayer p = h.chi.isEmpty() || h.nuovi() ? null : server.getPlayerList().getPlayer(java.util.UUID.fromString(h.chi));
				List<Vecchia> all = p == null || h.fase.ordinal() <= h.detto ? null : CaseAntiche.di(c.id());
				if (all == null || h.quale >= all.size()) {
					continue;
				}
				Vecchia v = all.get(h.quale);
				h.detto = h.fase.ordinal();
				changed = true;
				if (h.fase == Fase.FINITA) {
					RealEstateService.euroFinita(server, v.chiave());
					EconomyService.earn(p, Rinascita.CAUZIONE, true, "trapani_mafia.ledger.euro_cauzione_resa", label(v));
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 4));
					sms(p, c, "sms.finita", v.via());
				} else {
					sms(p, c, "sms.pronta." + h.fase.name().toLowerCase(Locale.ROOT), v.via(), Money.format(Rinascita.costo(h.fase, v.metri())));
				}
				SetUps.again();
			}
		}
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			for (Map.Entry<String, Ownership> e : RealEstateService.holdings(server, p.getUUID())) {
				Vecchia v = e.getValue().kind().equals(RealEstateService.EURO) ? CaseAntiche.con(e.getKey()) : null;
				Casa h = v == null ? null : Rinascita.casa(s, v.fronte().paese(), v.quale());
				if (v != null && (h == null || !h.di(p.getUUID().toString()))) {
					RealEstateService.euroPersa(server, e.getKey());
					sms(p, Comuni.of(v.fronte().paese()), "sms.persa", v.via());
				}
			}
		}
		if (changed) {
			ProvinciaServer.save(server);
		}
	}

	// ------------------------------------------------------------------ the neighbours

	/** The house of a player near where somebody lives, or null. */
	private static Casa vicina(StatoProvincia s, ServerPlayer p, Resident r) {
		String town = Paesani.town(r.id()), me = p.getUUID().toString();
		List<Vecchia> all = town == null || !Rinascita.adatto(Comuni.of(town)) ? null : CaseAntiche.di(town);
		for (Casa h : all == null ? List.<Casa>of() : s.rinascita.paesi.getOrDefault(town, List.of())) {
			if (h.di(me) && h.quale < all.size() && Math.hypot(all.get(h.quale).x() - r.home().doorX(), all.get(h.quale).z() - r.home().doorZ()) < 130) {
				return h;
			}
		}
		return null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		StatoProvincia s = ProvinciaServer.seen;
		if (s != null && r.identity().age() >= 20 && npc.distanceTo(p) <= 8 && vicina(s, p, r) != null) {
			out.add(new DialogueOptions.Option("euro_vicino", Component.translatable(KEY + "opzione.vicino"), 28));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		StatoProvincia s = ProvinciaServer.seen;
		Casa h = !id.equals("euro_vicino") || s == null ? null : vicina(s, p, r);
		if (h == null) {
			return null;
		}
		String when = h.fase == Fase.FINITA ? h.cena ? "amici" : "finita" : h.fase.cantiere() ? "cantiere" : "prima";
		String key = KEY + "vicino." + when + "." + r.identity().index() % 3;
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune"));
	}
}
