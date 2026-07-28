package net.multyfora.modpackpresets.preset;

import java.util.Set;

public class ModFileMatcher {

    public static boolean isModJarFile(String filename) {
        return filename.endsWith(".jar") || filename.endsWith(".jar.disabled");
    }

    public static String getNormalizedBase(String filename) {
        String lowered = filename.toLowerCase();
        String base = lowered.replace(".disabled", "");
        return base.replace('_', '-');
    }

    public static boolean matchesModId(String normalizedBase, String normalizedSearchId, Set<String> normalizedKnownModIds) {
        boolean matches = normalizedBase.equals(normalizedSearchId + ".jar")
                || normalizedBase.startsWith(normalizedSearchId + "-")
                || normalizedBase.startsWith(normalizedSearchId + "_");
        if (!matches) return false;

        if (normalizedKnownModIds != null) {
            for (String knownId : normalizedKnownModIds) {
                if (knownId.length() > normalizedSearchId.length()
                        && knownId.startsWith(normalizedSearchId)
                        && (normalizedBase.equals(knownId + ".jar")
                            || normalizedBase.startsWith(knownId + "-")
                            || normalizedBase.startsWith(knownId + "_"))) {
                    return false;
                }
            }
        }
        return true;
    }
}
