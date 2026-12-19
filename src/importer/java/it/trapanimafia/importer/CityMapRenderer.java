package it.trapanimafia.importer;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.LandMask;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Polyline2;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Renders audit maps of the imported dataset (reports/city-map-*.png) so coverage can be checked visually.
 */
final class CityMapRenderer {
	private CityMapRenderer() {
	}

	/**
	 * @param metresPerPixel scale
	 * @param x0, z0, x1, z1 block window
	 */
	static void render(CityData data, Path out, int x0, int z0, int x1, int z1, double metresPerPixel, String title) throws IOException {
		int w = (int) Math.ceil((x1 - x0) / metresPerPixel);
		int h = (int) Math.ceil((z1 - z0) / metresPerPixel);
		BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

		// land / sea
		LandMask mask = data.landMask();
		int sea = new Color(0x2E5E8C).getRGB();
		int land = new Color(0xE9E1CF).getRGB();
		for (int py = 0; py < h; py++) {
			int z = (int) Math.floor(z0 + (py + 0.5) * metresPerPixel);
			for (int px = 0; px < w; px++) {
				int x = (int) Math.floor(x0 + (px + 0.5) * metresPerPixel);
				img.setRGB(px, py, mask.isLand(x, z) ? land : sea);
			}
		}
		double scale = 1.0 / (metresPerPixel * 10.0); // decimetres -> pixels
		g.translate(-x0 / metresPerPixel, -z0 / metresPerPixel);
		g.scale(scale, scale);

		for (Area a : data.areas()) {
			g.setColor(areaColor(a.kind()));
			g.fill(path(a.shape()));
		}
		for (Road r : data.roads()) {
			if (r.kind() == RoadKind.RAIL) {
				g.setColor(new Color(0x5B4B49));
			} else if (r.kind().pedestrianOnly()) {
				g.setColor(new Color(0xBFB6A6));
			} else if (r.kind() == RoadKind.PIER || r.kind() == RoadKind.BREAKWATER) {
				g.setColor(new Color(0x8D8D85));
			} else {
				g.setColor(new Color(0xFFFFFF));
			}
			g.setStroke(new BasicStroke((float) Math.max(r.widthDm(), metresPerPixel * 10), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.draw(line(r.line()));
		}
		for (Barrier b : data.barriers()) {
			g.setColor(b.kind() == CityEnums.BarrierKind.CITY_WALL ? new Color(0x6B3E26) : new Color(0x9A8F80));
			g.setStroke(new BasicStroke((float) Math.max(b.kind() == CityEnums.BarrierKind.CITY_WALL ? 40 : 6, metresPerPixel * 10)));
			g.draw(line(b.line()));
		}
		for (Building b : data.buildings()) {
			boolean landmark = b.landmark() != CityEnums.Landmark.NONE;
			int shade = Math.min(200, 60 + b.height() * 4);
			g.setColor(landmark ? new Color(0xC0392B) : new Color(255 - shade / 2, 170 - shade / 3, 120 - shade / 3));
			g.fill(path(b.shape()));
		}
		if (data.comune() != null) {
			g.setColor(new Color(0xD81B60));
			g.setStroke(new BasicStroke((float) (metresPerPixel * 20), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
					10f, new float[]{(float) (metresPerPixel * 80), (float) (metresPerPixel * 60)}, 0f));
			g.draw(path(data.comune()));
		}
		g.setTransform(new java.awt.geom.AffineTransform());
		g.setColor(new Color(0, 0, 0, 170));
		g.fillRect(0, 0, w, 22);
		g.setColor(Color.WHITE);
		g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
		g.drawString(title + "  —  dati © OpenStreetMap contributors (ODbL)", 6, 16);
		g.dispose();
		ImageIO.write(img, "png", out.toFile());
	}

	private static Path2D path(Polygon2 p) {
		Path2D.Double path = new Path2D.Double(Path2D.WIND_EVEN_ODD);
		for (int r = 0; r < p.ringCount(); r++) {
			int[] xs = p.ringX(r);
			int[] zs = p.ringZ(r);
			path.moveTo(xs[0], zs[0]);
			for (int i = 1; i < xs.length; i++) {
				path.lineTo(xs[i], zs[i]);
			}
			path.closePath();
		}
		return path;
	}

	private static Path2D line(Polyline2 l) {
		Path2D.Double path = new Path2D.Double();
		path.moveTo(l.x(0), l.z(0));
		for (int i = 1; i < l.size(); i++) {
			path.lineTo(l.x(i), l.z(i));
		}
		return path;
	}

	private static Color areaColor(AreaKind kind) {
		return switch (kind) {
			case PARK, GARDEN, PLAYGROUND, GRASS, MEADOW -> new Color(0xA9CF8E);
			case FOREST, SCRUB -> new Color(0x7FA36A);
			case FARMLAND, VINEYARD, ORCHARD -> new Color(0xE3DDA0);
			case BEACH, SAND -> new Color(0xF2DE9B);
			case WATER, HARBOUR -> new Color(0x3F77A8);
			case SALT_POND -> new Color(0xC9E3EA);
			case WETLAND -> new Color(0x9CC3B4);
			case PEDESTRIAN -> new Color(0xD9D0BE);
			case PARKING -> new Color(0xC8C8C8);
			case PIER, BREAKWATER -> new Color(0x9A9A92);
			case CEMETERY -> new Color(0xB5C7A0);
			case INDUSTRIAL, RAILWAY, MILITARY, BROWNFIELD, CONSTRUCTION -> new Color(0xD6CBD3);
			case COMMERCIAL, RETAIL -> new Color(0xEBD5C8);
			case PITCH -> new Color(0x8FC48A);
			default -> new Color(0xE4DCC9);
		};
	}
}
