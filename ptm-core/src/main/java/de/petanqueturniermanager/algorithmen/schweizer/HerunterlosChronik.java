/*
 * Erstellung 2026 / Michael Massee
 */
package de.petanqueturniermanager.algorithmen.schweizer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hält fest, in welchen Runden ein Team heruntergelost wurde (Downfloat) und in welchen es hochgespielt hat.
 * <p>
 * Ein Team gilt in Runde r als heruntergelost, wenn es in Runde r gegen einen Gegner gepaart war, der vor Runde r
 * weniger Siege hatte; sein Gegner hat in dieser Runde hochgespielt. Maßgeblich ist die Paarung, nicht das Ergebnis.
 * <p>
 * Ein Freilos zählt wie eine Herunterlosung: Beides ist eine Runde ohne gleich starken Gegner. Diese Sonderrolle soll
 * reihum gehen, das Freilos-Team wird deshalb in der Folgerunde möglichst nicht auch noch heruntergelost. Die Chronik
 * wird beim Einlesen der Spielrunden aufgebaut und von {@link SchweizerSystem} genutzt, um wiederholtes Herunterlosen
 * und wiederholtes Hochspielen zu vermeiden. Ein Freilos zählt nicht als Hochspielen.
 */
public final class HerunterlosChronik {

	/**
	 * Eine gespielte (oder bereits ausgeloste) Begegnung zweier Teams einer Runde.
	 *
	 * @param nrA Nummer von Team A
	 * @param nrB Nummer von Team B
	 */
	public record Begegnung(int nrA, int nrB) {
	}

	private final Map<Integer, List<Integer>> rundenProTeam = new HashMap<>();
	private final Map<Integer, List<Integer>> hochgespieltProTeam = new HashMap<>();

	/**
	 * Vermerkt, wer in einer Runde heruntergelost wurde und wer hochgespielt hat.
	 *
	 * @param runde          Rundennummer
	 * @param begegnungen    alle Begegnungen der Runde ohne Freilose
	 * @param freilosTeams   Nummern der Teams mit Freilos in dieser Runde
	 * @param siegeVorRunde  Siege je Team vor dieser Runde (fehlend = 0)
	 */
	public void vermerkeRunde(int runde, List<Begegnung> begegnungen, List<Integer> freilosTeams,
			Map<Integer, Integer> siegeVorRunde) {
		freilosTeams.forEach(teamNr -> vermerke(rundenProTeam, teamNr, runde));
		for (Begegnung begegnung : begegnungen) {
			int siegeA = siegeVorRunde.getOrDefault(begegnung.nrA(), 0);
			int siegeB = siegeVorRunde.getOrDefault(begegnung.nrB(), 0);
			if (siegeA > siegeB) {
				vermerke(rundenProTeam, begegnung.nrA(), runde);
				vermerke(hochgespieltProTeam, begegnung.nrB(), runde);
			} else if (siegeB > siegeA) {
				vermerke(rundenProTeam, begegnung.nrB(), runde);
				vermerke(hochgespieltProTeam, begegnung.nrA(), runde);
			}
		}
	}

	/**
	 * @param teamNr Nummer des Teams
	 * @return Runden, in denen das Team heruntergelost wurde, aufsteigend; leer wenn nie
	 */
	public List<Integer> rundenFuer(int teamNr) {
		return List.copyOf(rundenProTeam.getOrDefault(teamNr, List.of()));
	}

	/**
	 * @param teamNr Nummer des Teams
	 * @return Runden, in denen das Team gegen einen Gegner mit mehr Siegen gepaart war, aufsteigend; leer wenn nie
	 */
	public List<Integer> hochgespieltRundenFuer(int teamNr) {
		return List.copyOf(hochgespieltProTeam.getOrDefault(teamNr, List.of()));
	}

	private static void vermerke(Map<Integer, List<Integer>> chronik, int teamNr, int runde) {
		List<Integer> runden = chronik.computeIfAbsent(teamNr, k -> new ArrayList<>());
		if (!runden.contains(runde)) {
			runden.add(runde);
		}
	}
}
