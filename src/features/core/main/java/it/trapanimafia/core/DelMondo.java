package it.trapanimafia.core;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.MinecraftServer;

/**
 * Something that belongs to a world, at hand in memory and saved with it [NC2-5]: the orders that have been paid for, the money lent. The rule is that when money is taken, what is owed for
 * it is already in here. The value never changes inside: one saves a new one. Server thread.
 */
public final class DelMondo<T> {
	private final AttachmentType<T> type;
	private final T empty;
	private T now;
	private MinecraftServer of;

	/** To be made while the mod starts, as every attachment. */
	public DelMondo(String id, Codec<T> codec, T empty) {
		type = AttachmentRegistry.create(TrapaniIds.id(id), b -> b.persistent(codec));
		this.empty = empty;
		// with the world goes what was known of it: the next one starts from its own [NC3-316]
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			now = null;
			of = null;
		});
	}

	public T di(MinecraftServer server) {
		if (of != server) {
			now = server.overworld().getAttachedOrElse(type, empty);
			of = server;
		}
		return now;
	}

	public void salva(MinecraftServer server, T value) {
		of = server;
		now = value;
		server.overworld().setAttached(type, value);
	}

	/** What is known without a server at hand: empty before the first one has asked. */
	public T noto() {
		return now == null ? empty : now;
	}
}
