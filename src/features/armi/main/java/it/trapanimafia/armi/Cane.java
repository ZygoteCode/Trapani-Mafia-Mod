package it.trapanimafia.armi;

import it.trapanimafia.armi.SelvaticoEntity.Atto;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * The dog that goes along (phase 29 [AR-25]): it looks for game in front of who it is with, to one side and to the other, stops with a paw in the air when it has found something, fetches what lies in the grass and puts it down at their feet. It
 * never barks at anything. Lent by a friend for the morning, or one's own. Server thread; what it decides is pure.
 */
final class Cane {
	enum Modo {
		CERCA, FERMA, VA, PORTA, SEDUTO
	}

	/** How far it smells something, how far it goes for something, how near one it puts it down, how far it may be from who it is with. */
	static final double FIUTO = 13, CERCHIA = 70, AI_PIEDI = 2.3, LONTANO = 34;
	private static final String T = "trapani_mafia.armi.cane.";

	private static final class Vivo {
		final String nome;
		final boolean mio;
		CaneEntity e;
		Modo modo = Modo.CERCA;
		SelvaticoEntity preda;
		double x, y, z;
		float yaw;
		int da, annusa, fermo;

		Vivo(String nome, boolean mio) {
			this.nome = nome;
			this.mio = mio;
		}
	}

	private static final Map<UUID, Vivo> CANI = new HashMap<>();

	private Cane() {
	}

	static void clear() {
		CANI.clear();
	}

	/**
	 * What it does next. Pure.
	 *
	 * @param lying   whether something of who it is with lies in the grass, {@code reached} whether it is there, {@code home} whether it has come back to them with it
	 * @param scent   whether there is game within reach of its nose
	 * @param far     how far it is from who it is with
	 */
	static Modo decide(Modo now, boolean lying, boolean reached, boolean home, boolean scent, double far) {
		return switch (now) {
			case SEDUTO -> Modo.SEDUTO;
			case PORTA -> !lying || home ? Modo.CERCA : Modo.PORTA;
			case VA -> !lying ? Modo.CERCA : reached ? Modo.PORTA : Modo.VA;
			default -> lying ? Modo.VA : scent && far < LONTANO ? Modo.FERMA : Modo.CERCA;
		};
	}

	/** One comes along: a friend's for the morning, or one's own. */
	static void viene(ServerPlayer p, String name, boolean own) {
		Vivo v = CANI.get(p.getUUID());
		if (v == null || !v.nome.equals(name)) {
			via(p.getUUID());
			CANI.put(p.getUUID(), new Vivo(name, own));
		}
	}

	static void via(UUID who) {
		Vivo v = CANI.remove(who);
		if (v != null && v.e != null) {
			v.e.discard();
		}
	}

	static boolean conMe(ServerPlayer p) {
		return CANI.containsKey(p.getUUID());
	}

	static String nome(ServerPlayer p) {
		Vivo v = CANI.get(p.getUUID());
		return v == null ? "" : v.nome;
	}

	/** Whether the one with somebody is only lent. */
	static boolean prestato(ServerPlayer p) {
		Vivo v = CANI.get(p.getUUID());
		return v != null && !v.mio;
	}

	/** A hand on its head: it sits, or it gets up. */
	static boolean tocca(ServerPlayer p, CaneEntity e) {
		Vivo v = CANI.get(p.getUUID());
		if (v == null || v.e != e) {
			p.sendOverlayMessage(Component.translatable(T + "altrui"));
			return true;
		}
		v.modo = v.modo == Modo.SEDUTO ? Modo.CERCA : Modo.SEDUTO;
		p.level().playSound(null, e.blockPosition(), ArmiSuoni.ANSIMA, SoundSource.NEUTRAL, 0.8f, 1);
		p.sendOverlayMessage(Component.translatable(T + (v.modo == Modo.SEDUTO ? "seduto" : "andiamo"), v.nome));
		return true;
	}

	/** The whistle: it comes back from wherever it is; one's own comes from the car or from home, where there is country round one. */
	static void fischia(ServerPlayer p, boolean home) {
		Vivo v = CANI.get(p.getUUID());
		if (home) {
			if (v != null && v.mio) {
				via(p.getUUID());
				p.sendOverlayMessage(Component.translatable(T + "a_casa", v.nome));
			}
			return;
		}
		String own = Carte.uscita(p).cane();
		if (v == null && !own.isEmpty()) {
			Zone.Che here = Caccia.dove(p).che();
			if (here == Zone.Che.ABITATO || here == Zone.Che.ACQUA) {
				p.sendOverlayMessage(Component.translatable(T + "in_paese", own).withStyle(ChatFormatting.YELLOW));
				return;
			}
			viene(p, own, true);
			p.sendOverlayMessage(Component.translatable(T + "arriva", own));
		} else if (v == null) {
			p.sendOverlayMessage(Component.translatable(T + "nessuno").withStyle(ChatFormatting.YELLOW));
		} else {
			if (v.modo == Modo.SEDUTO || v.modo == Modo.FERMA) {
				v.modo = Modo.CERCA;
			}
			v.fermo = 200; // it leaves what it has found
			p.sendOverlayMessage(Component.translatable(T + "arriva", v.nome));
		}
	}

	private static float verso(double dx, double dz) {
		return (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90;
	}

	/** One step towards a place, round what is in the way. @return whether it has moved */
	private static boolean passo(ServerLevel city, Vivo v, double tx, double tz, double pace) {
		double base = Math.atan2(tz - v.z, tx - v.x);
		for (double turn : new double[] {0, 0.4, -0.4, 0.9, -0.9, 1.5, -1.5}) {
			double x = v.x + Math.cos(base + turn) * pace, z = v.z + Math.sin(base + turn) * pace, y = Selvatici.suolo(city, x, z, false);
			if (Double.isNaN(y)) {
				continue;
			}
			y = Selvatici.piede(city, x, y, z);
			if (Math.abs(y - v.y) > 1.6 || !Selvatici.asciutto(city, x, y, z)) {
				continue;
			}
			v.x = x;
			v.z = z;
			v.y += Math.clamp(y - v.y, -0.42, 0.42);
			v.yaw = verso(Math.cos(base + turn), Math.sin(base + turn));
			return true;
		}
		return false;
	}

	/** Behind who it is with, on dry ground: where nobody was looking. */
	private static boolean accanto(ServerLevel city, Vivo v, ServerPlayer p) {
		for (double turn : new double[] {180, 140, 220, 90, 270, 0}) {
			double a = Math.toRadians(p.getYRot() + turn), x = p.getX() - Math.sin(a) * 4, z = p.getZ() + Math.cos(a) * 4, y = Selvatici.suolo(city, x, z, false);
			if (!Double.isNaN(y) && Math.abs(y - p.getY()) < 3 && Selvatici.asciutto(city, x, y, z)) {
				v.x = x;
				v.z = z;
				v.y = Selvatici.piede(city, x, y, z);
				v.yaw = p.getYRot();
				return true;
			}
		}
		return false;
	}

	static void tick(ServerLevel city, long now) {
		for (Iterator<Map.Entry<UUID, Vivo>> i = CANI.entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<UUID, Vivo> one = i.next();
			Vivo v = one.getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(one.getKey());
			if (p == null || !Parte.CACCIA.acceso() || !p.isAlive()) {
				if (v.e != null) {
					v.e.discard();
				}
				i.remove();
				continue;
			}
			if (p.level() != city || p.isPassenger() || p.isSpectator()) { // it goes in the back
				if (v.e != null) {
					v.e.discard();
					v.e = null;
				}
				continue;
			}
			if (v.e == null || v.e.isRemoved()) {
				if (now % 10 != 0 || !accanto(city, v, p)) {
					continue;
				}
				v.e = new CaneEntity(ArmiFeature.CANE, city);
				v.e.setCustomName(Component.literal(v.nome));
				v.e.snapTo(v.x, v.y, v.z, v.yaw, 0);
				v.modo = v.modo == Modo.SEDUTO ? Modo.SEDUTO : Modo.CERCA;
				if (!city.addFreshEntity(v.e)) {
					v.e = null;
					continue;
				}
			}
			vive(city, v, p, now);
		}
	}

	private static void vive(ServerLevel city, Vivo v, ServerPlayer p, long now) {
		double far = Math.hypot(p.getX() - v.x, p.getZ() - v.z);
		if (far > 58 && v.modo != Modo.VA && v.modo != Modo.PORTA && v.modo != Modo.SEDUTO || far > 130) {
			accanto(city, v, p);
			v.modo = Modo.CERCA;
			far = Math.hypot(p.getX() - v.x, p.getZ() - v.z);
		}
		if (v.preda != null && (v.preda.isRemoved() || !Selvatici.giace(v.preda))) {
			v.preda = null;
		}
		if (v.preda == null && now % 8 == 3 && v.modo != Modo.SEDUTO) {
			v.preda = Selvatici.aTerra(p.getUUID(), p.getX(), p.getZ(), v.x, v.z, CERCHIA);
		}
		SelvaticoEntity game = v.fermo > 0 ? null : Selvatici.fiuta(v.x, v.z, FIUTO);
		v.fermo = Math.max(0, v.fermo - 1);
		boolean reached = v.preda != null && Math.hypot(v.preda.getX() - v.x, v.preda.getZ() - v.z) < 1.1;
		Modo next = decide(v.modo, v.preda != null, reached, far < AI_PIEDI, game != null, far);
		if (next != v.modo) {
			if (next == Modo.FERMA) {
				p.sendOverlayMessage(Component.translatable(T + "ferma", v.nome).withStyle(ChatFormatting.GOLD));
			} else if (v.modo == Modo.PORTA) { // at one's feet
				if (v.preda != null) {
					Selvatici.sposta(v.preda, v.x, v.y, v.z, v.yaw + 90);
					p.sendOverlayMessage(Component.translatable(T + "ecco", v.nome).withStyle(ChatFormatting.GREEN));
				}
				v.preda = null;
				city.playSound(null, v.x, v.y, v.z, ArmiSuoni.ANSIMA, SoundSource.NEUTRAL, 0.8f, 1);
			}
			v.modo = next;
			v.da = 0;
		}
		v.da++;
		Atto act = Atto.FERMO;
		switch (v.modo) {
			case SEDUTO -> act = Atto.CHIUSO;
			case FERMA -> {
				act = Atto.ALLERTA;
				v.yaw = verso(game.getX() - v.x, game.getZ() - v.z);
			}
			case VA -> act = passo(city, v, v.preda.getX(), v.preda.getZ(), 0.44) ? Atto.CORRE : Atto.FERMO;
			case PORTA -> {
				act = passo(city, v, p.getX(), p.getZ(), 0.36) ? Atto.CORRE : Atto.FERMO;
				double a = Math.toRadians(v.yaw);
				Selvatici.sposta(v.preda, v.x - Math.sin(a) * 0.92, v.y + 0.62, v.z + Math.cos(a) * 0.92, v.yaw + 90);
			}
			case CERCA -> {
				if (v.annusa > 0) {
					v.annusa--;
					act = Atto.MANGIA;
					if (v.annusa % 24 == 20) {
						city.playSound(null, v.x, v.y, v.z, ArmiSuoni.ANNUSA, SoundSource.NEUTRAL, 0.7f, 0.95f + 0.1f * city.getRandom().nextFloat());
					}
					break;
				}
				if (far < 20 && v.da % 130 == 90) {
					v.annusa = 26 + city.getRandom().nextInt(26);
				}
				// in front, now to one side and now to the other; round who stands still
				boolean still = p.getDeltaMovement().horizontalDistanceSqr() < 0.0009 && Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) < 0.02;
				double a = still ? now / 46.0 : Math.toRadians(p.getYRot() + 90) + 0.85 * Math.sin(now / 27.0), r = still ? 6.5 : 11, tx = p.getX() + Math.cos(a) * r, tz = p.getZ() + Math.sin(a) * r, d = Math.hypot(tx - v.x, tz - v.z);
				if (d > 0.6) {
					double pace = d > 9 ? 0.42 : d > 3 ? 0.27 : 0.11;
					act = passo(city, v, tx, tz, pace) ? pace > 0.2 ? Atto.CORRE : Atto.FERMO : Atto.FERMO;
				}
			}
		}
		v.e.atto(act);
		v.e.tiene(v.x, v.y, v.z, v.yaw, act == Atto.CORRE ? 18 : 12);
	}
}
