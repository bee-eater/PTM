package de.petanqueturniermanager.algorithmen.liga;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import de.petanqueturniermanager.algorithmen.liga.JgjWertung.Partie;
import de.petanqueturniermanager.algorithmen.liga.JgjWertung.Stand;

class JgjWertungTest {

	@Test
	void sortiert_siegeDannDifferenzDannPluspunkteDannNummer() {
		var partien = List.of(new Partie(1, 2, 13, 5), new Partie(3, 4, 13, 9), new Partie(5, 0, 13, 7));

		var staende = JgjWertung.sortiert(List.of(1, 2, 3, 4, 5, 6, 7), partien);

		assertThat(staende).extracting(Stand::nr).containsExactly(1, 5, 3, 6, 7, 4, 2);
		assertThat(staende.getFirst()).isEqualTo(new Stand(1, 1, 0, 13, 5));
		assertThat(staende.get(1)).isEqualTo(new Stand(5, 1, 0, 13, 7));
		assertThat(staende.getLast().platzSchluessel()).containsExactly(0, -8, 5);
	}

	@Test
	void sortiert_uebergehtFremdeTeams_unentschiedenOhneSieger() {
		var partien = List.of(new Partie(1, 9, 13, 5), new Partie(9, 0, 13, 7), new Partie(1, 2, 8, 8));

		var staende = JgjWertung.sortiert(List.of(1, 2), partien);

		assertThat(staende).containsExactly(new Stand(1, 1, 0, 21, 13), new Stand(2, 0, 0, 8, 8));
	}

	@Test
	void snake_erstAlleErsten_kuerzereGruppenFallenWeg() {
		assertThat(JgjWertung.snake(List.of(List.of("A1", "A2", "A3"), List.of("B1", "B2"))))
				.containsExactly("A1", "B1", "A2", "B2", "A3");
		assertThat(JgjWertung.snake(List.of())).isEmpty();
	}

	@Test
	void direktvergleich_ueberHinUndRueckrunde() {
		var partien = List.of(new Partie(1, 2, 13, 5), new Partie(2, 1, 6, 13), new Partie(3, 0, 13, 7),
				new Partie(3, 1, 13, 2));

		assertThat(JgjWertung.direktvergleich(1, 2, partien)).isEqualTo(DirektvergleichResult.GEWONNEN);
		assertThat(JgjWertung.direktvergleich(2, 1, partien)).isEqualTo(DirektvergleichResult.VERLOREN);
		assertThat(JgjWertung.direktvergleich(2, 3, partien)).isEqualTo(DirektvergleichResult.KEINERGEBNIS);
	}
}
