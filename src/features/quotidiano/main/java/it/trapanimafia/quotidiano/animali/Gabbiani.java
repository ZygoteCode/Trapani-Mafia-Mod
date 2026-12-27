package it.trapanimafia.quotidiano.animali;

import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.fauna.Atto;
import it.trapanimafia.personaggi.fauna.Stormi;
import it.trapanimafia.personaggi.fauna.UccelloEntity;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.residents.entity.CittadinoEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The gulls of the port and the sandwich (phase 32 [AD-58]): whoever eats in the open where they live hears a cry over their head, and has two seconds. Who looks up at it, or crouches over their lunch, keeps it; the others learn something. At
 * the most twice a day: they are thieves, not a plague. Server thread.
 */
final class Gabbiani {
	private static final double VICINO = 46, ALTO = 15;
	private static final int CALA = 44, SALE = 60, AL_GIORNO = 2, OGNI = 9;

	/** One that is coming down on somebody. */
	private static final class Picchiata {
		final UccelloEntity seen;
		final long da;
		final double x, y, z;
		boolean preso, via;
		double fx, fy, fz;
		long su;

		Picchiata(UccelloEntity seen, long now) {
			this.seen = seen;
			da = now;
			x = seen.getX();
			y = seen.getY();
			z = seen.getZ();
		}
	}

	private static final Map<UUID, Picchiata> ORA = new HashMap<>();
	/** How many times each has been robbed today: {day, times}. */
	private static final Map<UUID, long[]> OGGI = new HashMap<>();

	private Gabbiani() {
	}

	static void clear() {
		ORA.clear();
		OGGI.clear();
	}

	/** Whether it is seen coming: by how much one looks at it, from −1 to 1, and whether one is crouching over it. Pure. */
	static boolean sventata(double look, boolean crouching) {
		return look > 0.9 || crouching;
	}

	static void secondo(ServerLevel city, long day, double hour) {
		if (hour < 6.5 || hour > 19.5) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			ItemStack food = p.getMainHandItem();
			if (ORA.containsKey(p.getUUID()) || p.isCreative() || p.isPassenger() || food.isEmpty() || !food.has(DataComponents.FOOD) || !p.isUsingItem() && city.getRandom().nextInt(3) != 0 || city.getRandom().nextInt(OGNI) != 0
					|| !city.canSeeSky(p.blockPosition().above())) {
				continue;
			}
			long[] had = OGGI.get(p.getUUID());
			if (had != null && had[0] == day && had[1] >= AL_GIORNO || Stormi.places().stream().noneMatch(c -> Math.hypot(c.x() - p.getX(), c.z() - p.getZ()) < VICINO)) {
				continue;
			}
			double a = city.getRandom().nextDouble() * Math.PI * 2;
			UccelloEntity g = PersonaggiFeature.GABBIANO.create(city, EntitySpawnReason.EVENT);
			if (g == null) {
				continue;
			}
			g.snapTo(p.getX() + Math.cos(a) * 17, p.getY() + ALTO, p.getZ() + Math.sin(a) * 17, 0, 0);
			g.act(Atto.PLANA);
			city.addFreshEntity(g);
			ORA.put(p.getUUID(), new Picchiata(g, city.getGameTime()));
			city.playSound(null, g.getX(), p.getY() + 6, g.getZ(), PersonaggiFeature.VERSO_GABBIANO, SoundSource.AMBIENT, 1.4f, 1.05f);
			OGGI.put(p.getUUID(), new long[] {day, had != null && had[0] == day ? had[1] + 1 : 1});
		}
	}

	static void tick(ServerLevel city) {
		for (Map.Entry<UUID, Picchiata> e : Map.copyOf(ORA).entrySet()) {
			Picchiata g = e.getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			if (p == null || p.level() != city || g.seen.isRemoved()) {
				g.seen.discard();
				ORA.remove(e.getKey());
				continue;
			}
			long t = city.getGameTime() - g.da;
			if (!g.via) {
				double k = Math.min(1, t / (double) CALA), s = k * k * (3 - 2 * k), x = g.x + (p.getX() - g.x) * s, z = g.z + (p.getZ() - g.z) * s, y = g.y + (p.getY() + 1.35 - g.y) * (k * k);
				vola(g, x, y, z, k > 0.7 ? Atto.VOLO : Atto.PLANA);
				if (k >= 0.86) {
					arriva(city, p, g);
				}
				continue;
			}
			double k = (city.getGameTime() - g.su) / (double) SALE;
			if (k >= 1) {
				g.seen.discard();
				ORA.remove(e.getKey());
				continue;
			}
			vola(g, g.fx + (g.fx - g.x) * k * 1.4, g.fy + ALTO * k * k + 2 * k, g.fz + (g.fz - g.z) * k * 1.4, Atto.VOLO);
		}
	}

	private static void vola(Picchiata g, double x, double y, double z, Atto how) {
		double dx = x - g.seen.getX(), dz = z - g.seen.getZ();
		float yaw = Math.hypot(dx, dz) < 0.01 ? g.seen.getYRot() : (float) Math.toDegrees(Math.atan2(-dx, dz));
		g.seen.act(how);
		g.seen.tieni(x, y, z, yaw, 18);
	}

	private static void arriva(ServerLevel city, ServerPlayer p, Picchiata g) {
		g.via = true;
		g.su = city.getGameTime();
		g.fx = g.seen.getX();
		g.fy = g.seen.getY();
		g.fz = g.seen.getZ();
		var look = p.getLookAngle();
		double dx = g.fx - p.getX(), dy = g.fy - p.getEyeY(), dz = g.fz - p.getZ(), far = Math.max(0.01, Math.sqrt(dx * dx + dy * dy + dz * dz));
		ItemStack food = p.getMainHandItem();
		if (sventata((look.x * dx + look.y * dy + look.z * dz) / far, p.isShiftKeyDown()) || food.isEmpty() || !food.has(DataComponents.FOOD)) {
			Vita.scrive(p, ChatFormatting.AQUA, "gabbiano.sventato." + p.getRandom().nextInt(3));
			return;
		}
		g.preso = true;
		p.stopUsingItem();
		Vita.scrive(p, ChatFormatting.GOLD, "gabbiano.preso." + p.getRandom().nextInt(4), food.getHoverName());
		food.shrink(1);
		city.playSound(null, p.blockPosition(), PersonaggiFeature.VERSO_GABBIANO, SoundSource.AMBIENT, 1.2f, 1.25f);
		List<CittadinoEntity> near = city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(9, 3, 9), c -> c.resident() != null && !c.speaking());
		if (!near.isEmpty()) {
			near.getFirst().face(p, 80);
			Vita.dice(near.getFirst(), "gabbiano.passante." + p.getRandom().nextInt(3));
			near.getFirst().gesture(it.trapanimafia.residents.model.Gesto.RIDE);
		}
	}
}
