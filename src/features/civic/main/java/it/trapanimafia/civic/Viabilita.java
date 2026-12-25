package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.vehicles.ProfiloTraffico;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The streets of the town as the Comune runs them (phase 19 [UL-13, UL-14]): who drives against an ordinance hears it on entering the street; under the
 * eyes of a vigile, a policeman or a carabiniere the first time is a warning, then the fine, once a day; the «Viabilità» app of the phone gathers what the
 * town knows about the place and the moment (ViabilitaStato).
 */
final class Viabilita {
	static final double SEEN = 16;

	private static final Map<UUID, String> NOTICED = new HashMap<>();
	private static final Map<UUID, Long> FINED = new HashMap<>();
	private static final Set<String> WARNED = new HashSet<>();

	private Viabilita() {
	}

	static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % 40 == 23) {
				tick(level);
			}
		});
	}

	private static it.trapanimafia.world.city.CityData data() {
		CityRepository.Loaded city = CityRepository.get();
		return city == null ? null : city.data();
	}

	private static final Map<UUID, Long> CONTROMANO = new HashMap<>();

	/** Who drives against the way a street has now: told, once in a while; the others blow their horns. */
	private static void contromano(ServerLevel city, ServerPlayer p, VehicleEntity v, CityLocator.StreetHit hit) {
		if (hit == null || hit.name() == null || it.trapanimafia.world.signals.Sensi.nuovi.isEmpty() || v.passo() < 0.08) {
			return;
		}
		double yaw = Math.toRadians(v.getYRot());
		for (it.trapanimafia.world.signals.Sensi.Nuovo n : it.trapanimafia.world.signals.Sensi.nuovi) {
			if (n.via().equals(hit.name()) && -Math.sin(yaw) * n.hx() + Math.cos(yaw) * n.hz() < -0.6 && city.getGameTime() - CONTROMANO.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2) > 400) {
				CONTROMANO.put(p.getUUID(), city.getGameTime());
				p.sendOverlayMessage(Component.translatable("trapani_mafia.viabilita.contromano", n.via()).withStyle(ChatFormatting.RED));
			}
		}
	}

	private static boolean uniform(Resident r) {
		Profession p = r.profession();
		return p == Profession.POLIZIOTTO || p == Profession.CARABINIERE || p == Profession.VIGILE;
	}

	private static void tick(ServerLevel city) {
		CityRepository.Loaded data = CityRepository.get();
		if (data == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (ServerPlayer p : city.players()) {
			if (!(p.getVehicle() instanceof VehicleEntity v)) {
				NOTICED.remove(p.getUUID());
				continue;
			}
			CityLocator.StreetHit hit = CityLocator.nearestStreet(data, p.getX(), p.getZ(), 6);
			contromano(city, p, v, hit);
			Ordinanze.Ordinanza o = hit == null || hit.name() == null ? null : Ordinanze.against(hit.name(), v.kind().name(), day, hour);
			if (o == null) {
				NOTICED.remove(p.getUUID());
				continue;
			}
			String key = o.id() + "@" + day;
			if (!key.equals(NOTICED.put(p.getUUID(), key))) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.viabilita.vietato." + o.reason(), o.street()).withStyle(ChatFormatting.GOLD));
			}
			if (FINED.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
				continue;
			}
			boolean seen = !city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(SEEN), e -> {
				Resident r = e.residentId() == null ? null : ResidentsFeature.resident(e.residentId());
				return r != null && uniform(r);
			}).isEmpty();
			if (!seen) {
				continue;
			}
			FINED.put(p.getUUID(), day);
			if (WARNED.add(p.getUUID() + o.id())) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.viabilita.avviso", o.street()).withStyle(ChatFormatting.GOLD));
				continue;
			}
			long paid = Math.min(o.fine(), EconomyService.wallet(p).total());
			if (paid > 0) {
				EconomyService.pay(p, paid, "trapani_mafia.ledger.multa_ordinanza", "trapani_mafia.controparte.polizia_municipale");
			}
			p.sendSystemMessage(Component.translatable("trapani_mafia.viabilita.multa", o.street(), Money.format(o.fine())).withStyle(ChatFormatting.RED));
		}
	}

	/** The place and the moment of a player, as the parts of the town say them. */
	static ViabilitaStato.Situazione situazione(ServerPlayer p) {
		ServerLevel city = (ServerLevel) p.level();
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		CityRepository.Loaded data = CityRepository.get();
		String quarter = Rifiuti.quarter(p.getX(), p.getZ());
		boolean school = false;
		for (PlaceBook.Place s : PlaceBook.get().schools) {
			school |= Math.hypot(s.x() - p.getX(), s.z() - p.getZ()) < 80;
		}
		CityLocator.StreetHit hit = data == null ? null : CityLocator.nearestStreet(data, p.getX(), p.getZ(), 10);
		String street = hit == null || hit.name() == null || hit.name().isBlank() ? null : hit.name();
		Resident mother = Acqua.mother(p);
		String home = mother == null ? quarter : Rifiuti.quarter(mother.home().doorX(), mother.home().doorZ());
		String dark = GuastiLuci.blackout(day);
		return new ViabilitaStato.Situazione(ProfiloTraffico.factor(day, hour, quarter, school), Ordinanze.of(day), hour, street,
				street != null && Spazzamento.sweeping(street, quarter, day, hour), street != null && Spazzamento.day(street, day + 1), Spazzamento.hours(quarter),
				TurniIdrici.fase(day).name(), TurniIdrici.dayWithWater(home, day), TurniIdrici.dayWithWater(home, day + 1), Autobotte.where(day),
				RifiutiCalendario.fraction(home, day), dark == null ? null : "trapani_mafia.quartiere." + dark.toLowerCase(java.util.Locale.ROOT),
				dark == null ? null : new int[] {GuastiLuci.BLACKOUT_FROM, GuastiLuci.BLACKOUT_FROM + GuastiLuci.blackoutHours(day)}, Luci.out());
	}

	/** The lines of the app for a player: those of the place and the moment, the road works of the day after what stops one now. */
	static CivicFeature.ViabilitaRighe righe(ServerPlayer p) {
		java.util.List<CivicFeature.Riga> out = new java.util.ArrayList<>(ViabilitaStato.righe(situazione(p)).stream().map(r -> new CivicFeature.Riga(r.key(), r.args())).toList());
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		if (it.trapanimafia.core.DailyEvents.of(day) == it.trapanimafia.core.DailyEvents.Event.LAVORI) {
			out.add(Math.min(1, out.size()), new CivicFeature.Riga("trapani_mafia.viabilita.cantiere", java.util.List.of()));
		}
		// half a street taken by the road works, the traffic in turns (phase 19 [UL-19])
		for (it.trapanimafia.world.live.SensiAlternati.Sito s : it.trapanimafia.world.live.SensiAlternati.today(day)) {
			long left = s.last() - day;
			String why = "trapani_mafia.lavori." + s.lavoro().name().toLowerCase(java.util.Locale.ROOT);
			out.add(Math.min(1, out.size()), left == 0 ? new CivicFeature.Riga("trapani_mafia.viabilita.alternato_oggi", java.util.List.of(s.tratto().name(), why))
					: new CivicFeature.Riga("trapani_mafia.viabilita.alternato", java.util.List.of(s.tratto().name(), why, Long.toString(left + 1))));
		}
		// the speed cameras, where they are and that they are on: nobody hides them (phase 19 [NC3-125]); the streets made for one way
		if (Velocita.accesi(day) && data() != null) {
			out.add(new CivicFeature.Riga("trapani_mafia.viabilita.autovelox", java.util.List.of(String.join(", ", Velocita.postazioni(data()).stream().map(Velocita.Postazione::via).toList()))));
		}
		if (!it.trapanimafia.world.signals.Sensi.nuovi.isEmpty()) {
			out.add(new CivicFeature.Riga("trapani_mafia.viabilita.sensi_unici", java.util.List.of(String.join(", ", it.trapanimafia.world.signals.Sensi.nuovi.stream().map(it.trapanimafia.world.signals.Sensi.Nuovo::via).toList()))));
		}
		// the road crew at a pothole or a lamp (phase 19 [UL-43])
		if (SquadraStrade.street() != null) {
			out.add(Math.min(1, out.size()), new CivicFeature.Riga("trapani_mafia.viabilita.squadra", java.util.List.of(SquadraStrade.street())));
		}
		// the scaffolds of the fronts, that take the pavement on one side (phase 19 [UL-38])
		for (it.trapanimafia.civic.edilizia.CantiereEdile.Sito s : it.trapanimafia.civic.edilizia.Ponteggi.today(day)) {
			if (s.fase(day) != null && !s.name().isBlank()) {
				out.add(new CivicFeature.Riga("trapani_mafia.viabilita.ponteggio", java.util.List.of(s.name())));
			}
		}
		// the cars stopped after a crash, with the hazard lights (phase 19 [UL-24])
		for (String street : it.trapanimafia.vehicles.Incidenti.streets()) {
			out.add(0, new CivicFeature.Riga("trapani_mafia.viabilita.tamponamento", java.util.List.of(street)));
		}
		return new CivicFeature.ViabilitaRighe(java.util.List.copyOf(out));
	}
}
