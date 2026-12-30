package it.trapanimafia.quotidiano.motori;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.vehicles.Carburante;
import it.trapanimafia.vehicles.Distributori;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.ATerra;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who works at a filling station (phase 32 [NC3-123]): somebody of the census, always the same, from six in the morning to ten at night. When a player stops by a pump they come to the window: «U pienu?». Then one sees all of it: the cap,
 * the nozzle, the litres that run while the windscreen is cleaned, the cap again, the change. On Saturday morning there are others before. Server thread.
 */
final class Benzinaio {
	/** What they are at. */
	enum Fase {
		/** By the pump, with nothing to do. */
		A_POSTO,
		/** To the window, to ask; and there, waiting for an answer. */
		VIENE, CHIEDE,
		TAPPO, EROGATORE, INFILA,
		/** While it runs: to the windscreen, the windscreen, and back to the nozzle. */
		VETRO, LAVA, TORNA, ASPETTA,
		RIPONE, CHIUDE,
		/** To the window, to be paid; and home. */
		CONTO, SALUTA, TORNA_A_POSTO
	}

	private static final double PASSO = 0.135, VICINO = 44, FINESTRINO = 4.6;
	private static final int FERMO = 26, PAZIENZA = 360, NON_ADESSO = 1_400;
	private static final Map<Long, Benzinaio> TUTTI = new HashMap<>();
	/** For how long each has been standing by a pump in their seat; until when they are not to be asked again. */
	private static final Map<UUID, Integer> FERMI = new HashMap<>();
	private static final Map<UUID, Long> LASCIATI = new HashMap<>();
	private static Object di;
	private static List<Poi> stazioni = List.of();

	final Poi poi;
	final String chiave;
	private List<BlockPos> pompe = List.of();
	private int[] casa;
	private UUID suo;
	private boolean cercato;
	private CittadinoEntity e;
	private Fase fase = Fase.A_POSTO;
	private UUID cliente;
	private VehicleEntity mezzo;
	private BlockPos pompa;
	private Giro giro;
	private Traccia strada;
	private double fatto, x, z, qui = -1;
	private float verso;
	private int attesa;
	private long inizio;
	/** Somebody who is not a player, and how much runs for them. */
	private Cliente altro;
	private Rifornimento loro;
	private int serviti;
	private long giorno;

	private Benzinaio(Poi poi) {
		this.poi = poi;
		chiave = "pompa/" + poi.osmRef();
	}

	static void clear() {
		TUTTI.clear();
		Totem.clear();
		FERMI.clear();
		LASCIATI.clear();
		di = null;
		stazioni = List.of();
	}

	CittadinoEntity corpo() {
		return e;
	}

	boolean occupato() {
		return fase != Fase.A_POSTO && fase != Fase.TORNA_A_POSTO && fase != Fase.VIENE && fase != Fase.CHIEDE;
	}

	List<BlockPos> pompe() {
		return pompe;
	}

	/** The stations of a map. */
	private static synchronized List<Poi> stazioni(CityRepository.Loaded l) {
		if (di != l.data()) {
			di = l.data();
			stazioni = l.data().pois().stream().filter(p -> p.kind() == PoiKind.FUEL).toList();
		}
		return stazioni;
	}

	/** Who works at the station a player is at, if somebody is there now; else null. */
	static Benzinaio presso(ServerPlayer p) {
		return TUTTI.values().stream().filter(b -> b.e != null && Math.hypot(b.poi.blockX() - p.getX(), b.poi.blockZ() - p.getZ()) < 24).min(Comparator.comparingDouble(b -> Math.hypot(b.poi.blockX() - p.getX(), b.poi.blockZ() - p.getZ()))).orElse(null);
	}

	/** The station somebody is at work at, or null. */
	static Benzinaio di(CittadinoEntity who) {
		return TUTTI.values().stream().filter(b -> b.e == who).findFirst().orElse(null);
	}

	/** The vehicle of a player that has to be filled: the one they sit in, or else the nearest of theirs. */
	static VehicleEntity mezzo(ServerPlayer p) {
		if (p.getVehicle() instanceof VehicleEntity v && p.getUUID().equals(v.owner())) {
			return v;
		}
		return p.level().getEntitiesOfClass(VehicleEntity.class, p.getBoundingBox().inflate(7), v -> p.getUUID().equals(v.owner()) && Carburante.counts(v.kind())).stream().min(Comparator.comparingDouble(v -> v.distanceToSqr(p))).orElse(null);
	}

	// ------------------------------------------------------------------ every second

	static void secondo(ServerLevel city, long day, double hour) {
		if (!AllaPompa.attiva()) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			CityRepository.Loaded l = CityRepository.ready(p.getBlockX(), p.getBlockZ());
			if (l == null) {
				continue;
			}
			for (Poi poi : stazioni(l)) {
				if (Math.hypot(poi.blockX() - p.getX(), poi.blockZ() - p.getZ()) < VICINO) {
					TUTTI.computeIfAbsent(poi.osmRef(), k -> new Benzinaio(poi));
				}
			}
		}
		for (Benzinaio b : List.copyOf(TUTTI.values())) {
			b.tieni(city, day, hour);
		}
	}

	private void tieni(ServerLevel city, long day, double hour) {
		giorno = day;
		boolean near = city.players().stream().anyMatch(p -> Math.hypot(poi.blockX() - p.getX(), poi.blockZ() - p.getZ()) < VICINO + 14);
		if (!near) {
			if (altro != null) {
				altro.via();
				altro = null;
			}
			if (e != null) {
				e.sciolto();
			}
			TUTTI.remove(poi.osmRef());
			return;
		}
		pompe = Distributori.pompe(city, poi);
		Totem.tieni(city, poi.osmRef(), pompe, day);
		if (pompe.isEmpty() || !AllaPompa.aperto(hour) && !occupato() || InTurno.alPosto(poi.osmRef())) {
			if (e != null) {
				e.sciolto();
				Custodi.lascia(chiave);
				e = null;
			}
			fase = Fase.A_POSTO;
			return;
		}
		if (casa == null) {
			casa = posto(city, pompe.getFirst());
			if (casa == null) {
				return;
			}
			x = casa[0] + 0.5;
			z = casa[1] + 0.5;
		}
		if (!cercato) {
			cercato = true;
			suo = ResidentsFeature.census().residents().stream().filter(r -> r.alive && r.work() != null && r.work().poiRef() == poi.osmRef() && r.identity().age() < 75)
					.min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits()))).map(Resident::id).orElse(null);
		}
		int y = CityTerrain.standY(casa[0], casa[1]);
		Accessorio hand = switch (fase) {
			case INFILA, RIPONE -> Accessorio.EROGATORE_CARBURANTE;
			case VETRO, LAVA, TORNA -> Accessorio.TERGIVETRO;
			default -> null;
		};
		Gesto habit = fase == Fase.A_POSTO ? Gesto.MANI_DIETRO : fase == Fase.LAVA ? Gesto.PULISCE_VETRO : null;
		Resident r = suo == null ? null : ResidentsFeature.resident(suo);
		CittadinoEntity now = r != null ? Custodi.tieni(city, chiave, r, casa[0], y, casa[1], casa[2], Abito.BENZINAIO, null, hand, habit)
				: Custodi.tiene(city, chiave, 4_000, b -> Custodi.ADULTI.test(b) && b.identity().age() >= 28, casa[0], y, casa[1], casa[2], Abito.BENZINAIO, null, hand, habit);
		if (now != e && e != null && !e.isRemoved()) {
			e.sciolto();
		}
		e = now;
		if (e == null) {
			fase = Fase.A_POSTO;
			return;
		}
		if (fase == Fase.A_POSTO) {
			guarda(city, day, hour);
		}
	}

	/** A free place on the ground by a pump, that looks the way the pump does not: {x, z, way}. */
	static int[] posto(ServerLevel city, BlockPos pump) {
		int[] best = null;
		for (int r = 1; r <= 3 && best == null; r++) {
			for (int dx = -r; dx <= r && best == null; dx++) {
				for (int dz = -r; dz <= r && best == null; dz++) {
					BlockPos at = Math.max(Math.abs(dx), Math.abs(dz)) != r ? null : ATerra.cella(city, pump.getX() + dx, pump.getZ() + dz);
					if (at != null && Math.abs(at.getY() - pump.getY()) <= 1) {
						best = new int[] {at.getX(), at.getZ(), Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0};
					}
				}
			}
		}
		return best;
	}

	/** Whether there is somebody to be served: a player who has stopped in their seat, or one of the others. */
	private void guarda(ServerLevel city, long day, double hour) {
		if (altro != null && altro.fa == Cliente.Fa.ASPETTA) {
			servi(altro);
			return;
		}
		for (ServerPlayer p : city.players()) {
			int still = FERMI.getOrDefault(p.getUUID(), 0);
			if (still >= FERMO && LASCIATI.getOrDefault(p.getUUID(), Long.MIN_VALUE) < city.getGameTime() && AllaPompa.di(p) == null && p.getVehicle() instanceof VehicleEntity v && v.fuel() < v.tank() * 0.92f) {
				BlockPos pump = vicina(v, FINESTRINO);
				if (pump != null) {
					viene(p, v, pump);
					return;
				}
			}
		}
		// the others: on Saturday morning one after the other, on the other days now and then
		if (altro == null || altro.fa == Cliente.Fa.VIA) {
			altro = null;
			boolean saturday = CityCalendar.weekday(day) == 5 && hour >= 8.5 && hour < 12.5;
			if (hour >= 7 && hour < 20 && city.getRandom().nextInt(saturday ? 8 : 70) == 0) {
				altro = Cliente.viene(city, pompe.get(city.getRandom().nextInt(pompe.size())), day, 100 + serviti++, "cliente_pompa/" + poi.osmRef());
			}
		}
	}

	/** The pump a vehicle stands at, or null. */
	private BlockPos vicina(VehicleEntity v, double within) {
		return pompe.stream().filter(b -> Math.hypot(b.getX() + 0.5 - v.getX(), b.getZ() + 0.5 - v.getZ()) < within).min(Comparator.comparingDouble(b -> b.distToCenterSqr(v.position()))).orElse(null);
	}

	// ------------------------------------------------------------------ whom they serve

	/** To the window of somebody who has stopped. */
	private void viene(ServerPlayer p, VehicleEntity v, BlockPos pump) {
		cliente = p.getUUID();
		prendi(v, pump, new Giro(v.getX(), v.getZ(), v.getYRot(), v.kind().width(), Giro.lungo(v.kind())));
		va(finestrino(), Fase.VIENE);
	}

	private void prendi(VehicleEntity v, BlockPos pump, Giro way) {
		mezzo = v;
		pompa = pump;
		giro = way;
		qui = -1;
		attesa = 0;
	}

	private double finestrino() {
		return giro.vicino(9, 0.2);
	}

	private double alTappo() {
		double[] t = Giro.tappo(mezzo.kind());
		return giro.vicino(t[0] * 9, t[2]);
	}

	/** A player has said for how much. */
	void serve(ServerPlayer p, VehicleEntity v, BlockPos pump, long amount) {
		if (!AllaPompa.puo(p)) {
			return;
		}
		cliente = p.getUUID();
		boolean here = mezzo == v && giro != null && qui >= 0;
		if (!here) {
			prendi(v, pump, new Giro(v.getX(), v.getZ(), v.getYRot(), v.kind().width(), Giro.lungo(v.kind())));
		}
		AllaPompa.comincia(p, v, pump, amount, this);
		Vita.dice(e, "pompa.dice.subito." + e.getRandom().nextInt(3));
		va(alTappo(), Fase.TAPPO);
	}

	private void servi(Cliente c) {
		cliente = null;
		prendi(c.v, c.pompa, c.giro());
		loro = new Rifornimento(c.posto, Carburante.price(giorno) + Carburante.SERVITO, c.chiede, false);
		c.dice("pompa.cliente." + Math.floorMod(c.numero, 6), Money.format(c.chiede));
		va(alTappo(), Fase.TAPPO);
	}

	/** The vehicle has gone off: with the nozzle in it, or without. */
	void smette(boolean torn) {
		if (e != null) {
			Vita.dice(e, torn ? "pompa.dice.strappo" : "pompa.dice.via");
			e.gesture(torn ? Gesto.MANO_A_CARCIOFO : Gesto.SALUTA);
		}
		aCasa();
	}

	private void aCasa() {
		fase = Fase.TORNA_A_POSTO;
		strada = new Traccia(List.of(new double[] {x, z}, new double[] {casa[0] + 0.5, casa[1] + 0.5}));
		fatto = 0;
		attesa = 0;
		cliente = null;
		loro = null;
	}

	/** On foot round the vehicle to one of its sides. */
	private void va(double to, Fase next) {
		List<double[]> way = new ArrayList<>();
		double from = qui;
		if (from < 0) {
			way.add(new double[] {x, z});
			double[] mine = giro.suo(x, z);
			from = giro.vicino(mine[0], mine[1]);
		}
		way.addAll(giro.strada(from, to));
		parte(way, next, to);
	}

	/** On foot to the pump. */
	private void vaAllaPompa(Fase next) {
		double px = pompa.getX() + 0.5, pz = pompa.getZ() + 0.5;
		double[] his = giro.suo(px, pz);
		double by = giro.vicino(his[0], his[1]);
		List<double[]> way = new ArrayList<>(giro.strada(Math.max(0, qui), by));
		double[] last = way.getLast();
		double d = Math.hypot(px - last[0], pz - last[1]);
		if (d > 1) {
			way.add(new double[] {px - (px - last[0]) / d * 0.95, pz - (pz - last[1]) / d * 0.95});
		}
		parte(way, next, -1);
	}

	private void parte(List<double[]> way, Fase next, double to) {
		strada = new Traccia(way);
		fatto = 0;
		attesa = 0;
		qui = to;
		fase = next;
	}

	// ------------------------------------------------------------------ every tick

	static void tick(ServerLevel city) {
		for (ServerPlayer p : city.players()) { // who has stopped, and since when
			boolean still = p.getVehicle() instanceof VehicleEntity v && v.getControllingPassenger() == p && p.getUUID().equals(v.owner()) && v.passo() < 0.02 && Carburante.counts(v.kind());
			FERMI.merge(p.getUUID(), 1, (a, b) -> still ? a + b : 0);
			if (!still) {
				FERMI.put(p.getUUID(), 0);
			}
		}
		for (Benzinaio b : List.copyOf(TUTTI.values())) {
			if (b.altro != null) {
				b.altro.tick(city);
			}
			b.passo(city);
		}
	}

	private Rifornimento r(ServerLevel city) {
		if (loro != null) {
			return loro;
		}
		AllaPompa.Sessione s = city.getServer().getPlayerList().getPlayer(cliente) instanceof ServerPlayer p ? AllaPompa.di(p) : null;
		return s == null ? null : s.r;
	}

	/** Has come where they were going, and has been at it for so long. */
	private boolean ha(int ticks, Gesto what) {
		if (fatto < strada.lunga() - 1e-3) {
			return false;
		}
		if (attesa++ == 0 && what != null) {
			e.gesture(what);
		}
		return attesa > ticks;
	}

	/** Which way one looks: at the vehicle, at the pump. */
	private void volta(double tx, double tz) {
		if (Math.hypot(tx - x, tz - z) > 0.05) {
			verso = (float) Math.toDegrees(Math.atan2(-(tx - x), tz - z));
		}
	}

	private void passo(ServerLevel city) {
		if (e == null || e.isRemoved() || fase == Fase.A_POSTO) {
			return;
		}
		if (mezzo != null && mezzo.isRemoved() && fase != Fase.TORNA_A_POSTO) {
			aCasa();
		}
		if (fatto < strada.lunga()) {
			fatto = Math.min(strada.lunga(), fatto + PASSO);
			double[] at = strada.a(fatto);
			x = at[0];
			z = at[1];
			verso = (float) at[2];
		} else if (fase != Fase.TORNA_A_POSTO) {
			if (qui < 0) {
				volta(pompa.getX() + 0.5, pompa.getZ() + 0.5);
			} else {
				volta(mezzo.getX(), mezzo.getZ());
			}
		}
		e.condotto(x, CityTerrain.surfaceY(city, x, z), z, verso);
		ServerPlayer p = cliente == null ? null : city.getServer().getPlayerList().getPlayer(cliente);
		if (fase == Fase.VIENE || fase == Fase.CHIEDE) {
			chiede(city, p);
			return;
		}
		if (fase == Fase.TORNA_A_POSTO) {
			if (fatto >= strada.lunga()) {
				fase = Fase.A_POSTO;
				mezzo = null;
				e.sciolto();
			}
			return;
		}
		Rifornimento r = r(city);
		if (r == null && fase != Fase.CONTO && fase != Fase.SALUTA) {
			aCasa();
			return;
		}
		if (loro != null && loro.scorre()) {
			loro.tick();
			if (city.getGameTime() % 8 == 0) {
				city.playSound(null, pompa, QuotidianoSuoni.EROGA, SoundSource.BLOCKS, 0.4f, 1);
			}
		}
		if (loro != null && city.getGameTime() % 3 == 0 && altro != null && altro.v != null) {
			AllaPompa.mostra(altro.v, new AllaPompa.Tubo(pompa, loro.passo() == Rifornimento.Passo.EROGA ? AllaPompa.DENTRO : loro.passo() == Rifornimento.Passo.INFILA ? e.getId() : AllaPompa.APPESA, loro.senzaTappo(), (float) loro.litri(), (int) loro.costo()));
		}
		switch (fase) {
			case TAPPO -> {
				if (ha(12, Gesto.PORGE)) {
					tocca(city, p, r, false);
					vaAllaPompa(Fase.EROGATORE);
				}
			}
			case EROGATORE -> {
				if (ha(8, Gesto.PORGE)) {
					tocca(city, p, r, true);
					va(alTappo(), Fase.INFILA);
				}
			}
			case INFILA -> {
				if (ha(8, Gesto.EROGA)) {
					tocca(city, p, r, false);
					inizio = city.getGameTime();
					if (mezzo.kind().width() > 1.2f) {
						va(giro.vicino(0, 9), Fase.VETRO);
					} else { // a scooter has no windscreen worth the trouble
						fase = Fase.ASPETTA;
						attesa = 0;
					}
				}
			}
			case VETRO -> {
				if (ha(4, null)) {
					fase = Fase.LAVA;
					attesa = 0;
				}
			}
			case LAVA -> {
				if (ha(70, Gesto.PULISCE_VETRO)) {
					va(alTappo(), Fase.TORNA);
				}
			}
			case TORNA -> {
				if (ha(2, null)) {
					fase = Fase.ASPETTA;
					attesa = 0;
				}
			}
			case ASPETTA -> {
				if (!r.scorre() && ha(6, Gesto.EROGA)) {
					vaAllaPompa(Fase.RIPONE);
				} else if (!e.speaking() && city.getGameTime() - inizio > 160 && e.getRandom().nextInt(240) == 0) {
					Vita.dice(e, "pompa.dice.aspetta." + e.getRandom().nextInt(4));
				}
			}
			case RIPONE -> {
				if (ha(8, Gesto.PORGE)) {
					tocca(city, p, r, true);
					va(alTappo(), Fase.CHIUDE);
				}
			}
			case CHIUDE -> {
				if (ha(12, Gesto.PORGE)) {
					tocca(city, p, r, false);
					va(finestrino(), Fase.CONTO);
				}
			}
			case CONTO -> {
				if (ha(4, Gesto.PORGE)) {
					Vita.dice(e, "pompa.dice.conto." + e.getRandom().nextInt(3));
					if (altro != null && loro != null) {
						AllaPompa.toglie(altro.v);
					}
					fase = Fase.SALUTA;
					attesa = 0;
				}
			}
			case SALUTA -> {
				if (ha(30, Gesto.SALUTA)) {
					if (loro != null && altro != null) {
						altro.parte();
					} else if (cliente != null) {
						LASCIATI.put(cliente, city.getGameTime() + NON_ADESSO);
					}
					aCasa();
				}
			}
			default -> {
			}
		}
	}

	/** One of the gestures of the filling up. */
	private void tocca(ServerLevel city, ServerPlayer p, Rifornimento r, boolean pump) {
		r.tocca(pump);
		city.playSound(null, pump ? pompa : mezzo.blockPosition(), pump ? QuotidianoSuoni.AGGANCIO : QuotidianoSuoni.TAPPO, SoundSource.BLOCKS, 0.7f, 0.95f + city.getRandom().nextFloat() * 0.1f);
		if (p != null && AllaPompa.di(p) instanceof AllaPompa.Sessione s) {
			AllaPompa.mostra(p, mezzo, s);
		}
	}

	/** At the window: how much? */
	private void chiede(ServerLevel city, ServerPlayer p) {
		if (p == null || p.getVehicle() != mezzo || mezzo.passo() > 0.05) {
			aCasa();
			return;
		}
		if (fase == Fase.VIENE) {
			if (!ha(2, null)) {
				return;
			}
			fase = Fase.CHIEDE;
			attesa = 0;
			Vita.dice(e, "pompa.dice.quanto." + e.getRandom().nextInt(3));
			long day = Vita.giorno(p), price = Carburante.price(day) + Carburante.SERVITO, full = Math.round((mezzo.tank() - mezzo.fuel()) * price);
			VehicleEntity v = mezzo;
			BlockPos pump = pompa;
			List<Scelte.Opzione> options = new ArrayList<>();
			List<Long> sums = AllaPompa.importi(full, EconomyService.wallet(p).total());
			for (long amount : sums.reversed()) {
				options.add(new Scelte.Opzione(Component.translatable(AllaPompa.K + (amount == 0 ? "risponde.pieno" : "risponde.euro"), Money.format(amount == 0 ? full : amount)), who -> {
					if (fase == Fase.CHIEDE && who.getUUID().equals(cliente) && who.getVehicle() == v) {
						serve(who, v, pump, amount);
					}
				}));
			}
			options.add(new Scelte.Opzione(Component.translatable(AllaPompa.K + "risponde.solo", Money.format(Carburante.SERVITO)), who -> {
				lascia(who, city);
				AllaPompa.comincia(who, v, pump, sums.contains(0L) ? 0 : sums.isEmpty() ? EconomyService.wallet(who).total() : sums.getLast(), null);
			}));
			options.add(Scelte.Opzione.esce(Component.translatable(AllaPompa.K + "risponde.niente"), who -> lascia(who, city)));
			Scelte.chiedi(p, Component.translatable(AllaPompa.K + "titolo"), Component.translatable(AllaPompa.K + "u_pienu", Money.format(price)), options);
		} else if (++attesa > PAZIENZA) {
			lascia(p, city);
		}
	}

	private void lascia(ServerPlayer p, ServerLevel city) {
		LASCIATI.put(p.getUUID(), city.getGameTime() + NON_ADESSO);
		if (fase == Fase.CHIEDE && p.getUUID().equals(cliente)) {
			aCasa();
		}
	}

	static boolean code() {
		return TrapaniConfig.get().everyday.queues;
	}
}
