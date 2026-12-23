package it.trapanimafia.vehicles;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The vehicles made in Blockbench: the parts that the game moves and hides are there, each with its textures and its lights. */
class VeicoliMeshTest {
	private static final Path CLIENT = Path.of("src/features/vehicles/client");
	private static final Path TEXTURES = CLIENT.resolve("resources/assets/trapani_mafia/textures/entity/veicolo");
	private static final Map<VehicleType, List<String>> PARTS = new java.util.HashMap<>(Map.of(VehicleType.MOTORINO, List.of("front_wheel", "rear_wheel", "driver"),
			VehicleType.UTILITARIA, List.of("wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr", "driver", "cabin", "vetri", "taxi_sign"),
			VehicleType.MOTOCARRO, List.of("front_wheel", "wheel_rl", "wheel_rr", "driver", "venditore", "cabin", "vetri", "load", "ombrellone"),
			VehicleType.AUTOBUS, List.of("wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr", "driver", "hull", "vetri"),
			VehicleType.MINIBUS, List.of("wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr", "driver", "hull", "vetri"),
			VehicleType.BICI, List.of("front_wheel", "rear_wheel", "driver", "pedali"),
			VehicleType.MONOPATTINO, List.of("front_wheel", "rear_wheel", "driver", "piantone"),
			VehicleType.CAMION, List.of("wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr", "wheel_rl2", "wheel_rr2", "driver"),
			VehicleType.CORRIERA, List.of("wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr", "driver", "hull", "vetri"),
			VehicleType.TRATTORE, List.of("wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr", "driver", "rimorchio")));

	static {
		PARTS.put(VehicleType.FUORISTRADA, List.of("wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr", "driver"));
		PARTS.put(VehicleType.CISTERNA, List.of("wheel_fl", "wheel_fr", "wheel_rl", "wheel_rr", "wheel_rl2", "wheel_rr2", "driver"));
	}

	private static int count(BufferedImage image, boolean glass) {
		int n = 0;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				int alpha = image.getRGB(x, y) >>> 24;
				n += glass ? alpha > 20 && alpha < 200 ? 1 : 0 : alpha == 255 ? 1 : 0;
			}
		}
		return n;
	}

	@Test
	void theModelsHaveWhatTheGameMoves() throws IOException {
		String mesh = Files.readString(CLIENT.resolve("java/it/trapanimafia/vehicles/client/VeicoliMesh.java"));
		for (VehicleType kind : VehicleType.values()) {
			if (kind.soloFacce()) {
				continue;
			}
			int from = mesh.indexOf("LayerDefinition " + kind.id() + "()");
			assertTrue(from > 0, kind.id());
			int to = mesh.indexOf("public static LayerDefinition", from);
			String own = mesh.substring(from, to < 0 ? mesh.length() : to);
			for (String part : PARTS.get(kind)) {
				assertTrue(own.contains("body.addOrReplaceChild(\"" + part + "\""), kind.id() + " has no " + part);
			}
			var size = java.util.regex.Pattern.compile("LayerDefinition\\.create\\(mesh, (\\d+), (\\d+)\\)").matcher(own);
			assertTrue(size.find(), kind.id());
			for (int colour = 0; colour < VehicleType.COLORS; colour++) {
				BufferedImage image = ImageIO.read(TEXTURES.resolve(kind.id() + "_" + colour + ".png").toFile());
				assertEquals(Integer.parseInt(size.group(1)), image.getWidth(), kind.id());
				assertEquals(Integer.parseInt(size.group(2)), image.getHeight(), kind.id());
				assertTrue(kind == VehicleType.MOTORINO || kind == VehicleType.TRATTORE || kind.pedals() || count(image, true) > 100, kind.id() + " has windows");
			}
			BufferedImage lights = ImageIO.read(TEXTURES.resolve(kind.id() + "_luci.png").toFile());
			int lamps = count(lights, false);
			assertTrue(lamps >= (kind == VehicleType.MONOPATTINO ? 3 : 10) && lamps < lights.getWidth() * lights.getHeight() / 50, kind.id() + ": " + lamps + " pixels of light");
		}
	}

	@Test
	void whoSitsLooksOutOfTheWindows() {
		// the eyes are 1.02 blocks over the seat; the windows of each vehicle, in pixels, as tools/gen_veicoli.py has them
		assertWindow(VehicleType.UTILITARIA, 13, 25);
		assertWindow(VehicleType.MOTOCARRO, 14, 25);
		assertWindow(VehicleType.AUTOBUS, 20, 38);
		assertWindow(VehicleType.MINIBUS, 17, 34);
		assertWindow(VehicleType.CAMION, 36, 55);
		assertWindow(VehicleType.CORRIERA, 26, 43);
	}

	private static void assertWindow(VehicleType kind, int low, int high) {
		for (int s = 0; s < kind.seatCount(); s++) {
			double eyes = (kind.seat(s)[1] + 1.02) * 16;
			assertTrue(eyes > low + 2 && eyes < high - 2, kind.id() + ": eyes at " + eyes);
		}
	}
}
