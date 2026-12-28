package it.trapanimafia.forze;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Set;

/** Where somebody who has been taken out over the sea is brought back to, whatever happens meanwhile (phase 28 [FA-45]): it is written on them, so that who leaves the game in the air finds themselves on the ground when they come back. Server thread. */
final class Rientro {
	private static AttachmentType<List<Double>> dove;

	private Rientro() {
	}

	static void register() {
		// of the old ground only the height is wrong: one still has to be brought back there
		dove = it.trapanimafia.core.Era.luogo(AttachmentRegistry.create(TrapaniIds.id("forze_rientro"), b -> b.persistent(Codec.DOUBLE.listOf())),
				at -> at.size() < 4 ? null : List.of(at.get(0), (double) it.trapanimafia.world.CityTerrain.streetStandY(at.get(0), at.get(2)), at.get(2), at.get(3)));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> riporta(handler.player));
	}

	static void segna(ServerPlayer p) {
		p.setAttached(dove, List.of(p.getX(), p.getY(), p.getZ(), (double) p.getYRot()));
	}

	/** Takes them back, if there is anywhere to go back to. */
	static void riporta(ServerPlayer p) {
		List<Double> at = p.getAttached(dove);
		if (at == null || at.size() < 4) {
			return;
		}
		p.removeAttached(dove);
		ServerLevel city = p.level().getServer().getLevel(TrapaniWorld.LEVEL);
		if (city != null) {
			if (p.getVehicle() != null) {
				p.stopRiding();
			}
			p.resetFallDistance();
			p.teleportTo(city, at.get(0), at.get(1), at.get(2), Set.of(), at.get(3).floatValue(), 0, true);
		}
	}
}
