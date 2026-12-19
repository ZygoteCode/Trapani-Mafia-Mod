package it.trapanimafia.importer.pbf;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Streaming reader for OpenStreetMap PBF files (https://wiki.openstreetmap.org/wiki/PBF_Format).
 * Only zlib-compressed and raw blobs are supported, which covers Geofabrik extracts.
 */
public final class PbfReader {
	/** Receives decoded entities in file order (nodes, then ways, then relations for sorted files). */
	public interface Handler {
		default void onHeader(long replicationTimestampSeconds, String writingProgram) {
		}

		/** Called for every node. Tags are empty for untagged nodes; {@code latE7}/{@code lonE7} are degrees * 1e7. */
		void onNode(long id, int latE7, int lonE7, String[] keys, String[] values);

		void onWay(long id, long[] refs, String[] keys, String[] values);

		/** memberTypes: 0 node, 1 way, 2 relation. */
		void onRelation(long id, long[] memberIds, int[] memberTypes, String[] roles, String[] keys, String[] values);
	}

	private static final String[] EMPTY = new String[0];

	private PbfReader() {
	}

	public static void read(Path file, Handler handler) throws IOException {
		try (InputStream raw = Files.newInputStream(file);
			 DataInputStream in = new DataInputStream(new BufferedInputStream(raw, 1 << 20))) {
			Inflater inflater = new Inflater();
			while (true) {
				int headerLength;
				try {
					headerLength = in.readInt();
				} catch (EOFException eof) {
					break;
				}
				byte[] headerBytes = in.readNBytes(headerLength);
				String type = null;
				int dataSize = 0;
				ProtoReader h = new ProtoReader(headerBytes, 0, headerBytes.length);
				while (h.hasMore()) {
					int tag = h.readTag();
					switch (tag >>> 3) {
						case 1 -> type = h.readString();
						case 3 -> dataSize = (int) h.readVarint();
						default -> h.skip(tag & 7);
					}
				}
				byte[] blobBytes = in.readNBytes(dataSize);
				byte[] data = decodeBlob(blobBytes, inflater);
				if ("OSMHeader".equals(type)) {
					readHeader(data, handler);
				} else if ("OSMData".equals(type)) {
					readPrimitiveBlock(data, handler);
				}
			}
			inflater.end();
		}
	}

	private static byte[] decodeBlob(byte[] blob, Inflater inflater) throws IOException {
		ProtoReader r = new ProtoReader(blob, 0, blob.length);
		byte[] raw = null;
		byte[] zlib = null;
		int rawSize = 0;
		while (r.hasMore()) {
			int tag = r.readTag();
			switch (tag >>> 3) {
				case 1 -> raw = r.readBytes();
				case 2 -> rawSize = (int) r.readVarint();
				case 3 -> zlib = r.readBytes();
				case 4, 5, 6, 7 -> throw new IOException("Unsupported PBF compression (field " + (tag >>> 3) + ")");
				default -> r.skip(tag & 7);
			}
		}
		if (raw != null) {
			return raw;
		}
		if (zlib == null) {
			throw new IOException("Empty PBF blob");
		}
		byte[] out = new byte[rawSize];
		inflater.reset();
		inflater.setInput(zlib);
		try {
			int n = 0;
			while (n < rawSize) {
				int k = inflater.inflate(out, n, rawSize - n);
				if (k == 0 && (inflater.finished() || inflater.needsInput())) {
					break;
				}
				n += k;
			}
			if (n != rawSize) {
				throw new IOException("Truncated zlib blob: " + n + " of " + rawSize);
			}
		} catch (DataFormatException e) {
			throw new IOException("Corrupt zlib blob", e);
		}
		return out;
	}

	private static void readHeader(byte[] data, Handler handler) {
		ProtoReader r = new ProtoReader(data, 0, data.length);
		long timestamp = 0;
		String program = "";
		while (r.hasMore()) {
			int tag = r.readTag();
			switch (tag >>> 3) {
				case 16 -> program = r.readString();
				case 32 -> timestamp = r.readVarint();
				default -> r.skip(tag & 7);
			}
		}
		handler.onHeader(timestamp, program);
	}

	private static void readPrimitiveBlock(byte[] data, Handler handler) {
		// First pass: string table and block-level parameters (they may appear after the groups).
		ProtoReader r = new ProtoReader(data, 0, data.length);
		String[] strings = EMPTY;
		long granularity = 100;
		long latOffset = 0;
		long lonOffset = 0;
		while (r.hasMore()) {
			int tag = r.readTag();
			switch (tag >>> 3) {
				case 1 -> strings = readStringTable(r.readMessage());
				case 17 -> granularity = r.readVarint();
				case 19 -> latOffset = r.readVarint();
				case 20 -> lonOffset = r.readVarint();
				default -> r.skip(tag & 7);
			}
		}
		BlockContext ctx = new BlockContext(strings, granularity, latOffset, lonOffset);
		r = new ProtoReader(data, 0, data.length);
		while (r.hasMore()) {
			int tag = r.readTag();
			if ((tag >>> 3) == 2) {
				readGroup(r.readMessage(), ctx, handler);
			} else {
				r.skip(tag & 7);
			}
		}
	}

	private record BlockContext(String[] strings, long granularity, long latOffset, long lonOffset) {
		int latE7(long raw) {
			// nanodegrees -> degrees * 1e7
			return (int) Math.round((latOffset + granularity * raw) / 100.0);
		}

		int lonE7(long raw) {
			return (int) Math.round((lonOffset + granularity * raw) / 100.0);
		}
	}

	private static String[] readStringTable(ProtoReader r) {
		java.util.ArrayList<String> list = new java.util.ArrayList<>();
		while (r.hasMore()) {
			int tag = r.readTag();
			if ((tag >>> 3) == 1) {
				list.add(r.readString().intern());
			} else {
				r.skip(tag & 7);
			}
		}
		return list.toArray(EMPTY);
	}

	private static void readGroup(ProtoReader r, BlockContext ctx, Handler handler) {
		while (r.hasMore()) {
			int tag = r.readTag();
			switch (tag >>> 3) {
				case 1 -> readNode(r.readMessage(), ctx, handler);
				case 2 -> readDense(r.readMessage(), ctx, handler);
				case 3 -> readWay(r.readMessage(), ctx, handler);
				case 4 -> readRelation(r.readMessage(), ctx, handler);
				default -> r.skip(tag & 7);
			}
		}
	}

	private static void readNode(ProtoReader r, BlockContext ctx, Handler handler) {
		long id = 0;
		long lat = 0;
		long lon = 0;
		ProtoReader.LongList keys = new ProtoReader.LongList();
		ProtoReader.LongList vals = new ProtoReader.LongList();
		while (r.hasMore()) {
			int tag = r.readTag();
			switch (tag >>> 3) {
				case 1 -> id = r.readSInt64();
				case 2 -> r.readPackedVarints(tag & 7, keys, false);
				case 3 -> r.readPackedVarints(tag & 7, vals, false);
				case 8 -> lat = r.readSInt64();
				case 9 -> lon = r.readSInt64();
				default -> r.skip(tag & 7);
			}
		}
		String[][] kv = tags(keys, vals, ctx.strings());
		handler.onNode(id, ctx.latE7(lat), ctx.lonE7(lon), kv[0], kv[1]);
	}

	private static void readDense(ProtoReader r, BlockContext ctx, Handler handler) {
		ProtoReader.LongList ids = new ProtoReader.LongList();
		ProtoReader.LongList lats = new ProtoReader.LongList();
		ProtoReader.LongList lons = new ProtoReader.LongList();
		ProtoReader.LongList keysVals = new ProtoReader.LongList();
		while (r.hasMore()) {
			int tag = r.readTag();
			switch (tag >>> 3) {
				case 1 -> r.readPackedVarints(tag & 7, ids, true);
				case 8 -> r.readPackedVarints(tag & 7, lats, true);
				case 9 -> r.readPackedVarints(tag & 7, lons, true);
				case 10 -> r.readPackedVarints(tag & 7, keysVals, false);
				default -> r.skip(tag & 7);
			}
		}
		long id = 0;
		long lat = 0;
		long lon = 0;
		int kvPos = 0;
		String[] strings = ctx.strings();
		java.util.ArrayList<String> k = new java.util.ArrayList<>();
		java.util.ArrayList<String> v = new java.util.ArrayList<>();
		for (int i = 0; i < ids.size; i++) {
			id += ids.get(i);
			lat += lats.get(i);
			lon += lons.get(i);
			k.clear();
			v.clear();
			if (keysVals.size > 0) {
				while (kvPos < keysVals.size) {
					int key = (int) keysVals.get(kvPos++);
					if (key == 0) {
						break;
					}
					int val = (int) keysVals.get(kvPos++);
					k.add(strings[key]);
					v.add(strings[val]);
				}
			}
			handler.onNode(id, ctx.latE7(lat), ctx.lonE7(lon),
					k.isEmpty() ? EMPTY : k.toArray(EMPTY), v.isEmpty() ? EMPTY : v.toArray(EMPTY));
		}
	}

	private static void readWay(ProtoReader r, BlockContext ctx, Handler handler) {
		long id = 0;
		ProtoReader.LongList keys = new ProtoReader.LongList();
		ProtoReader.LongList vals = new ProtoReader.LongList();
		ProtoReader.LongList refs = new ProtoReader.LongList();
		while (r.hasMore()) {
			int tag = r.readTag();
			switch (tag >>> 3) {
				case 1 -> id = r.readVarint();
				case 2 -> r.readPackedVarints(tag & 7, keys, false);
				case 3 -> r.readPackedVarints(tag & 7, vals, false);
				case 8 -> r.readPackedVarints(tag & 7, refs, true);
				default -> r.skip(tag & 7);
			}
		}
		long[] out = new long[refs.size];
		long acc = 0;
		for (int i = 0; i < refs.size; i++) {
			acc += refs.get(i);
			out[i] = acc;
		}
		String[][] kv = tags(keys, vals, ctx.strings());
		handler.onWay(id, out, kv[0], kv[1]);
	}

	private static void readRelation(ProtoReader r, BlockContext ctx, Handler handler) {
		long id = 0;
		ProtoReader.LongList keys = new ProtoReader.LongList();
		ProtoReader.LongList vals = new ProtoReader.LongList();
		ProtoReader.LongList roles = new ProtoReader.LongList();
		ProtoReader.LongList memids = new ProtoReader.LongList();
		ProtoReader.LongList types = new ProtoReader.LongList();
		while (r.hasMore()) {
			int tag = r.readTag();
			switch (tag >>> 3) {
				case 1 -> id = r.readVarint();
				case 2 -> r.readPackedVarints(tag & 7, keys, false);
				case 3 -> r.readPackedVarints(tag & 7, vals, false);
				case 8 -> r.readPackedVarints(tag & 7, roles, false);
				case 9 -> r.readPackedVarints(tag & 7, memids, true);
				case 10 -> r.readPackedVarints(tag & 7, types, false);
				default -> r.skip(tag & 7);
			}
		}
		int n = memids.size;
		long[] ids = new long[n];
		int[] t = new int[n];
		String[] roleNames = new String[n];
		long acc = 0;
		String[] strings = ctx.strings();
		for (int i = 0; i < n; i++) {
			acc += memids.get(i);
			ids[i] = acc;
			t[i] = i < types.size ? (int) types.get(i) : 0;
			roleNames[i] = i < roles.size ? strings[(int) roles.get(i)] : "";
		}
		String[][] kv = tags(keys, vals, strings);
		handler.onRelation(id, ids, t, roleNames, kv[0], kv[1]);
	}

	private static String[][] tags(ProtoReader.LongList keys, ProtoReader.LongList vals, String[] strings) {
		if (keys.size == 0) {
			return new String[][]{EMPTY, EMPTY};
		}
		String[] k = new String[keys.size];
		String[] v = new String[keys.size];
		for (int i = 0; i < keys.size; i++) {
			k[i] = strings[(int) keys.get(i)];
			v[i] = i < vals.size ? strings[(int) vals.get(i)] : "";
		}
		return new String[][]{k, v};
	}
}
