package it.trapanimafia.forze;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;

import java.util.List;

/**
 * The armed forces as a town lives with them, the civil service, and the help of both to who needs it (phase 28): barracks heard from outside, ceremonies, families, work, floods and fires. There is no war in it, no enemy and nobody to
 * shoot at. The last of the features.
 */
public final class ForzeFeature implements ModInitializer {
	/** People who go at one step: the band that runs, a squad that marches. */
	public static final EntityType<Schiera> SCHIERA = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("schiera"),
			EntityType.Builder.<Schiera>of(Schiera::new, MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune().sized(0.6f, 1.9f).clientTrackingRange(8).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("schiera"))));

	/** A sheet folded into an aeroplane, in the air. */
	public static final EntityType<Aeroplanino> AEROPLANINO = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("aeroplanino"),
			EntityType.Builder.<Aeroplanino>of(Aeroplanino::new, MobCategory.MISC).noLootTable().sized(0.3f, 0.2f).clientTrackingRange(5).updateInterval(4).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("aeroplanino"))));

	/** The trailer one follows a model aeroplane from. */
	public static final EntityType<Stazione> STAZIONE = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("stazione"),
			EntityType.Builder.<Stazione>of(Stazione::new, MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune().sized(2.4f, 2.3f).clientTrackingRange(12).updateInterval(3).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("stazione"))));

	/** The jet of who is learning, and the grey boat. */
	public static final EntityType<CacciaEntity> CACCIA = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("caccia_scuola"),
			EntityType.Builder.<CacciaEntity>of(CacciaEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune().sized(3f, 1.6f).clientTrackingRange(32).updateInterval(2).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("caccia_scuola"))));
	public static final EntityType<BattelloEntity> BATTELLO = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("battello"),
			EntityType.Builder.<BattelloEntity>of(BattelloEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().sized(1.9f, 0.5f).eyeHeight(0.8f).clientTrackingRange(12).updateInterval(2).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("battello"))));

	/** The two papers of who has done a course. */
	public static final Item BREVETTO_VOLO = TrapaniItems.register("brevetto_volo", Item::new, new Item.Properties().stacksTo(1)), BREVETTO_MARE = TrapaniItems.register("brevetto_mare", Item::new, new Item.Properties().stacksTo(1));

	/** What one learns to aim with: given at a bench, taken back there. */
	public static final Item FUCILE_SCUOLA = TrapaniItems.register("fucile_addestramento", FucileScuola::new, new Item.Properties().stacksTo(1));

	/** The piece of painted wood of the pit, in the air and in the hand; the toy full of balls of paint (phase 29 [AR-38, AR-39]): given there, taken back there. */
	public static final EntityType<Simulacro> SIMULACRO = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("simulacro"),
			EntityType.Builder.<Simulacro>of(Simulacro::new, MobCategory.MISC).noLootTable().noSave().noSummon().sized(0.3f, 0.3f).clientTrackingRange(6).updateInterval(2).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("simulacro"))));
	public static final Item SIMULACRO_LEGNO = TrapaniItems.register("simulacro_addestramento", Simulacro.Legno::new, new Item.Properties().stacksTo(1)), MARCATORE = TrapaniItems.register("marcatore_addestramento", AllaVernice.Marcatore::new, new Item.Properties().stacksTo(1));

	@Override
	public void onInitialize() {
		for (String card : List.of("cartolina_repubblica", "cartolina_giuramento", "nastro_zefira")) {
			TrapaniItems.register(card, Item::new, new Item.Properties().stacksTo(16));
		}
		for (String paper : List.of("tessera_operatore", "attestato_servizio_civile", "attestato_protezione_civile")) {
			TrapaniItems.register(paper, Item::new, new Item.Properties().stacksTo(1));
		}
		TrapaniItems.register("aeroplanino_carta", Aeroplanino.Foglio::new, new Item.Properties().stacksTo(16));
		Divise.register();
		ForzeSuoni.register();
		Interruttori.register();
		it.trapanimafia.world.live.cielo.Voli.militari = VoliMilitari::voli;
		OpzioniCaserma.register();
		InCaserma.register();
		LiberaUscita.register();
		Indotto.register();
		Ricorrenze.register();
		Onorificenze.register();
		InPiazza.register();
		OpzioniPiazza.register();
		CasermeAperte.register();
		InCorso.register();
		Ferme.register();
		Giuramento.register();
		Partenze.register();
		Trasferimenti.register();
		Civili.register();
		ProtezioneCivile.register();
		StradeSicure.register();
		Pioggia.register();
		Sgombero.register();
		GiornataAria.register();
		VisitaNave.register();
		InMare.register();
		Patentini.register();
		InCampo.register();
		InColonna.register();
		LineaDiTiro.register();
		TiroMezzo.register();
		Protezioni.register();
		AllaVernice.register();
		AllaStazione.register();
		Esercitazione.register();
		Corsi.register();
		it.trapanimafia.world.live.SetUps.register((long day) -> Cancelli.cose(day));
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL) {
				long now = level.getGameTime();
				InPiazza.tick(level, now);
				FanfaraInCorsa.tick(level, now);
				InCorso.tick(level, now);
				Giuramento.tick(level, now);
				Partenze.tick(level, now);
				InColonna.tick(level, now);
				InCampo.tick(level, now);
				LineaDiTiro.tick(level, now);
				if (now % 2 == 0) {
					CasermeAperte.mosse(level, now);
				}
				if (now % 10 == 7) {
					Ingresso.tick(level);
					long clock = level.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
					double hour = CityCalendar.hour(clock);
					InCaserma.suoni(level, day, hour);
					if (level.getGameTime() % 20 == 17 && Sistema.ZONE.acceso()) {
						InCaserma.gente(level, day, hour);
						CasermeAperte.tick(level, day, hour);
						if (Sistema.CARRIERA.acceso()) {
							Ferme.gente(level, day, hour);
						}
					}
					if (level.getGameTime() % 20 == 7 && Sistema.SERVIZIO_CIVILE.acceso()) {
						Civili.gente(level, day, hour);
						ProtezioneCivile.gente(level, day, hour);
					}
					if (level.getGameTime() % 40 == 27 && Sistema.EMERGENZE.acceso()) {
						StradeSicure.tick(level, day, hour);
						Pioggia.tick(level, day, hour);
					}
					if (level.getGameTime() % 20 == 17) {
						Sgombero.tick(level, day, hour);
						GiornataAria.tick(level, day, hour);
						VisitaNave.tick(level, day, hour);
						InMare.tick(level, day, hour);
						Rimessa.tick(level, day, hour);
						InCampo.gente(level, day, hour);
						LineaDiTiro.gente(level, day, hour);
						AlLancio.gente(level, day, hour);
						AllaVernice.gente(level, day, hour);
						AllaStazione.tiene(level, day, hour);
						Esercitazione.gente(level, day, hour);
						Corsi.gente(level, day, hour);
						InBarca.tiene(level, day, hour);
					}
				}
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 63) {
				Ferme.giornata(server);
				Civili.giornata(server);
				ProtezioneCivile.giornata(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Ingresso.clear();
			Organico.clear();
			InCaserma.clear();
			LiberaUscita.clear();
			InPiazza.clear();
			FanfaraInCorsa.clear();
			CasermeAperte.clear();
			InCorso.clear();
			Giuramento.clear();
			Partenze.clear();
			Civili.clear();
			ProtezioneCivile.clear();
			StradeSicure.clear();
			Pioggia.clear();
			Sgombero.clear();
			GiornataAria.clear();
			Aeroplanino.clear();
			InMare.clear();
			Rimessa.clear();
			InColonna.clear();
			InCampo.clear();
			LineaDiTiro.clear();
			AlLancio.clear();
			AllaVernice.clear();
			AllaStazione.clear();
			Esercitazione.clear();
			InVolo.clear();
			InBarca.clear();
		});
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("forze").requires(TrapaniCommands.ADMIN).executes(c -> {
			for (Sistema s : Sistema.values()) {
				boolean on = s.acceso(), written = s.scritto(TrapaniConfig.get().forces);
				c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.forze.stato." + (on ? "acceso" : written ? "scuola" : "spento"), Component.translatable(s.key())).withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY), false);
			}
			return 1;
		}).then(Commands.argument("sistema", StringArgumentType.word()).suggests((c, b) -> {
			for (Sistema s : Sistema.values()) {
				b.suggest(s.id());
			}
			return b.suggest("scuola").buildFuture();
		}).then(Commands.argument("acceso", BoolArgumentType.bool()).executes(c -> {
			String id = StringArgumentType.getString(c, "sistema");
			boolean on = BoolArgumentType.getBool(c, "acceso");
			Sistema s = Sistema.di(id);
			if (s == null && !id.equals("scuola")) {
				c.getSource().sendFailure(Component.translatable("trapani_mafia.forze.stato.nessuno", id));
				return 0;
			}
			if (s == null) {
				TrapaniConfig.get().forces.schoolMode = on;
			} else {
				s.scrivi(TrapaniConfig.get().forces, on);
			}
			TrapaniConfig.salva();
			Interruttori.cambia(c.getSource().getServer());
			c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.forze.stato." + (on ? "acceso" : "spento"), Component.translatable(s == null ? "trapani_mafia.forze.sistema.scuola" : s.key())), true);
			return 1;
		})))));
	}
}
