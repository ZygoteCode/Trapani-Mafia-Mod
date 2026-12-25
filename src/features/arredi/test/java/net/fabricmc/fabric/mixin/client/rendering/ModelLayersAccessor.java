package net.fabricmc.fabric.mixin.client.rendering;

import net.minecraft.client.model.geom.ModelLayerLocation;

import java.util.HashSet;
import java.util.Set;

/** Stands in, in the tests, for the mixin that opens the layers of the models. */
public interface ModelLayersAccessor {
	Set<ModelLayerLocation> OURS = new HashSet<>();

	static Set<ModelLayerLocation> getLayers() {
		return OURS;
	}
}
