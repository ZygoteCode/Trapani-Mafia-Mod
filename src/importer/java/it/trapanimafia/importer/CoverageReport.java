package it.trapanimafia.importer;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.geo.TrapaniGrid;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Renders reports/city-coverage-report.md: exactly what was imported, and what is missing or estimated.
 */
final class CoverageReport {
	private CoverageReport() {
	}

	static String render(CityData data, CityBuilder.Stats s, long fileBytes, String extractName) {
		StringBuilder md = new StringBuilder(64 * 1024);
		md.append("# Report di copertura geografica — Trapani\n\n");
		md.append("> Generato automaticamente da `./gradlew importCity` (it.trapanimafia.importer.CityImporter). ")
				.append("Non modificare a mano: rigenerare dopo ogni aggiornamento dei dati.\n\n");

		md.append("## Fonte e licenza\n\n");
		md.append("- Estratto: `").append(extractName).append("` (Geofabrik, regione italy/isole)\n");
		md.append("- Timestamp di replica OSM: `").append(data.osmTimestamp()).append("`\n");
		md.append("- Licenza dei dati: © OpenStreetMap contributors, Open Database License 1.0 (ODbL). ")
				.append("Il file `trapani_city.tpcd` è un database derivato e resta sotto ODbL.\n");
		md.append("- File prodotto: `data/trapani_mafia/city/trapani_city.tpcd`, ")
				.append(String.format(Locale.ROOT, "%,d byte", fileBytes)).append(" (gzip)\n\n");

		md.append("## Sistema di coordinate\n\n");
		md.append("- Sorgente WGS84 (EPSG:4326) → UTM 33N (EPSG:32633), scala 1 m = 1 blocco\n");
		md.append(String.format(Locale.ROOT, "- Origine blocco (0,0) = E %.0f, N %.0f; X cresce verso est, Z verso sud%n",
				data.originEasting(), data.originNorthing()));
		double[] ll0 = TrapaniGrid.toLatLon(0, 0);
		md.append(String.format(Locale.ROOT, "- L'origine corrisponde a lat %.6f, lon %.6f%n", ll0[0], ll0[1]));
		md.append("- Strade a Y=").append(TrapaniGrid.GROUND_Y).append(", superficie del mare a Y=")
				.append(TrapaniGrid.SEA_SURFACE_Y).append(" (terreno pianeggiante: nessun modello altimetrico importato)\n\n");

		md.append("## Confine comunale e regione generata\n\n");
		if (data.comune() != null) {
			md.append(String.format(Locale.ROOT, "- Confine del Comune di Trapani (relazione OSM admin_level=8): %d anelli, %.2f km², catene non chiuse: %d%n",
					s.comuneRings, s.comuneArea / 1e6, s.comuneUnclosed));
			md.append(String.format(Locale.ROOT, "- Riquadro del comune in blocchi: x [%d, %d], z [%d, %d]%n",
					data.comune().minX / 10, data.comune().maxX / 10, data.comune().minZ / 10, data.comune().maxZ / 10));
			md.append(String.format(Locale.ROOT, "- Parti del territorio comunale generate: %.2f km² su %.2f km²%n",
					s.generatedComuneArea / 1e6, s.comuneArea / 1e6));
			for (String part : s.comuneParts) {
				md.append("  - ").append(part).append('\n');
			}
		} else {
			md.append("- **Confine comunale non disponibile**\n");
		}
		int w = data.regionMaxX() - data.regionMinX() + 1;
		int h = data.regionMaxZ() - data.regionMinZ() + 1;
		md.append(String.format(Locale.ROOT, "- Regione generata (comune + %d m di margine): x [%d, %d], z [%d, %d] = %.1f × %.1f km%n",
				CityBuilder.REGION_MARGIN, data.regionMinX(), data.regionMaxX(), data.regionMinZ(), data.regionMaxZ(), w / 1000.0, h / 1000.0));
		md.append("- Gli elementi fuori dal confine comunale (es. Erice, Paceco, Misiliscemi) sono generati come contesto ")
				.append("e marcati `fuori comune`: non sono conteggiati come copertura di Trapani.\n");
		md.append(String.format(Locale.ROOT, "- Terraferma: %.2f km² · mare: %.2f km² (segmenti di costa: %,d; componenti mare %d, terra %d, contese %d)%n%n",
				s.landCells / 1e6, s.seaCells / 1e6, s.coastSegments, s.seaComponents, s.landComponents, s.contestedComponents));

		md.append("## Edifici\n\n");
		long total = data.buildings().size();
		md.append(String.format(Locale.ROOT, "- Importati: **%,d** (nel comune: %,d; centro storico: %,d)%n", total, s.buildingsInComune, s.buildingsHistoric));
		md.append(String.format(Locale.ROOT, "- Superficie coperta: %.2f km²%n", s.buildingFootprintArea / 1e6));
		md.append(String.format(Locale.ROOT, "- Relazioni multipoligono edificio: %d (con anelli incompleti: %d)%n", s.buildingRelations, s.buildingRelationRingFailures));
		md.append(String.format(Locale.ROOT, "- Scartati: geometria incompleta/minuscola %,d; fuori regione %,d%n", s.buildingsSkippedIncomplete, s.buildingsSkippedOutside));
		md.append("- Il limite del centro storico deriva da: ").append(s.historicLimitSource).append("\n");
		md.append("- Origine dell'altezza:\n");
		for (Map.Entry<String, Integer> e : s.heightSources.entrySet()) {
			md.append(String.format(Locale.ROOT, "  - %s: %,d (%.1f%%)%n", heightLabel(e.getKey()), e.getValue(), 100.0 * e.getValue() / Math.max(1, total)));
		}
		md.append(String.format(Locale.ROOT, "- Con numero civico OSM: %,d da tag dell'edificio + %,d lotti da nodi indirizzo (nodi indirizzo totali: %,d)%n",
				s.buildingsWithAddress, s.addressesAssigned, s.addressNodes + s.addressesAssigned));
		md.append(String.format(Locale.ROOT, "- Lotti (unità con fronte su strada): **%,d** da %,d edifici suddivisi; numeri civici **sintetici**: %,d "
				+ "(ordinati lungo l'asse della via, dispari/pari per lato — NON sono indirizzi reali)%n",
				s.lotsCreated, s.buildingsSplit, s.syntheticNumbers));
		md.append("\n| Tipo | Numero |\n|---|---:|\n");
		s.buildingKinds.forEach((k, v) -> md.append("| ").append(k).append(" | ").append(String.format(Locale.ROOT, "%,d", v)).append(" |\n"));

		md.append("\n## Monumenti riconosciuti\n\n");
		EnumSet<Landmark> found = EnumSet.noneOf(Landmark.class);
		for (Building b : data.buildings()) {
			if (b.landmark() != Landmark.NONE) {
				found.add(b.landmark());
			}
		}
		if (s.landmarks.isEmpty()) {
			md.append("Nessun monumento riconosciuto per nome.\n");
		}
		for (String l : s.landmarks) {
			md.append("- ").append(l).append('\n');
		}
		List<String> missing = new ArrayList<>();
		for (Landmark l : Landmark.values()) {
			if (l != Landmark.NONE && !found.contains(l)) {
				missing.add(l.name());
			}
		}
		md.append("\nMonumenti attesi ma non trovati nei poligoni degli edifici: ")
				.append(missing.isEmpty() ? "nessuno" : String.join(", ", missing)).append("\n");

		md.append("\n## Strade e percorsi\n\n");
		md.append(String.format(Locale.ROOT, "- Tratti importati: **%,d** (nel comune: %,d); scartati per geometria: %d%n", data.roads().size(), s.roadsInComune, s.roadsSkipped));
		md.append(String.format(Locale.ROOT, "- Vie con nome distinte: **%,d**%n%n", s.streetLengths.size()));
		md.append("| Classe | Tratti | Lunghezza (km) |\n|---|---:|---:|\n");
		s.roadKinds.forEach((k, v) -> md.append(String.format(Locale.ROOT, "| %s | %,d | %.1f |%n", k, v, s.roadLengthByKind.getOrDefault(k, 0.0) / 1000.0)));

		md.append("\n## Aree\n\n| Tipo | Numero |\n|---|---:|\n");
		s.areaKinds.forEach((k, v) -> md.append(String.format(Locale.ROOT, "| %s | %,d |%n", k, v)));
		md.append("\n## Mura e recinzioni\n\n| Tipo | Numero |\n|---|---:|\n");
		s.barrierKinds.forEach((k, v) -> md.append(String.format(Locale.ROOT, "| %s | %,d |%n", k, v)));

		md.append("\n## Punti d'interesse\n\n");
		md.append(String.format(Locale.ROOT, "- Totale: **%,d** (nel comune: %,d)%n%n", data.pois().size(), s.poisInComune));
		md.append(String.format(Locale.ROOT, "- Linee degli autobus (relazioni `route=bus`): **%,d**, con %,d fermate in ordine%n%n", s.busLines, s.busStops));
		md.append(String.format(Locale.ROOT, "- Alberi (`natural=tree` e un albero ogni 7 m dei %,d filari `natural=tree_row`): **%,d**, con la specie quando OSM la dà%n%n", s.treeRows, s.trees));
		if (!data.busLines().isEmpty()) {
			md.append("| Linea | Nome | Fermate nella regione |\n|---|---|---:|\n");
			for (it.trapanimafia.world.city.CityFeatures.BusLine l : data.busLines()) {
				String ref = data.string(l.ref()), name = data.string(l.name());
				md.append(String.format(Locale.ROOT, "| %s | %s | %d |%n", ref == null ? "–" : ref, name == null ? "–" : name.replace("|", "/"),
						l.stops().size()));
			}
			md.append("\n");
		}
		md.append("| Tipo | Numero |\n|---|---:|\n");
		s.poiKinds.forEach((k, v) -> md.append(String.format(Locale.ROOT, "| %s | %,d |%n", k, v)));

		md.append("\n## Lacune note (non dichiarare copertura completa)\n\n");
		md.append("- **Altimetria**: nessun DEM importato; il territorio è generato pianeggiante. Monte Erice (fuori comune) non è modellato.\n");
		md.append("- **Altezze**: gli edifici senza tag `height`/`building:levels` usano stime per tipo, superficie e quartiere (vedi tabella sopra).\n");
		md.append("- **Interni**: generati proceduralmente; non riproducono gli interni reali delle abitazioni private.\n");
		md.append("- **building:part** e forme dei tetti dettagliate non sono importate; i monumenti riconosciuti usano architetture procedurali dedicate.\n");
		md.append("- **Completezza OSM**: la copertura degli edifici dipende dalla mappatura OSM; zone poco mappate restano vuote.\n");
		md.append("- **Cartografia comunale (SITR)**: consultabile ma non redistribuita: le condizioni d'uso dei livelli non sono state verificate.\n");
		if (!s.warnings.isEmpty()) {
			md.append("\n## Avvisi dell'importazione\n\n");
			for (String warning : s.warnings) {
				md.append("- ").append(warning).append('\n');
			}
		}

		md.append("\n## Appendice — vie con nome (lunghezza importata)\n\n");
		md.append("| Via | m |\n|---|---:|\n");
		s.streetLengths.forEach((name, len) -> md.append(String.format(Locale.ROOT, "| %s | %.0f |%n", name.replace("|", "/"), len)));
		return md.toString();
	}

	private static String heightLabel(String key) {
		return switch (key) {
			case "TAG_HEIGHT" -> "tag height";
			case "TAG_LEVELS" -> "tag building:levels";
			case "LANDMARK" -> "valore dedicato (monumento)";
			default -> "stimata";
		};
	}

	@SuppressWarnings("unused")
	private static boolean inComune(int flags) {
		return (flags & CityEnums.FLAG_IN_COMUNE) != 0;
	}
}
