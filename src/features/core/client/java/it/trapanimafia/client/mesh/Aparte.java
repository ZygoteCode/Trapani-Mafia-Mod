package it.trapanimafia.client.mesh;

import it.trapanimafia.TrapaniMafiaMod;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * The models of what is drawn without an entity, built aside (phase 33): a ship is made of tens of thousands of numbers, and the first frame in which there was one waited for all of them. Until they are
 * ready there is nothing to draw, for the blink of an eye; they are built again when the game has loaded its resources again. Render thread.
 */
public final class Aparte<T> {
	private final Function<Minecraft, T> make;
	private Object of;
	private CompletableFuture<T> coming;

	public Aparte(Function<Minecraft, T> make) {
		this.make = make;
	}

	/** What has been built, or null while it is being built, and when it could not be. */
	public T pronto(Minecraft mc) {
		if (of != mc.getEntityModels()) {
			of = mc.getEntityModels();
			coming = CompletableFuture.supplyAsync(() -> make.apply(mc), Util.backgroundExecutor()).exceptionally(e -> {
				TrapaniMafiaMod.LOGGER.error("Modelli non costruiti", e);
				return null;
			});
		}
		return coming.getNow(null);
	}
}
