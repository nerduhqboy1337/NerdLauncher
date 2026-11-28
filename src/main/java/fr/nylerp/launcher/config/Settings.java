package fr.nylerp.launcher.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Réglages du launcher, persistés dans {@code state/settings.json}. Une seule instance, lue et
 * enregistrée par les méthodes statiques. Gson ignore les clés inconnues : un fichier écrit par une
 * autre version se relit sans erreur, et une clé absente garde sa valeur par défaut.
 */
public final class Settings {

    private static final Logger LOG = LoggerFactory.getLogger(Settings.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // ── Mémoire ─────────────────────────────────────────────────────────────────────────────
    /** Valeur historique du défaut de {@link #ramMb}. */
    public static final int DEFAULT_RAM_MB = 4096;
    /** Mémoire allouée au jeu (Mo) quand {@link #ramAuto} est faux. */
    public int ramMb = DEFAULT_RAM_MB;
    /** Mémoire automatique selon la RAM du PC ({@link #autoRamMb(long)}). */
    public boolean ramAuto = true;

    // ── Jeu ─────────────────────────────────────────────────────────────────────────────────
    /** Rejoindre directement le serveur Nerds Nations au démarrage du jeu. */
    public boolean rejoindreServeur = true;
    /** Largeur / hauteur de la fenêtre du jeu (0 = taille par défaut de Minecraft). */
    public int jeuLargeur = 0;
    public int jeuHauteur = 0;
    /** Démarrer le jeu en plein écran. */
    public boolean jeuPleinEcran = false;
    /** Arguments JVM ajoutés à la fin de ceux du launcher (séparés par des espaces). */
    public String jvmArgsSupplementaires = "";

    // ── Launcher ────────────────────────────────────────────────────────────────────────────
    /** Range (ou ferme) le launcher quand le jeu démarre. */
    public boolean closeOnLaunch = true;
    /** Garde le launcher dans la barre système quand on ferme la fenêtre. */
    public boolean fondActif = true;
    /** Lance le launcher (discrètement, dans la barre système) à l'ouverture de session. */
    public boolean demarrageAuto = false;

    // ── Avancé ──────────────────────────────────────────────────────────────────────────────
    /** URL du manifeste du modpack ; vide = release GitHub du dépôt ({@link Constants#defaultManifestUrl()}). */
    public String manifestUrl = "";

    private static Settings current;

    // ── Mémoire automatique ─────────────────────────────────────────────────────────────────
    /** RAM physique à partir de laquelle on considère un PC « 16 Go » (Windows rapporte un peu moins). */
    public static final long AUTO_TIER_16G_PHYS_MB = 15_000;
    /** RAM physique à partir de laquelle on considère un PC « 12 Go ». */
    public static final long AUTO_TIER_12G_PHYS_MB = 11_000;
    public static final int AUTO_XMX_16G_MB = 6144;
    public static final int AUTO_XMX_12G_MB = 5120;
    public static final int AUTO_XMX_DEFAULT_MB = DEFAULT_RAM_MB;

    /** Le -Xmx « Auto » pour une RAM physique donnée ({@code physMb <= 0} = détection ratée → 4 Go).
     *  Le plafond physique (RAM − 2 Go, plancher 2 Go) est appliqué au lancement par
     *  {@code MinecraftLauncher.clampHeapMb}. */
    public static int autoRamMb(long physMb) {
        if (physMb >= AUTO_TIER_16G_PHYS_MB) return AUTO_XMX_16G_MB;
        if (physMb >= AUTO_TIER_12G_PHYS_MB) return AUTO_XMX_12G_MB;
        return AUTO_XMX_DEFAULT_MB;
    }

    /** La mémoire demandée, avant le plafond physique : la valeur Auto, ou celle du curseur. */
    public int requestedRamMb(long physMb) {
        return ramAuto ? autoRamMb(physMb) : ramMb;
    }

    /**
     * Lit un settings.json. Clé {@code ramAuto} absente : Gson laisse le défaut true, SAUF si
     * {@code ramMb} diffère de l'ancien défaut (4 Go) — le joueur l'avait alors choisi au curseur.
     */
    static Settings parse(String json) {
        Settings s = GSON.fromJson(json, Settings.class);
        if (s == null) return new Settings();
        boolean hasRamAuto = false;
        try {
            com.google.gson.JsonElement el = com.google.gson.JsonParser.parseString(json);
            hasRamAuto = el.isJsonObject() && el.getAsJsonObject().has("ramAuto");
        } catch (Exception ignored) { /* fromJson a réussi : on garde le défaut */ }
        if (!hasRamAuto && s.ramMb != DEFAULT_RAM_MB) s.ramAuto = false;
        if (s.jvmArgsSupplementaires == null) s.jvmArgsSupplementaires = "";
        if (s.manifestUrl == null) s.manifestUrl = "";
        return s;
    }

    public static synchronized Settings get() {
        if (current != null) return current;
        Path file = AppPaths.settingsFile();
        if (Files.exists(file)) {
            try {
                current = parse(fr.nylerp.launcher.util.LectureTexte.lire(file));
            } catch (Exception e) {
                LOG.warn("Settings unreadable, resetting: {}", e.toString());
                current = new Settings();
            }
        } else {
            current = new Settings();
        }
        return current;
    }

    public void save() {
        try {
            Files.writeString(AppPaths.settingsFile(), GSON.toJson(this));
        } catch (Exception e) {
            LOG.warn("Could not save settings: {}", e.toString());
        }
    }

    /** Revient aux réglages par défaut (et les enregistre). */
    public static synchronized Settings reinitialiser() {
        current = new Settings();
        current.save();
        return current;
    }
}
