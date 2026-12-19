package it.trapanimafia.vehicles.client;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.vehicles.VehicleType;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/** The models of the vehicles ({@link VeicoliMesh}, made in Blockbench by tools/gen_veicoli.py) and the names of the wheels that turn. */
public final class VehicleModels {
	private VehicleModels() {
	}

	public static ModelLayerLocation layer(VehicleType kind) {
		return new ModelLayerLocation(TrapaniIds.id(kind.id()), "main");
	}

	public static String[] wheels(VehicleType kind) {
		return switch (kind) {
			case MOTORINO -> new String[]{"front_wheel", "rear_wheel"};
			case MOTOCARRO -> new String[]{"front_wheel", "wheel_rl", "wheel_rr"};
			case UTILITARIA, AUTOBUS, MINIBUS -> new String[]{"wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr"};
		};
	}

	public static LayerDefinition create(VehicleType kind) {
		return switch (kind) {
			case MOTORINO -> VeicoliMesh.motorino();
			case UTILITARIA -> VeicoliMesh.utilitaria();
			case MOTOCARRO -> VeicoliMesh.motocarro();
			case AUTOBUS -> VeicoliMesh.autobus();
			case MINIBUS -> VeicoliMesh.minibus();
		};
	}
}
