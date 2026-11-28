package fr.nylerp.launcher.launch;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import fr.nylerp.launcher.config.AppPaths;
import fr.nylerp.launcher.util.Downloader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Télécharge l'installeur officiel NeoForge, l'exécute en mode {@code --installClient},
 * puis lit le profil {@code versions/neoforge-<v>/neoforge-<v>.json} produit par l'installeur.
 *
 * <p>Le profil contient :
 * <ul>
 *     <li>{@code mainClass} : point d'entrée (généralement {@code cpw.mods.bootstraplauncher.BootstrapLauncher}),</li>
 *     <li>{@code arguments.jvm} : les arguments JVM (module path {@code -p}, {@code --add-modules},
 *         {@code --add-opens}, propriétés système),</li>
 *     <li>{@code arguments.game} : arguments de jeu (cible NeoForge, versions, etc.),</li>
 *     <li>{@code libraries} : les JAR supplémentaires à poser dans {@code libraries/}.</li>
 * </ul>
 *
 * <p>Les arguments JVM contiennent des placeholders {@code ${library_directory}} et
 * {@code ${classpath_separator}} que l'on remplace avant de les passer à la JVM.
 */
public final class NeoForgeInstaller {

    private static final Logger LOG = LoggerFactory.getLogger(NeoForgeInstaller.class);
    private static final Gson GSON = new Gson();

    /** Ce que le lanceur doit injecter pour démarrer Minecraft avec NeoForge. */
    public record Result(
            String mainClass,
            List<String> jvmArgs,
            List<String> gameArgs,
            List<Path> classpath
    ) {}

    /**
     * Installe NeoForge si nécessaire et renvoie les éléments à passer à la JVM.
     *
     * @param mcVersion version Minecraft (ex. {@code "1.21.1"})
     * @param neoforgeVersion version NeoForge (ex. {@code "21.1.268"})
     */
    public static Result install(String mcVersion, String neoforgeVersion) throws IOException {
        Path mcRoot = AppPaths.rootDir().resolve("minecraft");
        String versionName = "neoforge-" + neoforgeVersion;
        Path versionDir = mcRoot.resolve("versions").resolve(versionName);
        Path versionJsonPath = versionDir.resolve(versionName + ".json");

        if (!Files.exists(versionJsonPath)) {
            runInstaller(mcRoot, neoforgeVersion);
        }
        if (!Files.exists(versionJsonPath)) {
            throw new IOException("NeoForge version.json introuvable après installation : " + versionJsonPath);
        }

        JsonObject profile = GSON.fromJson(Files.readString(versionJsonPath), JsonObject.class);

        // 1. Télécharge les libs listées par NeoForge (certaines sont déjà posées par l'installeur,
        //    d'autres pointent sur Maven Central / Mojang / NeoForged ; Downloader est tolérant si
        //    le fichier existe déjà).
        Path librariesDir = mcRoot.resolve("libraries");
        if (profile.has("libraries")) {
            for (JsonElement libEl : profile.getAsJsonArray("libraries")) {
                telechargerLibSiAbsente(libEl.getAsJsonObject(), librariesDir);
            }
        }

        String mainClass = profile.get("mainClass").getAsString();

        // 2. Arguments JVM et jeu, placeholders substitués.
        List<String> jvmArgs = new ArrayList<>();
        List<String> gameArgs = new ArrayList<>();
        if (profile.has("arguments")) {
            JsonObject args = profile.getAsJsonObject("arguments");
            if (args.has("jvm")) {
                for (JsonElement a : args.getAsJsonArray("jvm")) {
                    if (a.isJsonPrimitive()) {
                        jvmArgs.add(substituer(a.getAsString(), mcRoot, librariesDir, versionName));
                    }
                }
            }
            if (args.has("game")) {
                for (JsonElement a : args.getAsJsonArray("game")) {
                    if (a.isJsonPrimitive()) {
                        gameArgs.add(substituer(a.getAsString(), mcRoot, librariesDir, versionName));
                    }
                }
            }
        }

        // 3. Les libs à mettre sur le CLASSPATH (par opposition au module path géré via -p dans les
        //    jvmArgs). NeoForge publie tout ce qui est nécessaire dans sa section libraries ; on y
        //    ajoute l'ensemble des artéfacts téléchargés comme classpath, et le lanceur ajoutera le
        //    client jar vanilla et les libs vanilla par-dessus.
        List<Path> classpath = new ArrayList<>();
        if (profile.has("libraries")) {
            for (JsonElement libEl : profile.getAsJsonArray("libraries")) {
                Path p = cheminLib(libEl.getAsJsonObject(), librariesDir);
                if (p != null) classpath.add(p);
            }
        }

        LOG.info("NeoForge {} prêt : main={}, {} lib(s), {} jvm arg(s), {} game arg(s)",
                neoforgeVersion, mainClass, classpath.size(), jvmArgs.size(), gameArgs.size());
        return new Result(mainClass, jvmArgs, gameArgs, classpath);
    }

    /** Lance l'installeur officiel en mode {@code --installClient <mcRoot>}. */
    private static void runInstaller(Path mcRoot, String neoforgeVersion) throws IOException {
        Files.createDirectories(mcRoot);

        // L'installeur exige launcher_profiles.json dans le dossier cible : sans ce fichier, il
        // affiche « The specified directory is missing a launcher profile ». Un squelette suffit.
        Path profiles = mcRoot.resolve("launcher_profiles.json");
        if (!Files.exists(profiles)) {
            Files.writeString(profiles, "{\"profiles\":{},\"settings\":{},\"version\":3}");
        }

        // Télécharge l'installeur dans un sous-dossier dédié pour qu'il reste disponible aux
        // relances (ex. pour un diagnostic) et ne pollue pas la racine du launcher.
        Path installerDir = mcRoot.resolve("neoforge-installer");
        Files.createDirectories(installerDir);
        Path installer = installerDir.resolve("neoforge-" + neoforgeVersion + "-installer.jar");
        if (!Files.exists(installer)) {
            String url = "https://maven.neoforged.net/releases/net/neoforged/neoforge/"
                    + neoforgeVersion + "/neoforge-" + neoforgeVersion + "-installer.jar";
            LOG.info("Téléchargement de l'installeur NeoForge : {}", url);
            Downloader.toFile(url, installer, null);
        }

        // On passe par le runtime Java embarqué ; s'il n'est pas encore installé, {@link JavaRuntime}
        // l'installe (c'est le même qui lance Minecraft ensuite).
        Path java = JavaRuntime.ensure((d, t) -> {});

        List<String> cmd = new ArrayList<>();
        cmd.add(java.toString());
        cmd.add("-jar");
        cmd.add(installer.toString());
        cmd.add("--installClient");
        cmd.add(mcRoot.toString());

        LOG.info("Exécution de l'installeur NeoForge : {}", String.join(" ", cmd));
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        Path logFile = installerDir.resolve("installer-" + neoforgeVersion + ".log");
        pb.redirectOutput(ProcessBuilder.Redirect.to(logFile.toFile()));

        try {
            Process p = pb.start();
            boolean done = p.waitFor(10, TimeUnit.MINUTES);
            if (!done) {
                p.destroyForcibly();
                throw new IOException("Installeur NeoForge : délai dépassé (10 min). Voir " + logFile);
            }
            int rc = p.exitValue();
            if (rc != 0) {
                String head = fr.nylerp.launcher.util.LectureTexte.lireOuDefaut(logFile, "(pas de journal)")
                        .lines().limit(40).reduce("", (a, b) -> a + "\n" + b);
                throw new IOException("Installeur NeoForge : code " + rc + ". Extrait :\n" + head);
            }
            LOG.info("Installeur NeoForge terminé (code 0). Journal : {}", logFile);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new IOException("Installeur NeoForge interrompu", ie);
        }
    }

    /** Télécharge une lib à partir de son entrée {@code libraries[*]} si elle manque dans {@code libraries/}. */
    private static void telechargerLibSiAbsente(JsonObject lib, Path librariesDir) throws IOException {
        Path dest = cheminLib(lib, librariesDir);
        if (dest == null || Files.exists(dest)) return;

        String url = null;
        JsonObject downloads = lib.has("downloads") ? lib.getAsJsonObject("downloads") : null;
        if (downloads != null && downloads.has("artifact")) {
            JsonObject artifact = downloads.getAsJsonObject("artifact");
            if (artifact.has("url")) url = artifact.get("url").getAsString();
        }
        if ((url == null || url.isBlank()) && lib.has("url")) {
            // Format ancien : seulement une base Maven + nom Maven ; on compose l'URL.
            String base = lib.get("url").getAsString();
            if (!base.endsWith("/")) base += "/";
            url = base + relativeMavenPath(lib.get("name").getAsString());
        }
        if (url == null || url.isBlank()) {
            // Certaines libs (jar généré localement par l'installeur) n'ont pas d'URL ; dans ce cas,
            // on s'attend à ce que l'installeur l'ait déjà posée sur disque. Si elle manque, c'est
            // une erreur d'install, mais on ne la provoque pas ici pour laisser au lanceur l'occasion
            // de le signaler plus clairement au moment du démarrage.
            LOG.warn("NeoForge : lib sans URL, supposée posée par l'installeur : {}", dest);
            return;
        }
        Files.createDirectories(dest.getParent());
        Downloader.toFile(url, dest, null);
    }

    /** Résout le chemin disque d'une lib (soit par {@code downloads.artifact.path}, soit par {@code name}). */
    private static Path cheminLib(JsonObject lib, Path librariesDir) {
        if (lib.has("downloads")) {
            JsonObject downloads = lib.getAsJsonObject("downloads");
            if (downloads.has("artifact")) {
                JsonObject artifact = downloads.getAsJsonObject("artifact");
                if (artifact.has("path")) {
                    return librariesDir.resolve(artifact.get("path").getAsString());
                }
            }
        }
        if (lib.has("name")) {
            return librariesDir.resolve(relativeMavenPath(lib.get("name").getAsString()));
        }
        return null;
    }

    /** {@code "group:artifact:version[:classifier]"} → {@code "group/artifact/version/artifact-version[-classifier].jar"}. */
    static String relativeMavenPath(String coord) {
        String[] parts = coord.split(":");
        String group = parts[0].replace('.', '/');
        String artifact = parts[1];
        String version = parts[2];
        String classifier = parts.length > 3 ? "-" + parts[3] : "";
        String file = artifact + "-" + version + classifier + ".jar";
        return group + "/" + artifact + "/" + version + "/" + file;
    }

    /** Remplace les placeholders connus de NeoForge dans un argument. */
    static String substituer(String s, Path mcRoot, Path librariesDir, String versionName) {
        if (s == null) return null;
        return s
                .replace("${library_directory}", librariesDir.toString())
                .replace("${classpath_separator}", System.getProperty("path.separator"))
                .replace("${version_name}", versionName)
                .replace("${natives_directory}", mcRoot.resolve("natives").toString());
    }

    private NeoForgeInstaller() {}
}
