package it.trapanimafia.importer;

import java.util.ArrayList;
import java.util.List;

/**
 * Stitches OSM way node-id sequences into closed rings (multipolygon assembly).
 * Ways are joined end-to-end, reversing when necessary. Unclosable chains are reported as failures.
 */
final class RingAssembler {
	private RingAssembler() {
	}

	record Result(List<long[]> rings, int unclosedChains) {
	}

	static Result assemble(List<long[]> ways) {
		List<long[]> pending = new ArrayList<>();
		List<long[]> rings = new ArrayList<>();
		for (long[] w : ways) {
			if (w.length < 2) {
				continue;
			}
			if (w[0] == w[w.length - 1]) {
				if (w.length >= 4) {
					rings.add(w);
				}
			} else {
				pending.add(w);
			}
		}
		int unclosed = 0;
		while (!pending.isEmpty()) {
			long[] chain = pending.remove(pending.size() - 1);
			boolean progress = true;
			while (chain[0] != chain[chain.length - 1] && progress) {
				progress = false;
				for (int i = 0; i < pending.size(); i++) {
					long[] w = pending.get(i);
					long[] joined = join(chain, w);
					if (joined != null) {
						chain = joined;
						pending.remove(i);
						progress = true;
						break;
					}
				}
			}
			if (chain[0] == chain[chain.length - 1] && chain.length >= 4) {
				rings.add(chain);
			} else {
				unclosed++;
			}
		}
		return new Result(rings, unclosed);
	}

	private static long[] join(long[] a, long[] b) {
		long aStart = a[0], aEnd = a[a.length - 1];
		long bStart = b[0], bEnd = b[b.length - 1];
		if (aEnd == bStart) {
			return concat(a, b, false);
		}
		if (aEnd == bEnd) {
			return concat(a, b, true);
		}
		if (aStart == bEnd) {
			return concat(b, a, false);
		}
		if (aStart == bStart) {
			return concat(reverse(b), a, false);
		}
		return null;
	}

	private static long[] concat(long[] a, long[] b, boolean reverseB) {
		long[] bb = reverseB ? reverse(b) : b;
		long[] out = new long[a.length + bb.length - 1];
		System.arraycopy(a, 0, out, 0, a.length);
		System.arraycopy(bb, 1, out, a.length, bb.length - 1);
		return out;
	}

	private static long[] reverse(long[] a) {
		long[] r = new long[a.length];
		for (int i = 0; i < a.length; i++) {
			r[i] = a[a.length - 1 - i];
		}
		return r;
	}
}
