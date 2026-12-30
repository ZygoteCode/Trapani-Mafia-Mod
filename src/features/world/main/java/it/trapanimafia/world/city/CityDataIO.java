package it.trapanimafia.world.city;

import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.BarrierKind;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.city.CityEnums.HeightSource;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityEnums.RoofShape;
import it.trapanimafia.world.city.CityEnums.Surface;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Versioned binary (gzip) serialization of {@link CityData}.
 * Layout: magic, version, header, enum name tables, string table, land mask, comune, feature lists.
 * Coordinates are delta + zigzag varint encoded.
 */
public final class CityDataIO {
	/** The former church of San Domenico at Erice, on OpenStreetMap. */
	private static final long SAN_DOMENICO_ERICE = 721771359L;
	private static final int MAGIC = 0x54504344; // "TPCD"

	private CityDataIO() {
	}

	// ------------------------------------------------------------------ write

	public static void write(CityData data, OutputStream target) throws IOException {
		try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(target, 1 << 16), 1 << 16))) {
			out.writeInt(MAGIC);
			out.writeInt(CityData.FORMAT_VERSION);
			out.writeUTF(data.osmTimestamp());
			out.writeUTF(data.source());
			out.writeDouble(data.originEasting());
			out.writeDouble(data.originNorthing());
			out.writeInt(data.utmZone());
			out.writeInt(data.regionMinX());
			out.writeInt(data.regionMinZ());
			out.writeInt(data.regionMaxX());
			out.writeInt(data.regionMaxZ());

			writeEnumTable(out, BuildingKind.values());
			writeEnumTable(out, RoofShape.values());
			writeEnumTable(out, HeightSource.values());
			writeEnumTable(out, RoadKind.values());
			writeEnumTable(out, Surface.values());
			writeEnumTable(out, AreaKind.values());
			writeEnumTable(out, PoiKind.values());
			writeEnumTable(out, BarrierKind.values());
			writeEnumTable(out, Landmark.values());
			writeEnumTable(out, Epoch.values());

			writeVar(out, data.strings().length);
			for (String s : data.strings()) {
				out.writeUTF(s);
			}

			LandMask mask = data.landMask();
			out.writeInt(mask.minZ());
			writeVar(out, mask.rows());
			int[] rowStart = mask.rowStart();
			int[] runs = mask.runs();
			for (int r = 0; r < mask.rows(); r++) {
				int count = (rowStart[r + 1] - rowStart[r]) / 2;
				writeVar(out, count);
				int prev = 0;
				for (int i = 0; i < count; i++) {
					int s = runs[rowStart[r] + i * 2];
					int e = runs[rowStart[r] + i * 2 + 1];
					writeZig(out, s - prev);
					writeVar(out, e - s);
					prev = e;
				}
			}

			out.writeBoolean(data.comune() != null);
			if (data.comune() != null) {
				writePolygon(out, data.comune());
			}

			writeVar(out, data.buildings().size());
			for (Building b : data.buildings()) {
				out.writeLong(b.osmRef());
				out.writeByte(b.kind().ordinal());
				writePolygon(out, b.shape());
				writeVar(out, b.height());
				writeVar(out, b.levels());
				out.writeByte(b.roof().ordinal());
				out.writeByte(b.heightSource().ordinal());
				writeZig(out, b.name());
				writeZig(out, b.street());
				writeZig(out, b.houseNumber());
				out.writeByte(b.landmark().ordinal());
				writeVar(out, b.flags());
				writeVar(out, b.lots().size());
				for (CityFeatures.Lot lot : b.lots()) {
					out.writeInt(lot.seedXDm());
					out.writeInt(lot.seedZDm());
					out.writeInt(lot.doorX());
					out.writeInt(lot.doorZ());
					writeZig(out, lot.street());
					writeZig(out, lot.houseNumber());
					writeZig(out, lot.levelsDelta());
					writeVar(out, lot.style());
					out.writeBoolean(lot.synthetic());
					writeVar(out, lot.heightDm());
				}
				out.writeByte(b.epoch().ordinal());
			}

			writeVar(out, data.roads().size());
			for (Road r : data.roads()) {
				out.writeLong(r.osmRef());
				out.writeByte(r.kind().ordinal());
				writePolyline(out, r.line());
				writeVar(out, r.widthDm());
				out.writeByte(r.surface().ordinal());
				writeZig(out, r.name());
				writeZig(out, r.layer());
				writeVar(out, r.flags());
			}

			writeVar(out, data.areas().size());
			for (Area a : data.areas()) {
				out.writeLong(a.osmRef());
				out.writeByte(a.kind().ordinal());
				writePolygon(out, a.shape());
				writeZig(out, a.name());
				writeVar(out, a.flags());
			}

			writeVar(out, data.pois().size());
			for (Poi p : data.pois()) {
				out.writeLong(p.osmRef());
				out.writeByte(p.kind().ordinal());
				out.writeInt(p.xDm());
				out.writeInt(p.zDm());
				writeZig(out, p.name());
				writeZig(out, p.building());
				writeZig(out, p.street());
				writeZig(out, p.houseNumber());
				writeVar(out, p.flags());
			}

			writeVar(out, data.barriers().size());
			for (Barrier b : data.barriers()) {
				out.writeLong(b.osmRef());
				out.writeByte(b.kind().ordinal());
				writePolyline(out, b.line());
				writeVar(out, b.height());
				writeVar(out, b.flags());
			}

			writeVar(out, data.busLines().size());
			for (CityFeatures.BusLine l : data.busLines()) {
				out.writeLong(l.osmRef());
				writeZig(out, l.ref());
				writeZig(out, l.name());
				writePolyline(out, l.stops());
			}

			writeVar(out, data.trees().size());
			for (CityFeatures.Tree t : data.trees()) {
				out.writeLong(t.osmRef());
				writeZig(out, t.xDm());
				writeZig(out, t.zDm());
				writeZig(out, t.species());
				writeVar(out, t.heightDm());
				writeVar(out, t.flags());
			}

			writeVar(out, data.fixtures().size());
			for (CityFeatures.Fixture f : data.fixtures()) {
				out.writeLong(f.osmRef());
				writeZig(out, f.what());
				writeZig(out, f.xDm());
				writeZig(out, f.zDm());
				writeZig(out, f.note());
				writeVar(out, f.flags());
			}
		}
	}

	private static void writeEnumTable(DataOutputStream out, Enum<?>[] values) throws IOException {
		writeVar(out, values.length);
		for (Enum<?> v : values) {
			out.writeUTF(v.name());
		}
	}

	private static void writePolygon(DataOutputStream out, Polygon2 p) throws IOException {
		writeVar(out, p.ringCount());
		for (int r = 0; r < p.ringCount(); r++) {
			int[] xs = p.ringX(r);
			int[] zs = p.ringZ(r);
			writeVar(out, xs.length);
			int px = 0, pz = 0;
			for (int i = 0; i < xs.length; i++) {
				writeZig(out, xs[i] - px);
				writeZig(out, zs[i] - pz);
				px = xs[i];
				pz = zs[i];
			}
		}
	}

	private static void writePolyline(DataOutputStream out, Polyline2 l) throws IOException {
		writeVar(out, l.size());
		int px = 0, pz = 0;
		for (int i = 0; i < l.size(); i++) {
			writeZig(out, l.x(i) - px);
			writeZig(out, l.z(i) - pz);
			px = l.x(i);
			pz = l.z(i);
		}
	}

	private static void writeVar(DataOutputStream out, int value) throws IOException {
		if (value < 0) {
			throw new IOException("Negative varint " + value);
		}
		while ((value & ~0x7F) != 0) {
			out.writeByte((value & 0x7F) | 0x80);
			value >>>= 7;
		}
		out.writeByte(value);
	}

	private static void writeZig(DataOutputStream out, int value) throws IOException {
		writeVar(out, (value << 1) ^ (value >> 31));
	}

	// ------------------------------------------------------------------ read

	public static CityData read(InputStream source) throws IOException {
		return read(source, true);
	}

	/** @param zones whether what is inside the military zones is taken out ({@link ZoneMilitari}); the map as it is only for the tests, that look for what must not be built */
	static CityData read(InputStream source, boolean zones) throws IOException {
		try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(source, 1 << 16), 1 << 16))) {
			if (in.readInt() != MAGIC) {
				throw new IOException("Not a Trapani city data file");
			}
			int version = in.readInt();
			if (version < 2 || version > CityData.FORMAT_VERSION) {
				throw new IOException("Unsupported city data version " + version + " (expected " + CityData.FORMAT_VERSION + ")");
			}
			String timestamp = in.readUTF();
			String sourceText = in.readUTF();
			double originE = in.readDouble();
			double originN = in.readDouble();
			int zone = in.readInt();
			int minX = in.readInt();
			int minZ = in.readInt();
			int maxX = in.readInt();
			int maxZ = in.readInt();

			BuildingKind[] buildingKinds = readEnumTable(in, BuildingKind.class, BuildingKind.GENERIC);
			RoofShape[] roofShapes = readEnumTable(in, RoofShape.class, RoofShape.FLAT);
			HeightSource[] heightSources = readEnumTable(in, HeightSource.class, HeightSource.ESTIMATED);
			RoadKind[] roadKinds = readEnumTable(in, RoadKind.class, RoadKind.OTHER);
			Surface[] surfaces = readEnumTable(in, Surface.class, Surface.DEFAULT);
			AreaKind[] areaKinds = readEnumTable(in, AreaKind.class, AreaKind.GRASS);
			PoiKind[] poiKinds = readEnumTable(in, PoiKind.class, PoiKind.AMENITY_OTHER);
			BarrierKind[] barrierKinds = readEnumTable(in, BarrierKind.class, BarrierKind.WALL);
			Landmark[] landmarks = readEnumTable(in, Landmark.class, Landmark.NONE);
			Epoch[] epochs = version >= 5 ? readEnumTable(in, Epoch.class, Epoch.POSTWAR) : null;

			String[] strings = new String[readVar(in)];
			for (int i = 0; i < strings.length; i++) {
				strings[i] = in.readUTF();
			}

			int maskMinZ = in.readInt();
			int rows = readVar(in);
			int[] rowStart = new int[rows + 1];
			int[] runs = new int[Math.max(16, rows * 4)];
			int runPos = 0;
			for (int r = 0; r < rows; r++) {
				rowStart[r] = runPos;
				int count = readVar(in);
				int prev = 0;
				for (int i = 0; i < count; i++) {
					int s = prev + readZig(in);
					int e = s + readVar(in);
					if (runPos + 2 > runs.length) {
						runs = java.util.Arrays.copyOf(runs, runs.length * 2);
					}
					runs[runPos++] = s;
					runs[runPos++] = e;
					prev = e;
				}
			}
			rowStart[rows] = runPos;
			LandMask mask = new LandMask(maskMinZ, rowStart, java.util.Arrays.copyOf(runs, runPos));

			Polygon2 comune = in.readBoolean() ? readPolygon(in) : null;

			int nb = readVar(in);
			List<Building> buildings = new ArrayList<>(nb);
			for (int i = 0; i < nb; i++) {
				long ref = in.readLong();
				BuildingKind kind = buildingKinds[in.readUnsignedByte()];
				Polygon2 shape = readPolygon(in);
				int height = readVar(in);
				int levels = readVar(in);
				RoofShape roof = roofShapes[in.readUnsignedByte()];
				HeightSource hs = heightSources[in.readUnsignedByte()];
				int name = readZig(in);
				int street = readZig(in);
				int house = readZig(in);
				Landmark landmark = landmarks[in.readUnsignedByte()];
				if (ref == SAN_DOMENICO_ERICE) { // the data took it for the church of the same name in the city, and as tall (seen beside the laser, TF-15)
					landmark = Landmark.NONE;
					height = 10;
					hs = HeightSource.MAP;
				}
				int flags = readVar(in);
				int lotCount = readVar(in);
				List<CityFeatures.Lot> lots = new ArrayList<>(lotCount);
				for (int l = 0; l < lotCount; l++) {
					lots.add(Porte.oggi(ref, l, new CityFeatures.Lot(in.readInt(), in.readInt(), in.readInt(), in.readInt(), readZig(in), readZig(in),
							readZig(in), readVar(in), in.readBoolean(), version >= 5 ? readVar(in) : 0)));
				}
				buildings.add(Ospedali.corregge(epochs == null ? new Building(ref, kind, shape, height, levels, roof, hs, name, street, house, landmark, flags, List.copyOf(lots))
						: new Building(ref, kind, shape, height, levels, roof, hs, name, street, house, landmark, flags, List.copyOf(lots), epochs[in.readUnsignedByte()])));
			}

			int nr = readVar(in);
			List<Road> roads = new ArrayList<>(nr);
			for (int i = 0; i < nr; i++) {
				long ref = in.readLong();
				RoadKind kind = roadKinds[in.readUnsignedByte()];
				Polyline2 line = readPolyline(in);
				int width = readVar(in);
				Surface surface = surfaces[in.readUnsignedByte()];
				int name = readZig(in);
				int layer = readZig(in);
				int flags = readVar(in);
				roads.add(new Road(ref, kind, line, width, surface, name, layer, flags));
			}

			int na = readVar(in);
			List<Area> areas = new ArrayList<>(na);
			for (int i = 0; i < na; i++) {
				long ref = in.readLong();
				AreaKind kind = areaKinds[in.readUnsignedByte()];
				Polygon2 shape = readPolygon(in);
				int name = readZig(in);
				int flags = readVar(in);
				areas.add(new Area(ref, kind, shape, name, flags));
			}

			int np = readVar(in);
			List<Poi> pois = new ArrayList<>(np);
			for (int i = 0; i < np; i++) {
				long ref = in.readLong();
				PoiKind kind = poiKinds[in.readUnsignedByte()];
				int x = in.readInt();
				int z = in.readInt();
				int name = readZig(in);
				int building = readZig(in);
				int street = readZig(in);
				int house = readZig(in);
				int flags = readVar(in);
				pois.add(new Poi(ref, kind, x, z, name, building, street, house, flags));
			}

			int nw = readVar(in);
			List<Barrier> barriers = new ArrayList<>(nw);
			for (int i = 0; i < nw; i++) {
				long ref = in.readLong();
				BarrierKind kind = barrierKinds[in.readUnsignedByte()];
				Polyline2 line = readPolyline(in);
				int height = readVar(in);
				int flags = readVar(in);
				barriers.add(new Barrier(ref, kind, line, height, flags));
			}

			List<CityFeatures.BusLine> lines = new ArrayList<>();
			if (version >= 3) {
				int nl = readVar(in);
				for (int i = 0; i < nl; i++) {
					long ref = in.readLong();
					int number = readZig(in);
					int name = readZig(in);
					lines.add(new CityFeatures.BusLine(ref, number, name, readPolyline(in)));
				}
			}
			List<CityFeatures.Tree> trees = new ArrayList<>();
			if (version >= 4) {
				int nt = readVar(in);
				for (int i = 0; i < nt; i++) {
					trees.add(new CityFeatures.Tree(in.readLong(), readZig(in), readZig(in), readZig(in), readVar(in), readVar(in)));
				}
			}
			List<CityFeatures.Fixture> fixtures = new ArrayList<>();
			if (version >= 6) {
				int nf = readVar(in);
				for (int i = 0; i < nf; i++) {
					fixtures.add(new CityFeatures.Fixture(in.readLong(), readZig(in), readZig(in), readZig(in), readZig(in), readVar(in)));
				}
			}
			sepolture(buildings, areas);
			if (zones) {
				ZoneMilitari.adatta(buildings, roads, areas, pois, barriers, trees, fixtures, minX, minZ, maxX, maxZ);
				TerreniNostri.adatta(areas, barriers, trees, fixtures, minX, minZ, maxX, maxZ);
				strings = Ritocchi.adatta(strings, areas, barriers, trees, minX, minZ, maxX, maxZ);
			}
			return new CityData(timestamp, sourceText, originE, originN, zone, minX, minZ, maxX, maxZ, strings, mask,
					comune, List.copyOf(buildings), List.copyOf(roads), List.copyOf(areas), List.copyOf(pois), List.copyOf(barriers),
					List.copyOf(lines), List.copyOf(trees), List.copyOf(fixtures));
		}
	}

	/** The buildings of the cemeteries are neither houses nor sheds (phase 19 [UL-32]): nobody lives there, and there is no bell to ring. */
	private static void sepolture(List<Building> buildings, List<Area> areas) {
		List<Area> graves = areas.stream().filter(a -> a.kind() == AreaKind.CEMETERY).toList();
		if (graves.isEmpty()) {
			return;
		}
		for (int b = 0; b < buildings.size(); b++) {
			Building bd = buildings.get(b);
			if (!it.trapanimafia.world.gen.Camposanto.funebre(bd, graves)) {
				continue;
			}
			List<CityFeatures.Lot> lots = new ArrayList<>();
			for (CityFeatures.Lot l : bd.lots()) {
				lots.add(new CityFeatures.Lot(l.seedXDm(), l.seedZDm(), Integer.MIN_VALUE, Integer.MIN_VALUE, -1, -1, 0, l.style(), true, 0));
			}
			int high = it.trapanimafia.world.gen.Camposanto.sepoltura(bd.shape()) == it.trapanimafia.world.gen.Camposanto.Sepoltura.CAPPELLA ? 5 : 4;
			buildings.set(b, new Building(bd.osmRef(), BuildingKind.SEPOLTURA, bd.shape(), high, 1, RoofShape.FLAT, bd.heightSource(), -1, -1, -1, bd.landmark(), bd.flags(), List.copyOf(lots), bd.epoch()));
		}
	}

	private static <E extends Enum<E>> E[] readEnumTable(DataInputStream in, Class<E> type, E fallback) throws IOException {
		int n = readVar(in);
		Map<String, E> byName = new HashMap<>();
		for (E e : type.getEnumConstants()) {
			byName.put(e.name(), e);
		}
		@SuppressWarnings("unchecked")
		E[] table = (E[]) java.lang.reflect.Array.newInstance(type, n);
		for (int i = 0; i < n; i++) {
			table[i] = byName.getOrDefault(in.readUTF(), fallback);
		}
		return table;
	}

	private static Polygon2 readPolygon(DataInputStream in) throws IOException {
		int rings = readVar(in);
		int[][] xs = new int[rings][];
		int[][] zs = new int[rings][];
		for (int r = 0; r < rings; r++) {
			int n = readVar(in);
			xs[r] = new int[n];
			zs[r] = new int[n];
			int px = 0, pz = 0;
			for (int i = 0; i < n; i++) {
				px += readZig(in);
				pz += readZig(in);
				xs[r][i] = px;
				zs[r][i] = pz;
			}
		}
		return new Polygon2(xs, zs);
	}

	private static Polyline2 readPolyline(DataInputStream in) throws IOException {
		int n = readVar(in);
		int[] xs = new int[n];
		int[] zs = new int[n];
		int px = 0, pz = 0;
		for (int i = 0; i < n; i++) {
			px += readZig(in);
			pz += readZig(in);
			xs[i] = px;
			zs[i] = pz;
		}
		return new Polyline2(xs, zs);
	}

	private static int readVar(DataInputStream in) throws IOException {
		int result = 0;
		int shift = 0;
		while (true) {
			int b = in.readUnsignedByte();
			result |= (b & 0x7F) << shift;
			if ((b & 0x80) == 0) {
				return result;
			}
			shift += 7;
			if (shift > 28) {
				throw new IOException("Varint too long");
			}
		}
	}

	private static int readZig(DataInputStream in) throws IOException {
		int v = readVar(in);
		return (v >>> 1) ^ -(v & 1);
	}
}
