package io.codecity.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;
import org.junit.jupiter.params.provider.ValueSource;

class RepoAddressTest {
  @SuppressWarnings("unused") // read by @FieldSource
  static final List<String> TOO_LONG = List.of("https://a.com/" + "a".repeat(499));

  private static RepoAddress parse(String typed) throws LoadException {
    return RepoAddress.parse(typed, null);
  }

  @Test
  void shorthandIsGitHub() throws Exception {
    RepoAddress a = parse("  thalida/codecity ");
    assertEquals("https://github.com/thalida/codecity", a.url());
    assertEquals("thalida/codecity", a.displayName());
    assertNull(a.branch());
  }

  @Test
  void sshFormBecomesHttps() throws Exception {
    assertEquals(
        "https://gitlab.com/group/sub/repo", parse("git@gitlab.com:group/sub/repo.git").url());
  }

  @Test
  void schemeCanBeLeftOut() throws Exception {
    assertEquals("https://github.com/thalida/codecity", parse("github.com/thalida/codecity").url());
  }

  @Test
  void sameRepoHasOneKey() throws Exception {
    String key = parse("thalida/codecity").key();
    assertEquals(key, parse("https://GitHub.com/Thalida/CodeCity.git/").key());
    assertEquals(key, parse("git@github.com:thalida/codecity.git").key());
    assertEquals(key, parse("https://www.github.com/thalida/codecity").key());
  }

  @Test
  void otherHostsKeepPathCase() throws Exception {
    assertNotEquals(
        parse("https://gitlab.com/A/b").key(), parse("https://gitlab.com/a/b").key());
    assertEquals(parse("https://GITLAB.com/a/b").key(), parse("https://gitlab.com/a/b").key());
  }

  @Test
  void branchIsPartOfTheKey() throws Exception {
    String none = RepoAddress.parse("a/b", null).key();
    assertEquals(none, RepoAddress.parse("a/b", " ").key());
    assertNotEquals(none, RepoAddress.parse("a/b", "main").key());
    assertNotEquals(
        RepoAddress.parse("a/b", "Main").key(), RepoAddress.parse("a/b", "main").key());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "", "   ", "codecity", "http://github.com/a/b", "ssh://git@github.com/a/b", "file:///etc",
        "/Users/x", "~/x", "./x/y", "../x", "a/..", "C:\\x", "C:/x/y",
        "https://user:pass@host.com/a/b", "https://token@host.com/a/b", "https://host.com",
        "https://host.com/", "https://host.com/a b", "https://host.com/a/b?x=1",
        "https://host.com/a/b#x", "https://host.com/a/%2e%2e/b", "https://host.com/a//b",
        "https:///a/b", "https://host.com:99999/a/b", "https://github.com/a/b/tree/main",
        "-a/b", "git@-host:a/b", "a/b\nc", "https://host.com/a/b\u0000"
      })
  @FieldSource("TOO_LONG")
  void refuses(String typed) {
    LoadException e = assertThrows(LoadException.class, () -> parse(typed));
    assertEquals(LoadException.Reason.BAD_ADDRESS, e.reason());
    assertFalse(e.getMessage().contains("pass") || e.getMessage().contains("token"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"a b", "-x", "a\u0000b", "a..b", "a§b"})
  void refusesBranches(String branch) {
    LoadException e =
        assertThrows(LoadException.class, () -> RepoAddress.parse("a/b", branch));
    assertEquals(LoadException.Reason.BAD_ADDRESS, e.reason());
  }
}
