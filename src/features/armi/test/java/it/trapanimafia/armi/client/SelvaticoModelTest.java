package it.trapanimafia.armi.client;

import com.google.gson.JsonParser;
import it.trapanimafia.armi.SelvaticoEntity.Atto;
import it.trapanimafia.client.mesh.MeshParts;
import net.minecraft.SharedConstants;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The animals of the country on their bones: every one of them does everything without coming apart (phase 29 [AR-23]). */
class SelvaticoModelTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void everybodyMoves() throws Exception {
		for (String[] some : new String[][] {SelvaticoRenderer.BIRDS, SelvaticoRenderer.FURS}) {
			for (String id : some) {
				ModelPart root = MeshParts.legge(JsonParser.parseString(Files.readString(Path.of("src/features/armi/client/resources/assets/trapani_mafia/meshes/selvatici/" + id + ".json"))).getAsJsonObject());
				boolean bird = some == SelvaticoRenderer.BIRDS;
				SelvaticoModel m = new SelvaticoModel(root, id, bird);
				SelvaticoStato s = new SelvaticoStato();
				s.id = id;
				s.uccello = bird;
				for (Atto a : Atto.values()) {
					for (int k = 0; k < 40; k++) {
						s.prima = s.atto;
						s.atto = a;
						s.passaggio = k / 39f;
						s.tempo = k * 7.3f;
						s.passi = k * 0.21f;
						s.andatura = k % 3 / 2f;
						m.setupAnim(s);
						root.getAllParts().forEach(p -> assertTrue(Float.isFinite(p.xRot) && Float.isFinite(p.yRot) && Float.isFinite(p.zRot) && Float.isFinite(p.y) && Math.abs(p.xRot) < 6 && Math.abs(p.zRot) < 6, id + " " + a));
					}
				}
				if (bird) {
					s.atto = Atto.VOLA;
					m.setupAnim(s);
					assertTrue(root.getChild("body").getChild("right_wing").visible && !root.getChild("body").getChild("folded").visible, id + " opens its wings");
					s.atto = Atto.GIACE;
					m.setupAnim(s);
					assertTrue(!root.getChild("body").getChild("right_wing").visible && root.getChild("body").getChild("folded").visible);
				}
			}
		}
	}
}
