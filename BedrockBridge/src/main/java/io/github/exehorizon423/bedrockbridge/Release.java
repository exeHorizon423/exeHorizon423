package io.github.exehorizon423.bedrockbridge;

/** A downloadable build of a component, with the checksum we must verify. */
record Release(String version, String url, String hashAlgorithm, String hash) {
}
