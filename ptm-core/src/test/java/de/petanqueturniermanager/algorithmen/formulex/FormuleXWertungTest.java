package de.petanqueturniermanager.algorithmen.formulex;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import de.petanqueturniermanager.algorithmen.common.GewerteteRunde;
import de.petanqueturniermanager.algorithmen.common.GewerteteRunde.Partie;

/**
 * Wertung der Runden in Formule X ({@code 08_Formule_X.md}).
 */
class FormuleXWertungTest {

	private static final List<Integer> TEAMS = List.of(1, 2, 3, 4, 5);

	@Test
	void sieg_aufschlagPlusPunktePlusDifferenz_niederlageNurPunkte() {
		int aufschlag = new FormuleX().getSiegaufschlag(1);

		var wertung = berechne(runde(1, Partie.gespielt(1, 2, 13, 5), Partie.gespielt(3, 4, 9, 13)));

		assertThat(wertung.gespielt()).isTrue();
		assertThat(wertung.sortiert()).extracting(FormuleXTeamErgebnis::teamNr).startsWith(1, 4, 3, 2);
		assertThat(ergebnis(wertung, 1)).satisfies(team -> {
			assertThat(team.siege()).isEqualTo(1);
			assertThat(team.wertung()).isEqualTo(aufschlag + 13 + 8);
		});
		assertThat(ergebnis(wertung, 2).wertung()).isEqualTo(5);
		assertThat(ergebnis(wertung, 3).wertung()).isEqualTo(9);
	}

	@Test
	void freilos_istEinSiegMitFreiloswertung() {
		var wertung = berechne(runde(1, Partie.gespielt(1, 2, 13, 5), Partie.freilos(5)));

		assertThat(ergebnis(wertung, 5)).satisfies(team -> {
			assertThat(team.siege()).isEqualTo(1);
			assertThat(team.wertung()).isEqualTo(new FormuleX().getFreilosWertung(1, FreilosPunkte.STANDARD));
		});
		assertThat(wertung.freilosRunden(5)).containsExactly(1);
		assertThat(wertung.freilosRunden(1)).isEmpty();
		assertThat(wertung.teamsMitPartie()).containsExactlyInAnyOrder(1, 2, 5);
	}

	@Test
	void offenePartie_gegnerZaehlt_aberKeinErgebnis() {
		var wertung = berechne(runde(1, Partie.offen(1, 2), Partie.freilos(3)));

		assertThat(wertung.gespielt()).isFalse();
		var vorlage = wertung.fuerAuslosung(Set.of(1, 3));
		assertThat(vorlage).extracting(FormuleXErgebnis::teamNr).containsExactly(3, 1);
		assertThat(vorlage.getFirst().hatteFreilos()).isTrue();
		assertThat(vorlage.getLast().gegnerNrn()).containsExactly(2);
	}

	private static FormuleXWertung berechne(GewerteteRunde... runden) {
		return FormuleXWertung.berechne(List.of(runden), TEAMS, FreilosPunkte.STANDARD, runden.length);
	}

	private static GewerteteRunde runde(int nr, Partie... partien) {
		return new GewerteteRunde(nr, List.of(partien));
	}

	private static FormuleXTeamErgebnis ergebnis(FormuleXWertung wertung, int nr) {
		return wertung.sortiert().stream().filter(team -> team.teamNr() == nr).findFirst().orElseThrow();
	}
}
