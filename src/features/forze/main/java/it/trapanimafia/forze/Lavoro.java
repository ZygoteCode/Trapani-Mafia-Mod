package it.trapanimafia.forze;

import it.trapanimafia.forze.Quesiti.Serie;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.quartiere.Banco;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Something one is doing in the barracks (phase 28 [FA-19, FA-20, FA-22]): the push-ups, down and up with the key one crouches with; the sheets with a question on them; the leaves to rake; the lap of the ground in the empty place of a squad;
 * the five things of the track; standing still before the flag. Each says in the end how it went: 0 badly, 1 so and so, 2 well. Server thread.
 */
abstract class Lavoro {
	static final String K = "trapani_mafia.forze.lavoro.";
	/** How far from the yard one may go before it is taken for given up. */
	private static final double LONTANO = 64;

	final ServerPlayer chi;
	/** The yard it is done in, or null outside. */
	final Zona zona;
	final long da;
	/** The middle of where it is done, and how far from it one may go. */
	private final double mx, mz, raggio;

	Lavoro(ServerPlayer who, Zona zone) {
		this(who, zone, zone.x(0, 22), zone.z(0, 22), LONTANO);
	}

	/** Somewhere else than in a barracks: about a point, within so many blocks. */
	Lavoro(ServerPlayer who, double x, double z, double reach) {
		this(who, null, x, z, reach);
	}

	private Lavoro(ServerPlayer who, Zona zone, double x, double z, double reach) {
		chi = who;
		zona = zone;
		mx = x;
		mz = z;
		raggio = reach;
		da = who.level().getGameTime();
	}

	/** Every tick. @return how it went, or -1 while it goes on, or -2 when it has been given up */
	abstract int tick(ServerLevel city, long now);

	/** A button of a sheet that is of this. */
	void preme(int which) {
	}

	/** Puts everything back. */
	void finisce(ServerLevel city) {
	}

	/** Points of the kind that counts them, for the trials. */
	int punti() {
		return 0;
	}

	boolean lontano() {
		return Math.hypot(chi.getX() - mx, chi.getZ() - mz) > raggio;
	}

	/** Whether it is done aboard something that has been lent for it: when that is fetched, it is over. */
	boolean conMezzo() {
		return false;
	}

	/** The sheets with questions that are open now, or null. */
	Fogli fogli() {
		return null;
	}

	static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(Component.translatable(K + key, args).withStyle(colour));
	}

	// ------------------------------------------------------------------ down and up

	/** So many times down and up, each to be stopped in the middle of the bar; faster and faster. */
	static final class Ritmo extends Lavoro {
		private final int[] giri;
		private int colpi, voti;
		private long ultimo;
		private boolean giu;

		Ritmo(ServerPlayer who, Zona zone, int[] turns, String how) {
			super(who, zone);
			giri = turns;
			ultimo = da;
			giu = who.isShiftKeyDown();
			dice(who, ChatFormatting.GRAY, how);
		}

		Ritmo(ServerPlayer who, double x, double z, int[] turns, String how) {
			super(who, x, z, 24);
			giri = turns;
			ultimo = da;
			giu = who.isShiftKeyDown();
			dice(who, ChatFormatting.GRAY, how);
		}

		@Override
		int tick(ServerLevel city, long now) {
			if (lontano() || now - ultimo > 400) {
				return -2;
			}
			boolean down = chi.isShiftKeyDown();
			int at = Barra.posto(now - ultimo, giri[colpi]);
			if (down && !giu && now - ultimo >= 6) {
				int got = Barra.voto(at);
				voti += got;
				colpi++;
				ultimo = now;
				city.playSound(null, chi.blockPosition(), got == 2 ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.7f, got == 2 ? 1.2f : got == 1 ? 1f : 0.7f);
				if (colpi >= giri.length) {
					giu = down;
					return voti >= giri.length * 8 / 5 ? 2 : voti >= giri.length ? 1 : 0;
				}
				at = Barra.posto(0, giri[colpi]);
			}
			giu = down;
			if (now % 2 == 0) {
				chi.sendOverlayMessage(Component.literal(colpi + "/" + giri.length + "  ").append(Barra.disegno(at)));
			}
			return -1;
		}

		@Override
		int punti() {
			return voti;
		}
	}

	// ------------------------------------------------------------------ the sheets

	/** A series of questions on sheets. */
	static final class Fogli extends Lavoro {
		final Serie serie;
		private final long seme;
		private int n, punti;
		private boolean chiuso;

		Fogli(ServerPlayer who, Zona zone, Serie series, long seed) {
			super(who, zone);
			serie = series;
			seme = seed;
		}

		Fogli(ServerPlayer who, double x, double z, Serie series, long seed) {
			super(who, x, z, 24);
			serie = series;
			seme = seed;
		}

		@Override
		Fogli fogli() {
			return this;
		}

		/** How many have been answered. */
		int risposte() {
			return n;
		}

		long seme() {
			return seme;
		}

		it.trapanimafia.realestate.compra.Pagina pagina() {
			return n >= serie.quante ? it.trapanimafia.realestate.compra.Pagina.VUOTA : PaginaConcorsi.quesito(serie, Quesiti.di(serie, seme, n), n);
		}

		@Override
		void preme(int which) {
			Quesiti.Domanda q = n >= serie.quante ? null : Quesiti.di(serie, seme, n);
			if (q == null || which < 0 || which >= q.vale().length) {
				return;
			}
			int worth = q.vale()[which];
			punti += worth;
			String said = Quesiti.risposta(serie, seme, n, which);
			if (said != null) {
				chi.sendSystemMessage(Component.translatable(said).withStyle(ChatFormatting.AQUA));
			} else {
				dice(chi, worth == 2 ? ChatFormatting.GREEN : ChatFormatting.YELLOW, worth == 2 ? "giusto" : "sbagliato");
			}
			n++;
			if (n >= serie.quante) {
				chiuso = true;
				Pagine.chiudi(chi);
				chi.closeContainer();
			}
		}

		@Override
		int tick(ServerLevel city, long now) {
			return chiuso ? Quesiti.voto(serie, punti) : now - da > 2_400 || lontano() ? -2 : -1;
		}

		@Override
		int punti() {
			return punti;
		}
	}

	// ------------------------------------------------------------------ the cube

	/** A bunk is put in the ground, to be made as it was made every morning ({@link CasermeAperte#cubo}). */
	static final class Cubo extends Lavoro {
		private final String id;
		int esito = -1;

		Cubo(ServerPlayer who, Zona zone) {
			super(who, zone);
			id = "compito/branda/" + who.getStringUUID().substring(0, 8);
			int x = zone.x(14, 22), z = zone.z(14, 22);
			SetUps.add(new SetUps.SetUp(id, x, z, 0, 24, () -> new Pieces().add("branda_sfatta", x, CityTerrain.standY(zone.varco()[0], zone.varco()[1]), z, zone.way(3)).blocks()));
			dice(who, ChatFormatting.GRAY, "cubo");
		}

		@Override
		int tick(ServerLevel city, long now) {
			return esito >= 0 ? esito : lontano() || now - da > 3_600 ? -2 : -1;
		}

		@Override
		void finisce(ServerLevel city) {
			SetUps.toglie(id);
		}
	}

	// ------------------------------------------------------------------ the letter home

	/** Two sentences chosen among six: what is written comes back on a Saturday in the voice of one's mother. */
	static final class Lettera extends Lavoro {
		int meta, scelta;
		private boolean chiusa;

		Lettera(ServerPlayer who, Zona zone) {
			super(who, zone);
		}

		@Override
		void preme(int which) {
			if (which < 0 || which > 2 || meta > 1) {
				return;
			}
			scelta += meta == 0 ? which : 3 * which;
			if (++meta > 1) {
				chiusa = true;
				Pagine.chiudi(chi);
				chi.closeContainer();
			}
		}

		@Override
		int tick(ServerLevel city, long now) {
			return chiusa ? 2 : now - da > 2_400 ? -2 : -1;
		}

		@Override
		int punti() {
			return scelta;
		}
	}

	// ------------------------------------------------------------------ the leaves

	/** Six heaps of needles and paper to be raked away. */
	static final class Foglie extends Lavoro {
		static final int[][] DOVE = {{-14, 21}, {-8, 31}, {9, 31}, {15, 21}, {6, 13}, {-7, 13}, {0, 19}, {11, 25}, {-12, 27}};
		private static final int QUANTI = 6;
		private final List<String> restano = new ArrayList<>();

		Foglie(ServerPlayer who, Zona zone, long seed) {
			super(who, zone);
			int turn = (int) Math.floorMod(seed, (long) DOVE.length);
			for (int k = 0; k < QUANTI; k++) {
				int[] at = DOVE[(turn + k * 2) % DOVE.length];
				int x = zone.x(at[0], at[1]), z = zone.z(at[0], at[1]);
				String id = "compito/foglie/" + who.getStringUUID().substring(0, 8) + "/" + k;
				restano.add(id);
				SetUps.add(new SetUps.SetUp(id, x, z, 0, 24, () -> new Pieces().add("foglie_caserma", x, CityTerrain.standY(zone.varco()[0], zone.varco()[1]), z, 0).blocks()));
			}
			dice(who, ChatFormatting.GRAY, "foglie", QUANTI);
		}

		/** A click on a heap. */
		boolean tocca(ServerLevel city, BlockPos pos) {
			for (String id : List.copyOf(restano)) {
				BlockPos at = SetUps.posto(id);
				if (at != null && at.equals(pos)) {
					restano.remove(id);
					SetUps.toglie(id);
					city.playSound(null, pos, Banco.SCOPA, SoundSource.PLAYERS, 0.8f, 1f);
					chi.sendOverlayMessage(Component.translatable(K + "foglie.restano", restano.size()));
					return true;
				}
			}
			return false;
		}

		@Override
		int tick(ServerLevel city, long now) {
			long gone = now - da;
			return restano.isEmpty() ? gone < 900 ? 2 : gone < 1_800 ? 1 : 0 : lontano() || gone > 3_600 ? -2 : -1;
		}

		@Override
		void finisce(ServerLevel city) {
			restano.forEach(SetUps::toglie);
		}
	}

	// ------------------------------------------------------------------ the squad

	/** A lap of the ground in the last place of the last row of a squad: one walks by oneself, at the pace of the others. */
	static final class Riga extends Lavoro {
		/** The corners of the lap, in the columns of the yard; how fast they go, in blocks a tick; how many are in the squad with whoever plays. */
		static final int[][] ANGOLI = {{-13, 14}, {13, 14}, {13, 25}, {-13, 25}};
		static final double PASSO = 0.0667;
		static final int IN_RIGA = 9;
		private static final net.minecraft.resources.Identifier PIANO = it.trapanimafia.core.TrapaniIds.id("passo_di_marcia");
		private final UUID[] altri = new UUID[IN_RIGA - 1];
		private Schiera squadra;
		private int dentro, contati;
		private double via;

		Riga(ServerPlayer who, Zona zone) {
			super(who, zone);
			AttributeInstance speed = who.getAttribute(Attributes.MOVEMENT_SPEED);
			if (speed != null) {
				speed.addOrUpdateTransientModifier(new AttributeModifier(PIANO, -0.66, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			}
			dice(who, ChatFormatting.GRAY, "marcia");
		}

		/** How long the lap is, and a point of it: {u, v, the way one goes: a turn of the yard}. Pure. */
		static double giro() {
			double all = 0;
			for (int k = 0; k < ANGOLI.length; k++) {
				int[] a = ANGOLI[k], b = ANGOLI[(k + 1) % ANGOLI.length];
				all += Math.hypot(b[0] - a[0], b[1] - a[1]);
			}
			return all;
		}

		static double[] punto(double way) {
			double left = Math.floorMod((long) (way * 1_000), (long) (giro() * 1_000)) / 1_000.0;
			for (int k = 0; k < ANGOLI.length; k++) {
				int[] a = ANGOLI[k], b = ANGOLI[(k + 1) % ANGOLI.length];
				double d = Math.hypot(b[0] - a[0], b[1] - a[1]);
				if (left <= d) {
					return new double[] {a[0] + (b[0] - a[0]) * left / d, a[1] + (b[1] - a[1]) * left / d, b[0] > a[0] ? 1 : b[0] < a[0] ? 3 : b[1] > a[1] ? 0 : 2};
				}
				left -= d;
			}
			return new double[] {ANGOLI[0][0], ANGOLI[0][1], 1};
		}

		@Override
		int tick(ServerLevel city, long now) {
			if (lontano()) {
				return -2;
			}
			double[] at = punto(via);
			double x = zona.x(0, 0) + 0.5 + (zona.x(1, 0) - zona.x(0, 0)) * at[0] + (zona.x(0, 1) - zona.x(0, 0)) * at[1], z = zona.z(0, 0) + 0.5 + (zona.z(1, 0) - zona.z(0, 0)) * at[0] + (zona.z(0, 1) - zona.z(0, 0)) * at[1];
			double y = CityTerrain.standY(zona.varco()[0], zona.varco()[1]);
			float yaw = zona.yaw((int) at[2]);
			if (squadra == null || squadra.isRemoved()) {
				squadra = ForzeFeature.SCHIERA.create(city, EntitySpawnReason.EVENT);
				if (squadra == null) {
					return -2;
				}
				squadra.forma(3, 3);
				squadra.snapTo(x, y, z, yaw, 0);
				city.addFreshEntity(squadra);
			}
			long gone = now - da;
			boolean starts = gone < 120; // the time to fall in
			squadra.passo(starts ? Schiera.Passo.FERMO : Schiera.Passo.MARCIA);
			squadra.tiene(x, y, z, squadra.tickCount < 2 ? yaw : Mth.approachDegrees(squadra.getYRot(), yaw, 4));
			gente(city, now);
			if (!starts) {
				via += PASSO;
				double[] mine = vuoto();
				double off = Math.hypot(chi.getX() - mine[0], chi.getZ() - mine[1]);
				contati++;
				dentro += off < 1.25 ? 1 : 0;
				if (now % 5 == 0) {
					chi.sendOverlayMessage(Component.translatable(K + (off < 1.25 ? "marcia.bene" : off < 3 ? "marcia.quasi" : "marcia.fuori"), Math.round(100.0 * dentro / contati)).withStyle(off < 1.25 ? ChatFormatting.GREEN : off < 3 ? ChatFormatting.YELLOW : ChatFormatting.RED));
				}
				if (via >= giro()) {
					double share = dentro / (double) Math.max(1, contati);
					return share >= 0.7 ? 2 : share >= 0.4 ? 1 : 0;
				}
			}
			double[] mine = vuoto();
			if (now % 6 == 0) { // the empty place
				city.sendParticles(chi, ParticleTypes.HAPPY_VILLAGER, false, false, mine[0], y + 0.15, mine[1], 1, 0.12, 0, 0.12, 0);
			}
			return -1;
		}

		/** The empty place: the last one, on the right of the last row. */
		private double[] vuoto() {
			double right = Schiera.ACCANTO, ahead = -2 * Schiera.DIETRO, a = Math.toRadians(squadra.getYRot());
			return new double[] {squadra.getX() - Math.cos(a) * right - Math.sin(a) * ahead, squadra.getZ() - Math.sin(a) * right + Math.cos(a) * ahead};
		}

		private void gente(ServerLevel city, long now) {
			if (now % 5 != 1) {
				return;
			}
			for (int k = 0; k < altri.length; k++) {
				CittadinoEntity e = altri[k] == null ? null : ResidentsFeature.director().entityOf(altri[k]);
				if (e == null || e.getVehicle() != squadra) {
					if (squadra.getPassengers().size() != k) {
						return;
					}
					String key = "riga/" + chi.getStringUUID().substring(0, 8) + "/" + k;
					Resident r = altri[k] != null ? ResidentsFeature.resident(altri[k]) : Custodi.scegli(key, squadra.getX(), squadra.getZ(), 6_000, q -> q.faction.isEmpty() && !q.profession().lawEnforcement() && q.identity().age() >= 18 && q.identity().age() <= 27);
					e = r == null ? null : ResidentsFeature.director().entityOf(r.id()) != null ? ResidentsFeature.director().entityOf(r.id()) : ResidentsFeature.director().materializeAt(city, r, squadra.blockPosition(), 1200);
					if (e == null) {
						return;
					}
					altri[k] = r.id();
					e.standUp();
					e.getNavigation().stop();
					e.startRiding(squadra, true, true);
				}
				e.pinnedUntil = city.getGameTime() + 300;
				CitizenAccessories.part(e, Abito.MIMETICA, Accessorio.BERRETTO_MIMETICO, null, null, null);
			}
		}

		@Override
		void finisce(ServerLevel city) {
			AttributeInstance speed = chi.getAttribute(Attributes.MOVEMENT_SPEED);
			if (speed != null) {
				speed.removeModifier(PIANO);
			}
			for (UUID u : altri) {
				CittadinoEntity e = u == null ? null : ResidentsFeature.director().entityOf(u);
				if (e != null) {
					e.stopRiding();
					e.pinnedUntil = Long.MIN_VALUE;
					CitizenAccessories.release(e);
				}
			}
			if (squadra != null) {
				squadra.discard();
			}
		}
	}

	// ------------------------------------------------------------------ the track

	/** Over the sand strip, from one mark to the next, against the clock. */
	static final class Pista extends Lavoro {
		static final int[][] SEGNI = {{-14, 12}, {-13, 8}, {-16, 9}, {-20, 7}, {-24, 9}, {-26, 11}, {-18, 11}, {-14, 12}};
		static final int BENE = 260, COSI = 420;
		private int prossimo;
		private long via;

		Pista(ServerPlayer who, Zona zone) {
			super(who, zone);
			dice(who, ChatFormatting.GRAY, "percorso");
		}

		@Override
		int tick(ServerLevel city, long now) {
			if (lontano() || now - da > 2_400) {
				return -2;
			}
			int[] s = SEGNI[prossimo];
			double x = zona.x(s[0], s[1]) + 0.5, z = zona.z(s[0], s[1]) + 0.5, y = CityTerrain.standY(zona.varco()[0], zona.varco()[1]);
			if (now % 4 == 0) {
				for (int k = 0; k < 4; k++) {
					city.sendParticles(chi, ParticleTypes.HAPPY_VILLAGER, true, false, x, y + 0.3 + k * 0.6, z, 1, 0.1, 0.05, 0.1, 0);
				}
				chi.sendOverlayMessage(prossimo == 0 ? Component.translatable(K + "percorso.vai") : Component.translatable(K + "percorso.tempo", prossimo, SEGNI.length - 1, secondi(now - via)));
			}
			if (Math.hypot(chi.getX() - x, chi.getZ() - z) < 1.7) {
				if (prossimo == 0) {
					via = now;
				}
				city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.7f, 1f + prossimo * 0.08f);
				if (++prossimo >= SEGNI.length) {
					long took = now - via;
					dice(chi, ChatFormatting.WHITE, "percorso.fine", secondi(took));
					return took <= BENE ? 2 : took <= COSI ? 1 : 0;
				}
			}
			return -1;
		}
	}

	static String secondi(long ticks) {
		return String.format(java.util.Locale.ROOT, "%d.%d", ticks / 20, ticks % 20 / 2);
	}

	// ------------------------------------------------------------------ the flag

	/** In the ground while the flag goes up, and still: some seconds are enough. */
	static final class Bandiera extends Lavoro {
		private static final int FERMO = 160;
		private Vec3 dove;
		private int fermo;

		Bandiera(ServerPlayer who, Zona zone) {
			super(who, zone);
			dice(who, ChatFormatting.GRAY, "bandiera");
		}

		@Override
		int tick(ServerLevel city, long now) {
			long clock = city.getServer().overworld().getOverworldClockTime();
			double hour = it.trapanimafia.core.CityCalendar.hour(clock);
			if (lontano() || hour >= 9) {
				return -2;
			}
			if (hour < 8) {
				if (now % 20 == 0) {
					chi.sendOverlayMessage(Component.translatable(K + "bandiera.presto"));
				}
				return -1;
			}
			boolean near = Math.hypot(chi.getX() - zona.x(0, 30), chi.getZ() - zona.z(0, 30)) < 16;
			if (!near || dove == null || dove.distanceTo(chi.position()) > 0.6) {
				dove = chi.position();
				fermo = 0;
			}
			fermo++;
			if (now % 10 == 0) {
				chi.sendOverlayMessage(Component.translatable(K + (near ? "bandiera.fermo" : "bandiera.vicino"), Math.max(0, (FERMO - fermo) / 20)));
			}
			return near && fermo >= FERMO ? 2 : -1;
		}
	}
}
