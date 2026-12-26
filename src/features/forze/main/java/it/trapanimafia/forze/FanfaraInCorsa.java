package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.forze.Fanfara.Fase;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.route.Closures;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** The band in the street (phase 28 [FA-13]): {@link Fanfara} says where it is, here the four rows are put there while somebody can see them, with the music that goes along, the people on the pavement with their paper flags, the cars that wait. Server thread. */
final class FanfaraInCorsa {
	private static final String K = "trapani_mafia.forze.fanfara.";
	private static final double VEDE = 96, LASCIA = 124;
	/** How long the tune of the run is, in ticks: forty-eight steps. */
	private static final int GIRO = 320;

	private static final Schiera[] FILE = new Schiera[Fanfara.FILE];
	private static final UUID[] CHI = new UUID[Fanfara.PERSONE];
	private static Fase prima = Fase.NIENTE;
	private static long musica = Long.MIN_VALUE;
	private static boolean chiuse;
	private static final Set<UUID> DETTO = new HashSet<>();

	private FanfaraInCorsa() {
	}

	static void clear() {
		java.util.Arrays.fill(FILE, null);
		java.util.Arrays.fill(CHI, null);
		prima = Fase.NIENTE;
		musica = Long.MIN_VALUE;
		chiuse = false;
		DETTO.clear();
	}

	/** Every tick. */
	static void tick(ServerLevel city, long now) {
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Fanfara f = Sistema.CERIMONIE.acceso() && Fanfara.oggi(day, hour) ? Fanfara.di(CityRepository.get()) : null;
		Fase phase = f == null ? Fase.NIENTE : f.fase(hour);
		if (phase == Fase.NIENTE) {
			if (prima != Fase.NIENTE) {
				via(city);
				strade(null);
				prima = Fase.NIENTE;
			}
			if (f != null && now % 20 == 9) {
				pubblico(city, f, hour);
			}
			return;
		}
		double[] head = f.fila(hour, 0);
		double far = city.players().stream().mapToDouble(p -> Math.hypot(p.getX() - head[0], p.getZ() - head[1])).min().orElse(9999);
		boolean here = FILE[0] != null;
		if (far > (here ? LASCIA : VEDE)) {
			if (here) {
				via(city);
			}
		} else {
			schiera(city, f, hour, now);
			if (phase != Fase.SCHIERATA) {
				suona(city, phase, now);
			}
		}
		if (now % 20 == 9) {
			pubblico(city, f, hour);
			strade(head);
			for (ServerPlayer p : city.players()) {
				if (Math.hypot(p.getX() - head[0], p.getZ() - head[1]) < 26 && DETTO.add(p.getUUID())) {
					p.sendSystemMessage(Component.translatable(K + "arriva").withStyle(ChatFormatting.GOLD));
				}
			}
		}
		prima = phase;
	}

	private static void strade(double[] head) {
		CityRepository.Loaded l = head == null ? null : CityRepository.get();
		if (l != null || chiuse) {
			Closures.passing("fanfara", l == null ? Set.of() : Closures.intorno(l, head[0], head[1], 30));
			chiuse = l != null;
		}
	}

	/** The four rows where the clock wants them, and whoever is missing brought to their place. */
	private static void schiera(ServerLevel city, Fanfara f, double hour, long now) {
		boolean runs = f.corre(hour);
		int brought = 0;
		for (int row = 0; row < FILE.length; row++) {
			double[] at = f.fila(hour, row);
			Schiera s = FILE[row];
			double y = CityTerrain.surfaceY(city, at[0], at[1]);
			if (s == null || s.isRemoved()) {
				s = ForzeFeature.SCHIERA.create(city, EntitySpawnReason.EVENT);
				if (s == null) {
					return;
				}
				s.forma(Fanfara.PER_FILA, 1);
				s.snapTo(at[0], y, at[1], (float) at[2], 0);
				city.addFreshEntity(s);
				FILE[row] = s;
			}
			s.passo(runs ? Schiera.Passo.CORSA : Schiera.Passo.FERMO);
			float yaw = s.tickCount < 2 ? (float) at[2] : net.minecraft.util.Mth.approachDegrees(s.getYRot(), (float) at[2], 7);
			s.tiene(at[0], s.tickCount < 2 || Math.abs(s.getY() - y) > 2 ? y : s.getY() + (y - s.getY()) * 0.25, at[1], yaw);
			if (now % 5 != 1) {
				continue;
			}
			for (int k = 0; k < Fanfara.PER_FILA; k++) {
				int n = row * Fanfara.PER_FILA + k;
				CittadinoEntity e = CHI[n] == null ? null : ResidentsFeature.director().entityOf(CHI[n]);
				if (e == null || e.getVehicle() != s) {
					if (s.getPassengers().size() != k || brought++ >= 3) {
						break; // in order, or the places would change
					}
					e = porta(city, n, s);
					if (e == null) {
						break;
					}
				}
				e.pinnedUntil = city.getGameTime() + 400;
				e.lastConversationTick = city.getGameTime() + 400;
				CitizenAccessories.part(e, Abito.BERSAGLIERE, Accessorio.CAPPELLO_PIUMATO, Fanfara.strumento(n), null, f.fase(hour) == Fase.SCHIERATA ? Gesto.SULL_ATTENTI : Fanfara.gesto(n));
			}
		}
	}

	/** One of those of the barracks, always the same for a place; a neighbour of the right age where nobody of the census is there. */
	private static CittadinoEntity porta(ServerLevel city, int n, Schiera s) {
		List<Resident> all = Organico.di(ZoneMilitari.di("giannettino"));
		int number = Fanfara.numero(n);
		Resident r = CHI[n] != null ? ResidentsFeature.resident(CHI[n]) : number < all.size() ? all.get(number) : Custodi.scegli("fanfara/" + n, s.getX(), s.getZ(), 9_000, q -> Custodi.ADULTI.test(q) && q.identity().age() <= 40);
		if (r == null || !r.alive) {
			CHI[n] = null;
			return null;
		}
		CittadinoEntity e = ResidentsFeature.director().entityOf(r.id());
		if (e == null) {
			e = ResidentsFeature.director().materializeAt(city, r, s.blockPosition(), 1200);
		}
		if (e == null) {
			return null;
		}
		CHI[n] = r.id();
		e.standUp();
		e.getNavigation().stop();
		return e.startRiding(s, true, true) ? e : null;
	}

	private static void via(ServerLevel city) {
		for (int n = 0; n < CHI.length; n++) {
			CittadinoEntity e = CHI[n] == null || ResidentsFeature.director() == null ? null : ResidentsFeature.director().entityOf(CHI[n]);
			if (e != null) {
				e.stopRiding();
				e.pinnedUntil = Long.MIN_VALUE;
				CitizenAccessories.release(e);
			}
			CHI[n] = null;
		}
		for (int k = 0; k < FILE.length; k++) {
			if (FILE[k] != null) {
				FILE[k].discard();
				FILE[k] = null;
			}
		}
		musica = Long.MIN_VALUE;
	}

	/** The music goes with the first row: the tune of the run again and again, the two pieces once each where they stand. */
	private static void suona(ServerLevel city, Fase phase, long now) {
		Schiera first = FILE[0];
		boolean begins = phase != prima || musica == Long.MIN_VALUE, runs = phase == Fase.CORRE || phase == Fase.VIA;
		if (first == null || !begins && !(runs && now - musica >= GIRO)) {
			return;
		}
		musica = now;
		if (begins && runs) { // who looks on claps when they set off
			city.playSound(null, first.blockPosition(), ForzeSuoni.APPLAUSI, SoundSource.NEUTRAL, 1.6f, 1f);
		}
		SoundEvent what = runs ? ForzeSuoni.CORSA : phase == Fase.SUONA ? ForzeSuoni.PIAZZA : ForzeSuoni.SALUTO;
		city.playSound(null, first, what, SoundSource.RECORDS, 4f, 1f);
	}

	/** Those who look on, with the paper flags, that wave when the band goes by. */
	private static void pubblico(ServerLevel city, Fanfara f, double hour) {
		Vec3 band = FILE[0] == null ? null : FILE[0].position();
		int brought = 0;
		for (int k = 0; k < f.pubblico().size(); k++) {
			int[] at = f.pubblico().get(k);
			String key = "fanfara/pubblico/" + k;
			boolean there = Custodi.chi(key) != null;
			if (!Fanfara.guarda(k, hour, f.finisce())) {
				if (there) {
					Custodi.lascia(key);
				}
				continue;
			}
			double y = CityTerrain.standY(at[0], at[1]);
			if (!there && brought >= 4 || !Custodi.vicino(city, at[0], y, at[1])) {
				continue;
			}
			brought += there ? 0 : 1;
			boolean near = band != null && Math.hypot(band.x - at[0], band.z - at[1]) < 17;
			double[] road = f.via().point(f.via().nearest(at[0], at[1], f.via().length() * (k + 0.5) / f.pubblico().size()), 0);
			double dx = road[0] - at[0], dz = road[1] - at[1];
			int way = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0;
			boolean child = k % 5 == 2;
			CittadinoEntity e = Custodi.tiene(city, key, 1_600, r -> child ? r.identity().age() >= 5 && r.identity().age() <= 12 : r.faction.isEmpty() && !r.profession().lawEnforcement() && r.identity().age() >= 15, at[0], y, at[1], way, null, null,
					child || k % 3 != 1 ? Accessorio.BANDIERINA_CARTA : null, near ? child || k % 3 != 1 ? Gesto.AGITA : Gesto.APPLAUDE : null);
			if (e != null && near && FILE[0] != null) {
				e.face(FILE[0], 30);
			}
		}
	}
}
