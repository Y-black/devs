package feu;

import java.util.ArrayList;

import exception.DEVS_Exception;
import model.AtomicModel;
import types.*;

/**
 * Générateur d'événements pour le système de feu de brousse.
 * 
 * Ce modèle génère des actions externes (METTRE_FEU, ARROSER, SEMER, ARRACHER)
 * à des instants prédéfinis avec des coordonnées spécifiques.
 */
public class GenerateurEvenements extends AtomicModel {
	
	// Classe interne pour représenter un événement
	private static class Evenement {
		int temps;
		String action;
		int i;
		int j;
		
		Evenement(int temps, String action, int i, int j) {
			this.temps = temps;
			this.action = action;
			this.i = i;
			this.j = j;
		}
	}
	
	private static final String PHASE_WAITING = "WAITING";
	private static final String PHASE_SENDING = "SENDING";
	
	// Liste des événements à générer
	protected ArrayList<Evenement> eventList_;
	protected int currentEventIndex_;
	protected int timeSinceStart_;
	
	/**
	 * Constructeur avec liste d'événements personnalisée
	 */
	public GenerateurEvenements(String name, String desc, ArrayList<Evenement> events) {
		super(name, desc);
		
		this.eventList_ = events != null ? events : new ArrayList<Evenement>();
		this.currentEventIndex_ = 0;
		this.timeSinceStart_ = 0;
		
		// X - Pas d'entrées
		
		// Y - Sorties : action, i, j
		String[] actions = {"METTRE_FEU", "ARROSER", "SEMER", "ARRACHER"};
		addOutput(new DEVS_Enum(actions), "action", "action à envoyer");
		addOutput(new DEVS_Integer(), "i", "coordonnée i");
		addOutput(new DEVS_Integer(), "j", "coordonnée j");
		
		// S - États : phase, temps écoulé
		String[] phases = {PHASE_WAITING, PHASE_SENDING};
		addStateVariable(new DEVS_Enum(phases), "phase", "phase du générateur");
		addStateVariable(new DEVS_Integer(), "time", "temps écoulé depuis le début");
		
		// État initial
		setVar("phase", PHASE_WAITING);
		setVar("time", 0);
	}
	
	/**
	 * Constructeur par défaut avec quelques événements d'exemple
	 */
	public GenerateurEvenements(String name, String desc) {
		this(name, desc, createDefaultEvents());
	}
	
	/**
	 * Crée une liste d'événements par défaut pour les tests
	 * Ces événements sont conçus pour créer un feu visible qui se propage
	 * 
	 * Stratégie améliorée :
	 * 1. Sécher rapidement quelques cellules clés autour du centre
	 * 2. Mettre le feu IMMÉDIATEMENT sur ces cellules SEC pour qu'il soit visible dès le début
	 * 3. Continuer à sécher une zone plus large pour la propagation future
	 */
	private static ArrayList<Evenement> createDefaultEvents() {
		ArrayList<Evenement> events = new ArrayList<Evenement>();
		
		// Étape 1 : Sécher rapidement le centre et ses voisins (temps 0-4)
		// On sèche d'abord les cellules où on va mettre le feu
		events.add(new Evenement(0, "METTRE_FEU", 5, 5));  // Centre
		events.add(new Evenement(0, "METTRE_FEU", 5, 4));  // Gauche
		events.add(new Evenement(0, "METTRE_FEU", 5, 6));  // Droite
		events.add(new Evenement(0, "METTRE_FEU", 4, 5));  // Haut
		events.add(new Evenement(0, "METTRE_FEU", 6, 5));  // Bas
		
		// Étape 2 : Mettre le feu IMMÉDIATEMENT au temps 1 (juste après le séchage)
		// Ces cellules devraient être SEC maintenant, donc METTRE_FEU les mettra en FEU
		int fireTime = 1;
		events.add(new Evenement(fireTime, "METTRE_FEU", 5, 5));  // Centre en feu
		events.add(new Evenement(fireTime, "METTRE_FEU", 5, 4));  // Gauche en feu
		events.add(new Evenement(fireTime, "METTRE_FEU", 5, 6));  // Droite en feu
		events.add(new Evenement(fireTime, "METTRE_FEU", 4, 5));  // Haut en feu
		events.add(new Evenement(fireTime, "METTRE_FEU", 6, 5));  // Bas en feu
		
		// Étape 3 : Sécher une zone plus large autour pour la propagation future (temps 2-10)
		// Cela crée plus de cellules SEC qui pourront prendre feu
		int time = 2;
		
		// Sécher les cellules autour du centre (zone 3×3)
		events.add(new Evenement(time++, "METTRE_FEU", 4, 4));  // Diagonale haut-gauche
		events.add(new Evenement(time++, "METTRE_FEU", 4, 6));  // Diagonale haut-droite
		events.add(new Evenement(time++, "METTRE_FEU", 6, 4));  // Diagonale bas-gauche
		events.add(new Evenement(time++, "METTRE_FEU", 6, 6));  // Diagonale bas-droite
		
		// Sécher une zone encore plus large (lignes 3-7, colonnes 3-7)
		// Ligne 3
		events.add(new Evenement(time++, "METTRE_FEU", 3, 3));
		events.add(new Evenement(time++, "METTRE_FEU", 3, 4));
		events.add(new Evenement(time++, "METTRE_FEU", 3, 5));
		events.add(new Evenement(time++, "METTRE_FEU", 3, 6));
		events.add(new Evenement(time++, "METTRE_FEU", 3, 7));
		
		// Ligne 4 (déjà partiellement séchée, compléter)
		events.add(new Evenement(time++, "METTRE_FEU", 4, 3));
		events.add(new Evenement(time++, "METTRE_FEU", 4, 7));
		
		// Ligne 5 (déjà partiellement séchée, compléter)
		events.add(new Evenement(time++, "METTRE_FEU", 5, 3));
		events.add(new Evenement(time++, "METTRE_FEU", 5, 7));
		
		// Ligne 6 (déjà partiellement séchée, compléter)
		events.add(new Evenement(time++, "METTRE_FEU", 6, 3));
		events.add(new Evenement(time++, "METTRE_FEU", 6, 7));
		
		// Ligne 7
		events.add(new Evenement(time++, "METTRE_FEU", 7, 3));
		events.add(new Evenement(time++, "METTRE_FEU", 7, 4));
		events.add(new Evenement(time++, "METTRE_FEU", 7, 5));
		events.add(new Evenement(time++, "METTRE_FEU", 7, 6));
		events.add(new Evenement(time++, "METTRE_FEU", 7, 7));
		
		return events;
	}
	
	/**
	 * Calcule le temps jusqu'au prochain événement
	 */
	private int getTimeUntilNextEvent() {
		if (currentEventIndex_ < eventList_.size()) {
			Evenement nextEvent = eventList_.get(currentEventIndex_);
			int elapsed = timeSinceStart_;
			int delay = nextEvent.temps - elapsed;
			return delay > 0 ? delay : 0;
		}
		return DEVS_Integer.POSITIVE_INTINITY;
	}
	
	@Override
	public void lambda() throws DEVS_Exception {
		String phase = getVar("phase").toString();
		
		// lambda() est appelé juste avant deltaInt(), donc la phase est encore WAITING
		// On envoie l'événement si on est en phase WAITING et qu'il y a un événement à envoyer
		// Le timing est géré par ta(), donc si lambda() est appelé, c'est le bon moment
		if (phase.equals(PHASE_WAITING) && currentEventIndex_ < eventList_.size()) {
			Evenement event = eventList_.get(currentEventIndex_);
			
			// Envoyer l'événement
			setOutput("action", event.action);
			setOutput("i", event.i);
			setOutput("j", event.j);
		}
	}
	
	@Override
	public void deltaInt() {
		String phase = getVar("phase").toString();
		
		if (phase.equals(PHASE_WAITING)) {
			// Calculer le temps jusqu'au prochain événement avant la transition
			int timeToNext = getTimeUntilNextEvent();
			
			// Mettre à jour le temps écoulé
			// Si timeToNext est 0, cela signifie que l'événement est immédiat (temps 0)
			// Dans ce cas, on met à jour timeSinceStart_ avec le temps de l'événement
			if (currentEventIndex_ < eventList_.size()) {
				Evenement currentEvent = eventList_.get(currentEventIndex_);
				timeSinceStart_ = currentEvent.temps;
				setVar("time", timeSinceStart_);
			} else if (timeToNext != DEVS_Integer.POSITIVE_INTINITY && timeToNext > 0) {
				timeSinceStart_ += timeToNext;
				setVar("time", timeSinceStart_);
			}
			
			// Passer à l'état d'envoi
			setVar("phase", PHASE_SENDING);
		} else if (phase.equals(PHASE_SENDING)) {
			// Passer au prochain événement
			currentEventIndex_++;
			setVar("phase", PHASE_WAITING);
		}
	}
	
	@Override
	public void deltaExt(int e) throws DEVS_Exception {
		// Pas d'entrées externes
	}
	
	@Override
	public int ta() {
		String phase = getVar("phase").toString();
		
		if (phase.equals(PHASE_WAITING)) {
			int timeUntilNext = getTimeUntilNextEvent();
			if (timeUntilNext == DEVS_Integer.POSITIVE_INTINITY) {
				return DEVS_Integer.POSITIVE_INTINITY;
			}
			if (timeUntilNext <= 0) {
				return 0; // Événement immédiat
			}
			return timeUntilNext;
		} else if (phase.equals(PHASE_SENDING)) {
			// Transition immédiate après l'envoi
			return 0;
		}
		
		return DEVS_Integer.POSITIVE_INTINITY;
	}
	
	/**
	 * Ajoute un événement à la liste
	 */
	public void addEvent(int temps, String action, int i, int j) {
		eventList_.add(new Evenement(temps, action, i, j));
		// Trier par temps si nécessaire (pour l'instant on suppose qu'ils sont ajoutés dans l'ordre)
	}
}

