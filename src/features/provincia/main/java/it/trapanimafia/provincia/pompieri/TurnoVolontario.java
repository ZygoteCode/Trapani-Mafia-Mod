package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.autisti.Autisti;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.vehicles.Autoscuola;
import it.trapanimafia.vehicles.Precedenza;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityLocator.StreetHit;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The shift of a player among the volunteers (phase 26 [VF-3, VF-4, VF-38]): the gong, a pumper to drive to the place with the siren on, the crew that gets off with them and the work done together; some calls, then back
 * to the station. Server thread.
 */
final class TurnoVolontario {
	static final AttachmentType<Volontario> VOLONTARIO = AttachmentRegistry.create(TrapaniIds.id("vigile_volontario"), b -> b.persistent(Volontario.CODEC).copyOnDeath());
	private static final String K = Pompieri.K + "turno.";
	private static final Oggi FATTO = new Oggi("vvf_turno"), FATTO_CARRIERA = new Oggi("vvf_turno_carriera");

	/** Somebody on duty. */
	static final class Turno {
		final UUID mezzo;
		final Sedi.Sede sede;
		final long day;
		/** Whether it is one's trade, and not a volunteer's shift; until when it lasts at most, in hours since the first day. */
		final boolean mestiere;
		final double fino;
		/** What was wrong with the pumper this morning and nobody has seen, null for nothing. */
		Manutenzione.Voce guasto;
		/** The players who have got on besides the driver: whether it is their trade, how many calls they have been to. */
		final Map<UUID, int[]> altri = new java.util.LinkedHashMap<>();
		/** How many calls the pumper has been to; how many of them who drives now. */
		int fatti, propri;
		boolean cerca, rientro;
		long prossima, partiti;
		Pompieri.Chiamata chiamata;
		/** Where the pumper was a second ago, for the kilometres. */
		double ux = Double.NaN, uz;

		Turno(UUID mezzo, Sedi.Sede sede, long day, long now, boolean mestiere, double fino) {
			this.mezzo = mezzo;
			this.sede = sede;
			this.day = day;
			this.mestiere = mestiere;
			this.fino = fino;
			prossima = now + 160;
		}
	}

	private static final Map<UUID, Turno> TURNI = new HashMap<>();
	/** Who rides along without being of the crew: told once. */
	private static final Set<UUID> OSPITI = new HashSet<>();
	/** How near the pumper must stop; how slow is standing still. */
	private static final double ACCANTO = 26, FERMO = 0.05;

	private TurnoVolontario() {
	}

	/** To be called while the mod starts: what is saved with the players must be known before the first of them comes in. */
	static void register() {
		it.trapanimafia.TrapaniMafiaMod.LOGGER.debug("Volontari in {}", VOLONTARIO.identifier());
	}

	static void clear() {
		TURNI.clear();
		OSPITI.clear();
	}

	static Volontario di(ServerPlayer p) {
		return p.getAttached(VOLONTARIO);
	}

	static boolean inTurno(ServerPlayer p) {
		return TURNI.containsKey(p.getUUID()) || TURNI.values().stream().anyMatch(t -> t.altri.containsKey(p.getUUID()));
	}

	// ------------------------------------------------------------------ at the board

	/** A button of the board. */
	static void tasto(ServerPlayer p, ServerLevel city, Sedi.Sede s, String action) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		Volontario v = di(p);
		if (action.equals("iscrivi") && v == null) {
			p.setAttached(VOLONTARIO, Volontario.ISCRITTO);
		} else if (action.startsWith("r") && action.length() == 2 && v != null && v.lezione(day)) {
			boolean right = Volontario.giusta(v.domanda(p.getUUID().toString()), action.charAt(1) - '0');
			p.setAttached(VOLONTARIO, v.risponde(right, day));
			p.sendSystemMessage(Component.translatable(K + (right ? "giusta" : "sbagliata")).withStyle(right ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
		} else if (action.equals("inizia")) {
			inizia(p, city, s, false);
		} else if (action.equals("basta") && inTurno(p)) {
			finisce(p, city, "fine");
		}
	}

	/** A button of the sheet of the career, before the board of a station. */
	static void carriera(ServerPlayer p, String action) {
		Sedi.Sede s = Sedi.all().stream().filter(o -> Math.hypot(p.getX() - o.bx(), p.getZ() - o.bz()) < 12).findFirst().orElse(null);
		if (s == null || !(p.level() instanceof ServerLevel city)) {
			return;
		}
		if (action.equals("basta") && inTurno(p)) {
			finisce(p, city, "fine");
		} else if (action.equals("inizia")) {
			inizia(p, city, s, true);
		}
	}

	/** Which shift of one's crew it is time for: the day it is of, or -1. One may be late, but not by half the shift. */
	private static long mio(Carriera c, long day, double hour) {
		return c.turno(day) == 1 && hour >= 7.5 && hour < 16 || c.turno(day) == 2 && hour >= 19.5 ? day : day > 0 && c.turno(day - 1) == 2 && hour < 2 ? day - 1 : -1;
	}

	/** Why who is of the trade cannot begin a shift now, as the end of a key; null when they can. */
	static String percheCarriera(ServerPlayer p, long day, double hour) {
		Carriera c = Carriere.di(p);
		if (!c.inServizio()) {
			return "corso";
		}
		long of = mio(c, day, hour);
		return of < 0 ? c.turno(day) == 0 ? "riposo" : "ora" : FATTO_CARRIERA.getOrDefault(p.getUUID(), Long.MIN_VALUE) == of ? "gia" : !Autoscuola.licensed(p, VehicleType.UTILITARIA) ? "patente" : null;
	}

	/** Why one cannot begin now, as the end of a key; null when one can. */
	static String perche(ServerPlayer p, Sedi.Sede s, long day, double hour) {
		Volontario v = di(p);
		Volontario.Regole r = Volontario.regole();
		return Carriere.di(p).inServizio() ? "mestiere" : v == null || !v.abilitato() ? "corso" : !s.territorio() ? "sede" : FATTO.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day ? "gia" : hour < r.dalle() || hour >= r.alle() ? "ora"
				: !Autoscuola.licensed(p, VehicleType.UTILITARIA) ? "patente" : null;
	}

	private static void inizia(ServerPlayer p, ServerLevel city, Sedi.Sede s, boolean trade) {
		if (it.trapanimafia.core.Lucidita.ferma(p)) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		String why = inTurno(p) ? "in_corso" : !trade ? perche(p, s, day, hour) : !s.territorio() ? "sede" : percheCarriera(p, day, hour);
		VehicleEntity truck = why != null ? null : mezzo(city, p, s);
		if (truck == null) {
			boolean own = trade && why != null && !why.equals("in_corso") && !why.equals("sede");
			p.sendSystemMessage(Component.translatable((own ? PaginaCarriera.K : K) + "no." + (why == null ? "mezzo" : why)).withStyle(ChatFormatting.GRAY));
			return;
		}
		long of = trade ? mio(Carriere.di(p), day, hour) : day;
		(trade ? FATTO_CARRIERA : FATTO).put(p.getUUID(), of);
		// a volunteer goes home in the evening; the others at eight, in the evening or in the morning
		double until = !trade ? day * 24 + Volontario.regole().alle() + 2.5 : of * 24 + (Carriere.di(p).turno(of) == 1 ? 20.5 : 32.5);
		Turno t = new Turno(truck.getUUID(), s, of, city.getGameTime(), trade, until);
		t.guasto = Officina.sfuggito(p, s, day);
		if (t.guasto == null && Usure.di(s).rischia(day) && p.getRandom().nextInt(100) < 40) { // it should have been in the workshop: the brakes say so
			t.guasto = Manutenzione.Voce.FRENI;
		}
		TURNI.put(p.getUUID(), t);
		ItemStack helmet = new ItemStack(PersonaggiFeature.item(Accessorio.ELMO_POMPIERE));
		if (!p.getInventory().contains(o -> o.is(helmet.getItem()))) {
			p.getInventory().add(helmet);
		}
		meta(p, truck.getBlockX(), truck.getBlockZ(), K + "meta_mezzo");
		PhoneService.notify(p, Component.translatable(Pompieri.K + "mittente"), "comune", Component.translatable(K + "inizio"));
	}

	/** The pumper, by the kerb of the street before the station. */
	private static VehicleEntity mezzo(ServerLevel city, ServerPlayer p, Sedi.Sede s) {
		CityRepository.Loaded data = CityRepository.ready(s.bx(), s.bz());
		StreetHit hit = data == null ? null : Posto.via(data, s.mx(), s.mz(), 140);
		double[] park = hit == null ? null : RoadWalk.park(hit.road(), (int) Math.floor(s.mx()), (int) Math.floor(s.mz()));
		VehicleEntity v = park == null ? null : VehiclesFeature.type(VehicleType.AUTOPOMPA).create(city, EntitySpawnReason.EVENT);
		if (v == null) {
			return null;
		}
		v.snapTo(park[0], CityTerrain.surfaceY(city, park[0], park[1]), park[1], (float) park[2], 0f);
		v.setYBodyRot((float) park[2]);
		v.setYHeadRot((float) park[2]);
		v.setColor(Sedi.all().indexOf(s) % VehicleType.COLORS);
		VehiclesFeature.affida(v, p.getUUID());
		return city.addFreshEntity(v) ? v : null;
	}

	static void meta(ServerPlayer p, int x, int z, String label) {
		if (ServerPlayNetworking.canSend(p, Autisti.Meta.TYPE)) {
			ServerPlayNetworking.send(p, new Autisti.Meta(x, z, label, 0xFFC2201C));
		}
	}

	// ------------------------------------------------------------------ on duty

	/** Every second. */
	static void tick(ServerLevel city) {
		if (TURNI.isEmpty()) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock), now = city.getGameTime();
		double hour = CityCalendar.hour(clock);
		for (Iterator<Map.Entry<UUID, Turno>> i = Map.copyOf(TURNI).entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<UUID, Turno> e = i.next();
			Turno t = e.getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			VehicleEntity truck = city.getEntity(t.mezzo) instanceof VehicleEntity v ? v : null;
			if (p == null || p.level() != city) {
				if (truck == null || !passaMano(city, e.getKey(), t, truck)) {
					lascia(e.getKey(), t);
				}
				continue;
			}
			if (truck != null) {
				sale(city, p, t, truck, day, hour);
				double gone = Double.isNaN(t.ux) ? 0 : Math.hypot(truck.getX() - t.ux, truck.getZ() - t.uz);
				t.ux = truck.getX();
				t.uz = truck.getZ();
				if (gone > 0.2 && gone < 60) {
					Usure.guidato(city, t.sede, gone, null);
				}
			}
			double now24 = day * 24 + hour;
			if (now24 > t.fino + 3 || now24 >= t.fino && t.chiamata == null || truck != null && truck.brokenDown()) {
				finisce(p, city, truck != null && truck.brokenDown() ? "guasto" : "tardi");
				continue;
			}
			if (t.chiamata != null) {
				if (!Pompieri.ATTIVE.contains(t.chiamata)) {
					t.chiamata = null; // it could not be done, or it has been left: another one
					t.prossima = now + 100;
				} else if (truck != null && t.chiamata.stato == Pompieri.Stato.GUIDATA && t.chiamata.far(truck) < ACCANTO && truck.passo() < FERMO) {
					Pompieri.sulPosto(city, t.chiamata, truck);
					meta(p, 0, 0, "");
					p.sendSystemMessage(Component.translatable(K + "sul_posto", (now - t.partiti) / 20).withStyle(ChatFormatting.GREEN));
				}
			} else if (t.rientro) {
				if (truck != null && t.sede.km(truck.getX(), truck.getZ()) < 0.075 && truck.passo() < FERMO) {
					finisce(p, city, "fine");
				}
			} else if (!t.cerca && now >= t.prossima) {
				chiama(city, p, t, hour);
			}
		}
	}

	private static Equipaggio.Membro membro(ServerPlayer p) {
		return new Equipaggio.Membro(p.getUUID(), p.getGameProfile().name(), Equipaggio.grado(di(p), Carriere.di(p)));
	}

	/** Those aboard who are there, the driver first. */
	private static List<Equipaggio.Membro> equipaggio(ServerLevel city, ServerPlayer driver, Turno t) {
		List<Equipaggio.Membro> out = new ArrayList<>();
		out.add(membro(driver));
		for (UUID u : t.altri.keySet()) {
			ServerPlayer q = city.getServer().getPlayerList().getPlayer(u);
			if (q != null && q.level() == city) {
				out.add(membro(q));
			}
		}
		return out;
	}

	/** Whoever gets on the pumper with the course done, and has not done a shift yet, is one of the crew. */
	private static void sale(ServerLevel city, ServerPlayer driver, Turno t, VehicleEntity truck, long day, double hour) {
		for (net.minecraft.world.entity.Entity e : truck.getPassengers()) {
			if (!(e instanceof ServerPlayer q) || q == driver || t.altri.containsKey(q.getUUID()) || inTurno(q) || OSPITI.contains(q.getUUID())) {
				continue;
			}
			boolean trade = percheCarriera(q, day, hour) == null;
			if (!trade && perche(q, t.sede, day, hour) != null) {
				OSPITI.add(q.getUUID());
				q.sendSystemMessage(Component.translatable(K + "ospite").withStyle(ChatFormatting.GRAY));
				continue;
			}
			(trade ? FATTO_CARRIERA : FATTO).put(q.getUUID(), trade ? mio(Carriere.di(q), day, hour) : day);
			t.altri.put(q.getUUID(), new int[] {trade ? 1 : 0, 0});
			List<Equipaggio.Membro> aboard = equipaggio(city, driver, t);
			for (Equipaggio.Membro m : aboard) {
				ServerPlayer one = city.getServer().getPlayerList().getPlayer(m.chi());
				one.sendSystemMessage(Component.translatable(K + "equipaggio").withStyle(ChatFormatting.AQUA));
				for (String[] line : Equipaggio.appello(aboard)) {
					one.sendSystemMessage(Component.translatable(K + "ruolo." + line[0], line[1]).withStyle(ChatFormatting.AQUA));
				}
				if (Equipaggio.capo(aboard) == null) {
					one.sendSystemMessage(Component.translatable(K + "ruolo.capo_sede").withStyle(ChatFormatting.AQUA));
				}
				one.sendSystemMessage(Component.translatable(K + "ruolo.colleghi", Equipaggio.colleghi(aboard.size())).withStyle(ChatFormatting.AQUA));
			}
		}
	}

	/** The driver is gone: the first of the others takes the wheel, and the shift goes on. @return whether there is one */
	private static boolean passaMano(ServerLevel city, UUID gone, Turno t, VehicleEntity truck) {
		for (UUID u : List.copyOf(t.altri.keySet())) {
			ServerPlayer q = city.getServer().getPlayerList().getPlayer(u);
			if (q != null && q.level() == city) {
				int[] mine = t.altri.remove(u);
				Turno next = new Turno(t.mezzo, t.sede, t.day, city.getGameTime(), mine[0] == 1, t.fino);
				next.altri.putAll(t.altri);
				next.fatti = t.fatti;
				next.propri = mine[1];
				next.rientro = t.rientro;
				next.chiamata = t.chiamata;
				next.partiti = t.partiti;
				if (next.chiamata != null) {
					next.chiamata.guidatore = u;
				}
				TURNI.remove(gone);
				TURNI.put(u, next);
				VehiclesFeature.affida(truck, u);
				q.sendSystemMessage(Component.translatable(K + "guida_tu").withStyle(ChatFormatting.GOLD));
				if (next.chiamata != null && next.chiamata.stato == Pompieri.Stato.GUIDATA) {
					meta(q, next.chiamata.posto.x(), next.chiamata.posto.z(), Pompieri.K + "caso." + next.chiamata.posto.caso().id());
				}
				return true;
			}
		}
		return false;
	}

	/** Looks for the next call, aside, in the streets round the station. */
	private static void chiama(ServerLevel city, ServerPlayer p, Turno t, double hour) {
		t.cerca = true;
		long seed = city.getRandom().nextLong(), day = t.day;
		Util.backgroundExecutor().execute(() -> {
			Posto found = null;
			try {
				found = TurnoRicerca.cerca(t.sede, day, seed);
			} catch (RuntimeException e) {
				it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Turno a {}", t.sede.id(), e);
			}
			Posto at = found;
			city.getServer().execute(() -> {
				t.cerca = false;
				long now = city.getGameTime();
				if (at == null || TURNI.get(p.getUUID()) != t) {
					t.prossima = now + 200;
					return;
				}
				if (Radio.offre(city, at, p.getUUID())) { // somebody is at the radio of the operations room, and says who goes
					t.prossima = now + Radio.ASPETTA + 60;
					return;
				}
				assegna(city, p, t, at, "");
			});
		});
	}

	/** A crew goes to a call. @param who who has sent them, among the players; "" for the station */
	private static void assegna(ServerLevel city, ServerPlayer p, Turno t, Posto at, String who) {
		Comuni.Profilo town = Comuni.at(at.x(), at.z());
		t.chiamata = Pompieri.perTurno(city, at, town == null ? t.sede.comune() : town.id(), p.getUUID());
		t.partiti = city.getGameTime();
		meta(p, at.x(), at.z(), Pompieri.K + "caso." + at.caso().id());
		city.playSound(null, p.blockPosition(), VehiclesFeature.GONG_CASERMA, SoundSource.NEUTRAL, 1f, 1f);
		Component what = Component.translatable(Pompieri.K + "caso." + at.caso().id());
		PhoneService.notify(p, who.isEmpty() ? Component.translatable(Pompieri.K + "mittente") : Component.translatable(Pompieri.K + "radio.mittente", who), "comune", at.via().isEmpty() ? Component.translatable(K + "chiamata_vicino", what)
				: Component.translatable(K + "chiamata", what, at.via()));
	}

	/** The crews of players that are out: who drives, from which station, where they are, whether they could go to another call. For who is at the radio. */
	static List<Radio.Squadra> squadre(ServerLevel city) {
		List<Radio.Squadra> out = new ArrayList<>();
		TURNI.forEach((u, t) -> {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(u);
			if (p != null && p.level() == city) {
				out.add(new Radio.Squadra(u, p.getGameProfile().name(), t.sede.id(), p.getX(), p.getZ(), t.chiamata == null && !t.rientro && !t.cerca));
			}
		});
		return out;
	}

	/** Whether somebody is on a shift at the wheel or aboard. */
	static boolean manda(ServerLevel city, UUID driver, Posto at, String who) {
		Turno t = TURNI.get(driver);
		ServerPlayer p = city.getServer().getPlayerList().getPlayer(driver);
		if (t == null || p == null || p.level() != city || t.chiamata != null || t.rientro) {
			return false;
		}
		assegna(city, p, t, at, who);
		return true;
	}

	/** A call is over: the pay, one more to one's name, then the next or home. */
	static void finito(ServerPlayer p, Pompieri.Chiamata c) {
		Turno t = TURNI.get(p.getUUID());
		if (t == null || t.chiamata != c) {
			return;
		}
		t.chiamata = null;
		t.fatti++;
		t.propri++;
		if (p.level() instanceof ServerLevel there) {
			Usure.guidato(there, t.sede, 0, c.posto.caso());
		}
		conta(p, t, t.mestiere, t.propri, c);
		if (p.level() instanceof ServerLevel there) { // the others of the crew who were there, and have done something
			for (Map.Entry<UUID, int[]> e : t.altri.entrySet()) {
				ServerPlayer q = there.getServer().getPlayerList().getPlayer(e.getKey());
				if (q != null && q.level() == there && c.far(q) < 60 && c.lavoro.mani.getOrDefault(q.getUUID(), 0) > 0) {
					conta(q, t, e.getValue()[0] == 1, ++e.getValue()[1], c);
				}
			}
		}
		t.prossima = p.level().getGameTime() + 260;
		if (t.guasto != null && p.level() instanceof ServerLevel city && city.getEntity(t.mezzo) instanceof VehicleEntity v) { // what nobody has seen this morning: within the minute the shift is over
			Officina.siFerma(p, t.guasto);
			v.siFerma();
			return;
		}
		if (t.fatti >= Volontario.regole().chiamate()) {
			t.rientro = true;
			meta(p, t.sede.bx(), t.sede.bz(), K + "meta_sede");
			p.sendSystemMessage(Component.translatable(K + "rientro").withStyle(ChatFormatting.GRAY));
		}
	}

	/** A call to somebody's name: for a volunteer the pay, for who does it by trade one of those of the shift. */
	private static void conta(ServerPlayer p, Turno t, boolean trade, int done, Pompieri.Chiamata c) {
		if (trade) {
			p.sendSystemMessage(Component.translatable(K + "fatto_mestiere", done, Volontario.regole().chiamate()).withStyle(ChatFormatting.GREEN));
			Carriere.intervento(p, c.posto.caso(), t.day * 31 + t.fatti);
			return;
		}
		Volontario before = di(p), after = (before == null ? Volontario.ISCRITTO : before).intervenuto();
		p.setAttached(VOLONTARIO, after);
		long pay = Volontario.regole().paga();
		EconomyService.earn(p, pay, true, "trapani_mafia.ledger.vigile_volontario", "Vigili del fuoco");
		p.sendSystemMessage(Component.translatable(K + "fatto", Money.format(pay), after.interventi()).withStyle(ChatFormatting.GREEN));
		if (after.caposquadra() && (before == null || !before.caposquadra())) {
			p.sendSystemMessage(Component.translatable(K + "caposquadra").withStyle(ChatFormatting.GOLD));
		}
	}

	private static void finisce(ServerPlayer p, ServerLevel city, String how) {
		Turno t = TURNI.get(p.getUUID());
		if (t == null) { // one of the crew goes home before the others
			for (Turno o : TURNI.values()) {
				int[] mine = o.altri.remove(p.getUUID());
				if (mine != null) {
					p.sendSystemMessage(Component.translatable(K + how, mine[1]).withStyle(ChatFormatting.GRAY));
					if (mine[0] == 1) {
						Carriere.smonta(p, mine[1], Volontario.regole().chiamate());
					}
				}
			}
			return;
		}
		if (p.getVehicle() != null && p.getVehicle().getUUID().equals(t.mezzo)) {
			p.stopRiding();
		}
		lascia(p.getUUID(), t);
		meta(p, 0, 0, "");
		p.sendSystemMessage(Component.translatable(K + how, t.fatti).withStyle(ChatFormatting.GRAY));
		if (t.mestiere) {
			Carriere.smonta(p, t.propri, Volontario.regole().chiamate());
		}
		for (Map.Entry<UUID, int[]> e : t.altri.entrySet()) {
			ServerPlayer q = city.getServer().getPlayerList().getPlayer(e.getKey());
			if (q == null) {
				continue;
			}
			if (q.getVehicle() != null && q.getVehicle().getUUID().equals(t.mezzo)) {
				q.stopRiding();
			}
			q.sendSystemMessage(Component.translatable(K + how, e.getValue()[1]).withStyle(ChatFormatting.GRAY));
			if (e.getValue()[0] == 1) {
				Carriere.smonta(q, e.getValue()[1], Volontario.regole().chiamate());
			}
		}
	}

	/** The pumper goes back; what was being done is done by others. */
	private static void lascia(UUID who, Turno t) {
		TURNI.remove(who);
		OSPITI.clear();
		if (t.chiamata != null) {
			t.chiamata.guidatore = null;
			t.chiamata.lasciata = true;
		}
		VehiclesFeature.ritira(t.mezzo);
	}
}
