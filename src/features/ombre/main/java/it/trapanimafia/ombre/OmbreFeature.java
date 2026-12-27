package it.trapanimafia.ombre;

import com.mojang.brigadier.arguments.StringArgumentType;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * Addictions, as a grown-up film tells them and not as a handbook explains them (phase 30): things that do not exist, no market, no instructions, all the weight on what follows and on the way out. It comes after everything else, because it
 * stands on everything else; how much of it there is, is said in one place ({@link Regole}).
 */
public final class OmbreFeature implements ModInitializer {
	private static final String T = "trapani_mafia.ombre.";
	/** Bruma; a van that has been parked for the morning. */
	public static final EntityType<CaneUnitaEntity> CANE = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("cane_unita"),
			EntityType.Builder.<CaneUnitaEntity>of(CaneUnitaEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().sized(0.7f, 1.1f).clientTrackingRange(10).updateInterval(2).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("cane_unita"))));
	public static final EntityType<MezzoFermoEntity> MEZZO = Registry.register(BuiltInRegistries.ENTITY_TYPE, TrapaniIds.id("mezzo_fermo"),
			EntityType.Builder.<MezzoFermoEntity>of(MezzoFermoEntity::new, MobCategory.MISC).noLootTable().noSave().noSummon().fireImmune().sized(2.2f, 2.6f).clientTrackingRange(10).updateInterval(20).build(ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id("mezzo_fermo"))));

	@Override
	public void onInitialize() {
		Messaggi.register();
		OmbreSuoni.register();
		Ombre.register();
		Taccuino.register();
		Compagnia.register();
		Domani.register();
		Mastro.register();
		Casa.register();
		Ritrovati.register();
		Aiuto.register();
		Malore.register();
		Centralino.register();
		Cinofili.register();
		Controlli.register();
		Prefettura.register();
		Percorsi.register();
		Cerchio.register();
		Maestrale.register();
		Reinserimento.register();
		Familiari.register();
		Storia.register();
		Camper.register();
		Laboratorio.register();
		Campagna.register();
		Passo.register();
		SeraCorso.register();
		TurnoServizio.register();
		Dicerie.register();
		Confidenze.register();
		Silenzio.register();
		Ponte.register();
		Ragazzi.register();
		Merce.register();
		Tempo.register();
		Venti.register();
		Banchina.register();
		Traffico.register();
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			Ombre.livello(handler.player);
			Ombre.avvisa(handler.player);
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && ResidentsFeature.census() != null) {
				Cinofili.tick(level);
				Camper.musica(level);
			}
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 7) {
				boolean five = level.getGameTime() % 100 == 7;
				for (ServerPlayer p : level.players()) {
					Ombre.tick(p, Percorsi.seguito(p));
					Malore.tick(p);
					if (ResidentsFeature.census() == null) {
						continue;
					}
					Compagnia.tick(p, level);
					Casa.gente(level, p);
					Maestrale.tick(p, level);
					Storia.gente(level, p);
					Passo.tick(p, level);
					Venti.gente(level, p);
					if (five) {
						Domani.tick(p);
						Casa.tick(p);
						Prefettura.tick(p);
						Percorsi.tick(p);
						Reinserimento.tick(p);
						Storia.tick(p);
						Confidenze.tick(p, Ombre.giorno(p), Taccuino.ora(p));
						Ponte.tick(p, Ombre.giorno(p), Taccuino.ora(p));
						Ragazzi.tick(p, Ombre.giorno(p), Taccuino.ora(p));
						Tempo.tick(p, Ombre.giorno(p));
						Venti.tick(p);
					}
				}
				Ritrovati.tick(level);
				if (ResidentsFeature.census() != null) {
					long clock = level.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
					Prefettura.gente(level, day, CityCalendar.hour(clock));
					Banchina.gente(level, day, CityCalendar.hour(clock));
					Cerchio.gente(level, day, CityCalendar.hour(clock));
					Maestrale.gente(level, day, CityCalendar.hour(clock));
					Camper.gente(level, day, CityCalendar.hour(clock));
					Laboratorio.gente(level, day, CityCalendar.hour(clock));
					Passo.gente(level, day, CityCalendar.hour(clock));
					SeraCorso.gente(level, day, CityCalendar.hour(clock));
					TurnoServizio.tick(level, day, CityCalendar.hour(clock));
					Silenzio.gente(level, day, CityCalendar.hour(clock));
				}
				if (five) {
					Traffico.tick(level.getServer());
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Ombre.clear();
			Compagnia.clear();
			Casa.clear();
			Ritrovati.clear();
			Malore.clear();
			Centralino.clear();
			Cinofili.clear();
			Controlli.clear();
			Banchina.clear();
			Traffico.clear();
			Percorsi.clear();
			Cerchio.clear();
			Maestrale.clear();
			Storia.clear();
			Camper.clear();
			Laboratorio.clear();
			Passo.clear();
			SeraCorso.clear();
			TurnoServizio.clear();
			Dicerie.clear();
			Confidenze.clear();
			Silenzio.clear();
			Tempo.clear();
			Venti.clear();
		});
		comandi();
	}

	private static void comandi() {
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("ombre").requires(TrapaniCommands.ADMIN).executes(c -> dice(c.getSource())).then(Commands.literal("prova").then(Commands.literal("serata").executes(c -> {
			boolean any = Compagnia.prova(c.getSource().getPlayerOrException());
			if (!any) {
				c.getSource().sendFailure(Component.translatable(T + "prova.nessuno"));
			}
			return any ? 1 : 0;
		}))).then(Commands.literal("livello")
				.then(Commands.argument("quale", StringArgumentType.word()).suggests((c, b) -> {
					for (Livello l : Livello.values()) {
						b.suggest(l.id());
					}
					return b.buildFuture();
				}).executes(c -> cambia(c.getSource(), StringArgumentType.getString(c, "quale"), false)).then(Commands.literal("ho_letto_e_sono_maggiorenne").executes(c -> cambia(c.getSource(), StringArgumentType.getString(c, "quale"), true)))))));
	}

	/** What there is now; and when it is less than what is written, why. */
	private static int dice(CommandSourceStack source) {
		Livello now = Livello.qui(), written = Livello.di(TrapaniConfig.get().shadows.level);
		source.sendSuccess(() -> Component.translatable(T + "ora", Component.translatable(now.key())).withStyle(ChatFormatting.AQUA), false);
		if (now != written) {
			source.sendSuccess(() -> Component.translatable(T + "perche." + (TrapaniConfig.get().gameplay.schoolMode ? "scuola" : Modulo.presente() ? "avviso" : "modulo")).withStyle(ChatFormatting.GRAY), false);
		}
		return 1;
	}

	private static int cambia(CommandSourceStack source, String which, boolean read) {
		Livello l = java.util.Arrays.stream(Livello.values()).filter(x -> x.id().equals(which)).findFirst().orElse(null);
		if (l == null) {
			source.sendFailure(Component.translatable("trapani_mafia.forze.stato.nessuno", which));
			return 0;
		}
		if (l.chiede() && !read) { // the notice first, with whom one can call
			for (String one : new String[] {"avviso.titolo", "avviso.testo", "avviso.numeri"}) {
				source.sendSuccess(() -> Component.translatable(T + one).withStyle(one.endsWith("titolo") ? ChatFormatting.GOLD : ChatFormatting.GRAY), false);
			}
			source.sendSuccess(() -> Component.translatable(T + "avviso.comando", which).withStyle(ChatFormatting.YELLOW), false);
			return 0;
		}
		l.scrivi(TrapaniConfig.get().shadows, read);
		TrapaniConfig.salva();
		Ombre.livello(source.getServer());
		return dice(source);
	}
}
