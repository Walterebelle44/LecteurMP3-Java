import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.FileInputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public class LecteurMP3 extends JFrame {

    private DefaultListModelPersonnalise modelePlaylist;
    private JList<String> listePlaylist;
    private List<File> fichiers = new ArrayList<>();

    private JLabel labelTitreLecture;
    private JButton boutonLecture;
    private JButton boutonSuivant;
    private JButton boutonPrecedent;
    private JButton boutonStop;

    private int indexEnCours = -1;
    private Thread threadLecture;
    private Object lecteurJLayer; // instance de javazoom.jl.player.Player (via réflexion)
    private volatile boolean lectureEnCours = false;
    private boolean bibliothequeMp3Disponible;

    public LecteurMP3() {
        super("Lecteur MP3");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(560, 480);
        setLocationRelativeTo(null);

        bibliothequeMp3Disponible = verifierBibliothequeMp3();

        construireInterface();

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                arreterLecture();
                System.exit(0);
            }
        });
    }

    private boolean verifierBibliothequeMp3() {
        try {
            Class.forName("javazoom.jl.player.Player");
            return true;
        } catch (ClassNotFoundException ex) {
            return false;
        }
    }

    private void construireInterface() {
        setLayout(new BorderLayout(10, 10));

        // ---------- Titre + morceau en cours ----------
        JPanel panneauHaut = new JPanel(new BorderLayout(5, 5));
        panneauHaut.setBorder(BorderFactory.createEmptyBorder(15, 15, 5, 15));

        JLabel titre = new JLabel("🎵 Lecteur MP3", SwingConstants.CENTER);
        titre.setFont(new Font("SansSerif", Font.BOLD, 22));
        panneauHaut.add(titre, BorderLayout.NORTH);

        labelTitreLecture = new JLabel("Aucun morceau chargé", SwingConstants.CENTER);
        labelTitreLecture.setFont(new Font("SansSerif", Font.PLAIN, 14));
        labelTitreLecture.setForeground(new Color(80, 80, 80));
        labelTitreLecture.setBorder(BorderFactory.createEmptyBorder(8, 5, 5, 5));
        panneauHaut.add(labelTitreLecture, BorderLayout.SOUTH);

        add(panneauHaut, BorderLayout.NORTH);

        // ---------- Playlist ----------
        modelePlaylist = new DefaultListModelPersonnalise();
        listePlaylist = new JList<>(modelePlaylist);
        listePlaylist.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listePlaylist.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int index = listePlaylist.getSelectedIndex();
                    if (index >= 0) jouerIndex(index);
                }
            }
        });
        JScrollPane defilement = new JScrollPane(listePlaylist);
        defilement.setBorder(BorderFactory.createTitledBorder("Playlist"));
        add(defilement, BorderLayout.CENTER);

        // ---------- Contrôles ----------
        JPanel panneauBas = new JPanel();
        panneauBas.setLayout(new BoxLayout(panneauBas, BoxLayout.Y_AXIS));
        panneauBas.setBorder(BorderFactory.createEmptyBorder(5, 15, 15, 15));

        JPanel panneauFichiers = new JPanel(new GridLayout(1, 2, 8, 8));
        JButton boutonAjouter = new JButton("+ Ajouter des fichiers");
        JButton boutonVider = new JButton("Vider la playlist");
        boutonAjouter.addActionListener(e -> ajouterFichiers());
        boutonVider.addActionListener(e -> viderPlaylist());
        panneauFichiers.add(boutonAjouter);
        panneauFichiers.add(boutonVider);
        panneauBas.add(panneauFichiers);
        panneauBas.add(Box.createVerticalStrut(10));

        JPanel panneauControles = new JPanel(new GridLayout(1, 4, 8, 8));
        boutonPrecedent = new JButton("⏮");
        boutonLecture = new JButton("▶");
        boutonStop = new JButton("⏹");
        boutonSuivant = new JButton("⏭");

        Font policeControles = new Font("SansSerif", Font.BOLD, 18);
        boutonPrecedent.setFont(policeControles);
        boutonLecture.setFont(policeControles);
        boutonStop.setFont(policeControles);
        boutonSuivant.setFont(policeControles);

        boutonPrecedent.addActionListener(e -> morceauPrecedent());
        boutonLecture.addActionListener(e -> basculerLecture());
        boutonStop.addActionListener(e -> arreterLecture());
        boutonSuivant.addActionListener(e -> morceauSuivant());

        panneauControles.add(boutonPrecedent);
        panneauControles.add(boutonLecture);
        panneauControles.add(boutonStop);
        panneauControles.add(boutonSuivant);
        panneauBas.add(panneauControles);

        if (!bibliothequeMp3Disponible) {
            JLabel avertissement = new JLabel(
                    "<html><center>⚠ Bibliothèque MP3 (jlayer.jar) introuvable dans le classpath.<br>"
                            + "Lancez avec : java -cp bin;lib/jlayer.jar LecteurMP3 (Windows)<br>"
                            + "ou : java -cp bin:lib/jlayer.jar LecteurMP3 (Linux/Mac)</center></html>",
                    SwingConstants.CENTER);
            avertissement.setForeground(new Color(180, 0, 0));
            avertissement.setBorder(BorderFactory.createEmptyBorder(10, 5, 0, 5));
            panneauBas.add(avertissement);
        }

        add(panneauBas, BorderLayout.SOUTH);
    }

    // ---------- Gestion de la playlist ----------

    private void ajouterFichiers() {
        JFileChooser choix = new JFileChooser();
        choix.setMultiSelectionEnabled(true);
        choix.setFileFilter(new FileNameExtensionFilter("Fichiers audio (*.mp3, *.wav, *.au, *.aiff)", "mp3", "wav", "au", "aiff", "aif"));

        int resultat = choix.showOpenDialog(this);
        if (resultat == JFileChooser.APPROVE_OPTION) {
            for (File f : choix.getSelectedFiles()) {
                fichiers.add(f);
                modelePlaylist.addElement(f.getName());
            }
            if (indexEnCours == -1 && !fichiers.isEmpty()) {
                listePlaylist.setSelectedIndex(0);
            }
        }
    }

    private void viderPlaylist() {
        arreterLecture();
        fichiers.clear();
        modelePlaylist.clear();
        indexEnCours = -1;
        labelTitreLecture.setText("Aucun morceau chargé");
    }

    // ---------- Contrôles de lecture ----------

    private void basculerLecture() {
        if (lectureEnCours) {
            mettreEnPause();
        } else {
            if (indexEnCours == -1) {
                int selection = listePlaylist.getSelectedIndex();
                jouerIndex(selection >= 0 ? selection : 0);
            } else {
                jouerIndex(indexEnCours);
            }
        }
    }

    private void mettreEnPause() {
        // JLayer ne supporte pas nativement la pause : on arrête simplement la lecture.
        arreterLectureInterne();
        boutonLecture.setText("▶");
        lectureEnCours = false;
    }

    private void jouerIndex(int index) {
        if (index < 0 || index >= fichiers.size()) return;
        if (!bibliothequeMp3Disponible) {
            File f = fichiers.get(index);
            if (f.getName().toLowerCase().endsWith(".mp3")) {
                JOptionPane.showMessageDialog(this,
                        "La bibliothèque jlayer.jar est requise pour lire les MP3.\n"
                                + "Vérifiez que vous lancez l'application avec lib/jlayer.jar dans le classpath.",
                        "Bibliothèque manquante", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }

        arreterLectureInterne();

        indexEnCours = index;
        listePlaylist.setSelectedIndex(index);
        File fichier = fichiers.get(index);
        labelTitreLecture.setText("♪ " + fichier.getName());
        boutonLecture.setText("⏸");
        lectureEnCours = true;

        threadLecture = new Thread(() -> lireFichier(fichier));
        threadLecture.setDaemon(true);
        threadLecture.start();
    }

    private void lireFichier(File fichier) {
        try {
            if (fichier.getName().toLowerCase().endsWith(".mp3")) {
                lireMp3(fichier);
            } else {
                lireAudioNatif(fichier);
            }
            // Fin normale de la lecture -> passer au morceau suivant automatiquement
            if (lectureEnCours) {
                SwingUtilities.invokeLater(this::morceauSuivant);
            }
        } catch (Exception ex) {
            SwingUtilities.invokeLater(() -> {
                lectureEnCours = false;
                boutonLecture.setText("▶");
                JOptionPane.showMessageDialog(this,
                        "Erreur lors de la lecture de \"" + fichier.getName() + "\" :\n" + ex.getMessage(),
                        "Erreur de lecture", JOptionPane.ERROR_MESSAGE);
            });
        }
    }

    /**
     * Lecture MP3 via réflexion sur javazoom.jl.player.Player, pour ne pas
     * nécessiter la présence du jar à la compilation (uniquement à l'exécution).
     */
    private void lireMp3(File fichier) throws Exception {
        try (FileInputStream flux = new FileInputStream(fichier)) {
            Class<?> classePlayer = Class.forName("javazoom.jl.player.Player");
            Constructor<?> constructeur = classePlayer.getConstructor(java.io.InputStream.class);
            lecteurJLayer = constructeur.newInstance(flux);

            Method methodePlay = classePlayer.getMethod("play");
            methodePlay.invoke(lecteurJLayer);
        }
    }

    /**
     * Lecture native via javax.sound.sampled pour les formats WAV / AU / AIFF.
     */
    private void lireAudioNatif(File fichier) throws Exception {
        javax.sound.sampled.AudioInputStream flux =
                javax.sound.sampled.AudioSystem.getAudioInputStream(fichier);
        javax.sound.sampled.Clip clip = javax.sound.sampled.AudioSystem.getClip();
        clip.open(flux);
        clip.start();

        while (clip.isRunning() && lectureEnCours) {
            Thread.sleep(100);
        }
        clip.stop();
        clip.close();
    }

    private void arreterLecture() {
        arreterLectureInterne();
        indexEnCours = -1;
        boutonLecture.setText("▶");
        labelTitreLecture.setText("Aucun morceau chargé");
    }

    private void arreterLectureInterne() {
        lectureEnCours = false;
        if (lecteurJLayer != null) {
            try {
                Method methodeClose = lecteurJLayer.getClass().getMethod("close");
                methodeClose.invoke(lecteurJLayer);
            } catch (Exception ignored) {}
            lecteurJLayer = null;
        }
        if (threadLecture != null) {
            threadLecture.interrupt();
        }
    }

    private void morceauSuivant() {
        if (fichiers.isEmpty()) return;
        int prochain = (indexEnCours + 1) % fichiers.size();
        jouerIndex(prochain);
    }

    private void morceauPrecedent() {
        if (fichiers.isEmpty()) return;
        int precedent = (indexEnCours - 1 + fichiers.size()) % fichiers.size();
        jouerIndex(precedent);
    }

    // Petite extension pratique de DefaultListModel
    private static class DefaultListModelPersonnalise extends DefaultListModel<String> {}

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            LecteurMP3 app = new LecteurMP3();
            app.setVisible(true);
        });
    }
}
