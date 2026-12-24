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

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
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
		int fatti;
		boolean cerca, rientro;
		long prossima, partiti;
		Pompieri.Chiamata chiamata;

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
	}

	static Volontario di(ServerPlayer p) {
		return p.getAttached(VOLONTARIO);
	}

	static boolean inTurno(ServerPlayer p) {
		return TURNI.containsKey(p.getUUID());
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
			if (p == null || p.level() != city) {
				lascia(e.getKey(), t);
				continue;
			}
			VehicleEntity truck = city.getEntity(t.mezzo) instanceof VehicleEntity v ? v : null;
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
				Comuni.Profilo town = Comuni.at(at.x(), at.z());
				t.chiamata = Pompieri.perTurno(city, at, town == null ? t.sede.comune() : town.id(), p.getUUID());
				t.partiti = now;
				meta(p, at.x(), at.z(), Pompieri.K + "caso." + at.caso().id());
				city.playSound(null, p.blockPosition(), VehiclesFeature.GONG_CASERMA, SoundSource.NEUTRAL, 1f, 1f);
				Component what = Component.translatable(Pompieri.K + "caso." + at.caso().id());
				PhoneService.notify(p, Component.translatable(Pompieri.K + "mittente"), "comune", at.via().isEmpty() ? Component.translatable(K + "chiamata_vicino", what)
						: Component.translatable(K + "chiamata", what, at.via()));
			});
		});
	}

	/** A call is over: the pay, one more to one's name, then the next or home. */
	static void finito(ServerPlayer p, Pompieri.Chiamata c) {
		Turno t = TURNI.get(p.getUUID());
		if (t == null || t.chiamata != c) {
			return;
		}
		t.chiamata = null;
		t.fatti++;
		if (t.mestiere) {
			p.sendSystemMessage(Component.translatable(K + "fatto_mestiere", t.fatti, Volontario.regole().chiamate()).withStyle(ChatFormatting.GREEN));
			Carriere.intervento(p, c.posto.caso(), t.day * 31 + t.fatti);
		} else {
			Volontario before = di(p), after = (before == null ? Volontario.ISCRITTO : before).intervenuto();
			p.setAttached(VOLONTARIO, after);
			long pay = Volontario.regole().paga();
			EconomyService.earn(p, pay, true, "trapani_mafia.ledger.vigile_volontario", "Vigili del fuoco");
			p.sendSystemMessage(Component.translatable(K + "fatto", Money.format(pay), after.interventi()).withStyle(ChatFormatting.GREEN));
			if (after.caposquadra() && !before.caposquadra()) {
				p.sendSystemMessage(Component.translatable(K + "caposquadra").withStyle(ChatFormatting.GOLD));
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

	private static void finisce(ServerPlayer p, ServerLevel city, String how) {
		Turno t = TURNI.get(p.getUUID());
		if (t == null) {
			return;
		}
		if (p.getVehicle() != null && p.getVehicle().getUUID().equals(t.mezzo)) {
			p.stopRiding();
		}
		lascia(p.getUUID(), t);
		meta(p, 0, 0, "");
		p.sendSystemMessage(Component.translatable(K + how, t.fatti).withStyle(ChatFormatting.GRAY));
		if (t.mestiere) {
			Carriere.smonta(p, t.fatti, Volontario.regole().chiamate());
		}
	}

	/** The pumper goes back; what was being done is done by others. */
	private static void lascia(UUID who, Turno t) {
		TURNI.remove(who);
		if (t.chiamata != null) {
			t.chiamata.guidatore = null;
			t.chiamata.lasciata = true;
		}
		VehiclesFeature.ritira(t.mezzo);
	}
}
