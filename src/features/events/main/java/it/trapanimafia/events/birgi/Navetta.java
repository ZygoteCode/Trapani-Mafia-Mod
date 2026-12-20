package it.trapanimafia.events.birgi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.vehicles.Autoscuola;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.cielo.Voli;
import it.trapanimafia.world.signals.Linee;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The bus terminal as the door of the airport (phase 19 [UL-31]). Before each departure the chime and the announcement of the shuttle to Birgi; after each
 * landing the taxis at the rank (vehicles, Soste); at the desk of the car hire «Autonoleggio Scirocco» (invented) a clerk of the town rents a car for the day
 * to who has the car licence: it waits on the square, and when its day is over the firm takes it back.
 */
public final class Navetta implements DialogueOptions.Provider {
	public static final SoundEvent ANNUNCIO = TrapaniSounds.register("annuncio_navetta");
	public static final String HIRE = "Autonoleggio Scirocco";
	/** Where the clerk of the hire stands, by the shelters of the terminal, and where the hired car waits. */
	static final int DESK_X = 1243, DESK_Z = 425;
	static final double CAR_X = 1228.5, CAR_Z = 439.5;

	/** A car on hire: which, until which day. */
	record Noleggio(UUID car, long until) {
		static final Codec<Noleggio> CODEC = RecordCodecBuilder.create(i -> i.group(
				net.minecraft.core.UUIDUtil.CODEC.fieldOf("car").forGetter(Noleggio::car),
				Codec.LONG.fieldOf("until").forGetter(Noleggio::until)
		).apply(i, Noleggio::new));
	}

	static final AttachmentType<Noleggio> NOLEGGIO = AttachmentRegistry.create(TrapaniIds.id("noleggio_auto"), b -> b.persistent(Noleggio.CODEC).copyOnDeath());

	private static final Set<String> ANNOUNCED = new HashSet<>();
	private static long announcedDay = -1;
	private static UUID clerk;
	private static Object clerkOf;

	private Navetta() {
	}

	public static void register() {
		DialogueOptions.register(new Navetta());
		Programme.register(Navetta::duty);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 17) {
				tick(server);
			}
		});
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (day != announcedDay) {
			announcedDay = day;
			ANNOUNCED.clear();
		}
		// the shuttle of each departure: the chime and the words, for who is about the terminal
		for (double departure : Voli.departures(day)) {
			double leaves = Birgi.leavesTerminal(departure);
			String key = day + ":" + departure;
			if (hour >= leaves - 0.25 && hour < leaves && ANNOUNCED.add(key)) {
				BlockPos at = new BlockPos(Linee.TERMINAL_X, CityTerrain.standY(Linee.TERMINAL_X, Linee.TERMINAL_Z) + 3, Linee.TERMINAL_Z);
				city.playSound(null, at, ANNUNCIO, SoundSource.AMBIENT, 2f, 1f);
				int h = (int) Math.floor(leaves), m = (int) Math.round((leaves - h) * 60) % 60;
				for (ServerPlayer p : city.players()) {
					if (Math.hypot(p.getX() - Linee.TERMINAL_X, p.getZ() - Linee.TERMINAL_Z) < 48) {
						p.sendSystemMessage(Component.translatable("trapani_mafia.navetta.annuncio", String.format(java.util.Locale.ROOT, "%d:%02d", h, m)).withStyle(ChatFormatting.AQUA));
					}
				}
			}
		}
		// the cars whose day is over go back to the firm
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			Noleggio n = p.getAttached(NOLEGGIO);
			if (n != null && day > n.until()) {
				p.removeAttached(NOLEGGIO);
				VehiclesFeature.RECALLED.add(n.car());
				PhoneService.notify(p, Component.literal(HIRE), "comune", Component.translatable("trapani_mafia.navetta.riconsegnata"));
			}
		}
	}

	// ------------------------------------------------------------------ the desk of the hire

	static synchronized UUID clerk() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		if (clerkOf != census) {
			clerkOf = census;
			clerk = census.residents().stream().filter(r -> r.alive && r.faction.isEmpty() && r.identity().age() >= 22 && r.identity().age() <= 55
					&& r.profession() == Profession.IMPIEGATO).min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0xB1261L))).map(Resident::id)
					.orElse(null);
		}
		return clerk;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		return r.id().equals(clerk()) && hour >= 8 && hour < 21 ? new Programme.Duty(Activity.WORK, DESK_X, DESK_Z) : null;
	}

	private static Spoken say(String key, Object... args) {
		return new Spoken(ModLang.text(ModLang.SICILIAN, key, args), ModLang.text(ModLang.ITALIAN, key, args), ModLang.text(ModLang.ENGLISH, key, args), "comune");
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.id().equals(clerk()) && r.activity == Activity.WORK && npc.distanceTo(p) <= 8 && p.getAttached(NOLEGGIO) == null) {
			boolean summer = DailyEvents.summer(CityCalendar.day(p.level().getOverworldClockTime()));
			out.add(new DialogueOptions.Option("noleggio_auto", Component.translatable("trapani_mafia.navetta.opzione", Money.format(Birgi.rental(summer))), 10));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("noleggio_auto") || !r.id().equals(clerk()) || !(p.level() instanceof ServerLevel city)) {
			return null;
		}
		if (!Autoscuola.licensed(p, VehicleType.UTILITARIA)) {
			return DialogueOptions.Reply.of(say("trapani_mafia.navetta.dice.patente"));
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		long price = Birgi.rental(DailyEvents.summer(day));
		VehicleEntity car = VehiclesFeature.type(VehicleType.UTILITARIA).create(city, EntitySpawnReason.EVENT);
		if (car == null) {
			return null;
		}
		if (!EconomyService.pay(p, price, "trapani_mafia.ledger.noleggio_auto", HIRE)) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
			return null;
		}
		car.snapTo(CAR_X, CityTerrain.surfaceY(city, CAR_X, CAR_Z), CAR_Z, 90f, 0f);
		car.setYBodyRot(90f);
		car.setYHeadRot(90f);
		car.setColor((int) Math.floorMod(CityHash.mix(day ^ p.getUUID().getLeastSignificantBits()), (long) VehicleType.COLORS));
		car.setOwner(p.getUUID());
		if (!city.addFreshEntity(car)) {
			return null;
		}
		p.setAttached(NOLEGGIO, new Noleggio(car.getUUID(), day));
		return DialogueOptions.Reply.of(say("trapani_mafia.navetta.dice.noleggiata", Money.format(price)));
	}
}
