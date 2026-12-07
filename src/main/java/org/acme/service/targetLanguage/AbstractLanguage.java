package org.acme.service.targetLanguage;

import java.util.Map;
import java.util.Set;

public abstract class AbstractLanguage implements TargetLanguage  {

    protected abstract Map<String, String> operatorReplacements();
    protected abstract Set<String> reservedKeywords();
    protected abstract boolean useCamelCase();

    protected String sanitizeIdentifier(String rawName) {
        String clean = rawName.trim().replace("-", "_").toLowerCase();
        if (useCamelCase()) {
            String[] parts = clean.split("_");
            StringBuilder camel = new StringBuilder(parts[0]);
            for (int i = 1; i < parts.length; i++) {
                if (!parts[i].isEmpty()) {
                    camel.append(Character.toUpperCase(parts[i].charAt(0)))
                            .append(parts[i].substring(1));
                }
            }
            clean = camel.toString();
        }
        return reservedKeywords().contains(clean) ? clean + "Var" : clean;
    }

    protected String normalizeExpression(String expr) {
        if (expr == null) return "";
        String[] parts = expr.split("(?=\")|(?<=\")");
        StringBuilder result = new StringBuilder();
        boolean insideString = false;

        for (String part : parts) {
            if (part.equals("\"")) {
                insideString = !insideString;
                result.append(part);
            } else if (insideString) {
                result.append(part);
            } else {
                String norm = part.replace("<>", "!=");
                for (var entry : operatorReplacements().entrySet()) {
                    norm = norm.replaceAll("(?i)\\b" + entry.getKey() + "\\b", entry.getValue());
                }
                norm = norm.replaceAll("([a-zA-Z0-9]+)-([a-zA-Z0-9]+)", "$1_$2");
                result.append(norm);
            }
        }
        return result.toString().trim();
    }
}
