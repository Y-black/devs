# Spécification du Modèle DEVS - Feu de Brousse

## 1. ANALYSE DES EXIGENCES

### 1.1 Description du système

Le système à modéliser est un **feu de brousse** simulé sur une grille carrée de dimension **n × n**.

#### États possibles d'une cellule :
- **VIDE** : terre nue
- **VERT** : herbe
- **SEC** : herbe sèche (prête à prendre feu)
- **FEU** : en feu
- **CENDRE** : brûlée (état final)

### 1.2 Configuration initiale

- Chaque cellule est initialisée aléatoirement :
  - **VERTE** avec probabilité **p**
  - **VIDE** avec probabilité **(1-p)**

### 1.3 Actions externes possibles

Depuis l'extérieur de la brousse, on peut agir sur une cellule spécifique (i,j) :

1. **METTRE_FEU** : Mettre le feu à une cellule
   - Si cellule SEC → devient FEU
   - Si cellule VERT → devient SEC
   - Sinon → aucun effet

2. **ARROSER** : Arroser une cellule
   - Si cellule FEU → devient VIDE
   - Si cellule SEC → devient VERT
   - Sinon → aucun effet

3. **SEMER** : Semer sur une cellule
   - Si cellule VIDE → devient VERT
   - Sinon → aucun effet

4. **ARRACHER** : Arracher une cellule
   - Si cellule VERT ou SEC → devient VIDE
   - Sinon → aucun effet

### 1.4 Propagation automatique du feu

À chaque génération **t**, la propagation suit ces règles :

1. Une cellule **SEC** prend **FEU** si :
   - Au moins une voisine (cellules contiguës) est en **FEU** à la génération **t-1**
   - La cellule ne reçoit pas d'arrosage ou d'arrachage

2. Une cellule **VERT** devient **SEC** si :
   - Au moins une voisine est en **FEU** à la génération **t-1**
   - La cellule ne reçoit pas d'arrosage ou d'arrachage

3. Une cellule en **FEU** passe en **CENDRE** à la génération suivante si elle n'est pas éteinte.

### 1.5 Voisinage

- Les cellules voisines sont les **cellules contiguës** (4 voisines : haut, bas, gauche, droite)
- Les cellules sur les bords ont moins de voisines

---

## 2. HYPOTHÈSES ET DÉCISIONS DE CONCEPTION

### 2.1 Hypothèses sur la temporalité

- **H1** : Le temps de simulation est discrétisé en "générations"
- **H2** : Une génération correspond à un cycle complet de propagation
- **H3** : Les actions externes sont traitées avant la propagation
- **H4** : La propagation du feu se fait de manière synchrone sur toute la grille

### 2.2 Hypothèses sur les coordonnées

- **H5** : Les coordonnées (i,j) vont de 0 à n-1
- **H6** : L'action externe spécifie la cellule cible par (i,j)

### 2.3 Hypothèses sur les priorités

- **H7** : Si une action externe ET une propagation affectent la même cellule au même instant :
  - L'action externe est traitée en premier (deltaExt)
  - Ensuite la propagation (deltaInt)
- **H8** : Une cellule ne peut pas être à la fois en FEU et recevoir un arrosage efficacement au même instant

### 2.4 Hypothèses sur l'état CENDRE

- **H9** : L'état CENDRE est un état final (pas de transition depuis CENDRE)
- **H10** : Une cellule en CENDRE ne peut pas brûler ni être affectée par les actions externes (sauf semer ?)

### 2.5 Hypothèses sur la représentation

- **H11** : La grille est représentée comme une matrice 2D d'entiers ou d'énumérations
- **H12** : Les sorties sont formatées pour être lues par le visualiseur (format texte ou JSON)

---

## 3. SPÉCIFICATION DU MODÈLE ATOMIQUE FEUDEROUSSE

### 3.1 Définition formelle DEVS

**M = <X, S, Y, δint, δext, δcon, λ, ta>**

#### 3.1.1 Ensembles d'entrées (X)

- **X_action** : Type Enum {METTRE_FEU, ARROSER, SEMER, ARRACHER}
- **X_i** : Coordonnée i (Integer, 0 ≤ i < n)
- **X_j** : Coordonnée j (Integer, 0 ≤ j < n)

**Format d'entrée** : Message contenant (action, i, j)

#### 3.1.2 Ensemble d'états (S)

- **grid** : Matrice n×n d'états (chaque cellule : VIDE, VERT, SEC, FEU, CENDRE)
- **n** : Taille de la grille (paramètre constant)
- **p** : Probabilité initiale (paramètre constant)
- **generation** : Numéro de génération actuelle (Integer)
- **phase** : Phase du modèle {IDLE, PROPAGATING, OUTPUTTING}

#### 3.1.3 Ensemble de sorties (Y)

- **output_grid** : État complet de la grille (String formaté ou matrice sérialisée)
- Format : "generation;grid_state" où grid_state représente toutes les cellules

#### 3.1.4 Fonction de temps d'avance (ta)

```
ta(s) = {
  1 si phase = IDLE        (attente d'événement)
  0 si phase = PROPAGATING (transition immédiate après propagation)
  0 si phase = OUTPUTTING  (transition immédiate après sortie)
  ∞ sinon
}
```

#### 3.1.5 Fonction de transition interne (δint)

```
δint(s) = {
  si phase = IDLE :
    - Passer à phase = PROPAGATING
    - Appliquer les règles de propagation :
      * Pour chaque cellule (i,j) :
        - Si FEU → CENDRE (si pas éteinte)
        - Si SEC et voisine en FEU → FEU
        - Si VERT et voisine en FEU → SEC
    - Incrémenter generation
    - Passer à phase = OUTPUTTING
  
  si phase = OUTPUTTING :
    - Passer à phase = IDLE
}
```

#### 3.1.6 Fonction de transition externe (δext)

```
δext(s, e, x) = {
  si phase = IDLE :
    - Appliquer l'action externe x sur la cellule (i,j) :
      * METTRE_FEU : SEC→FEU, VERT→SEC
      * ARROSER : FEU→VIDE, SEC→VERT
      * SEMER : VIDE→VERT
      * ARRACHER : VERT→VIDE, SEC→VIDE
    - Reste en phase IDLE (attente de la prochaine génération)
}
```

#### 3.1.7 Fonction de sortie (λ)

```
λ(s) = {
  si phase = OUTPUTTING :
    - Produire l'état complet de la grille au format :
      "generation;cellule_0_0,cellule_0_1,...,cellule_n-1_n-1"
      où chaque cellule est codée : V=VIDE, G=VERT, S=SEC, F=FEU, C=CENDRE
}
```

---

## 4. SPÉCIFICATION DES MODÈLES AUXILIAIRES

### 4.1 Générateur d'événements (Generator)

**Rôle** : Générer des actions externes à des instants prédéfinis

**Entrées** : Aucune

**Sorties** : 
- **action** : Type String/Enum (METTRE_FEU, ARROSER, SEMER, ARRACHER)
- **i, j** : Coordonnées (Integer)

**États** :
- **event_list** : Liste d'événements programmés (temps, action, i, j)
- **current_event_index** : Index de l'événement courant
- **phase** : {WAITING, SENDING}

**Fonction ta** : Temps jusqu'au prochain événement

**Fonction λ** : Envoie le prochain événement (action, i, j)

### 4.2 Collecteur (Collector)

**Rôle** : Recevoir les sorties et les sauvegarder dans un fichier

**Entrées** :
- **grid_output** : État de la grille (String)

**Sorties** : Aucune

**États** :
- **output_file** : Fichier de sortie
- **phase** : {WAITING, WRITING}

**Fonction λ** : Écrit dans le fichier

---

## 5. MODÈLE COUPLÉ

Le modèle couplé connecte :
1. **Générateur** → **FeuDeBrousse** (via entrées action, i, j)
2. **FeuDeBrousse** → **Collecteur** (via sortie grid_output)
3. **Générateur** et **FeuDeBrousse** ont des sorties externes du modèle couplé

---

## 6. FORMAT DE FICHIER DE SORTIE

Chaque ligne du fichier représente un état de la grille à un instant donné :

```
generation;V,G,S,F,C,G,V,...
```

Exemple pour une grille 3×3 :
```
0;V,G,V,G,S,V,V,G,G
1;V,G,S,G,F,V,V,S,G
2;V,S,F,G,C,V,V,F,G
```

---

## 7. QUESTIONS RÉSOLUES / HYPOTHÈSES COMPLÉMENTAIRES

- **Q1** : Que se passe-t-il si on met le feu sur une cellule déjà en feu ? → Aucun effet
- **Q2** : Une cellule en cendre peut-elle redevenir verte ? → Oui, avec SEMER
- **Q3** : Le feu se propage-t-il de manière synchrone ? → Oui (toutes les cellules sont mises à jour en même temps)
- **Q4** : Que se passe-t-il si plusieurs actions externes arrivent au même instant ? → Traitement séquentiel dans l'ordre d'arrivée

---

## 8. PROCHAINES ÉTAPES

1. Implémenter le modèle atomique FeuDeBrousse
2. Créer le Générateur d'événements
3. Créer le Collecteur
4. Créer le modèle couplé
5. Développer le visualiseur
