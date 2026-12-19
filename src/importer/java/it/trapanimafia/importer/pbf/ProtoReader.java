package it.trapanimafia.importer.pbf;

/**
 * Minimal protobuf wire-format reader over a byte array slice.
 * Supports exactly what the OSM PBF format needs: varints, zigzag varints, length-delimited fields.
 */
final class ProtoReader {
	static final int VARINT = 0;
	static final int FIXED64 = 1;
	static final int LENGTH_DELIMITED = 2;
	static final int FIXED32 = 5;

	private final byte[] buf;
	private int pos;
	private final int limit;

	ProtoReader(byte[] buf, int offset, int length) {
		this.buf = buf;
		this.pos = offset;
		this.limit = offset + length;
	}

	boolean hasMore() {
		return pos < limit;
	}

	/** Returns the next tag (field number << 3 | wire type). */
	int readTag() {
		return (int) readVarint();
	}

	long readVarint() {
		long result = 0;
		int shift = 0;
		while (shift < 64) {
			byte b = buf[pos++];
			result |= (long) (b & 0x7F) << shift;
			if ((b & 0x80) == 0) {
				return result;
			}
			shift += 7;
		}
		throw new IllegalStateException("Malformed varint");
	}

	long readSInt64() {
		long v = readVarint();
		return (v >>> 1) ^ -(v & 1);
	}

	int readLength() {
		long len = readVarint();
		if (len < 0 || pos + len > limit) {
			throw new IllegalStateException("Length-delimited field out of bounds");
		}
		return (int) len;
	}

	/** Returns a reader over the next length-delimited field and advances past it. */
	ProtoReader readMessage() {
		int len = readLength();
		ProtoReader r = new ProtoReader(buf, pos, len);
		pos += len;
		return r;
	}

	byte[] readBytes() {
		int len = readLength();
		byte[] out = new byte[len];
		System.arraycopy(buf, pos, out, 0, len);
		pos += len;
		return out;
	}

	String readString() {
		int len = readLength();
		String s = new String(buf, pos, len, java.nio.charset.StandardCharsets.UTF_8);
		pos += len;
		return s;
	}

	void skip(int wireType) {
		switch (wireType) {
			case VARINT -> readVarint();
			case FIXED64 -> pos += 8;
			case LENGTH_DELIMITED -> {
				// not "pos += readLength()": Java would read pos before readLength() advances it
				int len = readLength();
				pos += len;
			}
			case FIXED32 -> pos += 4;
			default -> throw new IllegalStateException("Unsupported wire type " + wireType);
		}
	}

	/** Reads a packed (or single non-packed) repeated varint field into a growable array. */
	void readPackedVarints(int wireType, LongList out, boolean zigzag) {
		if (wireType == LENGTH_DELIMITED) {
			int len = readLength();
			int end = pos + len;
			while (pos < end) {
				out.add(zigzag ? readSInt64() : readVarint());
			}
		} else {
			out.add(zigzag ? readSInt64() : readVarint());
		}
	}

	/** Small growable primitive long list to avoid boxing. */
	static final class LongList {
		long[] data = new long[16];
		int size;

		void add(long v) {
			if (size == data.length) {
				data = java.util.Arrays.copyOf(data, size * 2);
			}
			data[size++] = v;
		}

		long get(int i) {
			return data[i];
		}

		void clear() {
			size = 0;
		}
	}
}
