package feu;

import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.ArrayList;
import javax.swing.*;
import javax.swing.Timer;

/**
 * Visualiseur graphique pour le système de feu de brousse.
 * 
 * Lit le fichier généré par le collecteur et anime la grille
 * avec des couleurs représentant les différents états.
 */
public class VisualiseurFeuDeBrousse extends JFrame {
	
	private static final long serialVersionUID = 1L;
	
	// Couleurs pour les différents états
	private static final Color COLOR_VIDE = new Color(139, 69, 19);    // Brun (terre)
	private static final Color COLOR_VERT = new Color(34, 139, 34);    // Vert (herbe)
	private static final Color COLOR_SEC = new Color(205, 133, 63);    // Sable (sec)
	private static final Color COLOR_FEU = new Color(255, 69, 0);      // Rouge-orange (feu)
	private static final Color COLOR_CENDRE = new Color(64, 64, 64);   // Gris (cendre)
	
	private ArrayList<String> generations_;
	private int currentGeneration_;
	private int gridSize_;
	private JPanel gridPanel_;
	private JLabel statusLabel_;
	private JButton playButton_;
	private JButton pauseButton_;
	private JButton nextButton_;
	private JButton prevButton_;
	private Timer animationTimer_;
	private boolean isPlaying_;
	
	/**
	 * Constructeur
	 * 
	 * @param fileName nom du fichier à lire
	 */
	public VisualiseurFeuDeBrousse(String fileName) {
		super("Visualiseur - Feu de Brousse");
		
		generations_ = new ArrayList<String>();
		currentGeneration_ = 0;
		isPlaying_ = false;
		
		// Charger les données depuis le fichier
		loadData(fileName);
		
		if (generations_.isEmpty()) {
			JOptionPane.showMessageDialog(this,
				"Le fichier est vide ou n'a pas pu être lu.",
				"Erreur",
				JOptionPane.ERROR_MESSAGE);
			return;
		}
		
		// Déterminer la taille de la grille depuis la première ligne
		parseFirstLine(generations_.get(0));
		
		// Créer l'interface
		createUI();
		
		// Afficher la première génération
		displayGeneration(0);
	}
	
	/**
	 * Charge les données depuis le fichier
	 */
	private void loadData(String fileName) {
		try {
			BufferedReader reader = new BufferedReader(new FileReader(fileName));
			String line;
			
			while ((line = reader.readLine()) != null) {
				if (!line.trim().isEmpty()) {
					generations_.add(line);
				}
			}
			
			reader.close();
			System.out.println("Charger " + generations_.size() + " generations");
			
		} catch (IOException e) {
			System.err.println("Erreur lors de la lecture du fichier: " + e.getMessage());
			e.printStackTrace();
		}
	}
	
	/**
	 * Parse la première ligne pour déterminer la taille de la grille
	 */
	private void parseFirstLine(String firstLine) {
		// Format: "generation;V,G,S,F,C,..."
		String[] parts = firstLine.split(";");
		if (parts.length >= 2) {
			String gridData = parts[1];
			String[] cells = gridData.split(",");
			// Calculer n tel que n×n = nombre de cellules
			gridSize_ = (int) Math.sqrt(cells.length);
		} else {
			gridSize_ = 10; // Par défaut
		}
	}
	
	/**
	 * Crée l'interface utilisateur
	 */
	private void createUI() {
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setLayout(new BorderLayout());
		
		// Panneau de contrôle
		JPanel controlPanel = new JPanel(new FlowLayout());
		
		playButton_ = new JButton("Play");
		playButton_.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				startAnimation();
			}
		});
		
		pauseButton_ = new JButton("Pause");
		pauseButton_.setEnabled(false);
		pauseButton_.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				stopAnimation();
			}
		});
		
		prevButton_ = new JButton("<< Precedent");
		prevButton_.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				previousGeneration();
			}
		});
		
		nextButton_ = new JButton("Suivant >>");
		nextButton_.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				nextGeneration();
			}
		});
		
		statusLabel_ = new JLabel("Generation: 0 / " + (generations_.size() - 1));
		
		controlPanel.add(prevButton_);
		controlPanel.add(playButton_);
		controlPanel.add(pauseButton_);
		controlPanel.add(nextButton_);
		controlPanel.add(statusLabel_);
		
		// Panneau de la grille
		gridPanel_ = new JPanel(new GridLayout(gridSize_, gridSize_, 1, 1));
		gridPanel_.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
		
		// Ajouter les composants
		add(controlPanel, BorderLayout.NORTH);
		add(new JScrollPane(gridPanel_), BorderLayout.CENTER);
		
		// Timer pour l'animation
		animationTimer_ = new Timer(500, new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				if (currentGeneration_ < generations_.size() - 1) {
					nextGeneration();
				} else {
					stopAnimation();
				}
			}
		});
		
		pack();
		setSize(800, 600);
		setLocationRelativeTo(null);
	}
	
	/**
	 * Affiche une génération spécifique
	 */
	private void displayGeneration(int index) {
		if (index < 0 || index >= generations_.size()) {
			return;
		}
		
		currentGeneration_ = index;
		
		// Parser la ligne
		String line = generations_.get(index);
		String[] parts = line.split(";");
		
		if (parts.length < 2) {
			return;
		}
		
		int generation = Integer.parseInt(parts[0]);
		String gridData = parts[1];
		String[] cells = gridData.split(",");
		
		// Mettre à jour le label
		statusLabel_.setText("Generation: " + generation + " / " + 
			(Integer.parseInt(generations_.get(generations_.size() - 1).split(";")[0])));
		
		// Nettoyer la grille
		gridPanel_.removeAll();
		
		// Créer les cellules
		for (String cell : cells) {
			JPanel cellPanel = new JPanel();
			cellPanel.setPreferredSize(new Dimension(30, 30));
			
			char state = cell.charAt(0);
			cellPanel.setBackground(getColorForState(state));
			cellPanel.setBorder(BorderFactory.createLineBorder(Color.BLACK, 1));
			
			gridPanel_.add(cellPanel);
		}
		
		// Mettre à jour l'affichage
		gridPanel_.revalidate();
		gridPanel_.repaint();
		
		// Mettre à jour les boutons
		prevButton_.setEnabled(currentGeneration_ > 0);
		nextButton_.setEnabled(currentGeneration_ < generations_.size() - 1);
	}
	
	/**
	 * Retourne la couleur correspondant à un état
	 */
	private Color getColorForState(char state) {
		switch (state) {
			case FeuDeBrousse.VIDE:
				return COLOR_VIDE;
			case FeuDeBrousse.VERT:
				return COLOR_VERT;
			case FeuDeBrousse.SEC:
				return COLOR_SEC;
			case FeuDeBrousse.FEU:
				return COLOR_FEU;
			case FeuDeBrousse.CENDRE:
				return COLOR_CENDRE;
			default:
				return Color.WHITE;
		}
	}
	
	/**
	 * Affiche la génération suivante
	 */
	private void nextGeneration() {
		if (currentGeneration_ < generations_.size() - 1) {
			displayGeneration(currentGeneration_ + 1);
		}
	}
	
	/**
	 * Affiche la génération précédente
	 */
	private void previousGeneration() {
		if (currentGeneration_ > 0) {
			displayGeneration(currentGeneration_ - 1);
		}
	}
	
	/**
	 * Démarre l'animation
	 */
	private void startAnimation() {
		isPlaying_ = true;
		animationTimer_.start();
		playButton_.setEnabled(false);
		pauseButton_.setEnabled(true);
	}
	
	/**
	 * Arrête l'animation
	 */
	private void stopAnimation() {
		isPlaying_ = false;
		animationTimer_.stop();
		playButton_.setEnabled(true);
		pauseButton_.setEnabled(false);
	}
	
	/**
	 * Méthode principale
	 */
	public static void main(final String[] args) {
		SwingUtilities.invokeLater(new Runnable() {
			@Override
			public void run() {
				String fileName = "feu_de_brousse_output.txt";
				if (args.length > 0) {
					fileName = args[0];
				}
				
				new VisualiseurFeuDeBrousse(fileName).setVisible(true);
			}
		});
	}
}

