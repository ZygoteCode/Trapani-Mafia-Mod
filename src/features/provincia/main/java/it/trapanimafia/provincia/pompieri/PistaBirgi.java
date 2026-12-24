package it.trapanimafia.provincia.pompieri;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.provincia.pompieri.ProvaPista.Focolaio;
import it.trapanimafia.vehicles.Opera;
import it.trapanimafia.vehicles.PathDriver;
import it.trapanimafia.vehicles.Precedenza;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The drill of the airport of Birgi (phase 26 [VF-30]): the mock plane that smokes beside the station, the truck with the monitor on its roof. Every other week the crew does it by itself, and whoever is by the fence looks on; on any day a
 * volunteer may ask for it at the board, drive the truck there and aim, against the clock. Only smoke and particles: no block ever burns. Server thread.
 */
final class PistaBirgi {
	private static final String K = Pompieri.K + "pista.";

	private static final class Sessione {
		final ProvaPista prova = new ProvaPista();
		/** Who drives, null for the crew. */
		final UUID chi;
		final VehicleEntity mezzo;
		final PathDriver guida = new PathDriver();
		final long da;
		boolean arrivato, finita;
		long fine;
		float giro, alza;

		Sessione(UUID chi, VehicleEntity mezzo, long da) {
			this.chi = chi;
			this.mezzo = mezzo;
			this.da = da;
		}
	}

	private static Sessione ora;
	private static long dimostrata = Long.MIN_VALUE;
	private static DelMondo<Map<String, Integer>> tempi;
	private static final Oggi PREMIO = new Oggi("vvf_pista");

	private PistaBirgi() {
	}

	static void register() {
		tempi = new DelMondo<>("vvf_pista", Codec.unboundedMap(Codec.STRING, Codec.INT), Map.of());
		SetUps.register((long day) -> List.of(new SetUps.SetUp("vvf/sagoma", ProvaPista.X, ProvaPista.Z, 0, 24,
				() -> new Pieces().add("sagoma_aereo", ProvaPista.X, CityTerrain.standY(ProvaPista.X, ProvaPista.Z), ProvaPista.Z, ProvaPista.VERSO).blocks())));
	}

	static void clear() {
		ora = null;
		dimostrata = Long.MIN_VALUE;
	}

	/** The best times, in tenths of a second, the first first. */
	static List<Map.Entry<String, Integer>> migliori(ServerLevel city) {
		return tempi.di(city.getServer()).entrySet().stream().sorted(Comparator.comparingInt(Map.Entry::getValue)).limit(3).toList();
	}

	private static double suolo() {
		return CityTerrain.standY(ProvaPista.X, ProvaPista.Z);
	}

	/** Why it cannot be done now, as the end of a key; null when it can. */
	static String perche(ServerPlayer p, double hour) {
		return !Pompieri.volontario(p) ? "corso" : ora != null ? "occupata" : hour < 8 || hour >= 18.5 ? "ora" : null;
	}

	/** Somebody asks for it at the board. */
	static void inizia(ServerPlayer p, ServerLevel city) {
		String why = perche(p, CityCalendar.hour(city.getOverworldClockTime()));
		VehicleEntity v = why != null ? null : mezzo(city);
		if (v == null) {
			p.sendSystemMessage(Component.translatable(K + "no." + (why == null ? "mezzo" : why)).withStyle(ChatFormatting.GRAY));
			return;
		}
		VehiclesFeature.affida(v, p.getUUID());
		ora = new Sessione(p.getUUID(), v, city.getGameTime());
		gong(city);
		p.sendSystemMessage(Component.translatable(K + "via").withStyle(ChatFormatting.GREEN));
	}

	private static void gong(ServerLevel city) {
		Sedi.Sede s = Sedi.di("birgi");
		city.playSound(null, BlockPos.containing(s.mx(), suolo() + 2, s.mz()), VehiclesFeature.GONG_CASERMA, SoundSource.NEUTRAL, 1.6f, 1f);
	}

	/** The truck that waits before the station; or another, if that is out. */
	private static VehicleEntity mezzo(ServerLevel city) {
		Sedi.Sede s = Sedi.di("birgi");
		Flotta.Sosta place = Flotta.fuori(s).stream().filter(o -> o.tipo() == VehicleType.MEZZO_AEROPORTUALE).findFirst().orElse(null);
		VehicleEntity v = place == null ? null : Soste.prendi(place.tipo(), place.x(), place.z());
		if (v == null && place != null && city.getChunkSource().getChunkNow(Mth.floor(place.x()) >> 4, Mth.floor(place.z()) >> 4) != null) {
			v = VehiclesFeature.type(VehicleType.MEZZO_AEROPORTUALE).create(city, EntitySpawnReason.EVENT);
			if (v != null) {
				v.snapTo(place.x(), CityTerrain.surfaceY(city, place.x(), place.z()), place.z(), place.yaw(), 0f);
				v.setYBodyRot(place.yaw());
				v.setYHeadRot(place.yaw());
				v = city.addFreshEntity(v) ? v : null;
			}
		}
		if (v != null) {
			v.setParked(false);
		}
		return v;
	}

	/** Every tick. */
	static void tick(ServerLevel city, long now) {
		if (ora == null) {
			if (now % 40 == 13) {
				dimostrazione(city, now);
			}
			return;
		}
		Sessione s = ora;
		if (s.finita) {
			if (now - s.fine > (s.chi == null ? 900 : 1_200) || s.mezzo.isRemoved() || s.chi != null && s.mezzo.getPassengers().isEmpty() && now - s.fine > 100) {
				if (s.chi != null) {
					VehiclesFeature.ritira(s.mezzo.getUUID());
				} else {
					s.mezzo.discard();
				}
				ora = null;
			}
			return;
		}
		ServerPlayer who = s.chi == null ? null : city.getServer().getPlayerList().getPlayer(s.chi);
		if (s.mezzo.isRemoved() || s.chi != null && (who == null || who.level() != city || Math.hypot(who.getX() - ProvaPista.X, who.getZ() - ProvaPista.Z) > 220) || s.prova.tardi()) {
			finisce(city, s, who, now, "lasciata");
			return;
		}
		double ground = suolo();
		boolean on = false;
		double[] from = {0, 0, 0}, dir = {0, 0, 1};
		double[] mouth = bocca(s.mezzo);
		if (s.chi == null) {
			if (!s.arrivato) {
				s.arrivato = s.guida.done() || s.guida.step(city, s.mezzo, 0.5f, 0.36f, false, false) || now - s.da > 700;
			} else {
				Focolaio f = s.prova.prossimo();
				if (f != null) {
					double[] at = ProvaPista.punto(f);
					double dx = at[0] - mouth[0], dy = ground + at[1] - mouth[1], dz = at[2] - mouth[2], n = Math.sqrt(dx * dx + dy * dy + dz * dz);
					from = mouth;
					dir = new double[] {dx / n, dy / n, dz / n};
					on = true;
				}
			}
		} else if (who.getVehicle() == s.mezzo && s.mezzo.passo() < 0.05 && Math.hypot(s.mezzo.getX() - ProvaPista.X, s.mezzo.getZ() - ProvaPista.Z) < ProvaPista.GITTATA) {
			Vec3 eye = who.getEyePosition(), look = who.getLookAngle();
			from = new double[] {eye.x, eye.y, eye.z};
			dir = new double[] {look.x, look.y, look.z};
			on = true;
		}
		int hit = s.prova.passa(on, from, dir, ground);
		if (on && s.prova.acqua() > 0) {
			getto(city, s, from, dir, mouth, ground, now);
		}
		fuochi(city, s, ground, now);
		if (who != null && now % 5 == 0) {
			who.sendOverlayMessage(stato(s, on, hit));
		}
		if (s.prova.spento()) {
			finisce(city, s, who, now, "spento");
		} else if (s.prova.asciutto()) {
			finisce(city, s, who, now, "asciutto");
		}
	}

	private static Component stato(Sessione s, boolean on, int hit) {
		net.minecraft.network.chat.MutableComponent out = Component.empty();
		for (Focolaio f : Focolaio.values()) {
			int left = (int) Math.ceil(s.prova.forza(f) * 100);
			out.append(Component.translatable(K + f.name().toLowerCase(java.util.Locale.ROOT)).append(" " + left + "%  ").withStyle(left == 0 ? ChatFormatting.GREEN : f.ordinal() == hit ? ChatFormatting.GOLD : ChatFormatting.RED));
		}
		return out.append(Component.translatable(K + (on ? "acqua" : "avvicinati"), (int) s.prova.acqua(), (int) s.prova.secondi()).withStyle(ChatFormatting.AQUA));
	}

	/** The mouth of the monitor. */
	private static double[] bocca(VehicleEntity v) {
		double a = Math.toRadians(v.getYRot());
		return new double[] {v.getX() - Math.sin(a) * 3.2, v.getY() + 3.9, v.getZ() + Math.cos(a) * 3.2};
	}

	/** The water: from the roof of the truck in an arc to where one aims; the monitor turns with it. */
	private static void getto(ServerLevel city, Sessione s, double[] from, double[] dir, double[] mouth, double ground, long now) {
		// where the look meets the plane, or as far as the water goes
		double[] mid = ProvaPista.punto(Focolaio.FUSOLIERA);
		double far = Math.clamp((mid[0] - from[0]) * dir[0] + (mid[2] - from[2]) * dir[2], 6, ProvaPista.GITTATA);
		double tx = from[0] + dir[0] * far, ty = Math.max(ground, from[1] + dir[1] * far), tz = from[2] + dir[2] * far, long_ = Math.hypot(tx - mouth[0], tz - mouth[2]);
		float turn = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-(tx - mouth[0]), tz - mouth[2])) - s.mezzo.getYRot()), rise = (float) Math.toDegrees(Math.atan2(ty - mouth[1] + long_ * 0.16, long_));
		s.giro += Math.clamp(turn - s.giro, -7, 7);
		s.alza += Math.clamp(rise - s.alza, -5, 5);
		if (now % 2 == 0) {
			s.mezzo.opera(Opera.cannone(s.giro, s.alza, now));
		}
		for (int k = 0; k <= 9; k++) {
			double t = (k + (now % 3) / 3.0) / 10, up = 4 * t * (1 - t) * long_ * 0.055;
			manda(city, new DustParticleOptions(k % 3 == 0 ? 0xFFFFFF : 0xCFE6F2, (float) (0.8 + 1.1 * t)), Mth.lerp(t, mouth[0], tx), Mth.lerp(t, mouth[1], ty) + up, Mth.lerp(t, mouth[2], tz), 2, 0.05 + 0.22 * t, 0);
		}
		manda(city, ParticleTypes.SPLASH, tx, ty, tz, 14, 0.5, 0.1);
		if (now % 4 == 0) {
			manda(city, ParticleTypes.CLOUD, tx, ty, tz, 2, 0.4, 0.02);
		}
		if (now % 18 == 0) {
			city.playSound(null, s.mezzo, InCasa.GETTO_ACQUA, SoundSource.NEUTRAL, 2f, 0.7f);
		}
	}

	private static void manda(ServerLevel city, ParticleOptions what, double x, double y, double z, int many, double wide, double speed) {
		city.sendParticles(what, true, false, x, y, z, many, wide, wide, wide, speed);
	}

	private static void fuochi(ServerLevel city, Sessione s, double ground, long now) {
		for (Focolaio f : Focolaio.values()) {
			double k = s.prova.forza(f);
			double[] at = ProvaPista.punto(f);
			if (k <= 0) {
				if (now % 12 == f.ordinal() * 3) {
					manda(city, ParticleTypes.CLOUD, at[0], ground + at[1] + 0.4, at[2], 1, 0.3, 0.01);
				}
				continue;
			}
			if (now % 2 == 0) {
				manda(city, ParticleTypes.FLAME, at[0], ground + at[1], at[2], 1 + (int) (7 * k), 0.24 + 0.3 * k, 0.03);
			}
			if (now % 5 == f.ordinal()) {
				manda(city, ParticleTypes.LARGE_SMOKE, at[0], ground + at[1] + 0.8, at[2], 1 + (int) (4 * k), 0.35, 0.03);
				manda(city, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, at[0], ground + at[1] + 1, at[2], 1, 0.3, 0.01);
			}
			if (now % 30 == f.ordinal() * 10) {
				city.playSound(null, BlockPos.containing(at[0], ground + at[1], at[2]), SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 2.4f, 0.6f);
			}
		}
	}

	private static void finisce(ServerLevel city, Sessione s, ServerPlayer who, long now, String how) {
		s.finita = true;
		s.fine = now;
		Precedenza.accende(s.mezzo, 1);
		if (s.chi == null) {
			dice(city, how.equals("spento") ? "dimostrazione.fine" : "dimostrazione.basta");
			return;
		}
		if (who == null) {
			return;
		}
		int tenths = (int) Math.round(s.prova.secondi() * 10);
		who.sendSystemMessage(Component.translatable(K + "esito." + how, tenths / 10, tenths % 10, (int) Math.round(s.prova.acqua() / ProvaPista.ACQUA * 100)).withStyle(how.equals("spento") ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
		if (!how.equals("spento")) {
			return;
		}
		city.playSound(null, who.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.1f);
		String name = who.getGameProfile().name();
		Map<String, Integer> all = new HashMap<>(tempi.di(city.getServer()));
		if (tenths < all.getOrDefault(name, Integer.MAX_VALUE)) {
			all.put(name, tenths);
			tempi.salva(city.getServer(), Map.copyOf(all));
			who.sendSystemMessage(Component.translatable(K + "record").withStyle(ChatFormatting.GOLD));
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		if (PREMIO.getOrDefault(who.getUUID(), Long.MIN_VALUE) != day) {
			PREMIO.put(who.getUUID(), day);
			FactionsFeature.setProfile(who, FactionsFeature.profile(who).withReputation(Profile.CITY, 1));
		}
	}

	/** The crew does it by itself, for who is about. */
	private static void dimostrazione(ServerLevel city, long now) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (!ProvaPista.giorno(day) || day == dimostrata || hour < ProvaPista.ORA || hour > ProvaPista.ORA + 1 || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - ProvaPista.X, p.getZ() - ProvaPista.Z) < 150)) {
			return;
		}
		dimostrata = day;
		VehicleEntity v = mezzo(city);
		if (v == null) {
			return;
		}
		v.setTraffic(true);
		Precedenza.accende(v, 2);
		Sessione s = new Sessione(null, v, now);
		List<double[]> way = new ArrayList<>();
		way.add(new double[] {v.getX(), v.getZ()});
		way.addAll(List.of(ProvaPista.GIRO));
		s.guida.urgent = true;
		s.guida.lane(0);
		s.guida.follow(way);
		ora = s;
		gong(city);
		dice(city, "dimostrazione.inizio");
	}

	/** The loudspeaker of the airport. */
	private static void dice(ServerLevel city, String key) {
		for (ServerPlayer p : city.players()) {
			if (Math.hypot(p.getX() - ProvaPista.X, p.getZ() - ProvaPista.Z) < 180) {
				p.sendSystemMessage(Component.translatable(K + key).withStyle(ChatFormatting.AQUA));
			}
		}
	}
}
