package it.trapanimafia.forze;

import it.trapanimafia.forze.ParcoMezzi.Patentino;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.gen.monument.CampoManovra;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The trial for one of the two heavy ones (phase 28 [FA-42, FA-44]). On wheels: round the ring, in and out of the six cones, a halt at the line, back before the shed. On tracks: over the humps, through the dip, a whole turn on the spot,
 * up the step of concrete and back. What counts is not to touch, not to go off, and then the time. The stations are pure.
 */
final class ProvaGuida extends Lavoro {
	enum Tipo {
		/** Go through; stand still for a while; turn all the way round without leaving the place. */
		PASSA, FERMA, GIRA
	}

	/** A station: where, how near is there, what one does. */
	record Stazione(double u, double v, double raggio, Tipo tipo) {
	}

	/** How long one stands still, in ticks; how far one has to turn on the spot, in degrees; how near a cone is touched; how many faults are few and how many too many; the time that is good, by trial, in ticks. */
	static final int FERMO = 30, GIRO = 350, POCHI = 1, TROPPI = 4;
	static final double TOCCA = 1.75;
	static final int[] BENE = {2_000, 2_300};
	private static final int MASSIMO = 7_200;
	/** The six cones of the far stretch, as the plan has them ({@link CampoManovra}): they stand a block to one side and to the other of the middle. */
	static final int CONI = 6;

	private final Patentino cosa;
	private final List<Stazione> stazioni;
	private final VehicleEntity mezzo;
	private final Set<Integer> toccati = new HashSet<>();
	private int prossima, falli, fermo, fuori;
	private long via;
	private float girato, prima;

	ProvaGuida(ServerPlayer who, Patentino what, VehicleEntity v) {
		super(who, Terrequiete.x(-40, 90), Terrequiete.z(-40, 90), 190);
		cosa = what;
		mezzo = v;
		stazioni = stazioni(what);
		via = da;
		prima = v.getYRot();
		dice(who, ChatFormatting.GRAY, "guida." + what.id());
	}

	Patentino cosa() {
		return cosa;
	}

	static double[] cono(int k) {
		return new double[] {-77 + 10 * k, CampoManovra.ANELLO_V + CampoManovra.ANELLO_HV + (k % 2 == 0 ? -1 : 1)};
	}

	static List<Stazione> stazioni(Patentino what) {
		List<Stazione> out = new ArrayList<>();
		if (what == Patentino.RUOTE) {
			out.add(new Stazione(CampoManovra.ANELLO_U - CampoManovra.ANELLO_HU, CampoManovra.ANELLO_V, 3.4, Tipo.PASSA));
			for (int k = 0; k < CONI; k++) {
				double[] c = cono(k);
				out.add(new Stazione(c[0], c[1] + (k % 2 == 0 ? 3.0 : -3.0), 2.0, Tipo.PASSA));
			}
			out.add(new Stazione(CampoManovra.ANELLO_U + CampoManovra.ANELLO_HU, CampoManovra.ANELLO_V, 2.6, Tipo.FERMA));
		} else {
			int[][] humps = {{-78, 74}, {-59, 89}, {-62, 104}, {-46, 101}, {-32, 92}, {-30, 78}};
			for (int k = 0; k < humps.length; k++) {
				out.add(new Stazione(humps[k][0], humps[k][1], k == 3 ? 3.2 : 3.4, k == 3 ? Tipo.GIRA : Tipo.PASSA));
			}
		}
		out.add(new Stazione(-52, 30, 5, Tipo.PASSA));
		return out;
	}

	/** How it went: 0 badly, 1 so and so, 2 well. Pure. */
	static int voto(Patentino what, int faults, long ticks) {
		return faults >= TROPPI ? 0 : faults <= POCHI && ticks <= BENE[what.ordinal()] ? 2 : 1;
	}

	@Override
	int punti() {
		return Math.max(0, 10 - falli);
	}

	@Override
	boolean conMezzo() {
		return true;
	}

	@Override
	int tick(ServerLevel city, long now) {
		if (mezzo.isRemoved() || lontano() || now - da > MASSIMO) {
			return -2;
		}
		if (chi.getVehicle() != mezzo) {
			if (now % 20 == 0) {
				chi.sendOverlayMessage(Component.translatable(K + "guida.sali"));
			}
			return now - da > 1_200 && prossima == 0 ? -2 : -1;
		}
		double u = Terrequiete.u(mezzo.getX(), mezzo.getZ()), v = Terrequiete.v(mezzo.getX(), mezzo.getZ());
		controlla(city, u, v, now);
		Stazione s = stazioni.get(prossima);
		double off = Math.hypot(u - s.u, v - s.v);
		boolean done = false;
		if (off < s.raggio) {
			switch (s.tipo) {
				case PASSA -> done = true;
				case FERMA -> {
					fermo = mezzo.passo() < 0.015 ? fermo + 1 : 0;
					done = fermo >= FERMO;
				}
				case GIRA -> {
					girato += Mth.wrapDegrees(mezzo.getYRot() - prima);
					done = Math.abs(girato) >= GIRO;
				}
			}
		} else {
			fermo = 0;
			girato = 0;
		}
		prima = mezzo.getYRot();
		if (done) {
			city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.8f, 1f + prossima * 0.07f);
			if (++prossima >= stazioni.size()) {
				long took = now - via;
				dice(chi, ChatFormatting.WHITE, "guida.fine", secondi(took), falli);
				return voto(cosa, falli, took);
			}
			if (prossima == 1) {
				via = now; // the clock starts at the first
			}
			s = stazioni.get(prossima);
		}
		if (now % 4 == 0) {
			double x = Terrequiete.x(s.u, s.v), z = Terrequiete.z(s.u, s.v), y = Terrequiete.suolo(s.u, s.v);
			for (int k = 0; k < 6; k++) {
				city.sendParticles(chi, ParticleTypes.HAPPY_VILLAGER, true, false, x, y + 0.4 + k * 0.7, z, 1, 0.15, 0.05, 0.15, 0);
			}
			String how = off < s.raggio && s.tipo != Tipo.PASSA ? "guida." + s.tipo.name().toLowerCase(java.util.Locale.ROOT) : "guida.verso";
			chi.sendOverlayMessage(Component.translatable(K + how, prossima + 1, stazioni.size(), secondi(prossima == 0 ? 0 : now - via), falli, Math.round(Math.max(0, off - s.raggio))));
		}
		return -1;
	}

	/** What one does wrong: a cone, the grass beside the ring, the asphalt for who is on tracks and should be on the earth. */
	private void controlla(ServerLevel city, double u, double v, long now) {
		if (cosa == Patentino.RUOTE) {
			for (int k = 0; k < CONI; k++) {
				double[] c = cono(k);
				if (Math.hypot(u - c[0], v - c[1]) < TOCCA && toccati.add(k)) {
					fallo(city, "guida.cono");
				}
			}
		}
		boolean out = cosa == Patentino.RUOTE ? prossima > 0 && prossima < stazioni.size() - 1 && Math.abs(CampoManovra.anello(u, v)) > CampoManovra.ANELLO_META + 1.2 : prossima > 0 && prossima < stazioni.size() - 1 && CampoManovra.anello(u, v) > -1;
		fuori = out ? fuori + 1 : 0;
		if (fuori == 20 || fuori > 20 && fuori % 80 == 0) {
			fallo(city, "guida.fuori");
		}
	}

	private void fallo(ServerLevel city, String key) {
		falli++;
		city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.8f, 0.7f);
		dice(chi, ChatFormatting.YELLOW, key);
	}

	@Override
	void finisce(ServerLevel city) {
		Rimessa.rende(chi.getUUID());
	}

	/** The kind of vehicle it is done with. */
	static VehicleType tipo(Patentino what) {
		return ParcoMezzi.scuola(what).tipo();
	}
}
