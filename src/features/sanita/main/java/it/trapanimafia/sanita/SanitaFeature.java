package it.trapanimafia.sanita;

import com.mojang.brigadier.arguments.StringArgumentType;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Hospitals, the 118 and the rescues from the air (phase 27): the health service as who lives there meets it. The last of the features. */
public final class SanitaFeature implements ModInitializer {
	@Override
	public void onInitialize() {
		SanitaSuoni.register();
		SaluteServer.register();
		Telefonata.register();
		SanitaOggetti.register();
		PaginaSalute.register();
		OpzioniOspedale.register();
		Farmacia.register();
		Cartelli.register();
		OpzioniStrada.register();
		Ricoveri.register();
		Cibo.register();
		Cronaca.register();
		it.trapanimafia.events.Calore.colpo = p -> SaluteServer.ammala(p, "colpo_di_calore");
		it.trapanimafia.vehicles.Incidenti.ferito = Emergenze::ferito;
		// two days in the ward, with the flowers on the chair
		it.trapanimafia.events.Nascite.nato = (server, mother, child) -> Ricoveri.entra(server, mother.id(), "travaglio", Presidio.TRAPANI, null);
		SetUps.register(Spiaggia::cassette);
		SetUps.register(Controlli::cartelli);
		it.trapanimafia.provincia.AlMare.fermo = Controlli::chiuso;
		it.trapanimafia.vehicles.Soste.register(Parcheggio::oggi);
		// whoever works in a hospital is spoken to about the hospital: the visit for a fee is that of the surgeries of the town
		it.trapanimafia.events.Ambulatorio.altrove = id -> Turni.ruolo(id) != null || Custodi.chiave(id) != null;
		it.trapanimafia.vehicles.VehicleEntity.accompagna = Soccorsi::accompagna;
		it.trapanimafia.vehicles.Precedenza.senzaSirene = p -> SaluteServer.di(p).vuole(Tutela.SENZA_SIRENE);
		it.trapanimafia.vehicles.Precedenza.ostacola = SanitaFeature::ostacola;
		// the cabins of the posts, all over the province; and the ambulance that waits by each
		SetUps.register((long day) -> Postazione.tutte().stream().map(p -> new SetUps.SetUp("118/cabina/" + p.id(), p.x(), p.z(), 0, 24, () -> Cabina118.blocchi(p.x(), p.z(), p.way()))).toList());
		SetUps.register((long day) -> Ingressi.tutti());
		SetUps.register(Piste::tutte);
		Cure.register();
		Carriere.register();
		SalaOperatoria.register();
		OpzioniVoce.register();
		Referti.register();
		SetUps.register(InPiazza::pezzi);
		it.trapanimafia.vehicles.Soste.register(InPiazza::mezzi);
		OpzioniCura.register();
		Poltrone.register();
		SetUps.register(VentoAmico::sede);
		SetUps.register(Serd::sede);
		SetUps.register(Donatori::banco);
		it.trapanimafia.vehicles.Soste.register(VentoAmico::parcheggio);
		it.trapanimafia.vehicles.Soste.register(Donatori::parcheggio);
		it.trapanimafia.vehicles.Soste.register(day -> Postazione.tutte().stream().filter(p -> !TurnoMezzo.fuori(p.sosta()[0], p.sosta()[1])).map(p -> new it.trapanimafia.vehicles.Soste.Sosta(it.trapanimafia.vehicles.VehicleType.AMBULANZA, p.asp() ? 3 : p.medici().contains(true) ? 1 : 0, p.sosta()[0], p.sosta()[1],
				(float) p.sosta()[2], false, "", 0, 24)).toList());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL) {
				Soccorsi.tick(level);
				Accoglienza.tick(level);
				Uscite.tick(level);
				Atterraggi.tick(level);
				Cibo.tick(level);
				Donatori.sedute(level);
				TurnoCorsia.tick(level);
				TurnoVolo.tick(level);
				TurnoVolo.ripartono();
				if (level.getGameTime() % 10 == 5) {
					GuardiaMedica.visite(level);
					Passaggio.tick(level);
					VentoAmico.tick(level);
					TurnoMezzo.tick(level);
					SalaOperatoria.tick(level);
				}
				if (level.getGameTime() % 40 == 31) {
					territorio(level);
				}
				if (level.getGameTime() % 20 == 3) {
					Emergenze.tick(level);
				}
				if (level.getGameTime() % Spiaggia.OGNI == 21) {
					Spiaggia.tick(level);
					Ricoveri.tick(level);
					Controlli.tick(level);
					Cronaca.vigilia(level);
				}
				if (level.getGameTime() % 40 == 17) {
					Turni.tick(level);
				}
				if (level.getGameTime() % 20 == 9) {
					SaluteServer.secondo(level);
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Soccorsi.clear();
			SaluteServer.clear();
			Telefonata.clear();
			Accoglienza.clear();
			Turni.clear();
			PaginaSalute.clear();
			Emergenze.clear();
			Uscite.clear();
			Atterraggi.clear();
			Cibo.clear();
			Controlli.clear();
			Custodi.clear();
			GuardiaMedica.clear();
			Donatori.clear();
			Poltrone.clear();
			Passaggio.clear();
			VentoAmico.clear();
			TurnoCorsia.clear();
			TurnoMezzo.clear();
			SalaOperatoria.clear();
			TurnoVolo.clear();
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			var city = TrapaniWorld.level(server);
			if (city != null) {
				Motorino.tutti(city);
			}
		});
		TrapaniEvents.CITY_ENTERED.register((player, first) -> numero(player));
		ServerPlayerEvents.JOIN.register(p -> {
			if (p.level().dimension() == TrapaniWorld.LEVEL) {
				numero(p);
			}
		});
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("salute").requires(TrapaniCommands.ADMIN).then(Commands.argument("condizione", StringArgumentType.word()).suggests((c, b) -> {
			Condizione.tutte().stream().filter(Condizione::tutti).forEach(o -> b.suggest(o.id()));
			b.suggest("niente");
			return b.buildFuture();
		}).executes(c -> {
			ServerPlayer p = c.getSource().getPlayerOrException();
			String what = StringArgumentType.getString(c, "condizione");
			if (what.equals("niente")) {
				SaluteServer.metti(p, SaluteServer.di(p).guarita());
				SaluteServer.dici(p);
			} else {
				SaluteServer.ammala(p, what);
			}
			c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.sanita.prova", what), false);
			return 1;
		}))).then(Commands.literal("elisoccorso").requires(TrapaniCommands.ADMIN).executes(c -> { // brings the helicopter to the nearest pad
			ServerPlayer p = c.getSource().getPlayerOrException();
			Piazzola pad = Piazzola.vicina(p.getX(), p.getZ(), 1);
			if (pad == null) {
				c.getSource().sendFailure(Component.translatable("trapani_mafia.volo.nessuna"));
				return 0;
			}
			Atterraggi.chiama(pad, p.level().getGameTime() + 20);
			c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.volo.prova", pad.nome()), false);
			return 1;
		})));
	}

	/** Every two seconds: the care near home. */
	private static void territorio(net.minecraft.server.level.ServerLevel city) {
		long clock = city.getServer().overworld().getOverworldClockTime(), day = it.trapanimafia.core.CityCalendar.day(clock);
		double hour = it.trapanimafia.core.CityCalendar.hour(clock);
		Cure.tick(city);
		GuardiaMedica.tick(city, day, hour);
		Donatori.tick(city, day, hour);
		VentoAmico.presenza(city, hour);
		if (!Telefonata.scuola()) {
			Serd.presenza(city, day, hour);
		}
		InPiazza.tick(city, day, hour);
		InLutto.tick(city, day, hour);
		Referti.agente(city, hour);
		for (Presidio p : Presidio.tutti()) {
			java.util.List<ServerPlayer> near = city.players().stream().filter(q -> Math.hypot(q.getX() - p.x(), q.getZ() - p.z()) < 170).toList();
			if (!near.isEmpty() && !Reparti.sale(p).isEmpty()) {
				Poltrone.tick(city, p, near, day, hour);
			}
		}
		Custodi.tick(city);
	}

	private static final it.trapanimafia.core.Oggi VISTO = new it.trapanimafia.core.Oggi("ambulanza_bloccata");

	/** Whoever has not let an ambulance pass is not fined: somebody has seen them, and says so (phase 27 [OS-19]). */
	private static void ostacola(ServerPlayer p, it.trapanimafia.vehicles.VehicleEntity v) {
		long day = it.trapanimafia.core.CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
		if (!v.kind().sanitario() || VISTO.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
			return;
		}
		VISTO.put(p.getUUID(), day);
		it.trapanimafia.factions.FactionsFeature.setProfile(p, it.trapanimafia.factions.FactionsFeature.profile(p).withReputation(it.trapanimafia.factions.Profile.CITY, -1));
		PhoneService.notify(p, Component.translatable("trapani_mafia.sanita.vicino"), "vicino", Component.translatable("trapani_mafia.sanita.bloccata"));
	}

	/** The number in the telephone, beside the 112. */
	private static void numero(ServerPlayer p) {
		PhoneService.addContact(p, Telefonata.NUMERO, "118 · Emergenza sanitaria", "trapani_mafia.numeri.118");
	}

	/** How high somebody stands at a door. */
	static double soglia(int x, int z) {
		return CityTerrain.standY(x + 0.5, z + 0.5);
	}
}
