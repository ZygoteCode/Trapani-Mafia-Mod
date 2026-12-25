package net.fabricmc.fabric.mixin.object.builder;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;

import java.util.HashMap;
import java.util.Map;

/** Stands in, in the tests, for the mixin that opens the attributes of the creatures. */
public interface DefaultAttributesAccessor {
	Map<EntityType<? extends LivingEntity>, AttributeSupplier> OURS = new HashMap<>();

	static Map<EntityType<? extends LivingEntity>, AttributeSupplier> getRegistry() {
		return OURS;
	}
}
