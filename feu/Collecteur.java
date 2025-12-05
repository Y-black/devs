package feu;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

import exception.DEVS_Exception;
import model.AtomicModel;
import types.*;

/**
 * Collecteur qui reçoit les sorties du modèle FeuDeBrousse
 * et les sauvegarde dans un fichier.
 */
public class Collecteur extends AtomicModel {
	
	private static final String PHASE_WAITING = "WAITING";
	private static final String PHASE_WRITING = "WRITING";
	
	protected PrintWriter writer_;
	protected String fileName_;
	
	/**
	 * Constructeur du collecteur
	 * 
	 * @param name nom du modèle
	 * @param desc description
	 * @param fileName nom du fichier de sortie
	 */
	public Collecteur(String name, String desc, String fileName) {
		super(name, desc);
		
		this.fileName_ = fileName;
		
		// Ouvrir le fichier en mode écriture
		try {
			FileWriter fileWriter = new FileWriter(fileName);
			writer_ = new PrintWriter(fileWriter);
		} catch (IOException e) {
			System.err.println("Erreur lors de l'ouverture du fichier: " + e.getMessage());
			writer_ = null;
		}
		
		// X - Entrées : sortie de la grille
		addInput(new DEVS_String(), "grid_output", "état de la grille à sauvegarder");
		
		// Y - Pas de sorties
		
		// S - États : phase
		String[] phases = {PHASE_WAITING, PHASE_WRITING};
		addStateVariable(new DEVS_Enum(phases), "phase", "phase du collecteur");
		
		// État initial
		setVar("phase", PHASE_WAITING);
	}
	
	/**
	 * Constructeur par défaut avec nom de fichier par défaut
	 */
	public Collecteur(String name, String desc) {
		this(name, desc, "feu_de_brousse_output.txt");
	}
	
	@Override
	public void lambda() throws DEVS_Exception {
		// Pas de sorties
	}
	
	@Override
	public void deltaInt() {
		String phase = getVar("phase").toString();
		
		if (phase.equals(PHASE_WRITING)) {
			// Retourner à l'état d'attente
			setVar("phase", PHASE_WAITING);
		}
	}
	
	@Override
	public void deltaExt(int e) throws DEVS_Exception {
		String phase = getVar("phase").toString();
		
		if (phase.equals(PHASE_WAITING)) {
			// Recevoir les données et les écrire dans le fichier
			Object inputObj = getInput("grid_output");
			
			if (inputObj != null && writer_ != null) {
				String gridData = inputObj.toString();
				writer_.println(gridData);
				writer_.flush(); // S'assurer que les données sont écrites immédiatement
				
				// Passer à la phase d'écriture
				setVar("phase", PHASE_WRITING);
			}
		}
	}
	
	@Override
	public int ta() {
		String phase = getVar("phase").toString();
		
		if (phase.equals(PHASE_WAITING)) {
			return DEVS_Integer.POSITIVE_INTINITY; // Attendre indéfiniment
		} else if (phase.equals(PHASE_WRITING)) {
			return 0; // Transition immédiate après écriture
		}
		
		return DEVS_Integer.POSITIVE_INTINITY;
	}
	
	/**
	 * Ferme le fichier (à appeler à la fin de la simulation)
	 */
	public void close() {
		if (writer_ != null) {
			writer_.close();
		}
	}
}

