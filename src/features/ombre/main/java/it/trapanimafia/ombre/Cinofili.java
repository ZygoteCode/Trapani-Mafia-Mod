package it.trapanimafia.ombre;

import it.trapanimafia.armi.Largo;
import it.trapanimafia.armi.SelvaticoEntity.Atto;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.ombre.Fiuto.Dove;
import it.trapanimafia.ombre.Fiuto.Turno;
import it.trapanimafia.ombre.Regole.Cosa;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.vehicles.PostoDiBlocco;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.signals.Linee;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Bruma and whoever holds her lead (phase 30 [DD-14]). She goes from one thing to the next with her nose down, comes and smells whoever has something they should not have, and sits down in front of them, or does not: a dog is a dog. Whoever has
 * nothing sees a tail that wags. When her turn is nearly over one may stroke her. Server thread.
 */
final class Cinofili {
	private static final String T = "trapani_mafia.ombre.cane.";
	private static final double VEDE = 90, SENTE = 8, PASSO = 0.115, CORSA = 0.2;

	/** The turn that goes on: where, the places she goes to and what is there; the first of them is that of who holds the lead. */
	private static final class Lavoro {
		final long giorno;
		final Turno turno;
		final List<int[]> posti;
		CaneUnitaEntity cane;
		MezzoFermoEntity furgone;
		double x, y, z;
		float yaw;
		int verso = 1, annusa, siede;
		/** Whom she is going to, and whom she sits in front of. */
		ServerPlayer chi;

		Lavoro(long day, Turno t, List<int[]> places) {
			giorno = day;
			turno = t;
			posti = places;
		}
	}

	private static Lavoro ora;
	private static final Oggi SENTITO = new Oggi("ombre_cane"), SALUTATO = new Oggi("ombre_cane_ciao"), CAREZZA = new Oggi("ombre_carezza");

	private Cinofili() {
	}

	static void clear() {
		ora = null;
	}

	static void register() {
		Custodi.veduta("cinofili", VEDE, 40);
	}

	/** About where she works. */
	private static int[] dove(Turno t, long day) {
		CityRepository.Loaded l = CityRepository.get();
		return switch (t.dove()) {
			case PORTO -> new int[] {-176, 478};
			case AUTOSTAZIONE -> new int[] {Linee.TERMINAL_X - 6, Linee.TERMINAL_Z + 6};
			case BANCHINA -> Banchina.CONDUTTORE;
			case BLOCCO -> PostoDiBlocco.where(day);
			case STRADA -> l == null ? null : l.streetMidpoint("Via Torrearsa");
		};
	}

	/** Every tick. */
	static void tick(ServerLevel city) {
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (ora == null || ora.giorno != day || hour < ora.turno.da() || hour >= ora.turno.a()) {
			if (ora != null) {
				via();
			}
			if (city.getGameTime() % 40 != 3 || !Regole.permesso(Cosa.CONTROLLI)) {
				return;
			}
			Turno t = Fiuto.turno(day, hour);
			int[] at = t == null ? null : dove(t, day);
			if (at == null || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - at[0], p.getZ() - at[1]) < VEDE) || city.getChunkSource().getChunkNow(at[0] >> 4, at[1] >> 4) == null) {
				return;
			}
			List<int[]> places = t.dove() == Dove.BANCHINA ? Banchina.giro() : Largo.di(at[0], at[1], 6, 16, Largo.mondo(city));
			if (places.size() < 3) {
				return;
			}
			ora = new Lavoro(day, t, new ArrayList<>(places));
		}
		if (ora.posti.isEmpty()) {
			return;
		}
		int[] first = ora.posti.getFirst();
		if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - first[0], p.getZ() - first[2]) < VEDE + 12) || !Regole.permesso(Cosa.CONTROLLI)) {
			via();
			return;
		}
		if (city.getGameTime() % 20 == 9) {
			gente(city, first);
		}
		vive(city, day, hour);
	}

	private static void via() {
		if (ora != null) {
			if (ora.cane != null) {
				ora.cane.discard();
			}
			if (ora.furgone != null) {
				ora.furgone.discard();
			}
			Custodi.lascia("cinofili/conduttore");
		}
		ora = null;
	}

	private static void gente(ServerLevel city, int[] at) {
		boolean finance = ora.turno.dove() == Dove.BANCHINA || ora.turno.dove() == Dove.PORTO;
		Custodi.tiene(city, "cinofili/conduttore", 60_000, r -> r.profession() == (finance ? Profession.FINANZIERE : Profession.POLIZIOTTO), at[0], at[1], at[2], at[3], null, null, Accessorio.TACCUINO, ora.siede > 0 ? Gesto.INDICA : null);
		if (ora.furgone == null || ora.furgone.isRemoved()) {
			double[] v = ora.turno.dove() == Dove.BANCHINA ? Banchina.FURGONE : posto(city, at);
			if (v != null) {
				ora.furgone = new MezzoFermoEntity(OmbreFeature.MEZZO, city);
				ora.furgone.quale(MezzoFermoEntity.CINOFILI);
				ora.furgone.snapTo(v[0], CityTerrain.surfaceY(city, v[0], v[1]), v[1], (float) v[2], 0);
				ora.furgone.resta();
				if (!city.addFreshEntity(ora.furgone)) {
					ora.furgone = null;
				}
			}
		}
		if (ora.furgone != null) {
			ora.furgone.resta();
		}
	}

	/** Room for a van near a place, along one of the two axes: seven columns by three, all level, nothing in them. */
	private static double[] posto(ServerLevel city, int[] at) {
		Largo.Libera free = Largo.mondo(city);
		CityRepository.Loaded l = CityRepository.at(at[0], at[2]);
		if (l == null) {
			return null;
		}
		for (int r = 7; r <= 15; r++) {
			for (int k = 0; k < 16; k++) {
				int x = at[0] + (int) Math.round(r * Math.cos(k * Math.PI / 8)), z = at[2] + (int) Math.round(r * Math.sin(k * Math.PI / 8));
				for (int axis = 0; axis < 2; axis++) {
					boolean good = true;
					for (int a = -4; a <= 4 && good; a++) {
						for (int b = -2; b <= 2 && good; b++) {
							int px = axis == 0 ? x + a : x + b, pz = axis == 0 ? z + b : z + a;
							good = l.data().landMask().isLand(px, pz) && !CityTerrain.built(l.data(), l.index(), px, pz) && CityTerrain.standY(px, pz) == at[1] && free.di(px, at[1], pz)
									&& ora.posti.stream().noneMatch(o -> Math.abs(o[0] - px) + Math.abs(o[2] - pz) < 2);
						}
					}
					if (good) {
						return new double[] {x + 0.5, z + 0.5, axis == 0 ? 90 : 0};
					}
				}
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ her

	private static boolean passo(double tx, double tz, double pace) {
		double dx = tx - ora.x, dz = tz - ora.z, d = Math.hypot(dx, dz);
		if (d < 0.35) {
			return false;
		}
		double s = Math.min(pace, d);
		ora.x += dx / d * s;
		ora.z += dz / d * s;
		ora.yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		return true;
	}

	private static void vive(ServerLevel city, long day, double hour) {
		if (ora.cane == null || ora.cane.isRemoved()) {
			int[] at = ora.posti.get(1);
			ora.x = at[0] + 0.5;
			ora.z = at[2] + 0.5;
			ora.cane = new CaneUnitaEntity(OmbreFeature.CANE, city);
			ora.cane.setCustomName(Component.literal(Fiuto.NOME));
			ora.cane.snapTo(ora.x, CityTerrain.surfaceY(city, ora.x, ora.z), ora.z, 0, 0);
			if (!city.addFreshEntity(ora.cane)) {
				ora.cane = null;
				return;
			}
		}
		Atto act = Atto.FERMO;
		if (ora.siede > 0) { // she looks at somebody and waits
			ora.siede--;
			act = Atto.CHIUSO;
			if (ora.chi != null) {
				ora.yaw = (float) Math.toDegrees(Math.atan2(-(ora.chi.getX() - ora.x), ora.chi.getZ() - ora.z));
			}
			if (ora.siede == 0) {
				ora.chi = null;
			}
		} else if (ora.chi != null) {
			act = verso(city, day);
		} else if (ora.annusa > 0) {
			ora.annusa--;
			act = Atto.MANGIA;
			if (ora.annusa % 26 == 20) {
				city.playSound(null, ora.x, ora.y, ora.z, SoundEvents.FOX_SNIFF, SoundSource.NEUTRAL, 0.5f, 0.9f);
			}
			if (ora.annusa == 0) {
				if (ora.turno.dove() == Dove.BANCHINA) { // before some of the crates she does not get up at once
					ora.siede = Banchina.annusato(city, day, ora.verso - 1);
				}
				ora.verso = ora.verso % (ora.posti.size() - 1) + 1;
			}
		} else {
			int[] at = ora.posti.get(ora.verso);
			if (!passo(at[0] + 0.5, at[2] + 0.5, PASSO)) {
				ora.annusa = 44 + city.getRandom().nextInt(40);
				if (ora.turno.dove() == Dove.BANCHINA) {
					ora.yaw = 180; // her nose against the wood
				}
			}
			if (city.getGameTime() % 10 == 0) {
				cerca(city, day);
			}
		}
		ora.y = CityTerrain.surfaceY(city, ora.x, ora.z);
		ora.cane.atto(act);
		ora.cane.tiene(ora.x, ora.y, ora.z, ora.yaw, 12);
	}

	/** Whoever comes near: once a day for whoever carries something; the others see a tail, once a day too. */
	private static void cerca(ServerLevel city, long day) {
		for (ServerPlayer p : city.players()) {
			if (p.isCreative() || p.isSpectator() || p.getVehicle() != null || Math.hypot(p.getX() - ora.x, p.getZ() - ora.z) > SENTE || Math.abs(p.getY() - ora.y) > 3) {
				continue;
			}
			String key = p.getUUID() + "/" + ora.turno.dove().id();
			if (Taccuino.tasca(p).quanti() > 0 && SENTITO.getOrDefault(key, -1L) != day) {
				SENTITO.put(key, day);
				ora.chi = p;
				ora.annusa = 0; // whatever was under her nose does not matter any more
				return;
			}
			if (SALUTATO.getOrDefault(p.getUUID(), -1L) != day && Taccuino.tasca(p).quanti() == 0) {
				SALUTATO.put(p.getUUID(), day);
				dice(p, "passa." + Math.floorMod(day + p.getUUID().hashCode(), 3));
			}
		}
	}

	/** She goes to them, smells; she sits down, or thinks of something else. */
	private static Atto verso(ServerLevel city, long day) {
		ServerPlayer p = ora.chi;
		double far = Math.hypot(p.getX() - ora.x, p.getZ() - ora.z);
		if (p.isRemoved() || p.level() != city || far > 18) {
			ora.chi = null;
			return Atto.FERMO;
		}
		if (far > 1.5) {
			passo(p.getX(), p.getZ(), CORSA);
			return Atto.CORRE;
		}
		if (++ora.annusa < 36) {
			ora.yaw = (float) Math.toDegrees(Math.atan2(-(p.getX() - ora.x), p.getZ() - ora.z));
			return Atto.MANGIA;
		}
		ora.annusa = 0;
		if (Fiuto.sente(p.getUUID().getLeastSignificantBits(), day, ora.turno.dove())) {
			ora.siede = 1_200;
			Controlli.fermato(p, ora.turno.dove());
			return Atto.CHIUSO;
		}
		dice(p, "starnuto");
		ora.chi = null;
		return Atto.FERMO;
	}

	/** She has done with somebody: she gets up. */
	static void libera(ServerPlayer p) {
		if (ora != null && ora.chi == p) {
			ora.siede = Math.min(ora.siede, 20);
		}
	}

	/** Whoever holds the lead says something, over their head and in the chat. */
	static void dice(ServerPlayer p, String key, Object... args) {
		UUID who = Custodi.chi("cinofili/conduttore");
		CittadinoEntity c = who == null ? null : ResidentsFeature.director().entityOf(who);
		if (c != null && c.distanceTo(p) < 30) {
			Spoken.key(T + key, args).aloud(c, 90);
			c.face(p, 90);
		} else {
			p.sendSystemMessage(Component.translatable(T + key, args).withStyle(ChatFormatting.GRAY));
		}
	}

	/** A hand on her head: not while she works; when it is nearly over she comes by herself. */
	static boolean tocca(ServerPlayer p) {
		if (ora == null) {
			return false;
		}
		long day = Ombre.giorno(p);
		if (Taccuino.ora(p) < ora.turno.a() - 0.6 || ora.siede > 0 && ora.chi != null) {
			dice(p, "lavora");
			return true;
		}
		ora.siede = 120;
		ora.yaw = (float) Math.toDegrees(Math.atan2(-(p.getX() - ora.x), p.getZ() - ora.z));
		boolean first = CAREZZA.getOrDefault(p.getUUID(), -1L) != day;
		CAREZZA.put(p.getUUID(), day);
		p.sendOverlayMessage(Component.translatable(T + (first ? "carezza" : "carezza.ancora"), Fiuto.NOME).withStyle(ChatFormatting.GOLD));
		return true;
	}
}
