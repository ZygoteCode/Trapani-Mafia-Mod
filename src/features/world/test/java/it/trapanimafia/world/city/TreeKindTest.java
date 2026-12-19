package it.trapanimafia.world.city;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The trees of Trapani recognised from what OpenStreetMap says of them (TF-13). */
class TreeKindTest {
	@Test
	void recognisesTheTreesOfTheAvenuesAndTheVilla() {
		assertEquals(TreeKind.ERITRINA, TreeKind.of("Erythrina caffra"));
		assertEquals(TreeKind.ERITRINA, TreeKind.of("Eritrina"));
		assertEquals(TreeKind.FICUS_GRANDE, TreeKind.of("Ficus macrophylla"));
		assertEquals(TreeKind.FICUS, TreeKind.of("Ficus microcarpa"));
		assertEquals(TreeKind.WASHINGTONIA, TreeKind.of("Washingtonia robusta"));
		assertEquals(TreeKind.PHOENIX_CANARIENSIS, TreeKind.of("Phoenix canariensis"));
		assertEquals(TreeKind.PHOENIX_CANARIENSIS, TreeKind.of("Palma delle Canarie"));
		assertEquals(TreeKind.PHOENIX_DACTYLIFERA, TreeKind.of("Phoenix dactylifera"));
		assertEquals(TreeKind.PHOENIX_DACTYLIFERA, TreeKind.of("palma da dattero"));
		assertEquals(TreeKind.PHOENIX_DACTYLIFERA, TreeKind.of("Phoenix dactilifera"), "as some mappers spell it");
		assertEquals(TreeKind.PALMA_NANA, TreeKind.of("Chamaerops humilis"));
	}

	@Test
	void tellsTheOleanderFromTheOlive() {
		assertEquals(TreeKind.OLEANDRO, TreeKind.of("Nerium oleander"));
		assertEquals(TreeKind.OLIVO, TreeKind.of("Olea europaea"));
		assertEquals(TreeKind.OLIVO, TreeKind.of("Ulivo"));
	}

	@Test
	void fallsBackOnTheLeafType() {
		assertEquals(TreeKind.PINO, TreeKind.of("Pinus pinea"));
		assertEquals(TreeKind.CONIFERA, TreeKind.of("needleleaved"));
		assertEquals(TreeKind.LATIFOGLIA, TreeKind.of("broadleaved"));
		assertEquals(TreeKind.LATIFOGLIA, TreeKind.of(null));
		assertEquals(TreeKind.AGRUMI, TreeKind.of("Citrus sinensis"));
		assertEquals(TreeKind.CIPRESSO, TreeKind.of("Cupressus sempervirens"));
		assertEquals(TreeKind.ARAUCARIA, TreeKind.of("Araucaria heterophylla"));
	}

	@Test
	void rowsAndParksGiveTheirTrees() {
		assertEquals(TreeKind.FICUS, TreeKind.of("broadleaved", true, false), "a row without species: Ficus microcarpa");
		assertEquals(TreeKind.FICUS, TreeKind.of(null, true, false));
		assertEquals(TreeKind.LATIFOGLIA, TreeKind.of(null, false, false));
		assertEquals(TreeKind.FICUS_GRANDE, TreeKind.of("Ficus", false, true), "a ficus alone in a park");
		assertEquals(TreeKind.FICUS, TreeKind.of("Ficus", true, true), "a row of ficus stays a row");
		assertEquals(TreeKind.ERITRINA, TreeKind.of("Erythrina", true, true));
	}
}
