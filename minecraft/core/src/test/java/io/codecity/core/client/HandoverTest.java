package io.codecity.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class HandoverTest {
  @Test
  void asksOnceForARepoThatWasJustScanned() throws Exception {
    AtomicInteger asked = new AtomicInteger();
    ScanSource server =
        (repo, onProgress) -> {
          asked.incrementAndGet();
          return new CodeCityClient.Scan(null, new byte[0]);
        };
    Handover handover = new Handover();
    RepoAddress repo = RepoAddress.parse("a/b", null);
    var first = handover.giving(server).fetch(repo, p -> {});
    assertSame(first, handover.taking(server).fetch(repo, p -> {}));
    assertEquals(1, asked.get());
    handover.taking(server).fetch(repo, p -> {});
    assertEquals(2, asked.get(), "It was old by then");
    handover.giving(server).fetch(repo, p -> {});
    handover.taking(server).fetch(RepoAddress.parse("a/c", null), p -> {});
    assertEquals(4, asked.get(), "Another repo's");
  }
}
