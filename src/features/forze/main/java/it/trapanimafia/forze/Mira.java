package it.trapanimafia.forze;

import it.trapanimafia.core.TrapaniIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * What the one who aims sees and says (phase 28 [FA-23, FA-47]): how the breath moves the view, where the marks of the sight fall on the screen, and the two notes between the screen and the server. The figures are of the game; pure but for
 * the notes.
 */
public final class Mira {
	/** For how far away the marks on the sight of the tracked one are, in blocks. */
	public static final int[] TACCHE = Bersagli.TACCHE;
	/** From when one is steady and until when, in seconds; how wide the view goes round then and at the worst, in degrees. */
	private static final double CALMA = 1.1, LUNGO = 5, STANCO = 9;
	private static final double FERMO = 0.1, LARGO = 0.6;

	/** Who sits in it presses the button. */
	public record Spara() implements CustomPacketPayload {
		public static final Spara ORA = new Spara();
		public static final Type<Spara> TYPE = new Type<>(TrapaniIds.id("forze_spara"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Spara> CODEC = StreamCodec.unit(ORA);

		@Override
		public Type<Spara> type() {
			return TYPE;
		}
	}

	/** Whether the sight of the tracked one is up, and whether it may shoot now. */
	public record Vista(boolean accesa, boolean pronta) implements CustomPacketPayload {
		public static final Vista SPENTA = new Vista(false, false);
		public static final Type<Vista> TYPE = new Type<>(TrapaniIds.id("forze_mirino"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Vista> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Vista::accesa, ByteBufCodecs.BOOL, Vista::pronta, Vista::new);

		@Override
		public Type<Vista> type() {
			return TYPE;
		}
	}

	/** How a turn on the station goes: the part of it the thing has been kept in the ring, whether it is in it now, the ticks that are left; less than nothing when it is over. */
	public record Tenuto(int cento, boolean dentro, int resta) implements CustomPacketPayload {
		public static final Tenuto NIENTE = new Tenuto(0, false, -1);
		public static final Type<Tenuto> TYPE = new Type<>(TrapaniIds.id("forze_tenuto"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Tenuto> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Tenuto::cento, ByteBufCodecs.BOOL, Tenuto::dentro, ByteBufCodecs.VAR_INT, t -> t.resta + 1, (all, in, left) -> new Tenuto(all, in, left - 1));

		@Override
		public Type<Tenuto> type() {
			return TYPE;
		}
	}

	/** How a flight or an outing goes: which course, the next gate, how many have been taken, for how many ticks the target has been kept (-1 when there is none), since when, the ticks that are left. */
	public record Rotta(String percorso, int porta, int prese, int tenuti, long da, int resta) implements CustomPacketPayload {
		public static final Rotta NIENTE = new Rotta("", 0, 0, -1, 0, 0);
		public static final Type<Rotta> TYPE = new Type<>(TrapaniIds.id("forze_rotta"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Rotta> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(16), Rotta::percorso, ByteBufCodecs.VAR_INT, Rotta::porta, ByteBufCodecs.VAR_INT, Rotta::prese, ByteBufCodecs.VAR_INT, r -> r.tenuti + 1, ByteBufCodecs.VAR_LONG, Rotta::da,
				ByteBufCodecs.VAR_INT, Rotta::resta, (course, gate, taken, kept, since, left) -> new Rotta(course, gate, taken, kept - 1, since, left));

		public boolean niente() {
			return percorso.isEmpty();
		}

		@Override
		public Type<Rotta> type() {
			return TYPE;
		}
	}

	/** The simulator is to be opened. */
	public record Simula() implements CustomPacketPayload {
		public static final Simula ORA = new Simula();
		public static final Type<Simula> TYPE = new Type<>(TrapaniIds.id("forze_simula"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Simula> CODEC = StreamCodec.unit(ORA);

		@Override
		public Type<Simula> type() {
			return TYPE;
		}
	}

	/** How it went at the simulator: the rings, how long it took. */
	public record Simulato(int porte, int ticks) implements CustomPacketPayload {
		public static final Type<Simulato> TYPE = new Type<>(TrapaniIds.id("forze_simulato"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Simulato> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Simulato::porte, ByteBufCodecs.VAR_INT, Simulato::ticks, Simulato::new);

		@Override
		public Type<Simulato> type() {
			return TYPE;
		}
	}

	private Mira() {
	}

	/** How steady one is after having looked for so many seconds: from 0 to 1. */
	public static double fermezza(double seconds) {
		return seconds < CALMA ? Math.max(0, seconds) / CALMA : seconds < LUNGO ? 1 : Math.max(0.2, 1 - 0.8 * (seconds - LUNGO) / (STANCO - LUNGO));
	}

	/** Which way the breath has moved the view after so many seconds: degrees to the right, and down. */
	public static double[] respiro(double seconds, long seed, boolean calm) {
		double wide = (FERMO + (LARGO - FERMO) * Math.pow(1 - fermezza(seconds), 1.6)) * (calm ? 0.5 : 1), a = Math.floorMod(seed, 628L) / 100.0, turn = 2 * Math.PI * seconds;
		return new double[] {wide * (0.7 * Math.sin(0.19 * turn + a) + 0.35 * Math.sin(0.57 * turn + 2 * a)), wide * (0.85 * Math.sin(0.27 * turn + 1.7 * a) + 0.25 * Math.sin(0.73 * turn + a))};
	}

	/** Where what leaves the tube passes when it has gone so far over the ground. {@code mouth} as {@link it.trapanimafia.vehicles.Torretta#bocca} gives it. */
	public static double[] dove(double[] mouth, double far) {
		double flat = Math.max(1e-6, Math.hypot(mouth[3], mouth[5])), t = far / (Bersagli.PASSO * flat);
		return new double[] {mouth[0] + mouth[3] / flat * far, mouth[1] + mouth[4] * Bersagli.PASSO * t - Bersagli.CADE * t * t / 2, mouth[2] + mouth[5] / flat * far};
	}

	/** What the tube points at, so far away. */
	public static double[] dritto(double[] mouth, double far) {
		return new double[] {mouth[0] + mouth[3] * far, mouth[1] + mouth[4] * far, mouth[2] + mouth[5] * far};
	}

	/**
	 * Where a point of the world is on the screen.
	 *
	 * @param yaw, pitch, fov the camera: the first two in degrees, how much it sees from top to bottom in radians
	 * @return {x, y} from the upper left corner, or null when it is behind or beyond the edges
	 */
	public static double[] schermo(double[] at, double ex, double ey, double ez, double yaw, double pitch, double fov, int w, int h) {
		double a = Math.toRadians(yaw), b = Math.toRadians(pitch), dx = at[0] - ex, dy = at[1] - ey, dz = at[2] - ez;
		double fx = -Math.sin(a) * Math.cos(b), fy = -Math.sin(b), fz = Math.cos(a) * Math.cos(b), rx = -Math.cos(a), rz = -Math.sin(a);
		double ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
		double ahead = dx * fx + dy * fy + dz * fz;
		if (ahead < 0.2) {
			return null;
		}
		double k = h / 2.0 / Math.tan(fov / 2), x = w / 2.0 + (dx * rx + dz * rz) / ahead * k, y = h / 2.0 - (dx * ux + dy * uy + dz * uz) / ahead * k;
		return x < 0 || y < 0 || x > w || y > h ? null : new double[] {x, y};
	}
}
