package de.petanqueturniermanager.algorithmen.common;

import java.util.List;

/**
 * Eine gewertete Runde mit festen Teams, nur mit Teamnummern: die Eingabe der Wertungen, unabhängig davon, woher die
 * Runde kommt (Tabellenblatt, Datenbank).
 *
 * @param nr      Rundennummer, ab 1
 * @param partien Partien der Runde; Partien mit gelöschten Teams lässt der Aufrufer weg
 */
public record GewerteteRunde(int nr, List<Partie> partien) {

	/** {@link Partie#teamB()} eines Freiloses. */
	public static final int KEIN_TEAM = 0;

	public GewerteteRunde {
		partien = List.copyOf(partien);
	}

	/**
	 * Eine Partie der Runde.
	 *
	 * @param teamB       {@link #KEIN_TEAM} bei einem Freilos
	 * @param hatErgebnis ob die Punkte eingetragen sind; ohne Ergebnis und bei einem Freilos zählen sie nicht
	 */
	public record Partie(int teamA, int teamB, boolean hatErgebnis, int punkteA, int punkteB) {

		/** Eine Partie mit eingetragenem Ergebnis. */
		public static Partie gespielt(int teamA, int teamB, int punkteA, int punkteB) {
			return new Partie(teamA, teamB, true, punkteA, punkteB);
		}

		/** Eine ausgeloste Partie, die noch kein Ergebnis hat. */
		public static Partie offen(int teamA, int teamB) {
			return new Partie(teamA, teamB, false, 0, 0);
		}

		/** Ein Freilos; seine Punkte legt die Wertung fest. */
		public static Partie freilos(int team) {
			return new Partie(team, KEIN_TEAM, false, 0, 0);
		}

		public boolean istFreilos() {
			return teamB == KEIN_TEAM;
		}
	}
}
