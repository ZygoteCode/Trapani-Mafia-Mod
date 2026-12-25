package it.trapanimafia.events.mobilita;

import it.trapanimafia.arredi.GameBlocks;

import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.vehicles.Registro;
import it.trapanimafia.vehicles.Registro.Mezzo;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** «My vehicles» on the phone [NC3-126]. */
class PaginaMezziTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	@Test
	void whereILeftThem() throws Exception {
		UUID me = new UUID(0, 1);
		List<PaginaMezzi.Riga> all = List.of(
				new PaginaMezzi.Riga(new Mezzo(new UUID(0, 2), me, "utilitaria", 3, 0, 0, 21.4f, 82, 10, Registro.STRADA), Component.literal("Via Fardella"), 214),
				new PaginaMezzi.Riga(new Mezzo(new UUID(0, 3), me, "motorino", 1, 0, 0, 2.2f, 100, 6, Registro.STRADA), Component.literal("Corso Garibaldi, Salemi"), 26_430),
				new PaginaMezzi.Riga(new Mezzo(new UUID(0, 4), me, "motocarro", 2, 0, 0, 9, 100, 10, Registro.DEPOSITERIA), Component.literal("Via Ilio"), 1_900),
				new PaginaMezzi.Riga(new Mezzo(new UUID(0, 5), me, "bici", 2, 0, 0, -1, 100, 10, Registro.RIPOSTO), Component.literal(""), 0));
		Pagina p = PaginaMezzi.mezzi(all, 10);
		Map<String, Pagina> out = new LinkedHashMap<>();
		out.put("mezzi", p);
		out.put("nessuno", PaginaMezzi.mezzi(List.of(), 10));
		PagineScritte.scrive("mezzi", out);
		// one button for each that is somewhere: the one put away is in one's pocket
		assertEquals(3, p.voci().stream().filter(r -> r.toString().contains("portami/")).count());
	}
}
