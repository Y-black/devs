package feu;

import java.io.IOException;
import java.util.ArrayList;

import simulator.RootCoordinator;
import simulator.AbstractSimulator;
import exception.DEVS_Exception;
import model.CoupledModel;
import model.Model;

/**
 * Classe de test pour le système de feu de brousse.
 * Lance la simulation avec les paramètres configurés.
 */
public class TestFeuDeBrousse {
	
	/**
	 * Lance la simulation du système de feu de brousse
	 * 
	 * @param n taille de la grille (n×n)
	 * @param p probabilité qu'une cellule soit verte initialement
	 * @param duration durée de la simulation
	 * @param outputFile nom du fichier de sortie
	 */
	public static void runSimulation(int n, double p, int duration, String outputFile) {
		// Créer le système couplé
		SystemeFeuDeBrousse systeme = new SystemeFeuDeBrousse(
			"Systeme Feu de Brousse",
			"Systeme complet avec generateur, feu de brousse et collecteur",
			n,
			p,
			outputFile
		);
		
		System.out.println("=== SYSTÈME FEU DE BROUSSE ===");
		System.out.println("Taille de la grille: " + n + "x" + n);
		System.out.println("Probabilite initiale (vert): " + p);
		System.out.println("Duree de simulation: " + duration);
		System.out.println("Fichier de sortie: " + outputFile);
		System.out.println();
		System.out.println(systeme.toString());
		System.out.println();
		
		System.out.println("... Appuyez sur Entree pour demarrer la simulation ...");
		
		try {
			System.in.read();
		} catch (IOException e1) {
			e1.printStackTrace();
		}
		
		// Créer le coordinateur racine
		RootCoordinator root = new RootCoordinator(systeme.getSimulator());
		
		try {
			root.init(0);
			System.out.println("Simulation demarree...");
			
			root.run(duration);
			
			System.out.println("Simulation terminee!");
			
			// Fermer le collecteur pour s'assurer que toutes les données sont écrites
			systeme.closeCollecteur();
			
		} catch (DEVS_Exception e) {
			System.err.println("Erreur lors de la simulation: " + e.getMessage());
			e.printStackTrace();
		}
	}
	
	/**
	 * Lance la simulation avec des paramètres par défaut
	 */
	public static void runSimulationDefault() {
		runSimulation(10, 0.7, 50, "feu_de_brousse_output.txt");
	}
	
	/**
	 * Methode principale
	 */
	public static void main(String[] args) {
		// Paramètres par défaut
		int n = 10;           // Grille 10x10
		double p = 0.8;       // 80% de cellules vertes initialement (plus de combustible)
		int duration = 50;    // 50 unités de temps
		String outputFile = "feu_de_brousse_output.txt";
		
		// Permettre de modifier les paramètres via les arguments
		if (args.length >= 1) {
			n = Integer.parseInt(args[0]);
		}
		if (args.length >= 2) {
			p = Double.parseDouble(args[1]);
		}
		if (args.length >= 3) {
			duration = Integer.parseInt(args[2]);
		}
		if (args.length >= 4) {
			outputFile = args[3];
		}
		
		runSimulation(n, p, duration, outputFile);
	}
}

