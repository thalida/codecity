package io.codecity.core.client;

import java.util.function.Consumer;

/** Something that can scan a repo; in the game, {@link CodeCityClient#fetch}. */
@FunctionalInterface
public interface ScanSource {
  CodeCityClient.Scan fetch(RepoAddress repo, Consumer<ScanProgress> onProgress)
      throws LoadException, InterruptedException;
}
