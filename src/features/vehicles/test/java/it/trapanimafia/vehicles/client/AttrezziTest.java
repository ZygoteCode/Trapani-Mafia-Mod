package it.trapanimafia.vehicles.client;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import it.trapanimafia.client.mesh.MeshParts;
import it.trapanimafia.vehicles.Opera;
import it.trapanimafia.vehicles.VehicleType;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What moves on the trucks of the fire brigade (phase 26 [VF-5]): the bones are there, and the basket of the model ends up where the pure sums of {@link Opera} say. */
class AttrezziTest {
	private static ModelPart mesh(String name) throws IOException {
		return MeshParts.legge(JsonParser.parseString(Files.readString(Path.of("src/features/vehicles/client/resources/assets/trapani_mafia/meshes/" + name + ".json"))).getAsJsonObject());
	}

	/** Where the pivot of the last of some bones, one in the other, is: ahead of the middle of the truck, to its right, over the road, in blocks. */
	private static double[] dove(ModelPart root, String... chain) {
		PoseStack pose = new PoseStack();
		ModelPart at = root;
		for (String name : chain) {
			at = at.getChild(name);
			at.translateAndRotate(pose);
		}
		Vector3f v = pose.last().pose().transformPosition(new Vector3f());
		return new double[] {-v.z, -v.x, 1.5 - v.y};
	}

	@Test
	void theBasketIsWhereItIsSent() throws IOException {
		for (Opera o : List.of(new Opera(0, 30, 0.5f, 0, false), new Opera(90, 45, 1, 0, false), new Opera(-120, 20, 0.2f, 0, false), new Opera(35, 70, 0, 0, false))) {
			ModelPart root = mesh("autoscala");
			new Attrezzi(root.createPartLookup()).muove(o.posa(Opera.TUTTO));
			double[] at = dove(root, "body", "torretta", "braccio_1", "braccio_2", "braccio_3", "cesta");
			// the pivot of the basket is where the ladder ends, a little over its hinge
			double[] says = punta(o, 99, 172, 7, 45, 46.6);
			for (int k = 0; k < 3; k++) {
				assertEquals(says[k], at[k], 0.32, o + " " + k);
			}
			assertEquals(0, Math.abs(root.createPartLookup().apply("cesta").xRot) - Math.toRadians(o.alza()), 1e-4, "the basket stays level");
			root = mesh("autogru");
			new Attrezzi(root.createPartLookup()).muove(o.posa(Opera.TUTTO));
			at = dove(root, "body", "torretta", "braccio_1", "braccio_2", "braccio_3", "cima");
			says = punta(o, 96.6, 148, 14.6, 26, 48.6);
			for (int k = 0; k < 3; k++) {
				assertEquals(says[k], at[k], 0.32, "gru " + o + " " + k);
			}
			double[] hook = dove(root, "body", "torretta", "braccio_1", "braccio_2", "braccio_3", "cima", "gancio");
			assertTrue(hook[2] < at[2] - 3.5, "the hook hangs under the end of the boom");
			assertEquals(at[1], hook[1], 0.5, "straight down");
		}
	}

	private static double[] punta(Opera o, double closed, double more, double shoulder, double behind, double high) {
		double t = Math.toRadians(o.giro()), p = Math.toRadians(o.alza()), long_ = (closed + more * o.allunga()) / 16, flat = long_ * Math.cos(p) - shoulder / 16;
		return new double[] {flat * Math.cos(t) - behind / 16, flat * Math.sin(t), high / 16 + long_ * Math.sin(p)};
	}

	@Test
	void theLegsComeOutAndTheShuttersGoUp() throws IOException {
		ModelPart root = mesh("autoscala");
		double[] before = dove(root, "body", "appoggio_destro", "piede_destro");
		new Attrezzi(root.createPartLookup()).muove(new Opera.Posa(1, 0, 0, 0));
		double[] after = dove(root, "body", "appoggio_destro", "piede_destro");
		assertTrue(after[1] > before[1] + 0.8 && after[2] < before[2] - 0.1, "to its own side, and down to the road");
		root = mesh("carro_soccorso");
		Function<String, ModelPart> parts = root.createPartLookup();
		float mast = parts.apply("torre_faro").y;
		new Attrezzi(parts).muove(Opera.aperta(0).posa(Opera.TUTTO));
		assertTrue(parts.apply("serrande").yScale < 0.1 && parts.apply("torre_faro").y < mast - 25);
	}

	@Test
	void everyTruckHasItsLamps() throws IOException {
		for (VehicleType kind : VehicleType.values()) {
			if (kind.emergenza()) {
				Function<String, ModelPart> parts = mesh(kind.id()).createPartLookup();
				for (String bone : new String[] {"lampo_destro", "lampo_sinistro", "driver", "vetri", "wheel_fl", "wheel_rr"}) {
					assertNotNull(parts.apply(bone), kind + " " + bone);
				}
				assertFalse(kind.ownable());
			}
		}
	}

	/** The doors behind an ambulance open outwards, each on its side, and the one on the right slides back (phase 27). */
	@Test
	void theAmbulanceOpens() throws IOException {
		Function<String, ModelPart> parts = mesh("ambulanza").createPartLookup();
		for (String bone : new String[] {"porta_dx", "porta_sx", "porta_lato", "compagno", "soccorritore", "vetri_vano", "vetri_porta_dx", "vetri_porta_sx"}) {
			assertNotNull(parts.apply(bone), bone);
		}
		float side = parts.apply("porta_lato").z;
		new Attrezzi(parts).muove(Opera.porte(true, 0).posa(60));
		assertTrue(parts.apply("porta_dx").yRot < -1.5 && parts.apply("porta_sx").yRot > 1.5);
		assertTrue(parts.apply("porta_lato").z > side + 12);
		assertTrue(Opera.porte(false, 1_000).posa(1_041).ferma() && !Opera.porte(false, 1_000).posa(1_010).ferma(), "they shut in two seconds");
		assertTrue(Opera.FERMA.posa(5_000).ferma());
	}
}
