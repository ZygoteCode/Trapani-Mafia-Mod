package it.trapanimafia.events;

import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.events.processioni.FestaPaese;
import it.trapanimafia.events.processioni.Folla;
import it.trapanimafia.events.processioni.Processioni;
import it.trapanimafia.events.processioni.Rito;
import it.trapanimafia.events.processioni.VaraEntity;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.unimi.dsi.fastutil.ints.IntList;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.entity.Display;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;

import java.util.List;

/**
 * City events on a compressed calendar of 28 game days: the processions of the year ({@link Processioni}), Holy Week first of all, and
 * the feast of the Madonna di Trapani with fireworks over the harbour (day 17, at midnight after the procession,
 * as in the real feast; see docs/studi/CULTURA_SICILIANA.md). The phone's news
 * announce them. The smaller things that change a day, the strike, the road works, the concert, are in {@link DayEvents}. Admin:
 * /trapani evento massari|popolo|misteri|risorto|paola|alberto|madonna|festa|sciopero|lavori|concerto|crociera|mostra|normale|fine. See docs/EVENTS.md.
 */
public final class EventsFeature implements ModInitializer {
	public static final int CYCLE = it.trapanimafia.core.CityCalendar.CYCLE;
	public static final int MISTERI_DAY = it.trapanimafia.core.CityCalendar.MISTERI_DAY;
	public static final int FESTA_DAY = it.trapanimafia.core.CityCalendar.FESTA_DAY;
	/** 21 March: Giornata della memoria e dell'impegno, a silent march (see {@link MemoriaMarch}). */
	public static final int MEMORIA_DAY = it.trapanimafia.core.CityCalendar.MEMORIA_DAY;
	private static long memoriaDone = -1;
	private static long fireworksUntil = Long.MIN_VALUE;
	private static int launched;

	/** A player or a referee of the Sunday match, and its ball (see {@link Basket}). */
	public static final EntityType<it.trapanimafia.events.basket.CestistaEntity> CESTISTA = net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE,
			TrapaniIds.id("cestista"), EntityType.Builder.<it.trapanimafia.events.basket.CestistaEntity>of(it.trapanimafia.events.basket.CestistaEntity::new, net.minecraft.world.entity.MobCategory.MISC)
					.noLootTable().noSave().noSummon().fireImmune().sized(0.7f, 2.05f).clientTrackingRange(6).updateInterval(1)
					.build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, TrapaniIds.id("cestista"))));
	public static final EntityType<it.trapanimafia.events.basket.PalloneEntity> PALLONE = net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE,
			TrapaniIds.id("pallone"), EntityType.Builder.<it.trapanimafia.events.basket.PalloneEntity>of(it.trapanimafia.events.basket.PalloneEntity::new, net.minecraft.world.entity.MobCategory.MISC)
					.noLootTable().noSave().noSummon().fireImmune().sized(0.32f, 0.32f).clientTrackingRange(6).updateInterval(1)
					.build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, TrapaniIds.id("pallone"))));
	/** A gozzo of the regatta with its crew (see {@link Regata}). */
	public static final EntityType<it.trapanimafia.events.regata.GozzoRegataEntity> GOZZO_REGATA = net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE,
			TrapaniIds.id("gozzo_regata"), EntityType.Builder.<it.trapanimafia.events.regata.GozzoRegataEntity>of(it.trapanimafia.events.regata.GozzoRegataEntity::new, net.minecraft.world.entity.MobCategory.MISC)
					.noLootTable().noSave().noSummon().fireImmune().sized(2.0f, 1.4f).clientTrackingRange(16).updateInterval(1)
					.build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, TrapaniIds.id("gozzo_regata"))));
	/** The removal van of a move (see {@link Traslochi}). */
	public static final EntityType<it.trapanimafia.events.traslochi.FurgoneEntity> FURGONE = net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE,
			TrapaniIds.id("furgone_traslochi"), EntityType.Builder.<it.trapanimafia.events.traslochi.FurgoneEntity>of(it.trapanimafia.events.traslochi.FurgoneEntity::new, net.minecraft.world.entity.MobCategory.MISC)
					.noLootTable().noSave().noSummon().fireImmune().sized(2.2f, 2.6f).clientTrackingRange(10).updateInterval(1)
					.build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, TrapaniIds.id("furgone_traslochi"))));
	/** A lorry of the port (phase 19 [UL-27]). */
	public static final EntityType<it.trapanimafia.events.porto.CamionEntity> CAMION = net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE,
			TrapaniIds.id("camion"), EntityType.Builder.<it.trapanimafia.events.porto.CamionEntity>of(it.trapanimafia.events.porto.CamionEntity::new, net.minecraft.world.entity.MobCategory.MISC)
					.noLootTable().noSave().noSummon().fireImmune().sized(2.6f, 4.2f).clientTrackingRange(12).updateInterval(1)
					.build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, TrapaniIds.id("camion"))));
	/** The van of a courier (phase 19 [UL-9]). */
	public static final EntityType<it.trapanimafia.events.corrieri.CorriereEntity> CORRIERE = net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE,
			TrapaniIds.id("furgone_corriere"), EntityType.Builder.<it.trapanimafia.events.corrieri.CorriereEntity>of(it.trapanimafia.events.corrieri.CorriereEntity::new, net.minecraft.world.entity.MobCategory.MISC)
					.noLootTable().noSave().noSummon().fireImmune().sized(2.2f, 2.5f).clientTrackingRange(10).updateInterval(1)
					.build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, TrapaniIds.id("furgone_corriere"))));
	/** A vara in the streets, or a row of those who walk with it. */
	public static final EntityType<VaraEntity> VARA = net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("vara"),
			EntityType.Builder.<VaraEntity>of(VaraEntity::new, net.minecraft.world.entity.MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune().sized(2.2f, 4f).clientTrackingRange(8).updateInterval(1)
					.build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, TrapaniIds.id("vara"))));
	/** The clapper of who gives the orders to the men under a vara; the muffled drum, a stroke and a roll (tools/gen_suoni.py). */
	/** The first steps done by each player, shown in the phone (see {@link PrimiPassi}). */
	public static final net.fabricmc.fabric.api.attachment.v1.AttachmentType<java.util.List<String>> PRIMI_PASSI = net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.create(
			it.trapanimafia.core.TrapaniIds.id("primi_passi"), b -> b.persistent(com.mojang.serialization.Codec.STRING.listOf()).copyOnDeath()
					.syncWith(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8.apply(net.minecraft.network.codec.ByteBufCodecs.list()),
							net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate.targetOnly()));
	/** Who died, the notices, who brought the cunsolo (see {@link Lutto}). */
	static final net.fabricmc.fabric.api.attachment.v1.AttachmentType<Lutto.Data> LUTTO = it.trapanimafia.core.Era.luogo(net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.create(
			it.trapanimafia.core.TrapaniIds.id("lutto"), b -> b.persistent(Lutto.Data.CODEC)), d -> new Lutto.Data(d.deceased(), d.day(), java.util.List.of(), d.consoled()));
	/** Who arrives in town and who leaves it, and the boxes on the pavement (see {@link Traslochi}). */
	static final net.fabricmc.fabric.api.attachment.v1.AttachmentType<Traslochi.Data> TRASLOCHI = it.trapanimafia.core.Era.luogo(net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.create(
			it.trapanimafia.core.TrapaniIds.id("traslochi"), b -> b.persistent(Traslochi.Data.CODEC)), d -> new Traslochi.Data(d.arrival(), d.arrived(), d.departure(), d.leaving(), d.city(), d.reason(), d.gone(), java.util.List.of()));
	/** The births of the town and their bows on the doors (see {@link Nascite}). */
	static final net.fabricmc.fabric.api.attachment.v1.AttachmentType<Nascite.Data> NASCITE = it.trapanimafia.core.Era.luogo(net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.create(
			it.trapanimafia.core.TrapaniIds.id("nascite"), b -> b.persistent(Nascite.Data.CODEC)), d -> new Nascite.Data(d.child(), d.day(), Long.MIN_VALUE));
	public static final SoundEvent CIACCULA = TrapaniSounds.register("ciaccula"), TAMBURO = TrapaniSounds.register("tamburo"), RULLO = TrapaniSounds.register("tamburo_rullo");
	/** The horn of a ferry that leaves, and those of the fishing boats. */
	public static final SoundEvent SIRENA = TrapaniSounds.register("sirena_nave"), TROMBA = TrapaniSounds.register("tromba_barca");


	public static int cycleDay(long day) {
		return it.trapanimafia.core.CityCalendar.cycleDay(day);
	}

	@Override
	public void onInitialize() {
		it.trapanimafia.events.vita.Vita.register(); // first: at midnight the register of the town is brought up to date before anybody else looks at it
		DayEvents.register();
		TraslocoMercato.register();
		Fermo.register();
		Crociera.register();
		Cicerone.register();
		PaccoDaGiu.register();
		Agosto.register();
		Opera.register();
		Controra.register();
		it.trapanimafia.events.quartiere.Tensione.register();
		it.trapanimafia.events.quartiere.Bagagliaio.register();
		it.trapanimafia.events.quartiere.Mimma.register();
		Calendario.register();
		Lutto.register();
		it.trapanimafia.events.chiesa.Cerimonie.register();
		it.trapanimafia.events.chiesa.Parrocchie.register();
		it.trapanimafia.events.chiesa.Caritas.register();
		it.trapanimafia.events.chiesa.Canonica.register();
		it.trapanimafia.events.chiesa.Solidale.register();
		it.trapanimafia.events.chiesa.Ricorrenze.register();
		Nascite.register();
		Traslochi.register();
		it.trapanimafia.events.traslochi.Cellulare.register();
		Comitiva.register();
		CenaSanGiuseppe.register();
		TrombaMarina.register();
		Partite.register();
		TeleDrepano.register();
		Campagna.register();
		Dibattito.register();
		Mamma.register();
		PrimiPassi.register();
		Movida.register();
		Favori.register();
		Leggende.register();
		Torneo.register();
		Calore.register();
		Ambulatorio.register();
		Consegne.register();
		it.trapanimafia.events.corrieri.Corrieri.register();
		it.trapanimafia.events.posta.Posta.register();
		it.trapanimafia.events.forniture.Forniture.register();
		it.trapanimafia.events.porto.PortoMerci.register();
		it.trapanimafia.events.porto.MezziPesanti.register();
		it.trapanimafia.events.pesce.Asta.register();
		it.trapanimafia.events.industria.Capannoni.register();
		it.trapanimafia.events.birgi.Navetta.register();
		it.trapanimafia.events.storia.PercorsoLiberty.register();
		it.trapanimafia.events.corrieri.MestiereCorriere.register();
		it.trapanimafia.events.autisti.Autisti.register();
		it.trapanimafia.events.autisti.NavettaBirgi.register();
		it.trapanimafia.events.porto.Camionisti.register();
		it.trapanimafia.events.porto.ConsegnaIsola.register();
		it.trapanimafia.events.quartiere.InCarrozzina.register();
		it.trapanimafia.events.mobilita.DiarioGiornate.register();
		it.trapanimafia.events.mobilita.PaginaMezzi.register();
		Prenotazioni.register();
		Guasti.register();
		Enigma.register();
		Scenette.register();
		Amicizia.register();
		Basket.register();
		Scuola.register();
		Regata.register();
		it.trapanimafia.dialogue.DialogueOptions.register(new Rioni());
		SceneOptions.register();
		NewsDesk.addSpecial(day -> switch (it.trapanimafia.core.CityWeather.of(day)) {
			case SCIROCCO -> "trapani_mafia.news.special.scirocco";
			case MAESTRALE -> "trapani_mafia.news.special.maestrale";
			default -> null;
		});
		NewsDesk.addSpecial(day -> switch (cycleDay(day)) {
			case MEMORIA_DAY - 1 -> "trapani_mafia.news.special.memoria_domani";
			case MEMORIA_DAY -> "trapani_mafia.news.special.memoria";
			case it.trapanimafia.core.CityCalendar.SANTU_PATRI_DAY -> "trapani_mafia.news.special.paola";
			case it.trapanimafia.core.CityCalendar.SANT_ALBERTO_DAY -> "trapani_mafia.news.special.sant_alberto";
			case FESTA_DAY -> "trapani_mafia.news.special.festa";
			default -> null;
		});
		NewsDesk.addSpecial(day -> switch (it.trapanimafia.core.HolyWeek.of(day)) {
			case HOLY_WEEK -> "trapani_mafia.news.special.settimana_santa";
			case TUESDAY -> "trapani_mafia.news.special.massari";
			case WEDNESDAY -> "trapani_mafia.news.special.popolo";
			case THURSDAY -> "trapani_mafia.news.special.misteri_domani";
			case GOOD_FRIDAY -> "trapani_mafia.news.special.misteri";
			case SATURDAY -> "trapani_mafia.news.special.misteri_rientro";
			case EASTER -> "trapani_mafia.news.special.pasqua";
			default -> null;
		});
		Folla.register();
		FestaPaese.register();
		it.trapanimafia.dialogue.DialogueOptions.register(new it.trapanimafia.events.processioni.Cetu());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() != TrapaniWorld.LEVEL) {
				return;
			}
			Processioni.tick(level);
			FestaPaese.tick(level);
			WindWeather.tick(level);
			FishingFleet.get().tick(level);
			MemoriaMarch.get().tick(level);
			DayEvents.tick(level);
			Panaru.tick(level);
			Ambulante.tick(level);
			long clock = level.getOverworldClockTime();
			ChurchBells.tick(level, RoutinePlanner.day(clock), RoutinePlanner.hour(clock));
			if (level.getGameTime() < fireworksUntil && level.getGameTime() % 8 == 0) {
				launchFirework(level);
			}
			if (level.getGameTime() % 100 == 47) {
				schedule(level);
			}
		});
		// block displays of a vara left in a chunk saved while the procession was running (crash, unload)
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (ProcessionDirector.leftover(entity)) {
				entity.discard();
			}
			// a banner of the march left in a saved chunk
			if (entity instanceof Display.TextDisplay && entity.entityTags().contains(MemoriaMarch.TAG) && entity != MemoriaMarch.get().banner()) {
				entity.discard();
			}
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			ServerLevel city = TrapaniWorld.level(server);
			if (city != null) {
				Processioni.stopAll(city);
				MemoriaMarch.get().stop(city);
				FishingFleet.get().returnAll(city);
			}
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(MeteoDelGiorno::tick);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> MeteoDelGiorno.again());
		// the rain of today by hand: the sky, the alerts and the streets under water follow (phase 20 [PV-40])
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("pioggia").requires(TrapaniCommands.ADMIN)
				.then(Commands.argument("millimetri", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 150)).executes(c -> {
					int mm = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "millimetri");
					long day = RoutinePlanner.day(c.getSource().getServer().overworld().getOverworldClockTime());
					it.trapanimafia.core.provincia.Tempo.forza(day, mm);
					MeteoDelGiorno.again();
					it.trapanimafia.world.live.SetUps.again();
					double[] r = it.trapanimafia.core.provincia.Allerte.pioggia(day);
					c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.weather.rain", mm, r == null ? "-" : it.trapanimafia.core.CityCalendar.clock(r[0]), r == null ? "-" : it.trapanimafia.core.CityCalendar.clock(r[1])), true);
					return 1;
				}))));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Ambulante.clear();
			Panaru.clear();
			Processioni.clear();
		});
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("panaru").requires(TrapaniCommands.ADMIN)
				.executes(c -> Panaru.now(c.getSource().getPlayerOrException()) ? 1 : 0)).then(Commands.literal("ambulante").requires(TrapaniCommands.ADMIN)
				.executes(c -> Ambulante.now(c.getSource().getPlayerOrException()) ? 1 : 0)));
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("meteo").requires(TrapaniCommands.ADMIN)
				.then(Commands.argument("vento", StringArgument.word()).executes(c -> {
					ServerLevel city = TrapaniWorld.level(c.getSource().getServer());
					String name = StringArgument.getString(c, "vento").toUpperCase(java.util.Locale.ROOT);
					it.trapanimafia.core.CityWeather.Wind wind;
					try {
						wind = it.trapanimafia.core.CityWeather.Wind.valueOf(name);
					} catch (IllegalArgumentException e) {
						c.getSource().sendFailure(Component.translatable("trapani_mafia.event.cannot"));
						return 0;
					}
					long day = RoutinePlanner.day((city != null ? city : c.getSource().getServer().overworld()).getOverworldClockTime());
					it.trapanimafia.core.CityWeather.force(day, wind);
					if (wind == it.trapanimafia.core.CityWeather.Wind.SCIROCCO) {
						var server = c.getSource().getServer();
						server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "weather clear 12000");
					}
					c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.weather.forced." + wind.name().toLowerCase(java.util.Locale.ROOT)), true);
					return 1;
				}))));
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("calendario").executes(c -> {
			long day = RoutinePlanner.day(c.getSource().getServer().overworld().getOverworldClockTime());
			it.trapanimafia.core.DailyEvents.Event event = it.trapanimafia.core.DailyEvents.of(day);
			c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.calendar.today", cycleDay(day) + 1, CYCLE,
					event == it.trapanimafia.core.DailyEvents.Event.NONE ? Component.translatable("trapani_mafia.event.started.normale") : Component.translatable("trapani_mafia.event.started." + event.key())), false);
			SanSilvestro.Fase year = SanSilvestro.di(day);
			if (year != SanSilvestro.Fase.NIENTE) {
				c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.calendar.silvestro." + year.name().toLowerCase(java.util.Locale.ROOT)), false);
			}
			if (SanSilvestro.reale()) {
				c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.calendar.silvestro.vero", SanSilvestro.prossimo().format(java.time.format.DateTimeFormatter.ofPattern("d/M/yyyy"))), false);
			}
			if (it.trapanimafia.core.HolyWeek.real()) {
				c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.calendar.real", it.trapanimafia.core.HolyWeek.nextGoodFriday().format(java.time.format.DateTimeFormatter.ofPattern("d/M/yyyy"))), false);
			}
			return 1;
		})));
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("evento").requires(TrapaniCommands.ADMIN)
				.then(Commands.argument("nome", StringArgument.word()).executes(c -> {
					ServerLevel city = TrapaniWorld.level(c.getSource().getServer());
					if (city == null) {
						return 0;
					}
					String name = StringArgument.getString(c, "nome");
					boolean ok = switch (name) {
						case "massari", "popolo", "misteri", "risorto", "paola", "alberto", "madonna" -> Processioni.start(city, Rito.valueOf(name.toUpperCase(java.util.Locale.ROOT)));
						case "memoria" -> MemoriaMarch.get().start(city);
						case "pesca" -> FishingFleet.get().depart(city) > 0;
						case "rientro" -> {
							FishingFleet.get().returnAll(city);
							yield true;
						}
						case "festa" -> {
							fireworksUntil = city.getGameTime() + 600;
							yield true;
						}
						case "fine" -> {
							Processioni.stopAll(city);
							MemoriaMarch.get().stop(city);
							fireworksUntil = Long.MIN_VALUE;
							yield true;
						}
						default -> DayEvents.force(city, name);
					};
					if (ok) {
						c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.event.started." + name), true);
					} else {
						c.getSource().sendFailure(Component.translatable("trapani_mafia.event.cannot"));
					}
					return ok ? 1 : 0;
				}))));
	}

	/** Starts the day's event when its hour comes and somebody is in town to see it. */
	private static void schedule(ServerLevel city) {
		long clock = city.getOverworldClockTime();
		long day = RoutinePlanner.day(clock);
		double hour = RoutinePlanner.hour(clock);
		int cd = cycleDay(day);
		// 21 March: the silent march leaves Piazza Garibaldi in the morning, if somebody is there to walk with it
		if (cd == MEMORIA_DAY && hour >= 9.5 && hour < 11 && memoriaDone != day && !MemoriaMarch.get().running() && someoneNearSquare(city, MemoriaMarch.FROM, 300)) {
			if (MemoriaMarch.get().start(city)) {
				memoriaDone = day;
				for (ServerPlayer p : city.players()) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.event.memoria.announce"));
				}
			}
		}
		// the fireworks close the feast at midnight, which is already the first hour of the next game day
		if (cd == (FESTA_DAY + 1) % CYCLE && hour < 0.4 && city.getGameTime() > fireworksUntil) {
			fireworksUntil = city.getGameTime() + 600;
		}
	}

	private static boolean someoneNearSquare(ServerLevel city, String square, double radius) {
		CityRepository.Loaded loaded = CityRepository.get();
		int[] at = loaded == null ? null : MemoriaMarch.square(loaded.data(), square);
		if (at == null) {
			return false;
		}
		for (ServerPlayer p : city.players()) {
			if (p.distanceToSqr(at[0], p.getY(), at[1]) < radius * radius) {
				return true;
			}
		}
		return false;
	}

	/** Fireworks over the harbour by the Colombaia, where the townspeople watch from the seafront. */
	private static void launchFirework(ServerLevel city) {
		CityRepository.Loaded loaded = CityRepository.get();
		int[] at = loaded == null ? null : CityLocator.landmarkCentroid(loaded, Landmark.COLOMBAIA);
		if (at != null) {
			launchFirework(city, at);
		}
	}

	/** One rocket from the highest thing at a place, if it is under the sky and somebody is near enough for it to be loaded. */
	public static void launchFireworkAt(ServerLevel city, int x, int z) {
		if (city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
			return;
		}
		int top = city.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
		city.addFreshEntity(new FireworkRocketEntity(city, x + 0.5, top + 1.5, z + 0.5, razzo(city.getRandom())));
		launched++;
	}

	private static ItemStack razzo(RandomSource rng) {
		int[] palette = {0xE53935, 0xFFFFFF, 0x43A047, 0xFDD835, 0x1E88E5, 0xFB8C00};
		FireworkExplosion.Shape[] shapes = {FireworkExplosion.Shape.LARGE_BALL, FireworkExplosion.Shape.SMALL_BALL, FireworkExplosion.Shape.BURST, FireworkExplosion.Shape.STAR};
		ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
		rocket.set(DataComponents.FIREWORKS, new Fireworks(2 + rng.nextInt(2), List.of(new FireworkExplosion(shapes[rng.nextInt(shapes.length)],
				IntList.of(palette[rng.nextInt(palette.length)], palette[rng.nextInt(palette.length)]), IntList.of(palette[rng.nextInt(palette.length)]), rng.nextBoolean(), rng.nextBoolean()))));
		return rocket;
	}

	/** One rocket from the water round a point. */
	public static void launchFirework(ServerLevel city, int[] at) {
		RandomSource rng = city.getRandom();
		ItemStack rocket = razzo(rng);
		// from the water around the Colombaia (a rocket born inside a quay or a wall would burst at once)
		for (int attempt = 0; attempt < 16; attempt++) {
			double angle = rng.nextDouble() * Math.PI * 2, dist = 14 + rng.nextDouble() * 50;
			int x = (int) Math.floor(at[0] + Math.cos(angle) * dist), z = (int) Math.floor(at[1] + Math.sin(angle) * dist);
			if (city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
				continue;
			}
			int top = city.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
			if (!city.getBlockState(new BlockPos(x, top - 1, z)).is(Blocks.WATER)) {
				continue;
			}
			city.addFreshEntity(new FireworkRocketEntity(city, x + 0.5, top + 0.5, z + 0.5, rocket));
			launched++;
			return;
		}
	}

	/** Rockets launched since the server started (for the autotest). */
	public static int launched() {
		return launched;
	}

	/** Game time when the current fireworks end (for the autotest). */
	public static long fireworksUntil() {
		return fireworksUntil;
	}
}
