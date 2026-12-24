package de.petanqueturniermanager.algorithmen.kaskaden;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import de.petanqueturniermanager.algorithmen.kaskaden.KaskadenVerteilung.Zeile;

class KaskadenVerteilungTest {

	private static Zeile<Integer> spiel(int teamA, int teamB, int punkteA, int punkteB) {
		return new Zeile<>(teamA, teamB, punkteA, punkteB);
	}

	private static Zeile<Integer> freilos(int team, int plus, int minus) {
		return new Zeile<>(team, null, plus, minus);
	}

	@Test
	void sieger_und_verlierer_in_spielreihenfolge() {
		var runde1 = Map.of("", List.of(spiel(1, 2, 13, 5), spiel(3, 4, 4, 13), spiel(5, 6, 13, 10),
				freilos(7, 13, 7)));

		var gruppen = KaskadenVerteilung.nachRunden(List.of(runde1));

		assertThat(gruppen).containsExactlyInAnyOrderEntriesOf(
				Map.of("S", List.of(1, 4, 5, 7), "V", List.of(2, 3, 6)));
	}

	@Test
	void verlorenesFreilos_gehtZuDenVerlierern_gleichstand_gewinntTeamA() {
		var runde1 = Map.of("", List.of(spiel(1, 2, 7, 7), freilos(3, 7, 13)));

		var gruppen = KaskadenVerteilung.nachRunden(List.of(runde1));

		assertThat(gruppen).containsExactlyInAnyOrderEntriesOf(Map.of("S", List.of(1), "V", List.of(2, 3)));
	}

	@Test
	void freilosTeam_bekommt_kein_zweites_freilos() {
		// 9 Teams: 4 Spiele und ein Freilos für Team 9, das als Sieg zählt → Siegergruppe mit 5 Teams
		var runde1 = Map.of("", List.of(spiel(1, 2, 13, 0), spiel(3, 4, 13, 0), spiel(5, 6, 13, 0),
				spiel(7, 8, 13, 0), freilos(9, 13, 7)));

		var gruppen = KaskadenVerteilung.nachRunden(List.of(runde1));

		// Team 9 stünde zuletzt und bekäme wieder das Freilos: Es tauscht mit dem letzten Team ohne Freilos
		assertThat(gruppen.get("S")).containsExactly(1, 3, 5, 9, 7);
		assertThat(gruppen.get("V")).containsExactly(2, 4, 6, 8);
	}

	@Test
	void zweiRunden_ergebenVierFelder() {
		var runde1 = Map.of("", List.of(spiel(1, 2, 13, 0), spiel(3, 4, 13, 0), spiel(5, 6, 0, 13),
				spiel(7, 8, 0, 13)));
		var runde2 = Map.of(
				"S", List.of(spiel(1, 3, 13, 0), spiel(6, 8, 0, 13)),
				"V", List.of(spiel(2, 4, 13, 0), spiel(5, 7, 0, 13)));

		var gruppen = KaskadenVerteilung.nachRunden(List.of(runde1, runde2));

		assertThat(gruppen).containsExactlyInAnyOrderEntriesOf(Map.of(
				"SS", List.of(1, 8), "SV", List.of(3, 6), "VS", List.of(2, 7), "VV", List.of(4, 5)));
	}
}
