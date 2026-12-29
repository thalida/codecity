package io.codecity.core.client;

import io.codecity.core.client.CodeCityClient.Scan;
import java.util.concurrent.atomic.AtomicReference;

/** Passes a scan on from whoever asked for it to whoever needs it next, so it isn't made twice. */
public final class Handover {
  private record Kept(String key, Scan scan) {}

  private final AtomicReference<Kept> kept = new AtomicReference<>();

  /** Keeps the last scan it gets. */
  public ScanSource giving(ScanSource from) {
    return (repo, onProgress) -> {
      Scan scan = from.fetch(repo, onProgress);
      kept.set(new Kept(repo.key(), scan));
      return scan;
    };
  }

  /** Takes the kept scan if it is of that repo, once, and otherwise asks for a new one. */
  public ScanSource taking(ScanSource from) {
    return (repo, onProgress) -> {
      Kept last = kept.getAndSet(null);
      boolean same = last != null && last.key.equals(repo.key());
      return same ? last.scan : from.fetch(repo, onProgress);
    };
  }

  public void clear() {
    kept.set(null);
  }
}
