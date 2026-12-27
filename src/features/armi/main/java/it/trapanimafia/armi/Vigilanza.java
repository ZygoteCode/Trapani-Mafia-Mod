package it.trapanimafia.armi;

import it.trapanimafia.armi.ChiPuoPortare.Luogo;
import it.trapanimafia.armi.Reati.Violazione;
import it.trapanimafia.civic.Verbali;
import it.trapanimafia.core.Numeri;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.justice.JusticeService;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityFeatures.Road;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Who keeps an eye on the country (phase 29 [AR-28, AR-29]): two wardens and their green car. Somebody has heard, somebody has seen, somebody has called the 1515: a minute later they come across the field, and ask for the papers. They come by themselves
 * too, now and then, more at the end of the season and at night. Where nobody has seen anything there are still shells and feathers, in the morning. Nobody runs after anybody. Server thread; who calls is pure.
 */
final class Vigilanza {
	static final String T = "trapani_mafia.armi.guardia.", NUMERO = "1515", RICHIAMO = "richiamo_vietato";
	/** How near somebody sees, and hears; how far one may go before the wardens give up. */
	private static final double VEDONO = 54, SENTONO = 170, PERSO = 90;

	/** Two wardens on their way to somebody, or in front of them. */
	private static final class Visita {
		/** Nobody has called: they are on their round. */
		final boolean giro;
		final Set<String> note = new LinkedHashSet<>();
		final long arriva;
		final String dove;
		int[] posto;
		VehicleEntity mezzo;
		boolean letta;
		long parte = Long.MAX_VALUE;

		Visita(boolean round, long when, String where) {
			giro = round;
			arriva = when;
			dove = where;
		}
	}

	private static final Map<UUID, Visita> VISITE = new HashMap<>();
	private static final Oggi FATTO = new Oggi("armi_controllo");

	private Vigilanza() {
	}

	static void clear() {
		VISITE.clear();
	}

	/** How likely it is that somebody calls: houses within earshot, others who hunt, whoever is about; by night sleep is light. With nobody at all, nobody. Pure. */
	static double chiama(boolean houses, int hunters, int people, boolean night) {
		return 1 - (houses ? night ? 0.2 : 0.3 : 1) * Math.pow(0.55, Math.min(5, hunters)) * Math.pow(0.3, Math.min(5, people));
	}

	static void register() {
		TrapaniItems.register(RICHIAMO, Item::new, new Item.Properties().stacksTo(1).component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia." + RICHIAMO + ".lore")))));
		Custodi.veduta("guardia", 86, 40);
		Sparo.ascolta(Vigilanza::sparo);
		Numeri.CALLS.put(NUMERO, p -> Frodo.segnala(p) || DallAlto.segnala(p) ? T + "1515.viene" : Parte.CACCIA.acceso() ? T + "1515.niente" : T + "1515.spento");
		TrapaniEvents.CITY_ENTERED.register((player, first) -> PhoneService.addContact(player, NUMERO, "1515 · Emergenza ambientale", T + "1515"));
		Pagine.register("guardia", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				if (about.equals("decreto")) {
					return Perquisizione.pagina(p);
				}
				if (about.equals("richiamo")) {
					return PaginaGuardia.richiamo();
				}
				if (about.equals("dallalto")) {
					return DallAlto.pagina(p);
				}
				Visita v = VISITE.get(p.getUUID());
				List<Reati.Voce> seen = Reati.esamina(quadro(p));
				return PaginaGuardia.controllo(seen, v == null ? List.of() : List.copyOf(v.note), Reati.principali(tutto(v, seen)), v != null && v.parte != Long.MAX_VALUE);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (about.equals("decreto")) {
					Perquisizione.tasto(p, action);
				} else if (about.equals("richiamo")) {
					Frodo.tasto(p, action);
				} else if (about.equals("dallalto")) {
					DallAlto.tasto(p, action);
				} else {
					Visita v = VISITE.get(p.getUUID());
					if (action.equals("bene") && v != null && v.parte == Long.MAX_VALUE) {
						conclude(p, v);
					}
				}
			}
		});
	}

	static Item cosa(String id) {
		return BuiltInRegistries.ITEM.getValue(TrapaniIds.id(id));
	}

	/** How many of a thing somebody has, and takes them away when asked to. */
	static int tasche(ServerPlayer p, String id, boolean away) {
		int n = 0;
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			ItemStack s = p.getInventory().getItem(k);
			if (s.is(cosa(id))) {
				n += s.getCount();
				if (away) {
					p.getInventory().setItem(k, ItemStack.EMPTY);
				}
			}
		}
		return n;
	}

	// ------------------------------------------------------------------ a shot that was not in order

	private static void sparo(ServerLevel city, Sparo.Fatto what) {
		ServerPlayer p = what.chi();
		Luogo where = what.qui().luogo();
		if (p.isCreative() || where == Luogo.POLIGONO || where == Luogo.PIATTELLI || what.arma().danno() <= 0) {
			return;
		}
		long day = Carte.giorno(p);
		double hour = Carte.ora(p);
		Zone.Dove here = Caccia.dove(p);
		SelvaticoEntity prey = what.chiE() instanceof SelvaticoEntity e && !(e instanceof CaneEntity) ? e : null;
		boolean other = what.cosa() == Bersaglio.PROTETTO && prey == null; // a gull, a flamingo
		double[] h = Calendario.ore(null, day);
		Set<String> wrong = Reati.sparo(new Reati.Colpo(what.perche(), here.che(), here.libera() && Zone.versoCase(p.getX(), p.getZ(), what.verso().x, what.verso().z), p.isPassenger(), Calendario.giornata(day, Caccia.sospesa.test(day)), hour >= h[0] && hour <= h[1],
				Carte.tesserino(p).per(day).di(day) != null, other ? Fauna.Stato.TUTELATA : prey == null ? null : prey.specie().stato(), prey == null ? Carniere.Esito.REGOLARE : prey.esito()));
		if (other || prey != null && prey.specie().stato() == Fauna.Stato.TUTELATA) {
			p.sendSystemMessage(Component.translatable(T + "tutelata", prey == null ? Component.translatable(T + "uccello") : prey.specie().nome()).withStyle(ChatFormatting.RED));
		}
		if (wrong.isEmpty()) {
			return;
		}
		if (here.che() == Zone.Che.ABITATO) { // in a town it is the patrol that comes, not the wardens
			if (Capodanno.notte(day, hour)) {
				Capodanno.sparo(p);
				return;
			}
			JusticeService.onCrime(p, it.trapanimafia.justice.CrimeKind.SPARO_VIETATO.id(), it.trapanimafia.justice.CrimeKind.SPARO_VIETATO.severity(), p.blockPosition(), null);
			return;
		}
		boolean houses = Zone.casa(p.getX(), p.getZ(), (int) SENTONO) < SENTONO, night = hour < 5 || hour > 20;
		int hunters = Altri.vicini(p.getX(), p.getZ(), 220), people = 0;
		for (CittadinoEntity e : ResidentsFeature.director().activeEntities()) {
			if (e.resident() != null && e.resident().faction.isEmpty() && e.distanceToSqr(p) < VEDONO * VEDONO && !String.valueOf(Custodi.chiave(e.resident().id())).startsWith("frodo/")) {
				people++;
			}
		}
		Visita v = VISITE.get(p.getUUID());
		if (v != null && v.parte == Long.MAX_VALUE) {
			v.note.addAll(wrong); // they are on their way, or here
		} else if (p.getRandom().nextDouble() < chiama(houses, hunters, people, night)) {
			manda(p, wrong, false);
		} else if (wrong.stream().anyMatch(id -> Reati.di(id).penale())) { // nobody has seen anything: the shells stay where they are
			Carte.salva(p, Carte.vigilato(p).elemento(Reati.principali(wrong).getFirst().id(), day));
		}
	}

	/** Somebody has called, or it is their round: they set out. */
	static void manda(ServerPlayer p, Set<String> notes, boolean round) {
		Visita v = new Visita(round, p.level().getGameTime() + (round ? 160 : 700 + p.getRandom().nextInt(800)), luogo(p));
		v.note.addAll(notes);
		VISITE.put(p.getUUID(), v);
	}

	/** Somebody up in the air has seen them: they set out, unless they are on their way already. @return whether they do because of this */
	static boolean chiamate(ServerPlayer p, Set<String> notes) {
		if (VISITE.containsKey(p.getUUID())) {
			return false;
		}
		manda(p, notes, false);
		return true;
	}

	static String luogo(ServerPlayer p) {
		var town = it.trapanimafia.core.provincia.Comuni.at(p.getX(), p.getZ());
		return town == null ? "Trapani" : town.nome();
	}

	// ------------------------------------------------------------------ the two of them

	private static Reati.Quadro quadro(ServerPlayer p) {
		long day = Carte.giorno(p);
		double hour = Carte.ora(p);
		double[] h = Calendario.ore(null, day);
		Documenti d = Carte.di(p);
		List<Controllo.Vista> guns = Controllo.addosso(p);
		return new Reati.Quadro(d.ha(Documento.PORTO_CACCIA, day), d.ha(Documento.TESSERINO, day), d.ha(Documento.ASSICURAZIONE, day), Carte.tesserino(p).per(day).di(day) != null, Caccia.dove(p).che(), Calendario.giornata(day, Caccia.sospesa.test(day)),
				hour >= h[0] && hour <= h[1], !guns.isEmpty(), guns.stream().anyMatch(g -> !g.custodia()), Carniere.senzaNome(p), tasche(p, RICHIAMO, false));
	}

	private static Set<String> tutto(Visita v, List<Reati.Voce> seen) {
		Set<String> all = new LinkedHashSet<>(v == null ? List.of() : v.note);
		seen.stream().filter(s -> !s.bene()).forEach(s -> all.add(s.male()));
		return all;
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		long now = city.getGameTime();
		for (Map.Entry<UUID, Visita> one : Map.copyOf(VISITE).entrySet()) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(one.getKey());
			Visita v = one.getValue();
			if (p == null || !Parte.MODULO.acceso() || p.level() != city) {
				finisce(one.getKey(), v);
				continue;
			}
			if (now < v.arriva) {
				continue;
			}
			if (v.posto == null) {
				arrivano(city, p, v);
				continue;
			}
			double far = Math.hypot(p.getX() - v.posto[0], p.getZ() - v.posto[1]);
			if (now > v.parte) {
				finisce(one.getKey(), v);
				continue;
			}
			if (!v.letta && far > PERSO) { // gone: what there was goes on by post
				if (!v.giro) {
					v.note.add("alt");
					perPosta(p, v);
				}
				finisce(one.getKey(), v);
				continue;
			}
			if (v.letta && v.parte == Long.MAX_VALUE && far > 14) { // one has walked off in the middle: they finish writing by themselves
				conclude(p, v);
			}
			if (!v.letta && far > 7) { // they walk up to them
				double k = Math.min(1, 9 / far);
				v.posto = new int[] {(int) Math.floor(v.posto[0] + (p.getX() - v.posto[0]) * k), (int) Math.floor(v.posto[1] + (p.getZ() - v.posto[1]) * k)};
			}
			CittadinoEntity first = null;
			for (int k = 0; k < 2; k++) {
				int x = v.posto[0] + k, z = v.posto[1] + k;
				CittadinoEntity e = Custodi.tiene(city, "guardia/" + p.getUUID().toString().substring(0, 8) + k, 14_000, Altri.anni(28, 58), x, CityTerrain.standY(x, z), z, Largo.verso(p.getX() - x, p.getZ() - z), Abito.FORESTALE, null, k == 0 ? null : Accessorio.TACCUINO,
						k == 0 ? null : Gesto.SCRIVE);
				first = k == 0 ? e : first;
			}
			if (!v.letta && first != null && far < 9) {
				v.letta = true;
				p.sendSystemMessage(Component.translatable(T + (v.giro ? "buongiorno" : "chiamati")).withStyle(ChatFormatting.AQUA));
				if (!p.isPassenger()) {
					Pagine.mostra(p, "guardia:controllo");
				}
			}
		}
	}

	/** Somebody speaks to one of them: the sheet again, when it has not been signed. */
	static void parla(ServerPlayer p, CittadinoEntity c) {
		Visita v = VISITE.get(p.getUUID());
		if (v != null && v.letta && v.parte == Long.MAX_VALUE) {
			Pagine.mostra(p, "guardia:controllo");
		} else {
			p.sendSystemMessage(Component.translatable(T + "bene.3").withStyle(ChatFormatting.AQUA));
		}
	}

	/** Their car stops on the nearest track, and they come from there. */
	private static void arrivano(ServerLevel city, ServerPlayer p, Visita v) {
		double[] road = strada(p.getX(), p.getZ(), 70);
		double a = Math.toRadians(p.getYRot() + 160);
		int x = road == null ? (int) Math.floor(p.getX() - Math.sin(a) * 26) : (int) Math.floor(road[0]), z = road == null ? (int) Math.floor(p.getZ() + Math.cos(a) * 26) : (int) Math.floor(road[1]);
		if (city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
			x = (int) Math.floor(p.getX() - Math.sin(a) * 20);
			z = (int) Math.floor(p.getZ() + Math.cos(a) * 20);
			road = null;
		}
		v.posto = new int[] {x, z};
		if (road != null) {
			VehicleEntity car = VehiclesFeature.type(VehicleType.FUORISTRADA).create(city, EntitySpawnReason.EVENT);
			if (car != null) {
				car.setColor(1); // green
				car.snapTo(road[0], CityTerrain.surfaceY(city, road[0], road[1]), road[1], (float) road[2], 0);
				car.setYBodyRot((float) road[2]);
				car.setYHeadRot((float) road[2]);
				car.setParked(true);
				if (city.addFreshEntity(car)) {
					v.mezzo = car;
				}
			}
		}
		if (!v.giro) {
			p.sendSystemMessage(Component.translatable(T + "arrivano").withStyle(ChatFormatting.YELLOW));
		}
	}

	/** The nearest point of a road or of a track, with the way it goes: x, z, yaw; null when there is none that near. */
	static double[] strada(double x, double z, int reach) {
		CityRepository.Loaded l = CityRepository.at((int) Math.floor(x), (int) Math.floor(z));
		double[] best = null;
		double near = reach;
		for (int w : l == null ? new int[0] : l.index().roads((int) x - reach, (int) z - reach, (int) x + reach, (int) z + reach)) {
			Road r = l.data().roads().get(w);
			if (!r.kind().carriesCars() && r.kind() != it.trapanimafia.world.city.CityEnums.RoadKind.TRACK) {
				continue;
			}
			for (int s = 1; s < r.line().size(); s++) {
				double ax = r.line().x(s - 1) / 10.0, az = r.line().z(s - 1) / 10.0, bx = r.line().x(s) / 10.0 - ax, bz = r.line().z(s) / 10.0 - az, n = bx * bx + bz * bz;
				double t = n == 0 ? 0 : Math.clamp(((x - ax) * bx + (z - az) * bz) / n, 0, 1), px = ax + t * bx, pz = az + t * bz, d = Math.hypot(px - x, pz - z);
				if (d < near && d > 9) {
					near = d;
					best = new double[] {px, pz, Math.toDegrees(Math.atan2(-bx, bz))};
				}
			}
		}
		return best;
	}

	private static void finisce(UUID who, Visita v) {
		VISITE.remove(who);
		for (int k = 0; k < 2; k++) {
			Custodi.lascia("guardia/" + who.toString().substring(0, 8) + k);
		}
		if (v.mezzo != null) {
			v.mezzo.discard();
		}
	}

	/** It has all been read out: what there is to do is done, and they go. */
	private static void conclude(ServerPlayer p, Visita v) {
		List<Reati.Voce> seen = Reati.esamina(quadro(p));
		List<Violazione> wrong = Reati.principali(tutto(v, seen));
		v.parte = p.level().getGameTime() + 160;
		Carte.salva(p, Carte.vigilato(p).controllo(wrong.isEmpty()));
		if (wrong.isEmpty()) {
			Vigilato now = Carte.vigilato(p);
			if (now.bene() % 3 == 0) { // they talk to each other
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
			}
			p.sendSystemMessage(Component.translatable(T + "bene." + Math.floorMod(now.bene(), 4)).withStyle(ChatFormatting.GREEN));
			return;
		}
		applica(p, wrong, 2);
	}

	/** Does what has to be done about some violations: the charges and the ticket, the licences that sleep, the thing that stays with them. */
	static void applica(ServerPlayer p, List<Violazione> wrong, int witnesses) {
		long day = Carte.giorno(p);
		int sleep = 0;
		boolean taken = false;
		for (Violazione x : wrong) {
			if (x.penale()) {
				Provvedimenti.denuncia(p, x.reato(), witnesses, x.multa(), day);
				p.sendSystemMessage(Component.translatable(T + "denuncia", Component.translatable(x.key()), Component.translatable(x.reato().key())).withStyle(ChatFormatting.RED));
			} else {
				Verbali.issue(p, "armi_" + x.id(), luogo(p), x.multa(), "trapani_mafia.armi.caccia.regione", "caccia");
			}
			sleep = Math.max(sleep, x.dorme());
			taken |= x.sequestro();
		}
		if (sleep > 0) {
			Carte.salva(p, Carte.di(p).sospendi(day + sleep));
			p.sendSystemMessage(Component.translatable(T + "dorme", sleep).withStyle(ChatFormatting.YELLOW));
		}
		if (taken) {
			for (Controllo.Vista gun : Controllo.addosso(p)) {
				if (!gun.custodia()) {
					Custodia.togli(p, gun.matricola());
					Carte.salva(p, Carte.di(p).lascia(gun.matricola()));
					Carte.salva(p, Carte.fascicolo(p).deposita(gun.matricola(), gun.arma(), day, "sequestro", true));
					p.sendSystemMessage(Component.translatable(T + "sequestro", Component.translatable("item.trapani_mafia." + gun.arma())).withStyle(ChatFormatting.RED));
				}
			}
		}
		tasche(p, Carniere.SENZA_NOME, true);
		tasche(p, RICHIAMO, true);
	}

	/** They have gone away before anybody could ask: somebody knew the car, or the walk. */
	private static void perPosta(ServerPlayer p, Visita v) {
		p.sendSystemMessage(Component.translatable(T + "alt").withStyle(ChatFormatting.RED));
		applica(p, Reati.principali(v.note), 1);
	}

	/** Every five seconds, for each player: whether their round goes by there. */
	static void giro(ServerPlayer p, long day, double hour) {
		if (!Parte.CACCIA.acceso() || VISITE.containsKey(p.getUUID()) || FATTO.getOrDefault(p.getUUID(), -1L) == day || p.isCreative() || p.level().dimension() != TrapaniWorld.LEVEL || Squadra.inCorso(p)) {
			return;
		}
		if (Controllo.addosso(p).stream().allMatch(Controllo.Vista::custodia) || Caccia.dove(p).che() == Zone.Che.ABITATO) {
			return;
		}
		int c = it.trapanimafia.core.CityCalendar.cycleDay(day);
		boolean night = hour < 4.6 || hour > 20;
		double chance = night ? 0.07 : hour < Calendario.alba(day) - 0.5 ? 0 : c >= 26 || c == Calendario.AL ? 0.05 : 0.018;
		if (p.getRandom().nextDouble() < chance) {
			FATTO.put(p.getUUID(), day);
			manda(p, Set.of(), true);
		}
	}
}
