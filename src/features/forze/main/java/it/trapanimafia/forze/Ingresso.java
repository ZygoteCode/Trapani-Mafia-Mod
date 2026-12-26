package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.justice.CrimeKind;
import it.trapanimafia.justice.JusticeService;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Contorno;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The gate of a military zone (phase 28 [FA-5]): the sentry before the box, who speaks to whoever comes near and says it again; whoever is inside without a reason is walked out, and the third time in a day the Carabinieri know of it.
 * Nobody is touched and nobody shows anything they carry. Server thread.
 */
public final class Ingresso {
	private static final String K = "trapani_mafia.forze.sentinella.";
	/** How far over the ground one is passing by and not in. */
	private static final double IN_ARIA = 26;
	private static final int RIPETE = 500;
	/** Where the sentry stands, and who is walked out is left: beside the gate, on the side of the street. */
	private static final int POSTO_U = 5, POSTO_V = 2, FUORI_U = 6, FUORI_V = -3;

	/** What has been said to somebody, and since when they are inside. */
	private static final class Stato {
		long avviso = Long.MIN_VALUE / 2, richiamo = Long.MIN_VALUE / 2, dentro = Long.MIN_VALUE;
		long giorno = Long.MIN_VALUE;
		int volte;
	}

	/** Who may go in, and when: whoever serves, whoever comes on a day the yard is open. */
	@FunctionalInterface
	public interface Passa {
		boolean puo(ServerPlayer p, Zona zona, long day, double hour);
	}

	private static final Map<UUID, Stato> STATI = new HashMap<>();
	private static final List<Passa> PASSANO = new CopyOnWriteArrayList<>();

	private Ingresso() {
	}

	static void clear() {
		STATI.clear();
	}

	public static void passa(Passa who) {
		PASSANO.add(who);
	}

	public static boolean puo(ServerPlayer p, Zona zona, long day, double hour) {
		return p.isCreative() || p.isSpectator() || PASSANO.stream().anyMatch(q -> q.puo(p, zona, day, hour));
	}

	/** The outline somebody is inside of, or null; never waits for a square of the province to be read. */
	static Contorno dentro(double x, double z) {
		CityRepository.Loaded l = CityRepository.ready((int) Math.floor(x), (int) Math.floor(z));
		if (l != null) {
			for (Contorno c : ZoneMilitari.contorni(l.data())) {
				if (c.forma().contains(x * 10, z * 10)) {
					return c;
				}
			}
		}
		return null;
	}

	/** Every half second. */
	static void tick(ServerLevel city) {
		if (!Sistema.ZONE.acceso()) {
			return;
		}
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock), now = city.getGameTime();
		double hour = CityCalendar.hour(clock);
		if (now % 20 < 10) {
			for (Zona z : ZoneMilitari.aperte()) {
				guardia(city, z, day, hour);
			}
		}
		for (ServerPlayer p : List.copyOf(city.players())) {
			Contorno in = dentro(p.getX(), p.getZ());
			Zona zone = in != null ? in.zona() : ZoneMilitari.varco((int) Math.floor(p.getX()), (int) Math.floor(p.getZ()), 16);
			Passo step = zone == null || p.getY() - CityTerrain.terrainY((int) Math.floor(p.getX()), (int) Math.floor(p.getZ())) > IN_ARIA ? Passo.LONTANO : Passo.di(zone, p.getX(), p.getZ(), in != null);
			if (step == Passo.LONTANO && !STATI.containsKey(p.getUUID())) {
				continue;
			}
			Stato s = STATI.computeIfAbsent(p.getUUID(), k -> new Stato());
			if (step != Passo.DENTRO) {
				s.dentro = Long.MIN_VALUE;
			}
			if (step == Passo.LONTANO || puo(p, zone, day, hour)) {
				s.dentro = Long.MIN_VALUE;
				continue;
			}
			switch (step) {
				case AVVISO -> {
					if (now - s.avviso > RIPETE) {
						s.avviso = now;
						dice(city, zone, p, "avviso", (int) Math.floorMod(now / RIPETE, 4L));
					}
				}
				case RICHIAMO -> {
					if (now - s.richiamo > RIPETE / 2) {
						s.richiamo = now;
						s.avviso = now;
						dice(city, zone, p, "richiamo", (int) Math.floorMod(now / RIPETE, 3L));
					}
				}
				case DENTRO -> {
					if (s.dentro == Long.MIN_VALUE) {
						s.dentro = now;
						dice(city, zone, p, "dentro", (int) Math.floorMod(now / RIPETE, 3L));
						p.sendOverlayMessage(Component.translatable(K + "fuori_di_qui").withStyle(ChatFormatting.YELLOW));
					} else if (now - s.dentro > Passo.PAZIENZA) {
						s.dentro = Long.MIN_VALUE;
						accompagna(city, in, p);
						s.volte = s.giorno == day ? s.volte + 1 : 1;
						s.giorno = day;
						if (s.volte == Passo.VOLTE) {
							p.sendSystemMessage(Component.translatable(K + "segnalato").withStyle(ChatFormatting.GRAY));
							JusticeService.report(p, CrimeKind.INGRESSO_ABUSIVO.id(), CrimeKind.INGRESSO_ABUSIVO.severity(), 1, false);
						}
					}
				}
				default -> {
				}
			}
		}
		STATI.keySet().removeIf(id -> city.getServer().getPlayerList().getPlayer(id) == null);
	}

	/** The sentry says it, or a voice from the yard where no sentry can be seen. */
	private static void dice(ServerLevel city, Zona zone, ServerPlayer p, String what, int which) {
		CittadinoEntity guard = sentinella(zone);
		if (guard != null && guard.distanceTo(p) < 24) {
			Spoken.key(K + what + "." + which).aloud(guard, 90);
			guard.face(p, 120);
			if (!what.equals("avviso")) {
				guard.gesture(Gesto.INDICA);
			}
		} else {
			p.sendSystemMessage(Component.translatable(K + "voce", Component.translatable(K + what + "." + which)).withStyle(ChatFormatting.GRAY));
		}
	}

	static CittadinoEntity sentinella(Zona zone) {
		UUID who = Custodi.chi("sentinella/" + zone.id());
		return who == null ? null : ResidentsFeature.director().entityOf(who);
	}

	/** Keeps somebody at the gate while a player is near. */
	private static void guardia(ServerLevel city, Zona zone, long day, double hour) {
		int x = zone.x(POSTO_U, POSTO_V), z = zone.z(POSTO_U, POSTO_V);
		if (city.players().stream().noneMatch(p -> Math.abs(p.getX() - x) < 60 && Math.abs(p.getZ() - z) < 60)) {
			return;
		}
		String key = "sentinella/" + zone.id();
		Resident who = Organico.guardia(zone, Orario.guardia(day, hour));
		UUID now = Custodi.chi(key);
		if (who != null && now != null && !now.equals(who.id())) {
			Custodi.lascia(key); // the guard changes
		}
		double y = CityTerrain.standY(x, z);
		boolean air = zone.tipo() == ZoneMilitari.Tipo.AEROPORTO;
		Abito dress = air ? Abito.AVIERE : Abito.MIMETICA;
		Accessorio head = air ? Accessorio.BUSTINA_AVIERE : zone.tipo() == ZoneMilitari.Tipo.REGGIMENTO ? Accessorio.FEZ_BERSAGLIERE : Accessorio.BERRETTO_MIMETICO;
		if (who != null) {
			Custodi.tieni(city, key, who, x, y, z, zone.way(2), dress, head, null, Gesto.MANI_DIETRO);
		} else {
			Custodi.tiene(city, key, 9_000, r -> Custodi.ADULTI.test(r) && r.identity().age() <= 38, x, y, z, zone.way(2), dress, head, null, Gesto.MANI_DIETRO);
		}
	}

	/** Leaves somebody outside: by the gate, or beyond the nearest stretch of the fence where there is none. */
	static void accompagna(ServerLevel city, Contorno in, ServerPlayer p) {
		double[] out = in.zona().aperta() ? new double[] {in.zona().x(FUORI_U, FUORI_V) + 0.5, in.zona().z(FUORI_U, FUORI_V) + 0.5} : uscita(in.forma(), p.getX(), p.getZ());
		if (p.getVehicle() != null) {
			p.stopRiding();
		}
		p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, true, false));
		float yaw = in.zona().aperta() ? in.zona().yaw(2) : p.getYRot();
		p.teleportTo(city, out[0], CityTerrain.surfaceY(city, out[0], out[1]), out[1], Set.of(), yaw, 0, false);
		p.sendSystemMessage(Component.translatable(K + "accompagnato").withStyle(ChatFormatting.GRAY));
	}

	/** The nearest point outside an outline, three blocks beyond it. Pure. */
	static double[] uscita(Polygon2 shape, double x, double z) {
		double best = Double.MAX_VALUE, bx = x, bz = z;
		int[] xs = shape.ringX(0), zs = shape.ringZ(0);
		for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
			double ax = xs[j] / 10.0, az = zs[j] / 10.0, ex = xs[i] / 10.0 - ax, ez = zs[i] / 10.0 - az, len = Math.hypot(ex, ez);
			if (len < 0.5) {
				continue;
			}
			double t = Math.clamp(((x - ax) * ex + (z - az) * ez) / (len * len), 0.02, 0.98), qx = ax + t * ex, qz = az + t * ez, d = Math.hypot(qx - x, qz - z);
			if (d < best) {
				// across the fence, on the side where one is out
				double nx = -ez / len * 3, nz = ex / len * 3;
				boolean other = shape.contains((qx + nx) * 10, (qz + nz) * 10);
				best = d;
				bx = other ? qx - nx : qx + nx;
				bz = other ? qz - nz : qz + nz;
			}
		}
		return new double[] {bx, bz};
	}
}
