package fr.nylerp.launcher.util;

import ch.qos.logback.core.PropertyDefinerBase;

/** Dossier des journaux pour logback : le même que {@code AppPaths.logsDir()}. */
public class LogDirPropertyDefiner extends PropertyDefinerBase {

    @Override
    public String getPropertyValue() {
        return fr.nylerp.launcher.config.AppPaths.logsDir().toAbsolutePath().toString();
    }
}
