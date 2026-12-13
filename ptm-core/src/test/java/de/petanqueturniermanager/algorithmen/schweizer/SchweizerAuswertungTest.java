package de.petanqueturniermanager.algorithmen.schweizer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class SchweizerAuswertungTest {

	private static final SchweizerTeamErgebnis TEAM_EINS = new SchweizerTeamErgebnis(1, 2, 5, 26, List.of(2, 3));

	@Test
	void uebernimmtWerte() {
		var auswertung = new SchweizerAuswertung(List.of(TEAM_EINS), 2, Set.of(1, 2, 3));

		assertThat(auswertung.ergebnisse()).containsExactly(TEAM_EINS);
		assertThat(auswertung.anzGewerteteRunden()).isEqualTo(2);
		assertThat(auswertung.teamsMitPartie()).containsExactlyInAnyOrder(1, 2, 3);
	}

	@Test
	void spaetereAenderungenDerUebergebenenListenWirkenNichtNach() {
		var ergebnisse = new ArrayList<>(List.of(TEAM_EINS));
		var teamsMitPartie = new HashSet<>(Set.of(1));

		var auswertung = new SchweizerAuswertung(ergebnisse, 1, teamsMitPartie);
		ergebnisse.clear();
		teamsMitPartie.add(99);

		assertThat(auswertung.ergebnisse()).containsExactly(TEAM_EINS);
		assertThat(auswertung.teamsMitPartie()).containsExactly(1);
	}

	@Test
	void gelieferteListenSindUnveraenderlich() {
		var auswertung = new SchweizerAuswertung(List.of(TEAM_EINS), 1, Set.of(1));

		assertThatThrownBy(() -> auswertung.ergebnisse().clear()).isInstanceOf(UnsupportedOperationException.class);
		assertThatThrownBy(() -> auswertung.teamsMitPartie().clear())
				.isInstanceOf(UnsupportedOperationException.class);
	}
}
