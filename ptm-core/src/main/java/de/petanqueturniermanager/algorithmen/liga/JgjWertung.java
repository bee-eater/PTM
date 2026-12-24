package de.petanqueturniermanager.algorithmen.liga;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


/**
 * Wertung von Jeder gegen Jeden wie im {@code JGJRanglisteRechner} der Extension: Siege, dann Punktdifferenz, dann
 * Pluspunkte; ein Freispiel zählt als Sieg mit seinen Punkten. Rechnet nur mit Teamnummern, ohne Tabellenblatt.
 */
public final class JgjWertung {

	/** Eine Partie mit Ergebnis; {@code teamB} 0 heißt Freispiel. */
	public record Partie(int teamA, int teamB, int punkteA, int punkteB) {

		public boolean istFreispiel() {
			return teamB <= 0;
		}
	}

	/** Bilanz eines Teams. */
	public record Stand(int nr, int siege, int niederlagen, int plus, int minus) {

		public int differenz() {
			return plus - minus;
		}

		/** Gleiche Werte heißen gleicher Platz. */
		public List<Integer> platzSchluessel() {
			return List.of(siege, differenz(), plus);
		}
	}

	/** Siege ↓, Punktdifferenz ↓, Pluspunkte ↓; bei Gleichstand nach Nummer, damit die Reihenfolge feststeht. */
	public static final Comparator<Stand> REIHENFOLGE = Comparator.comparingInt(Stand::siege).reversed()
			.thenComparing(Comparator.comparingInt(Stand::differenz).reversed())
			.thenComparing(Comparator.comparingInt(Stand::plus).reversed()).thenComparingInt(Stand::nr);

	private JgjWertung() {
		// Hilfsklasse
	}

	/** Bilanzen der Teams {@code teams} in der Reihenfolge der Rangliste. */
	public static List<Stand> sortiert(Collection<Integer> teams, List<Partie> partien) {
		var werte = new LinkedHashMap<Integer, int[]>();
		teams.forEach(nr -> werte.put(nr, new int[4]));
		for (var partie : partien) {
			zaehle(werte, partie);
		}
		return werte.entrySet().stream()
				.map(eintrag -> new Stand(eintrag.getKey(), eintrag.getValue()[0], eintrag.getValue()[1],
						eintrag.getValue()[2], eintrag.getValue()[3]))
				.sorted(REIHENFOLGE).toList();
	}

	private static void zaehle(Map<Integer, int[]> werte, Partie partie) {
		var a = werte.get(partie.teamA());
		if (partie.istFreispiel()) {
			if (a != null) {
				a[0]++;
				a[2] += partie.punkteA();
				a[3] += partie.punkteB();
			}
			return;
		}
		var b = werte.get(partie.teamB());
		buche(a, partie.punkteA(), partie.punkteB());
		buche(b, partie.punkteB(), partie.punkteA());
	}

	private static void buche(int[] wert, int eigene, int gegner) {
		if (wert == null) {
			return;
		}
		wert[2] += eigene;
		wert[3] += gegner;
		if (eigene > gegner) {
			wert[0]++;
		} else if (gegner > eigene) {
			wert[1]++;
		}
	}

	/** „Snake“: erst alle Ersten der Gruppen, dann alle Zweiten …; kürzere Gruppen fallen am Ende weg. */
	public static <T> List<T> snake(List<List<T>> sortierteGruppen) {
		var ergebnis = new ArrayList<T>();
		int laengste = sortierteGruppen.stream().mapToInt(List::size).max().orElse(0);
		for (int platz = 0; platz < laengste; platz++) {
			for (var gruppe : sortierteGruppen) {
				if (platz < gruppe.size()) {
					ergebnis.add(gruppe.get(platz));
				}
			}
		}
		return ergebnis;
	}

	/** Direktvergleich mit {@link Direktvergleich} über alle Partien beider Teams (Hin- und Rückrunde). */
	public static DirektvergleichResult direktvergleich(int teamA, int teamB, List<Partie> partien) {
		var gegeneinander = partien.stream().filter(partie -> !partie.istFreispiel())
				.filter(partie -> partie.teamA() == teamA && partie.teamB() == teamB
						|| partie.teamA() == teamB && partie.teamB() == teamA)
				.toList();
		if (gegeneinander.isEmpty()) {
			return DirektvergleichResult.KEINERGEBNIS;
		}
		int anzahl = gegeneinander.size();
		var paarungen = new int[anzahl][];
		var siege = new int[anzahl][];
		var punkte = new int[anzahl][];
		for (int index = 0; index < anzahl; index++) {
			var partie = gegeneinander.get(index);
			paarungen[index] = new int[] { partie.teamA(), partie.teamB() };
			siege[index] = new int[] { partie.punkteA() > partie.punkteB() ? 1 : 0,
					partie.punkteB() > partie.punkteA() ? 1 : 0 };
			punkte[index] = new int[] { partie.punkteA(), partie.punkteB() };
		}
		return new Direktvergleich(teamA, teamB, paarungen, siege, punkte).calc();
	}
}
