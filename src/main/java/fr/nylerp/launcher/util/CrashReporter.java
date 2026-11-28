package fr.nylerp.launcher.util;

import fr.nylerp.launcher.config.AppPaths;
import fr.nylerp.launcher.config.Constants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Capture les exceptions non rattrapées du launcher et les écrit dans le dossier des journaux
 * ({@code crash-<horodatage>.log}). Rien n'est envoyé nulle part : le joueur peut ouvrir le dossier
 * depuis Paramètres → Dépannage et transmettre le fichier au staff s'il le souhaite.
 */
public final class CrashReporter {
    private static final Logger LOG = LoggerFactory.getLogger(CrashReporter.class);

    private static volatile Path crashDir;

    /** Install the global handler. Call once at app startup. */
    public static void install() {
        try {
            crashDir = AppPaths.logsDir();
            Thread.setDefaultUncaughtExceptionHandler(CrashReporter::writeCrash);
        } catch (Exception ex) {
            LOG.warn("[CrashReporter] install failed: {}", ex.toString());
        }
    }

    private static void writeCrash(Thread t, Throwable e) {
        try {
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            Path file = crashDir.resolve("crash-" + stamp + "-" + UUID.randomUUID() + ".log");
            StringBuilder sb = new StringBuilder();
            sb.append("# ").append(Constants.APP_NAME).append(" crash report\n");
            sb.append("ts=").append(LocalDateTime.now()).append('\n');
            sb.append("version=").append(Constants.APP_VERSION).append('\n');
            sb.append("os=").append(System.getProperty("os.name"))
              .append(' ').append(System.getProperty("os.version"))
              .append(' ').append(System.getProperty("os.arch")).append('\n');
            sb.append("java=").append(System.getProperty("java.version")).append('\n');
            sb.append("thread=").append(t.getName()).append('\n');
            sb.append("---\n");
            try (StringWriter sw = new StringWriter(); PrintWriter pw = new PrintWriter(sw)) {
                e.printStackTrace(pw);
                sb.append(sw);
            }
            Files.writeString(file, scrub(sb.toString()), StandardOpenOption.CREATE_NEW);
            LOG.error("[CrashReporter] wrote {}", file);
        } catch (Throwable t2) {
            System.err.println("[CrashReporter] meta-failure: " + t2);
            e.printStackTrace();
        }
    }

    /** Retire jetons, UUID et adresses IP d'un texte de journal. */
    public static String scrub(String s) {
        if (s == null) return "";
        return s
            .replaceAll("(?i)access[_-]?token\\s*[=:]\\s*\\S+", "access_token=<redacted>")
            .replaceAll("(?i)refresh[_-]?token\\s*[=:]\\s*\\S+", "refresh_token=<redacted>")
            .replaceAll("(?i)bearer\\s+[A-Za-z0-9._\\-]+", "Bearer <redacted>")
            .replaceAll("[A-Fa-f0-9]{8}-[A-Fa-f0-9]{4}-[A-Fa-f0-9]{4}-[A-Fa-f0-9]{4}-[A-Fa-f0-9]{12}",
                "<uuid-redacted>")
            .replaceAll("\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b", "<ip-redacted>");
    }

    /** Au démarrage : signale dans le journal les plantages d'une session précédente. */
    public static void promptIfPending() {
        if (crashDir == null) return;
        try (Stream<Path> stream = Files.list(crashDir)) {
            long n = stream.filter(p -> p.getFileName().toString().startsWith("crash-")).count();
            if (n > 0) LOG.warn("{} rapport(s) de plantage dans {}", n, crashDir);
        } catch (Exception ignored) { }
    }

    private CrashReporter() {}
}
