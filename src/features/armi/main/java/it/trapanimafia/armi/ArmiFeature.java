package it.trapanimafia.armi;

import it.trapanimafia.core.Riparo;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;

/**
 * What a civilian may have a licence for (phase 29): offices, terms, places and consequences round three things one never aims at anybody. It comes after everything else, because it stands on everything else, and it can be switched off whole. The
 * organisations have none of it, and there is nowhere to buy it but at a gunsmith's with a register.
 */
public final class ArmiFeature implements ModInitializer {
	static {
		Carica.register(); // the things below are made with these data
		CartaItem.register();
	}

	public static final Item PISTOLA = arma("pistola_tiro"), CARABINA = arma("carabina_tiro"), FUCILE = arma("fucile_caccia"), FUCILE_NONNO = arma("fucile_nonno");
	public static final Item SCATOLA_TIRO = scatolaNuova("scatola_tiro"), SCATOLA_CACCIA = scatolaNuova("scatola_caccia");
	public static final Item CARICATORE = TrapaniItems.register("caricatore_tiro", CaricatoreItem::new, new Item.Properties().stacksTo(1).component(Carica.CONTA, 0));
	public static final Item BOSSOLO = TrapaniItems.register("bossolo", Item::new, new Item.Properties().stacksTo(32));
	/** The cleaning set; the rosette of a race; the clay, that nobody holds. */
	public static final Item KIT = TrapaniItems.register("kit_pulizia", KitItem::new, new Item.Properties().durability(8));
	public static final Item COCCARDA = TrapaniItems.register("coccarda_gara", Item::new, new Item.Properties().stacksTo(16));
	public static final Item PIATTELLO_COSA = TrapaniItems.register("piattello", Item::new, new Item.Properties().stacksTo(16));
	public static final EntityType<PiattelloEntity> PIATTELLO = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("piattello"),
			EntityType.Builder.<PiattelloEntity>of(PiattelloEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune().sized(0.68f, 0.24f).clientTrackingRange(9).updateInterval(Integer.MAX_VALUE).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("piattello"))));
	public static final EntityType<SelvaticoEntity> SELVATICO = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("selvatico"),
			EntityType.Builder.<SelvaticoEntity>of(SelvaticoEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().sized(0.5f, 0.45f).clientTrackingRange(10).updateInterval(2).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("selvatico"))));
	public static final EntityType<CaneEntity> CANE = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("cane_caccia"),
			EntityType.Builder.<CaneEntity>of(CaneEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().sized(0.6f, 0.95f).clientTrackingRange(10).updateInterval(2).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("cane_caccia"))));
	/** The toy bow of the room of the young and its arrow, that ends in a rubber cup [AR-46]. */
	public static final Item ARCO_LABORATORIO = TrapaniItems.register("arco_laboratorio", ArcoItem::new, new Item.Properties().stacksTo(1)), FRECCIA_VENTOSA = TrapaniItems.register("freccia_ventosa", Item::new, new Item.Properties().stacksTo(16));
	public static final EntityType<Freccia> FRECCIA = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("freccia_ventosa"),
			EntityType.Builder.<Freccia>of(Freccia::new, MobCategory.MISC).noLootTable().noSave().noSummon().sized(0.2f, 0.2f).clientTrackingRange(4).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("freccia_ventosa"))));
	public static final Item CARTA = TrapaniItems.register("carta_armi", CartaItem::new, new Item.Properties().stacksTo(1));

	private static Item arma(String id) {
		return TrapaniItems.register(id, p -> new ArmaItem(p, id), new Item.Properties().stacksTo(1).component(Carica.DATO, Carica.NUOVA).component(Carica.ASPETTO, Carica.IN_CUSTODIA));
	}

	private static Item scatolaNuova(String id) {
		return TrapaniItems.register(id, p -> new ScatolaItem(p, id), new Item.Properties().stacksTo(1).component(Carica.CONTA, Catalogo.scatola(id).colpi()));
	}

	/** The thing of the catalogue with that name. */
	static Item di(String id) {
		return id.equals("pistola_tiro") ? PISTOLA : id.equals("carabina_tiro") ? CARABINA : id.equals("fucile_nonno") ? FUCILE_NONNO : FUCILE;
	}

	static Item scatola(String id) {
		return id.equals("scatola_tiro") ? SCATOLA_TIRO : SCATOLA_CACCIA;
	}

	@Override
	public void onInitialize() {
		TrapaniItems.nascondi(CARTA); // it has a name on it, or it is nothing
		TrapaniItems.nascondi(PIATTELLO_COSA);
		TrapaniItems.nascondi(ARCO_LABORATORIO); // they are taken from the rack, and stay in the room
		TrapaniItems.nascondi(FRECCIA_VENTOSA);
		Vestiti.register();
		ArmiSuoni.register();
		Messaggi.register();
		Interruttori.register();
		Carte.register();
		Portafoglio.register();
		Esame.register();
		Corso.register();
		Visita.register();
		Licenze.register();
		Linea.register();
		Piattelli.register();
		Gare.register();
		Armerie.register();
		Garzone.register();
		Giurata.register();
		Sedi.register();
		Rilascio.register();
		Tavolo.register();
		Caccia.register();
		Sospensione.register();
		Carniere.register();
		Tavola.register();
		Mattina.register();
		Squadra.register();
		Vigilanza.register(); // after the bag: it wants to know how that stands
		Frodo.register();
		Indagini.register();
		DallAlto.register();
		Sala.register();
		Elio.register();
		Ricordi.register();
		it.trapanimafia.forze.Protezioni.sospese = Ricordi::chiuso; // no paint and no throws on the days one remembers
		Capodanno.register();
		Paura.register();
		Tabelle.register();
		Custodia.register();
		Controllo.register();
		Nonno.register();
		OpzioniArmi.register();
		Strada.register();
		ServerPlayNetworking.registerGlobalReceiver(Messaggi.Lascia.TYPE, (m, context) -> Sparo.lascia(context.player(), m.yaw(), m.pitch()));
		ServerPlayNetworking.registerGlobalReceiver(Messaggi.Carica.TYPE, (m, context) -> InMano.ricarica(context.player()));
		Riparo.mondo(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL) {
				InMano.tick(level, level.getGameTime());
				Selvatici.tick(level, level.getGameTime());
				Cane.tick(level, level.getGameTime());
				if (level.getGameTime() % 10 == 6) {
					Paura.tick(level, level.getGameTime());
				}
				uffici(level, level.getGameTime());
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			InMano.clear();
			Sparo.clear();
			Esame.clear();
			Corso.clear();
			Visita.clear();
			Accertamenti.clear();
			Linea.clear();
			Selvatici.clear();
			Caccia.clear();
			Cane.clear();
			Altri.clear();
			Mattina.clear();
			Squadra.clear();
			Vigilanza.clear();
			Volontari.clear();
			Frodo.clear();
			Perquisizione.clear();
			Indagini.clear();
			DallAlto.clear();
			Sala.clear();
			Elio.clear();
			Paura.clear();
			Piattelli.clear();
			Garzone.clear();
			Giurata.clear();
			Sedi.clear();
			Rilascio.clear();
			Censimento.clear();
			Tavolo.clear();
		});
		comandi();
	}

	/** Who has been told about the day already. */
	private static final it.trapanimafia.core.Oggi AVVISATI = new it.trapanimafia.core.Oggi("armi_avviso");

	/** Who is behind the desks, and what is decided there. */
	private static void uffici(ServerLevel city, long now) {
		if (!Parte.MODULO.acceso()) {
			return;
		}
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Linea.tick(city, now, day, hour);
		Piattelli.tick(city, now, day, hour);
		if (now % 10 == 3) {
			for (ServerPlayer p : city.players()) {
				Censimento.tick(city, p, day);
			}
			Esame.tick(city);
			Corso.tick(city);
			DallAlto.tick(city, now, day, hour);
		}
		if (now % 20 == 5) {
			Altri.tick(city, day, hour);
			Mattina.gente(city, day, hour);
		} else if (now % 20 == 16) {
			Squadra.tick(city, day, hour);
			Vigilanza.tick(city, day, hour);
		} else if (now % 20 == 9) {
			Frodo.tick(city, day, hour);
			Perquisizione.gente(city);
			if (now % 100 == 9) {
				Indagini.tick(city.getServer());
			}
		}
		if (now % 20 == 13) {
			Sezione.tick(city, day, hour);
			Licenze.tick(city, day, hour);
			Ventobasso.tick(city, day, hour);
			Armerie.tick(city, day, hour);
			Giurata.tick(city, day, hour);
			Sedi.tick(city, day, hour);
			Elio.gente(city, day, hour);
			for (ServerPlayer p : city.players()) {
				Accertamenti.tick(city, p, day, hour);
				if (now % 100 == 13) {
					Licenze.decide(p, day, hour);
					Gare.premia(p, day, hour);
					Custodia.tick(p, day, hour);
					Provvedimenti.tick(p, day, hour);
					Nonno.tick(p, day, hour);
					Prestito.tick(p, day, hour);
					Mattina.tick(p, day, hour);
					Squadra.avvisa(p, day, hour);
					Vigilanza.giro(p, day, hour);
					Volontari.tick(p, day, hour);
					Giurata.tick(p, day, hour);
					Perquisizione.tick(p, day, hour);
					Revoca.tick(p, day, hour);
					Capodanno.tick(p, day, hour);
					Elio.tick(p, day, hour);
					if (hour >= 8 && hour < 12 && AVVISATI.getOrDefault(p.getUUID(), -1L) != day) {
						AVVISATI.put(p.getUUID(), day);
						Armerie.avvisa(p, day);
						Licenze.ricorda(p, day);
						Caccia.avvisa(p, day);
						Sospensione.avvisa(p, day);
						Ricordi.avvisa(p, day);
					}
				}
			}
		}
	}

	private static void comandi() {
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("armi").requires(TrapaniCommands.ADMIN).executes(c -> {
			for (Parte p : Parte.values()) {
				boolean on = p.acceso(), written = p.scritto(TrapaniConfig.get().weapons);
				c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.forze.stato." + (on ? "acceso" : written && TrapaniConfig.get().weapons.enabled ? "scuola" : "spento"), Component.translatable(p.key())).withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY), false);
			}
			return 1;
		}).then(Commands.literal("livello").then(Commands.argument("quale", StringArgument.word()).suggests(TrapaniCommands.suggerisce((c, b) -> {
			for (Parte.Livello l : Parte.Livello.values()) {
				b.suggest(l.name().toLowerCase(java.util.Locale.ROOT));
			}
			return b.buildFuture();
		})).executes(c -> {
			Parte.Livello l = java.util.Arrays.stream(Parte.Livello.values()).filter(x -> x.name().equalsIgnoreCase(StringArgument.getString(c, "quale"))).findFirst().orElse(null);
			if (l == null) {
				c.getSource().sendFailure(Component.translatable("trapani_mafia.forze.stato.nessuno", StringArgument.getString(c, "quale")));
				return 0;
			}
			l.scrivi(TrapaniConfig.get().weapons);
			TrapaniConfig.salva();
			Interruttori.cambia(c.getSource().getServer());
			c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.armi.livello.ora", Component.translatable(l.key())), true);
			return 1;
		}))).then(Commands.literal("documento").then(Commands.argument("quale", StringArgument.word()).suggests(TrapaniCommands.suggerisce((c, b) -> {
			for (Documento d : Documento.values()) {
				b.suggest(d.id());
			}
			return b.buildFuture();
		})).executes(c -> {
			ServerPlayer p = c.getSource().getPlayerOrException();
			for (Documento d : Documento.values()) {
				if (d.id().equals(StringArgument.getString(c, "quale"))) {
					Carte.salva(p, Carte.di(p).rilascia(d, Carte.giorno(p)));
					c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.armi.documento.dato", Component.translatable(d.key())), true);
					return 1;
				}
			}
			return 0;
		}))).then(Commands.literal("suono").then(Commands.argument("cento", IntegerArgument.integer(0, 100)).executes(c -> {
			TrapaniConfig.get().weapons.soundPercent = IntegerArgument.getInteger(c, "cento");
			TrapaniConfig.salva();
			c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.armi.suono", TrapaniConfig.get().weapons.soundPercent), true);
			return 1;
		}))).then(Commands.argument("parte", StringArgument.word()).suggests(TrapaniCommands.suggerisce((c, b) -> {
			for (Parte p : Parte.values()) {
				if (p.daComando(true)) {
					b.suggest(p.id());
				}
			}
			return b.buildFuture();
		})).then(Commands.argument("acceso", BooleanArgument.bool()).executes(c -> {
			String id = StringArgument.getString(c, "parte");
			boolean on = BooleanArgument.getBool(c, "acceso");
			Parte p = Parte.di(id);
			if (p == null) {
				c.getSource().sendFailure(Component.translatable("trapani_mafia.forze.stato.nessuno", id));
				return 0;
			}
			if (!p.daComando(on)) {
				c.getSource().sendFailure(Component.translatable("trapani_mafia.armi.persone.a_mano"));
				return 0;
			}
			p.scrivi(TrapaniConfig.get().weapons, on);
			TrapaniConfig.salva();
			Interruttori.cambia(c.getSource().getServer());
			c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.forze.stato." + (on ? "acceso" : "spento"), Component.translatable(p.key())), true);
			return 1;
		})))));
	}
}
