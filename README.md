# Lecteur MP3 (Java)

Lecteur audio avec interface graphique Swing, prenant en charge les fichiers **MP3**
(via la bibliothèque JLayer fournie dans `lib/jlayer.jar`) ainsi que les formats
natifs Java **WAV, AU, AIFF**.

## Fonctionnalités
- Playlist avec ajout de plusieurs fichiers à la fois
- Lecture / Pause / Stop / Suivant / Précédent
- Passage automatique au morceau suivant en fin de lecture
- Double-clic sur un morceau de la playlist pour le lancer directement
- Support MP3 (JLayer, jar fourni) + support natif WAV/AU/AIFF (sans dépendance)

## ⚠️ Important : le fichier `lib/jlayer.jar`
La lecture de fichiers **MP3** nécessite la bibliothèque `jlayer.jar`, fournie
dans le dossier `lib/` de ce projet. Le programme se compile même sans elle,
mais elle est **obligatoire à l'exécution** pour lire des MP3 (les fichiers
WAV fonctionnent sans elle).

## Compiler et exécuter

**Compiler :**
```bash
javac -d bin src/LecteurMP3.java
```

**Exécuter (Linux / macOS) :**
```bash
java -cp "bin:lib/jlayer.jar" LecteurMP3
```

**Exécuter (Windows) :**
```bat
java -cp "bin;lib/jlayer.jar" LecteurMP3
```

Si vous lancez sans le jar (`java -cp bin LecteurMP3`), l'application démarre
quand même et peut lire des fichiers WAV, mais affiche un avertissement et
refuse de lire les MP3.

## Structure du projet
```
LecteurMP3/
├── src/
│   └── LecteurMP3.java
├── lib/
│   └── jlayer.jar     (bibliothèque de décodage MP3, licence LGPL)
├── bin/                (généré après compilation)
└── README.md
```

## Notes techniques
- Le décodage MP3 se fait via `javazoom.jl.player.Player` (JLayer), chargé par
  réflexion pour que le code compile même sans le jar présent.
- JLayer ne supporte pas nativement la pause : le bouton Pause arrête la
  lecture (la reprise redémarre le morceau depuis le début — limitation de
  la bibliothèque, pas du code).
- `jlayer.jar` est distribué sous licence **LGPL** (JavaZOOM).

## Idées d'améliorations possibles
- Barre de progression avec possibilité de se déplacer dans le morceau
- Contrôle du volume
- Lecture aléatoire / répétition de la playlist
- Sauvegarde de la playlist entre les sessions
