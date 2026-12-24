package it.trapanimafia.vehicles.client;

import com.google.gson.JsonParser;
import it.trapanimafia.client.mesh.MeshParts;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** The lorries of the city made of free faces (phase 15 [NC3-207, NC3-214]) are moved by the clips made for those of boxes: the same bones, hinged at the same places. */
class MezziAnimatiTest {
	private static void same(String mesh, LayerDefinition boxes, AnimationDefinition... clips) throws IOException {
		ModelPart root = MeshParts.legge(JsonParser.parseString(Files.readString(Path.of("src/features/vehicles/client/resources/assets/trapani_mafia/meshes/" + mesh + ".json"))).getAsJsonObject());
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
		same("autobotte", AutobotteModels.autobotte(), AutobotteModels.AUTOBOTTE_FERMO, AutobotteModels.AUTOBOTTE_EROGA);
		same("carro_attrezzi", SoccorsoModels.carroAttrezzi(), SoccorsoModels.CARRO_VIAGGIO, SoccorsoModels.CARRO_INCLINA);
		same("cestello", CestelloModels.cestello(), CestelloModels.CESTELLO_FERMO, CestelloModels.CESTELLO_SALE);
		same("compattatore", RifiutiModels.compattatore(), RifiutiModels.COMPATTATORE_VIAGGIO, RifiutiModels.COMPATTATORE_SVUOTA);
		same("spazzatrice", SpazzatriceModels.spazzatrice(), SpazzatriceModels.SPAZZATRICE_SPAZZA);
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
