package it.trapanimafia.civic;

import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.arredi.ScrittaEntity;
import it.trapanimafia.vehicles.Patente;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.AABB;

import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The panels that say how fast one goes (phase 19 [NC3-125]): at the gates of the towns and before the cameras. Who comes towards one, driving themselves or one of the city, reads their own speed on it, with a glad face within the limit and a
 * sad one over it; with nobody about it is dark. It never fines.
 */
final class Pannelli {
	private static final double LONTANO = 46, LARGO = 9;
	private static final int VERDE = 0xFF7BE36A, ROSSO = 0xFFFF5A36;
	private static final Set<ScrittaEntity> QUI = ConcurrentHashMap.newKeySet();

	private Pannelli() {
	}

	static void register() {
		ScrittaEntity.nata = e -> {
			if (e.getBlockState().is(ArrediInterni.all().get("pannello_velocita"))) {
				QUI.add(e);
			}
		};
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> QUI.clear());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 5 == 2 && !QUI.isEmpty()) {
				tick(level);
			}
		});
	}

	/** What a panel writes for a speed: the number and the face. Pure. */
	static List<String> righe(double kmh, int limit) {
		long n = Math.round(kmh);
		return List.of(Long.toString(n), n <= limit ? "\u263A" : "\u2639");
	}

	/** Whether who is there, moving so, comes towards a panel that looks a way: it is in front of it, near enough, not beside the street, and gets nearer. Pure. */
	static boolean arriva(double dx, double dz, double paceX, double paceZ, int lookX, int lookZ) {
		double ahead = dx * lookX + dz * lookZ, across = Math.abs(dx * lookZ - dz * lookX);
		return ahead > 1 && ahead < LONTANO && across < LARGO && paceX * lookX + paceZ * lookZ < -0.02;
	}

	private static void tick(ServerLevel city) {
		for (Iterator<ScrittaEntity> i = QUI.iterator(); i.hasNext(); ) {
			ScrittaEntity e = i.next();
			if (e.isRemoved() || e.getLevel() != city) {
				i.remove();
				continue;
			}
			double x = e.getBlockPos().getX() + 0.5, y = e.getBlockPos().getY(), z = e.getBlockPos().getZ() + 0.5;
			VehicleEntity who = null;
			if (city.getNearestPlayer(x, y, z, 72, false) != null && e.getBlockState().hasProperty(HorizontalDirectionalBlock.FACING)) {
				Direction look = e.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
				double least = Double.MAX_VALUE;
				for (VehicleEntity v : city.getEntitiesOfClass(VehicleEntity.class, new AABB(x - LONTANO, y - 8, z - LONTANO, x + LONTANO, y + 8, z + LONTANO))) {
					double d = Math.hypot(v.getX() - x, v.getZ() - z), pace = v.passo();
					// who drives themselves moves on their own computer: here only how fast counts, and the way they look
					double yaw = Math.toRadians(v.getYRot()), px = v.isTraffic() ? v.paceX() : -Math.sin(yaw) * pace, pz = v.isTraffic() ? v.paceZ() : Math.cos(yaw) * pace;
					if (d < least && arriva(v.getX() - x, v.getZ() - z, px, pz, look.getStepX(), look.getStepZ())) {
						least = d;
						who = v;
					}
				}
			}
			List<String> now = who == null ? List.of() : righe(Patente.kmh(who.passo()), Velocita.limite(x, z));
			if (!now.equals(e.lines())) {
				e.write(now, now.isEmpty() ? 0 : now.getLast().equals("\u263A") ? VERDE : ROSSO, "");
			}
		}
	}
}
