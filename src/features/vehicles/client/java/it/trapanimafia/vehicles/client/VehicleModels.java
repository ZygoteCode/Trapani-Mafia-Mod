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
			case UTILITARIA, AUTOBUS, MINIBUS, CORRIERA, TRATTORE, FUORISTRADA, AUTOPOMPA -> new String[]{"wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr"};
			// the pedals stay as the feet hold them, as when one lets the bike run
			case BICI, MONOPATTINO -> new String[]{"front_wheel", "rear_wheel"};
			case CAMION, CISTERNA -> new String[]{"wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr", "wheel_rl2", "wheel_rr2"};
		};
	}

	public static LayerDefinition create(VehicleType kind) {
		return switch (kind) {
			case MOTORINO -> VeicoliMesh.motorino();
			case UTILITARIA -> VeicoliMesh.utilitaria();
			case MOTOCARRO -> VeicoliMesh.motocarro();
			case AUTOBUS -> VeicoliMesh.autobus();
			case MINIBUS -> VeicoliMesh.minibus();
			case BICI -> VeicoliMesh.bici();
			case MONOPATTINO -> VeicoliMesh.monopattino();
			// the fire engine has no body of boxes: should its own not be there, that of the lorry
			case CAMION, AUTOPOMPA -> VeicoliMesh.autocarro();
			case CORRIERA -> VeicoliMesh.corriera();
			case TRATTORE -> VeicoliMesh.trattore();
			case CISTERNA -> VeicoliMesh.cisterna();
			case FUORISTRADA -> VeicoliMesh.fuoristrada();
		};
	}
}
