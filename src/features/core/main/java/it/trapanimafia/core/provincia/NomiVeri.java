package it.trapanimafia.core.provincia;

import it.trapanimafia.core.NomiBloccati;

import java.util.Set;

/**
 * The names of who really runs the comuni of the province (phase 20 [PV-10]): no invented mayor, councillor or president may have one of them. As with the names
 * of NomiBloccati, the mod does not carry them: only the SHA-256 of the name in small letters without accents. As of December 2026, from the list of tuttitalia.it.
 */
public final class NomiVeri {
	private static final Set<String> HASHES = Set.of(
			"0700b1a0316ab34b1e43b4f848b49a08e6d880752e8245faaf932b08c0bc0712",
			"09bde34296147c346a6841deee6ea350b9eba3e78fda60aa8b6e9d0bfae2d7d1",
			"0c3201eed4197c300a3179f8a3299d734d894ca27b07f134a146ed11b3704cdc",
			"0d9ff9d9ef0dd34ceac18d28c890e10a3e524d0b20afde3f37f6c6c1dc4b5936",
			"0f09f664dbfa0abaa8b739187421887fbaee88cf8116edb8781dbff9afe845db",
			"115eaf74616f179d8cbfe18361f869baa43e28e93c21be97c3e4f1619d955b3a",
			"15e0fea5108c97a49e3aa869bcf6250f433ebeb6e2877487c84ff8b70010a6f1",
			"1632aad4fe4e8f9861cfd4c1ea493b429e560b12125faed5e5bc916e29c8a382",
			"19442012d31d94c7c278bb25d5439375e99c16eb4e6dbea44bfef0e6166727c2",
			"1b1a497640431454db7d77161d869734899ded8899cc7210337fa06e8d994fee",
			"1e84cde9bb10b318d11c0ddd7b4d60b3fa86e5f06097d5fd0bc066cb543430e0",
			"1eba6a887b54791e524db8f9779ec0e1508bd34904a4e1966d9571956108d5ee",
			"2542939626e17a94d67164ca9e3dddab292932c8f013526fab61b9fd4eac4c1e",
			"2c69137e91e136473ae621aeac81a31fd566ec0a73438766a0c70a751b01c881",
			"33e15b5b0e72ae5f4d083a1843f2527305947b14ecb478eb973feb5ce5f70ae5",
			"3a6ef1f655f34050defecbe5b7e93fbd067ade3d519fab53ccdf78993162e628",
			"4070187990b9c3fbe36f3e3526b4fdc4213dae002f96868a7436cc30c3d66c96",
			"477bea92345a576914d7692dd300e93b53afb0f252e9c0031cc208a68d7a9864",
			"48305adca7ec714aea1163c9e7e9fa4a03212dcf865701007ab1379df02d61bf",
			"4b00005eba5690971b7ebcbd48cafd7806495495d1fd3e75a8e7aaab836fb00a",
			"4e3aa6eaec6c33e2b71e9f0c6915ac12d541790cb17570d51625f4f53befaed7",
			"515fd9a4d4a437b381200c64aeac880590e5354b7ffaaf085405e6120552df6e",
			"54397488926a53dca94c8715d0dd2d5000ded38cf64557a96ec9747f7aee6d17",
			"5f9f2210ffb968938a2f7255ed40fa380537f695453dafb196dd7afe640755f3",
			"62a9a6cb3c5a9baf4061bd49c96e70a2e155852858e1f07b06ac243e8ab495ea",
			"7bc5b580a363f5bfcf56a7f192ead992766250e4cfe4517970bbe891530dd174",
			"98ab12fa53015ab7787ea6e27ef15e1574f635d0aca4f52bd9160f0b905c1519",
			"9dc8bda34acbce0cc1044861ac6df2f30c23b2ff109074ef4a1e7667dd83a8b8",
			"9f07610dc122d8eda0a5b8889a41a5d00db7dd04e498a4c37a31ad21b4b1b719",
			"bcd445a2fad75b850b7563fab23e529ae5023754a72796beeab0f8652e380083",
			"c296d8b95a7ee1360691aeef72352d469e01d7a2dfd8f16dabf729c17d5f3bbb",
			"d52d39ee29708af3cc360a88044dada36fdffefa9f101fd21a20a477dc6c36e8",
			"d594f11511732c7d610afd6e88e167dc9656a3eb63545f6389fd44fb6a21786e",
			"de30cd0f5be9b082959ed459a9ee188679a1beaba822b9733628d36ae427b5c8",
			"e0a0af45c2625c4a0977aceb89e9d5a202b0794d388231db1999542100179b74",
			"e9ca6a40656789db3090d8ee2103d720891fdfddf4b4fb85a244132d9b396d7e",
			"ed0852e69420a43b745b4a8ac803f5302f70792d920eca70b837a5f91c68d5f1");

	private NomiVeri() {
	}

	/** Whether a full name, first name and surname, is one of a real administrator. */
	public static boolean vero(String nome) {
		return HASHES.contains(NomiBloccati.hash(NomiBloccati.normalise(nome)));
	}

	static int quanti() {
		return HASHES.size();
	}
}
