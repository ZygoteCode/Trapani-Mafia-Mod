package it.trapanimafia.silvestro;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.silvestro.Catalogo.Prodotto;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The last night of the year (phase 31): what is sold and with which label, what the mayor allows, the supper, the square, midnight, and the town that sleeps the morning after. It comes after everything else, because the whole town is up.
 * Nothing here explodes, burns or breaks: it is light, noise and smoke; and nothing says how such a thing is made.
 */
public final class SilvestroFeature implements ModInitializer {
	static {
		InMano.register(); // the things below carry this datum
	}

	private static final Map<String, Item> COSE = new LinkedHashMap<>();

	static {
		for (Prodotto p : Catalogo.tutti()) {
			COSE.put(p.id(), TrapaniItems.register(p.cosa(), props -> new BottoItem(props, p.id()), new Item.Properties().stacksTo(64)));
		}
	}

	/** The wire of a sparkler that has gone out, and cardboard from the street. */
	public static final Item FILO = TrapaniItems.register("filo_caldo", FiloItem::new, new Item.Properties().stacksTo(1)), RESTI = TrapaniItems.register("resti_botti", Item::new, new Item.Properties().stacksTo(64));
	public static final Item BOLLICINE = TrapaniItems.register("bollicine", BollicineItem::new, new Item.Properties().stacksTo(6).component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia.bollicine.lore")))));
	/** A parcel with nothing written on it: nobody lights it, one gives it back [CB-28]. */
	public static final Item ANONIMO = TrapaniItems.register("pacco_anonimo", Abusivo.Pacco::new, new Item.Properties().stacksTo(4));
	public static final EntityType<BottoEntity> BOTTO = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("botto"),
			EntityType.Builder.<BottoEntity>of(BottoEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune().sized(0.4f, 0.45f).clientTrackingRange(12).updateInterval(20).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("botto"))));
	/** What flies about: a spark, a glow, a puff, a little piece of paper. Each screen makes them by itself. */
	public static final SimpleParticleType SCINTILLA = particella("scintilla"), BAGLIORE = particella("bagliore"), FUMO = particella("fumo_botto"), CORIANDOLO = particella("coriandolo");

	private static SimpleParticleType particella(String name) {
		return Registry.register(BuiltInRegistries.PARTICLE_TYPE, TrapaniIds.id(name), FabricParticleTypes.simple(true));
	}

	/** The datum of what is alight in a hand: since when. */
	public static DataComponentType<Long> acceso() {
		return InMano.ACCESO;
	}

	/** The item of a thing of the catalogue. */
	public static Item cosa(Prodotto p) {
		return COSE.get(p.id());
	}

	@Override
	public void onInitialize() {
		TrapaniItems.nascondi(FILO); // nobody has one before having held a light
		TrapaniItems.nascondi(ANONIMO);
		Catalogo.tutti().stream().filter(p -> !p.inVendita()).forEach(p -> TrapaniItems.nascondi(cosa(p))); // it stays behind the glass
		SilvestroSuoni.register();
		Messaggi.register();
		Libretto.register();
		Annali.register();
		Bilancio.register();
		Bottega.register();
		Ragazzo.register();
		Ronda.register();
		Abusivo.register();
		Esposti.register();
		Notizie.register();
		Palchi.register(); // the square before the day at home: it is asked first
		Giornata.register();
		Mezzanotte.register();
		Auguri.register();
		Barca.register();
		Cenone.register();
		Bambini.register();
		InChiesa.register();
		Lamenti.register();
		Cani.register();
		Mattino.register();
		Marina.register();
		Befana.register();
		Nottata.register();
		Comitato.register();
		Cordone.register();
		Tuffo.register();
		Botti.quandoScottato(p -> {
			Annali.cambia(p, Diario::scottato);
			Bilancio.segna(p.level().getServer(), Libretto.giorno(p), Bilancio.Che.SCOTTATO, 1);
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() != TrapaniWorld.LEVEL || ResidentsFeature.census() == null) {
				return;
			}
			long clock = level.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
			double hour = CityCalendar.hour(clock);
			if (Palchi.giorno(day)) {
				int left = Conto.manca(clock);
				Mezzanotte.tick(level, day, left);
				Palchi.musica(level, SanSilvestro.daMezzanotte(day, hour));
			}
			if (SanSilvestro.feste(day)) {
				Cani.passo(level, day);
				Mattino.passo(level, day, hour);
			}
			if (level.getGameTime() % 20 == 13) {
				secondo(level, day, hour);
			}
			if (level.getGameTime() % 100 == 33) {
				for (ServerPlayer p : level.players()) {
					Cenone.tick(p, day, hour);
					InChiesa.tick(level, p, day, hour);
					Nottata.tick(p, day, hour);
					Befana.tick(p, day, hour);
				}
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			Libretto.manda(handler.player);
			long clock = server.overworld().getOverworldClockTime();
			Barca.entra(handler.player, CityCalendar.day(clock), Conto.manca(clock));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Posa.clear();
			Bottega.clear();
			Ragazzo.clear();
			Ronda.clear();
			Abusivo.clear();
			Palchi.clear();
			Giornata.clear();
			Mezzanotte.clear();
			Auguri.clear();
			Barca.clear();
			Balconata.clear();
			Cenone.clear();
			Bambini.clear();
			Cani.clear();
			Soccorsi.clear();
			Mattino.clear();
			Marina.clear();
			Cordone.clear();
			Tuffo.clear();
		});
		comandi();
	}

	/** Every second, in the town. */
	private static void secondo(ServerLevel city, long day, double hour) {
		Bottega.tick(city, day, hour);
		Ragazzo.tick(city);
		Ronda.tick(city, day, hour);
		Abusivo.tick(city, day, hour);
		Palchi.tick(city, day, hour);
		Cenone.sera(city, day, hour);
		Bambini.tick(city, day, hour);
		Balconata.tick(city, day, hour);
		Cielo.tick(city, day, hour);
		Barca.tick(city, day, Conto.manca(city.getServer().overworld().getOverworldClockTime()));
		Auguri.tick(city.getServer(), city.getGameTime());
		Cani.tick(city, day, hour);
		Soccorsi.tick(city, day, hour);
		Mattino.tick(city, day, hour);
		Marina.tick(city, day, hour);
		Befana.sera(city, day, hour);
		Comitato.tick(city, day, hour);
		Cordone.tick(city, day, hour);
		Tuffo.tick(city, day, hour);
	}

	private static int dice(CommandSourceStack source) {
		TrapaniConfig.NewYear c = TrapaniConfig.get().newYear;
		long day = CityCalendar.day(source.getServer().overworld().getOverworldClockTime());
		source.sendSuccess(() -> Component.translatable("trapani_mafia.silvestro.comando.ora", Component.translatable("trapani_mafia.silvestro.comando.fase." + SanSilvestro.di(day).name().toLowerCase(Locale.ROOT)),
				Component.translatable("trapani_mafia.silvestro.comando.ordinanza." + c.ordinance), Component.translatable("trapani_mafia.silvestro.gusti." + (c.quietNight ? "si" : "no")),
				Component.translatable("trapani_mafia.silvestro.gusti." + (c.show ? "si" : "no"))).withStyle(ChatFormatting.AQUA), false);
		return 1;
	}

	private static void comandi() {
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("botti").executes(c -> { // for everybody: how loud, how bright
			Pagine.mostra(c.getSource().getPlayerOrException(), Libretto.LIBRO + ":gusti");
			return 1;
		})));
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("silvestro").requires(TrapaniCommands.ADMIN).executes(c -> dice(c.getSource()))
				.then(Commands.literal("ordinanza").then(Commands.argument("quale", StringArgumentType.word()).suggests((c, b) -> b.suggest("vera").suggest("spenta").buildFuture()).executes(c -> {
					String which = StringArgumentType.getString(c, "quale");
					if (!which.equals("vera") && !which.equals("spenta")) {
						return 0;
					}
					TrapaniConfig.get().newYear.ordinance = which;
					TrapaniConfig.salva();
					return dice(c.getSource());
				}))).then(Commands.literal("notte_tranquilla").then(Commands.argument("si", BoolArgumentType.bool()).executes(c -> {
					TrapaniConfig.get().newYear.quietNight = BoolArgumentType.getBool(c, "si");
					TrapaniConfig.salva();
					c.getSource().getServer().getPlayerList().getPlayers().forEach(Libretto::manda); // their screens too
					return dice(c.getSource());
				}))).then(Commands.literal("spettacolo").then(Commands.argument("si", BoolArgumentType.bool()).executes(c -> {
					TrapaniConfig.get().newYear.show = BoolArgumentType.getBool(c, "si");
					TrapaniConfig.salva();
					return dice(c.getSource());
				}))).then(Commands.literal("data_vera").then(Commands.argument("si", BoolArgumentType.bool()).executes(c -> {
					TrapaniConfig.get().events.realNewYear = BoolArgumentType.getBool(c, "si");
					TrapaniConfig.salva();
					return dice(c.getSource());
				})))));
	}
}
