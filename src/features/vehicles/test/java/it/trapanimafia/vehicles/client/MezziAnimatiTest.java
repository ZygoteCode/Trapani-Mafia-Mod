package it.trapanimafia.vehicles.client;

import com.google.gson.JsonParser;
import it.trapanimafia.civic.client.MezziLavoriModels;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.client.mesh.Passata;
import it.trapanimafia.events.client.CorriereModels;
import it.trapanimafia.events.client.RegataModels;
import it.trapanimafia.events.client.TraslochiModels;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** The lorries, the vans, the machines and the boats made of free faces (phase 15 [NC3-207, NC3-211, NC3-214]) are moved by the clips made for those of boxes: the same bones, hinged at the same places. */
class MezziAnimatiTest {
	private static ModelPart mesh(String feature, String name) throws IOException {
		return MeshParts.legge(JsonParser.parseString(Files.readString(Path.of("src/features/" + feature + "/client/resources/assets/trapani_mafia/meshes/" + name + ".json"))).getAsJsonObject());
	}

	private static void same(String feature, String mesh, LayerDefinition boxes, AnimationDefinition... clips) throws IOException {
		ModelPart root = mesh(feature, mesh);
		Function<String, ModelPart> now = root.createPartLookup(), before = boxes.bakeRoot().createPartLookup();
		for (AnimationDefinition clip : clips) {
			clip.bake(root).apply(300, 1f); // it stops here when a bone is not there
			for (String bone : clip.boneAnimations().keySet()) {
				ModelPart a = before.apply(bone), b = now.apply(bone);
				assertNotNull(b, mesh + ": " + bone);
				float[] p = {a.getInitialPose().x(), a.getInitialPose().y(), a.getInitialPose().z()}, q = {b.getInitialPose().x(), b.getInitialPose().y(), b.getInitialPose().z()};
				// a lamp that turns or goes on and off does so wherever it is: the others are hinges
				if (!bone.startsWith("l") && !bone.startsWith("getti") && !bone.equals("getto") && !bone.equals("tubo")) {
					for (int k = 0; k < 3; k++) {
						assertEquals(p[k], q[k], 0.01, mesh + ": " + bone + " " + "xyz".charAt(k));
					}
				}
			}
		}
	}

	@Test
	void theClipsStillFit() throws IOException {
		same("vehicles", "autobotte", AutobotteModels.autobotte(), AutobotteModels.AUTOBOTTE_FERMO, AutobotteModels.AUTOBOTTE_EROGA);
		same("vehicles", "carro_attrezzi", SoccorsoModels.carroAttrezzi(), SoccorsoModels.CARRO_VIAGGIO, SoccorsoModels.CARRO_INCLINA);
		same("vehicles", "cestello", CestelloModels.cestello(), CestelloModels.CESTELLO_FERMO, CestelloModels.CESTELLO_SALE);
		same("vehicles", "compattatore", RifiutiModels.compattatore(), RifiutiModels.COMPATTATORE_VIAGGIO, RifiutiModels.COMPATTATORE_SVUOTA);
		same("vehicles", "spazzatrice", SpazzatriceModels.spazzatrice(), SpazzatriceModels.SPAZZATRICE_SPAZZA);
		same("events", "furgone_corriere", CorriereModels.corriere(), CorriereModels.CORRIERE_CHIUSO, CorriereModels.CORRIERE_APERTO);
		same("events", "furgone_traslochi", TraslochiModels.furgone(), TraslochiModels.FURGONE_CHIUSO, TraslochiModels.FURGONE_APERTO);
		same("events", "furgone_traduzioni", TraslochiModels.furgone(), TraslochiModels.FURGONE_CHIUSO, TraslochiModels.FURGONE_APERTO);
		same("events", "gozzo_regata", RegataModels.gozzoRegata(), RegataModels.GOZZO_REGATA_FERMO, RegataModels.GOZZO_REGATA_VOGA, RegataModels.GOZZO_REGATA_FESTA);
		same("events", "cestista", it.trapanimafia.events.client.BasketModels.cestista(), it.trapanimafia.events.client.BasketModels.CESTISTA_TIRO, it.trapanimafia.events.client.BasketModels.CESTISTA_PALLEGGIO,
				it.trapanimafia.events.client.BasketModels.CESTISTA_DIFESA);
		same("events", "arbitro", it.trapanimafia.events.client.BasketModels.arbitro(), it.trapanimafia.events.client.BasketModels.ARBITRO_FISCHIO);
		same("civic", "escavatore", MezziLavoriModels.escavatore(), MezziLavoriModels.ESCAVATORE_SCAVA);
		same("civic", "rullo", MezziLavoriModels.rullo(), MezziLavoriModels.RULLO_RULLA);
	}

	/** What the code turns by name: the blades, the bucket on its rope, the oars. */
	@Test
	void whatSpinsIsThere() throws IOException {
		Function<String, ModelPart> helicopter = mesh("provincia", "elicottero").createPartLookup(), plane = mesh("provincia", "anfibio").createPartLookup();
		for (String bone : new String[] {"rotore", "rotore_coda", "cavo", "rotore_disco", "rotore_coda_disco"}) {
			assertNotNull(helicopter.apply(bone), bone);
		}
		for (String bone : new String[] {"elica_destro", "elica_sinistro", "elica_destro_disco", "elica_sinistro_disco"}) {
			assertNotNull(plane.apply(bone), bone);
		}
		// the discs one sees through are not in the pass of the body
		ModelPart root = mesh("provincia", "elicottero"), disc = root.createPartLookup().apply("rotore_disco");
		Passata.CORPO.apply(new Passata.Ossa(root));
		assertFalse(disc.visible);
		ModelPart boat = mesh("arredi", "gozzo");
		assertNotNull(boat.getChild("scafo"));
		assertNotNull(boat.getChild("left_paddle"));
		assertNotNull(boat.getChild("right_paddle"));
	}

	/** The hands of a player reach what they hold: the arm, as long as those of the game, points there. */
	@Test
	void theHandsPointAtTheWheel() {
		// straight ahead and level with the shoulders: the arms are held out
		float seat = 1, up = seat * 16 - 0.6f * 16 + (24 - 2) * 0.9375f;
		float[] out = SulManubrio.braccia(new float[] {5 * 0.9375f, up, -10, -5 * 0.9375f, up, -10}, new float[] {0, seat, 0});
		assertEquals(-Math.PI / 2, out[0], 1e-3);
		assertEquals(0, out[1], 1e-3);
		assertEquals(-Math.PI / 2, out[2], 1e-3);
		// what is to the right of the right shoulder is reached by turning the arm outwards, to the left of the model
		float[] wide = SulManubrio.braccia(new float[] {12, up, -10, -5 * 0.9375f, up, -10}, new float[] {0, seat, 0});
		assertEquals(Math.atan2(12 - 5 * 0.9375, 10), wide[1], 1e-3);
		// down at the side: the arm hangs
		float[] low = SulManubrio.braccia(new float[] {5 * 0.9375f, up - 9, -0.01f, -5 * 0.9375f, up - 9, -0.01f}, new float[] {0, seat, 0});
		assertEquals(0, low[0], 0.01);
	}
}
