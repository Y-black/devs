package feu;

import java.util.ArrayList;

import model.*;

/**
 * Modèle couplé qui connecte le Générateur d'événements,
 * le modèle FeuDeBrousse et le Collecteur.
 */
public class SystemeFeuDeBrousse extends CoupledModel {
	
	private Collecteur collecteur_;
	
	/**
	 * Constructeur du système couplé
	 * 
	 * @param name nom du modèle
	 * @param desc description
	 * @param n taille de la grille (n×n)
	 * @param p probabilité qu'une cellule soit verte initialement
	 * @param outputFile nom du fichier de sortie
	 */
	public SystemeFeuDeBrousse(String name, String desc, int n, double p, String outputFile) {
		super(name, desc);
		
		// Créer les modèles atomiques
		GenerateurEvenements generateur = new GenerateurEvenements(
			"generateur",
			"genere des evenements d'action sur la grille"
		);
		
		FeuDeBrousse feuDeBrousse = new FeuDeBrousse(
			"feu de brousse",
			"modele de propagation du feu sur une grille",
			n,
			p
		);
		
		collecteur_ = new Collecteur(
			"collecteur",
			"collecte et sauvegarde les sorties dans un fichier",
			outputFile
		);
		
		// Ajouter les sous-modèles
		addSubModel(generateur);
		addSubModel(feuDeBrousse);
		addSubModel(collecteur_);
		
		// Créer les liens internes (IC)
		// Générateur -> FeuDeBrousse : action, i, j
		addIC(generateur.output("action"), feuDeBrousse.input("action"));
		addIC(generateur.output("i"), feuDeBrousse.input("i"));
		addIC(generateur.output("j"), feuDeBrousse.input("j"));
		
		// FeuDeBrousse -> Collecteur : grid_output
		addIC(feuDeBrousse.output("grid_output"), collecteur_.input("grid_output"));
	}
	
	/**
	 * Constructeur avec fichier de sortie par défaut
	 */
	public SystemeFeuDeBrousse(String name, String desc, int n, double p) {
		this(name, desc, n, p, "feu_de_brousse_output.txt");
	}
	
	@Override
	public Model select(ArrayList<Model> possibleModels) {
		// Pour le moment, on sélectionne le premier modèle
		// On pourrait implémenter une logique plus sophistiquée
		if (!possibleModels.isEmpty()) {
			return possibleModels.get(0);
		}
		return null;
	}
	
	/**
	 * Ferme le collecteur (à appeler à la fin de la simulation)
	 */
	public void closeCollecteur() {
		if (collecteur_ != null) {
			collecteur_.close();
		}
	}
}

