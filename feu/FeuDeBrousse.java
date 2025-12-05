package feu;

import java.util.Random;
import exception.DEVS_Exception;
import model.AtomicModel;
import model.Input;
import types.*;

/**
 * Modol atomique DEVS representant un systeme de feu de brousse.
 * 
 * La grille peut être dans l'un des états suivants :
 * - VIDE (V) : terre nue
 * - VERT (G) : herbe
 * - SEC (S) : herbe seche
 * - FEU (F) : en feu
 * - CENDRE (C) : brule
 */
public class FeuDeBrousse extends AtomicModel {
	
	// Constantes pour les états des cellules
	public static final char VIDE = 'V';
	public static final char VERT = 'G';
	public static final char SEC = 'S';
	public static final char FEU = 'F';
	public static final char CENDRE = 'C';
	
	// Constantes pour les phases
	private static final String PHASE_IDLE = "IDLE";
	private static final String PHASE_PROPAGATING = "PROPAGATING";
	private static final String PHASE_OUTPUTTING = "OUTPUTTING";
	
	// Grille de cellules (représentée par un tableau 2D)
	protected char[][] grid_;
	protected int n_;  // Taille de la grille (n×n)
	protected double p_;  // Probabilité initiale d'être vert
	protected static final int MAX_GENERATIONS = 50;  // Limite de sécurité pour éviter les boucles infinies
	
	/**
	 * Constructeur du modèle atomique FeuDeBrousse
	 * 
	 * @param name nom du modèle
	 * @param desc description du modèle
	 * @param n taille de la grille (n×n)
	 * @param p probabilité qu'une cellule soit verte initialement
	 */
	public FeuDeBrousse(String name, String desc, int n, double p) {
		super(name, desc);
		
		this.n_ = n;
		this.p_ = p;
		
		// Initialiser la grille
		grid_ = new char[n][n];
		initializeGrid();
		
		// X - Entrées : action, coordonnées i et j
		String[] actions = {"METTRE_FEU", "ARROSER", "SEMER", "ARRACHER"};
		addInput(new DEVS_Enum(actions), "action", "action à effectuer sur une cellule");
		addInput(new DEVS_Integer(), "i", "coordonnée i de la cellule");
		addInput(new DEVS_Integer(), "j", "coordonnée j de la cellule");
		
		// Y - Sorties : état de la grille formaté
		addOutput(new DEVS_String(), "grid_output", "état complet de la grille");
		
		// S - États : phase, génération, initialSaved (0 = false, 1 = true)
		String[] phases = {PHASE_IDLE, PHASE_PROPAGATING, PHASE_OUTPUTTING};
		addStateVariable(new DEVS_Enum(phases), "phase", "phase du modèle");
		addStateVariable(new DEVS_Integer(), "generation", "numéro de génération actuelle");
		addStateVariable(new DEVS_Integer(), "initialSaved", "indique si l'état initial a été sauvegardé (0=non, 1=oui)");
		
		// État initial
		setVar("phase", PHASE_IDLE);
		setVar("generation", 0);
		setVar("initialSaved", 0);
	}
	
	/**
	 * Initialise la grille selon la probabilité p
	 */
	private void initializeGrid() {
		Random rand = new Random();
		for (int i = 0; i < n_; i++) {
			for (int j = 0; j < n_; j++) {
				if (rand.nextDouble() < p_) {
					grid_[i][j] = VERT;
				} else {
					grid_[i][j] = VIDE;
				}
			}
		}
	}
	
	/**
	 * Fonction lambda : génère la sortie (état de la grille)
	 */
	@Override
	public void lambda() throws DEVS_Exception {
		String phase = getVar("phase").toString();
		
		if (phase.equals(PHASE_OUTPUTTING)) {
			// Formater la grille pour la sortie
			int generation = ((DEVS_Integer) getVar("generation")).getInteger();
			String output = formatGridOutput(generation);
			setOutput("grid_output", output);
		}
	}
	
	/**
	 * Transition interne : propagation du feu
	 */
	@Override
	public void deltaInt() {
		String phase = getVar("phase").toString();
		int gen = ((DEVS_Integer) getVar("generation")).getInteger();
		
		if (phase.equals(PHASE_IDLE)) {
			// Une transition interne en IDLE peut se produire pour sauvegarder l'état initial
			// ou si il y a du feu pour commencer la propagation
			// Sauvegarder l'état actuel
			setVar("phase", PHASE_OUTPUTTING);
		} else if (phase.equals(PHASE_OUTPUTTING)) {
			// Après avoir sauvegardé, marquer que l'état initial a été sauvegardé si c'est la génération 0
			if (gen == 0) {
				setVar("initialSaved", 1);
			}
			
			// Vérifier s'il y a du feu
			if (hasFire()) {
				// Il y a du feu, passer à la propagation
				setVar("phase", PHASE_PROPAGATING);
			} else {
				// Pas de feu, retourner en IDLE (attendre des événements externes ou la fin)
				setVar("phase", PHASE_IDLE);
			}
		} else if (phase.equals(PHASE_PROPAGATING)) {
			// Appliquer les règles de propagation
			propagateFire();
			
			// Incrémenter la génération APRÈS la propagation
			setVar("generation", gen + 1);
			
			// Passer à la phase de sortie pour sauvegarder la nouvelle génération
			setVar("phase", PHASE_OUTPUTTING);
		}
	}
	
	/**
	 * Transition externe : applique une action externe
	 */
	@Override
	public void deltaExt(int e) throws DEVS_Exception {
		String phase = getVar("phase").toString();
		
		if (phase.equals(PHASE_IDLE)) {
			// Récupérer l'action et les coordonnées via les ports
			Object actionObj = getInput("action");
			Input iPort = input("i");
			Input jPort = input("j");
			
			if (actionObj != null && iPort != null && jPort != null) {
				String action = actionObj.toString();
				
				// Récupérer les valeurs depuis les ports
				// Le port peut contenir soit le DEVS_Integer original, soit un Integer après transfert
				Object iValue = iPort.getValue();
				Object jValue = jPort.getValue();
				
				int i, j;
				if (iValue instanceof DEVS_Integer) {
					i = ((DEVS_Integer) iValue).getInteger();
				} else {
					i = ((Integer) iValue);
				}
				
				if (jValue instanceof DEVS_Integer) {
					j = ((DEVS_Integer) jValue).getInteger();
				} else {
					j = ((Integer) jValue);
				}
				
				// Appliquer l'action si les coordonnées sont valides
				if (i >= 0 && i < n_ && j >= 0 && j < n_) {
					applyExternalAction(action, i, j);
					
					// Après avoir appliqué une action externe, passer en phase OUTPUTTING
					// pour sauvegarder l'état actuel de la grille
					setVar("phase", PHASE_OUTPUTTING);
				}
			}
		}
	}
	
	/**
	 * Temps d'avance : détermine quand la prochaine transition interne aura lieu
	 */
	@Override
	public int ta() {
		String phase = getVar("phase").toString();
		
		if (phase.equals(PHASE_IDLE)) {
			int gen = ((DEVS_Integer) getVar("generation")).getInteger();
			
			// Limite de sécurité : arrêter après un certain nombre de générations
			// (pour éviter les boucles infinies même si des événements externes continuent)
			if (gen >= MAX_GENERATIONS) {
				return DEVS_Integer.POSITIVE_INTINITY;
			}
			
			// Vérifier s'il y a encore du feu
			if (hasFire()) {
				// Attendre 1 unité de temps avant la prochaine propagation
				return 1;
			} else {
				// Pas de feu actuellement
				// Si c'est la génération 0 et que l'état initial n'a pas encore été sauvegardé
				int initialSaved = ((DEVS_Integer) getVar("initialSaved")).getInteger();
				if (gen == 0 && initialSaved == 0) {
					// Première génération, sauvegarder l'état initial une seule fois
					return 0; // Transition immédiate pour sauvegarder
				}
				// Sinon, retourner une petite valeur pour permettre la réception d'événements externes
				// qui pourraient créer du feu. On utilise 1 pour permettre aux événements au temps 1, 2, etc.
				// d'être traités avant que la simulation ne saute trop loin
				return 1; // Petite valeur pour permettre la réception d'événements externes
			}
		} else if (phase.equals(PHASE_PROPAGATING) || phase.equals(PHASE_OUTPUTTING)) {
			// Transitions immédiates
			return 0;
		}
		
		return DEVS_Integer.POSITIVE_INTINITY;
	}
	
	/**
	 * Vérifie s'il y a encore du feu dans la grille
	 */
	private boolean hasFire() {
		// Vérifier s'il y a des cellules en feu
		for (int i = 0; i < n_; i++) {
			for (int j = 0; j < n_; j++) {
				if (grid_[i][j] == FEU) {
					return true; // Il y a du feu
				}
			}
		}
		
		return false; // Plus de feu
	}
	
	/**
	 * Applique une action externe sur une cellule
	 */
	private void applyExternalAction(String action, int i, int j) {
		char cell = grid_[i][j];
		
		if (action.equals("METTRE_FEU")) {
			if (cell == SEC) {
				// Cellule sèche → devient FEU
				grid_[i][j] = FEU;
			} else if (cell == VERT) {
				// Cellule verte → devient SEC (sèche)
				grid_[i][j] = SEC;
			}
			// Sinon aucun effet (VIDE, FEU, CENDRE ne changent pas)
		} else if (action.equals("ARROSER")) {
			if (cell == FEU) {
				grid_[i][j] = VIDE;
			} else if (cell == SEC) {
				grid_[i][j] = VERT;
			}
			// Sinon aucun effet
		} else if (action.equals("SEMER")) {
			if (cell == VIDE || cell == CENDRE) {
				grid_[i][j] = VERT;
			}
			// Sinon aucun effet
		} else if (action.equals("ARRACHER")) {
			if (cell == VERT || cell == SEC) {
				grid_[i][j] = VIDE;
			}
			// Sinon aucun effet
		}
	}
	
	/**
	 * Applique les règles de propagation du feu
	 * 
	 * IMPORTANT : L'ordre des règles est crucial pour une propagation correcte :
	 * 1. FEU → CENDRE (les cellules en feu se consument)
	 * 2. SEC avec voisin en FEU → FEU (les cellules sèches prennent feu)
	 * 3. VERT avec voisin en FEU → SEC (les cellules vertes sèchent)
	 * 
	 * Cet ordre garantit que :
	 * - Les cellules SEC peuvent prendre feu avant que les FEU ne deviennent CENDRE
	 * - Les cellules VERT sèchent pour préparer la propagation future
	 */
	private void propagateFire() {
		// Créer une copie de la grille pour la propagation synchrone
		// (toutes les cellules sont mises à jour simultanément)
		char[][] newGrid = new char[n_][n_];
		for (int i = 0; i < n_; i++) {
			for (int j = 0; j < n_; j++) {
				newGrid[i][j] = grid_[i][j];
			}
		}
		
		// Appliquer les règles de propagation dans l'ordre correct
		for (int i = 0; i < n_; i++) {
			for (int j = 0; j < n_; j++) {
				char cell = grid_[i][j];
				
				// Règle 1 : FEU → CENDRE à la génération suivante
				// (les cellules en feu se consument et deviennent cendres)
				if (cell == FEU) {
					newGrid[i][j] = CENDRE;
				}
				// Règle 2 : SEC avec voisine en FEU → FEU
				// (les cellules sèches adjacentes à un feu prennent feu)
				else if (cell == SEC && hasNeighborInFire(i, j)) {
					newGrid[i][j] = FEU;
				}
				// Règle 3 : VERT avec voisine en FEU → SEC
				// (les cellules vertes adjacentes à un feu sèchent, prêtes à brûler)
				else if (cell == VERT && hasNeighborInFire(i, j)) {
					newGrid[i][j] = SEC;
				}
				// Sinon, l'état reste inchangé
			}
		}
		
		// Copier la nouvelle grille
		grid_ = newGrid;
	}
	
	/**
	 * Vérifie si une cellule a au moins une voisine en feu
	 */
	private boolean hasNeighborInFire(int i, int j) {
		// Vérifier les 4 voisins (haut, bas, gauche, droite)
		int[] di = {-1, 1, 0, 0};
		int[] dj = {0, 0, -1, 1};
		
		for (int k = 0; k < 4; k++) {
			int ni = i + di[k];
			int nj = j + dj[k];
			
			if (ni >= 0 && ni < n_ && nj >= 0 && nj < n_) {
				if (grid_[ni][nj] == FEU) {
					return true;
				}
			}
		}
		
		return false;
	}
	
	/**
	 * Formate la grille pour la sortie
	 * Format : "generation;V,G,S,F,C,G,V,..."
	 */
	private String formatGridOutput(int generation) {
		StringBuilder sb = new StringBuilder();
		sb.append(generation);
		sb.append(";");
		
		for (int i = 0; i < n_; i++) {
			for (int j = 0; j < n_; j++) {
				sb.append(grid_[i][j]);
				// Ajouter une virgule sauf pour la dernière cellule
				if (i < n_ - 1 || j < n_ - 1) {
					sb.append(",");
				}
			}
		}
		
		return sb.toString();
	}
	
	/**
	 * Méthode utilitaire pour obtenir la taille de la grille
	 */
	public int getSize() {
		return n_;
	}
}
