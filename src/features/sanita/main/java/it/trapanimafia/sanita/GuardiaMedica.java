package it.trapanimafia.sanita;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.pompieri.Posto;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Reparti.Sala;
import it.trapanimafia.sanita.Territorio.Punto;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityLocator.StreetHit;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The out-of-hours doctors (phase 27 [OS-34]): at night and on holidays one of them is at each of their points, beside the emergency rooms and in the cabins of the towns that have no hospital; whoever cannot go out calls, and one of them
 * comes to the door with a bag. For what is grave they are the first to call the 118. Server thread.
 */
final class GuardiaMedica {
	/** Somebody a doctor is on the way to. */
	private static final class Visita {
		final UUID malato;
		long quando;
		int passo;
		UUID medico;
		VehicleEntity auto;

		Visita(UUID who, long when) {
			malato = who;
			quando = when;
		}
	}

	private static final Map<UUID, Visita> VISITE = new HashMap<>();
	/** How long the doctor walks at the most before being at the door all the same. */
	private static final int CAMMINA = 420;

	private GuardiaMedica() {
	}

	static void clear() {
		VISITE.clear();
	}

	private static final java.util.function.Predicate<Resident> MEDICI = r -> Custodi.ADULTI.test(r) && r.profession() == Profession.MEDICO;

	/** The room of a hospital where they receive: the surgery nearest to the door of the emergency room. */
	static Sala stanza(Presidio p) {
		return Reparti.per(p, Stanza.AMBULATORIO, p.ps()[0], p.ps()[1]).stream().filter(s -> !s.lavora().isEmpty()).findFirst().orElse(null);
	}

	// ------------------------------------------------------------------ at their points

	/** Every two seconds. */
	static void tick(ServerLevel city, long day, double hour) {
		for (Punto p : Territorio.punti()) {
			if (!Territorio.aperto(p, day, hour)) {
				continue;
			}
			Gesto habit = hour > 1 && hour < 6 ? Gesto.LEGGE : Gesto.SCRIVE;
			if (!p.presidio().isEmpty()) {
				Sala room = stanza(Presidio.di(p.presidio()));
				if (room != null) {
					Reparti.Posto at = room.lavora().getFirst();
					medico(city, p, at.x(), at.y(), at.z(), at.way(), habit);
				}
			} else {
				Postazione at = Postazione.di(p.cabina());
				if (!it.trapanimafia.world.Arrivo.qualcuno(city, at.x(), at.z(), 300)) {
					continue;
				}
				int[] seat = Cabina118.punto(at.x(), at.z(), at.way(), 3, 2);
				medico(city, p, seat[0], CityTerrain.standY(at.x(), at.z()), seat[1], at.way() + 1 & 3, habit);
			}
		}
	}

	private static void medico(ServerLevel city, Punto p, int x, double y, int z, int way, Gesto habit) {
		String key = "guardia/" + p.id();
		if (Custodi.tiene(city, key, 9_000, MEDICI, x, y, z, way, Abito.MEDICO, null, null, habit) == null && Custodi.chi(key) == null) {
			Custodi.tiene(city, key + "/2", 6_000, Custodi.ADULTI, x, y, z, way, Abito.MEDICO, null, null, habit); // no doctor lives near: one who does another job says so nowhere
		}
	}

	// ------------------------------------------------------------------ to the door

	/** Why nobody can come now, as the end of a key; null when somebody can. */
	static String perche(ServerPlayer p) {
		Salute s = SaluteServer.di(p);
		long day = Cure.giorno(p);
		double hour = Cure.ora(p);
		if (VISITE.containsKey(p.getUUID())) {
			return "gia";
		}
		if (s.cosa() == null || s.curato()) {
			return "sano";
		}
		if (!Territorio.guardiaAperta(day, hour)) {
			return "chiusa";
		}
		Punto near = Territorio.vicino(p.getX(), p.getZ(), day, hour);
		return near == null || near.km(p.getX(), p.getZ()) * 1000 > Territorio.numero("guardia", "raggio") ? "lontana" : Accoglienza.inCorso(p) || Soccorsi.di(p.getUUID()) != null ? "curato" : null;
	}

	/** The call: for what is grave the doctor calls the 118 at once; for the rest one comes. */
	static void chiama(ServerPlayer p) {
		String why = perche(p);
		Component from = Cure.t("mittente.guardia");
		if (why != null) {
			PhoneService.notify(p, from, "asp", Cure.t("guardia.no." + why));
			return;
		}
		Condizione c = SaluteServer.di(p).cosa();
		if (c.livello() <= 2) {
			PhoneService.notify(p, from, "asp", Cure.t("guardia.grave"));
			Soccorsi.chiama(p, null, c.id(), false);
			return;
		}
		int wait = (int) Territorio.numero("guardia", "attesa");
		VISITE.put(p.getUUID(), new Visita(p.getUUID(), p.level().getGameTime() + wait));
		PhoneService.notify(p, from, "asp", Cure.t("guardia.arriva", 20 + wait / 40));
	}

	/** Every half a second. */
	static void visite(ServerLevel city) {
		long now = city.getGameTime();
		for (Iterator<Visita> i = VISITE.values().iterator(); i.hasNext(); ) {
			Visita v = i.next();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(v.malato);
			if (p == null || p.level() != city || now >= v.quando && passo(city, p, v, now)) {
				CittadinoEntity e = v.medico == null ? null : ResidentsFeature.director().entityOf(v.medico);
				if (e != null) {
					e.pinnedUntil = now + 160;
					CitizenAccessories.release(e);
				}
				if (v.auto != null) {
					v.auto.discard();
				}
				i.remove();
			}
		}
	}

	/** @return whether it is over */
	private static boolean passo(ServerLevel city, ServerPlayer p, Visita v, long now) {
		if (Accoglienza.inCorso(p) || Soccorsi.di(p.getUUID()) != null) {
			return true;
		}
		CittadinoEntity e = v.medico == null ? null : ResidentsFeature.director().entityOf(v.medico);
		long gone = now - v.quando;
		switch (v.passo) {
			case 0 -> {
				Resident r = Custodi.scegli("guardia/visita/" + Cure.giorno(p), p.getX(), p.getZ(), 9_000, MEDICI);
				if (r == null) {
					r = Custodi.scegli("guardia/visita/" + Cure.giorno(p), p.getX(), p.getZ(), 6_000, Custodi.ADULTI);
				}
				e = r == null ? null : entra(city, p, v, r);
				if (e == null) { // nobody could come: they speak on the telephone
					PhoneService.notify(p, Cure.t("mittente.guardia"), "asp", Cure.t("guardia.telefono"));
					visita(p, null);
					return true;
				}
				v.medico = r.id();
				v.passo = 1;
				v.quando = now;
				city.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.8f, 1.2f);
				p.sendSystemMessage(Cure.t("guardia.suona").copy().withStyle(ChatFormatting.AQUA));
			}
			case 1 -> {
				if (e == null) {
					return gone > 60;
				}
				vesti(e);
				e.pinnedUntil = now + 300;
				e.setTarget(p.getBlockX(), p.getBlockZ(), e.resident().activity, 1);
				if (e.distanceTo(p) < 3.6 || gone > CAMMINA) {
					if (e.distanceTo(p) > 6) {
						BlockPos by = accanto(city, p);
						e.stopRiding();
						e.snapTo(by.getX() + 0.5, by.getY(), by.getZ() + 0.5, e.getYRot(), 0);
					}
					v.passo = 2;
					v.quando = now;
				}
			}
			default -> {
				if (e == null) {
					visita(p, null);
					return true;
				}
				e.pinnedUntil = now + 300;
				e.face(p, 20);
				if (gone == 10) {
					dice(e, "guardia.dice.arrivo");
				} else if (gone == 70) {
					e.gesture(Gesto.SOCCORRE);
					dice(e, "guardia.dice.guarda");
				} else if (gone == 140) {
					visita(p, e);
				}
				return gone > 220;
			}
		}
		return false;
	}

	private static void vesti(CittadinoEntity e) {
		CitizenAccessories.part(e, Abito.CIVILE, null, Accessorio.BORSA_AVVOCATO, null, null);
	}

	private static void dice(CittadinoEntity e, String key) {
		String k = Cure.K + key;
		e.say(ModLang.text(ModLang.SICILIAN, k), ModLang.text(ModLang.ITALIAN, k), ModLang.text(ModLang.ENGLISH, k), 80);
	}

	/** From a small car in the street, when one is on the ground floor; before the door, up the stairs. */
	private static CittadinoEntity entra(ServerLevel city, ServerPlayer p, Visita v, Resident r) {
		CityRepository.Loaded data = CityRepository.ready(p.getBlockX(), p.getBlockZ());
		if (data != null && Math.abs(p.getY() - CityTerrain.standY(p.getX(), p.getZ())) < 1.6) {
			StreetHit hit = Posto.via(data, p.getX(), p.getZ(), 48);
			double[] at = hit == null ? null : RoadWalk.park(hit.road(), p.getBlockX(), p.getBlockZ());
			if (at != null && Math.hypot(at[0] - p.getX(), at[1] - p.getZ()) > 6) {
				CittadinoEntity e = ResidentsFeature.director().materializeAt(city, r, new BlockPos((int) Math.floor(at[0]), CityTerrain.standY((int) Math.floor(at[0]), (int) Math.floor(at[1])), (int) Math.floor(at[1])), 900);
				if (e != null) {
					VehicleEntity car = VehiclesFeature.type(VehicleType.UTILITARIA).create(city, EntitySpawnReason.EVENT);
					if (car != null) {
						car.setParked(true);
						car.setColor(2);
						car.snapTo(at[0], CityTerrain.surfaceY(city, at[0], at[1]), at[1], (float) at[2], 0f);
						car.setYBodyRot((float) at[2]);
						car.setYHeadRot((float) at[2]);
						if (city.addFreshEntity(car)) {
							v.auto = car;
						}
					}
					return e;
				}
			}
		}
		BlockPos by = accanto(city, p);
		return ResidentsFeature.director().placeAt(city, r, new it.trapanimafia.world.signals.Premises.Spot(by.getX(), by.getY(), by.getZ(), 0, false), 900);
	}

	/** A free place a few steps from somebody, that one can walk to: the farthest behind them within five. */
	static BlockPos accanto(ServerLevel city, ServerPlayer p) {
		BlockPos from = p.blockPosition(), best = from;
		double look = Math.toRadians(p.getYRot()), worth = -9;
		Set<BlockPos> seen = new HashSet<>(Set.of(from));
		ArrayDeque<BlockPos> next = new ArrayDeque<>(List.of(from));
		while (!next.isEmpty()) {
			BlockPos at = next.poll();
			double dx = at.getX() - from.getX(), dz = at.getZ() - from.getZ(), far = Math.hypot(dx, dz);
			double ahead = far < 0.5 ? 1 : (-Math.sin(look) * dx + Math.cos(look) * dz) / far, w = far < 1.5 ? -8 : far - ahead * 3;
			if (w > worth) {
				worth = w;
				best = at;
			}
			for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
				for (int up = -1; up <= 1; up++) {
					BlockPos to = at.relative(d).above(up);
					if (Math.hypot(to.getX() - from.getX(), to.getZ() - from.getZ()) <= 5 && !seen.contains(to) && passa(city, to) && passa(city, to.above()) && !city.getBlockState(to.below()).getCollisionShape(city, to.below()).isEmpty()) {
						seen.add(to);
						next.add(to);
					}
				}
			}
		}
		return best;
	}

	private static boolean passa(ServerLevel city, BlockPos at) {
		return city.getBlockState(at).getCollisionShape(city, at).isEmpty() && city.getFluidState(at).isEmpty();
	}

	// ------------------------------------------------------------------ what a doctor does

	/** A doctor who is no hospital: what is small is seen to there and then, for what needs an examination one is given a note, for what is grave the 118 is called. @return the end of the key of what is said */
	static String visita(ServerPlayer p, CittadinoEntity e) {
		Salute s = SaluteServer.di(p);
		Condizione c = s.cosa();
		String said;
		if (c == null || s.curato()) {
			said = "sano";
		} else if (c.livello() <= 2) {
			said = "grave";
			Soccorsi.chiama(p, null, c.id(), false);
		} else if (c.livello() == 3) {
			said = "invio";
			Cure.metti(p, Cure.di(p).conBiglietto(Cure.giorno(p)));
			UUID id = p.getUUID();
			Scelte.chiedi(p, Cure.t("invio.titolo"), Cure.t("invio.testo"), List.of(new Scelte.Opzione(Cure.t("invio.ambulanza"), q -> {
				Condizione now = SaluteServer.di(q).cosa();
				if (now != null && q.getUUID().equals(id)) {
					Soccorsi.chiama(q, null, now.id(), false);
				}
			}), new Scelte.Opzione(Cure.t("invio.da_solo"), q -> {
				Presidio near = Destinazione.da_solo(SaluteServer.di(q).cosa(), q.getX(), q.getZ(), Cure.giorno(q));
				if (near != null) {
					it.trapanimafia.realestate.Pagine.portami(q, Component.literal(near.nome()), near.ps()[0], near.ps()[1]);
				}
			})));
		} else {
			said = "curato";
			long day = Cure.giorno(p);
			s = s.curata(SaluteServer.ora(p));
			SaluteServer.metti(p, c.cura().isEmpty() ? s : s.prescritta(c.cura(), day));
			SaluteServer.dici(p);
		}
		if (e != null) {
			e.gesture(said.equals("curato") ? Gesto.SCRIVE : Gesto.INDICA);
			dice(e, "medico.dice." + said);
		} else {
			p.sendSystemMessage(Cure.t("medico.dice." + said));
		}
		return said;
	}
}
