package it.trapanimafia.vehicles.client;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.vehicles.VehicleType;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/** The models of the vehicles ({@link VeicoliMesh}, made in Blockbench by tools/gen_veicoli.py): those of boxes, for what is far. */
public final class VehicleModels {
	private VehicleModels() {
	}

	public static ModelLayerLocation layer(VehicleType kind) {
		return new ModelLayerLocation(TrapaniIds.id(kind.id()), "main");
	}

	public static LayerDefinition create(VehicleType kind) {
		return switch (kind) {
			case MOTORINO -> VeicoliMesh.motorino();
			case UTILITARIA -> VeicoliMesh.utilitaria();
			case MOTOCARRO -> VeicoliMesh.motocarro();
			case AUTOBUS -> VeicoliMesh.autobus();
			case MINIBUS, AUTOEMOTECA -> VeicoliMesh.minibus();
			case BICI -> VeicoliMesh.bici();
			case MONOPATTINO -> VeicoliMesh.monopattino();
			// the trucks of the fire brigade and the lorry of the marble have no body of boxes: should their own not be there, that of the lorry
			case CAMION, PIANALE, AUTOPOMPA, AUTOSCALA, AUTOBOTTEPOMPA, AUTOGRU, CARRO_SOCCORSO, MEZZO_AEROPORTUALE, FURGONE_VVF, AMBULANZA, AUTOMEDICA, CAMION_TELONATO, FUORISTRADA_TELONATO, BLINDATO, CINGOLATO -> VeicoliMesh.autocarro();
			case CORRIERA -> VeicoliMesh.corriera();
			case TRATTORE -> VeicoliMesh.trattore();
			case CISTERNA -> VeicoliMesh.cisterna();
			case FUORISTRADA, FUORISTRADA_VVF -> VeicoliMesh.fuoristrada();
		};
	}
}
