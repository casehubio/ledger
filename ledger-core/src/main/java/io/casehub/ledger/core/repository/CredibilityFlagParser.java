package io.casehub.ledger.core.repository;

import io.casehub.ledger.api.model.CredibilityFlag;

import java.util.EnumMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Shared parser for comma-separated {@link CredibilityFlag} strings stored on attestations.
 * Skips unrecognised flag values (enum evolution) with a warning rather than failing.
 */
public final class CredibilityFlagParser {

    private static final Logger log = Logger.getLogger(CredibilityFlagParser.class.getName());

    private CredibilityFlagParser() {}

    /**
     * Parse a comma-separated credibility flags string and merge counts into the given map.
     *
     * @param flagString comma-separated flag names (may be null/empty)
     * @param counts     accumulator map to merge into
     */
    public static void parseAndCount(String flagString, Map<CredibilityFlag, Long> counts) {
        if (flagString == null || flagString.isEmpty()) return;
        for (String flag : flagString.split(",")) {
            String trimmed = flag.trim();
            if (trimmed.isEmpty()) continue;
            try {
                counts.merge(CredibilityFlag.valueOf(trimmed), 1L, Long::sum);
            } catch (IllegalArgumentException e) {
                log.log(Level.WARNING, "Skipping unrecognised credibility flag: {0}", trimmed);
            }
        }
    }

    /** Create a fresh counts map. */
    public static Map<CredibilityFlag, Long> newCountsMap() {
        return new EnumMap<>(CredibilityFlag.class);
    }
}
