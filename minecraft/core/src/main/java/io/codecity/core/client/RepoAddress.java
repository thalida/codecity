package io.codecity.core.client;

import io.codecity.core.client.LoadException.Reason;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A repo on the web, and optionally a branch. Never a local path, and never with a password. */
public record RepoAddress(String url, String branch) {
  private static final int MAX_LENGTH = 512;
  private static final String GITHUB = "github.com";
  private static final String HOST = "([A-Za-z0-9][A-Za-z0-9.-]*(?::[0-9]{1,5})?)";
  private static final String PATH = "((?:/[A-Za-z0-9~_.][A-Za-z0-9~_.+-]*)+)";
  private static final Pattern WEB = Pattern.compile("(?i:https://)" + HOST + PATH);
  private static final Pattern SSH = Pattern.compile("git@" + HOST + ":" + PATH.replace("(?:/", "(?:/?"));
  private static final Pattern BARE = Pattern.compile("([A-Za-z0-9][A-Za-z0-9-]*(?:\\.[A-Za-z0-9-]+)+)" + PATH);
  private static final Pattern SHORT = Pattern.compile("([A-Za-z0-9][A-Za-z0-9_-]*/[A-Za-z0-9_.][A-Za-z0-9_.-]*)");
  private static final Pattern BRANCH = Pattern.compile("[^\\s\\p{Cntrl}§~^:?*\\[\\\\-][^\\s\\p{Cntrl}§~^:?*\\[\\\\]*");

  public static RepoAddress parse(String typed, String branch) throws LoadException {
    String text = typed == null ? "" : typed.strip();
    while (text.endsWith("/")) text = text.substring(0, text.length() - 1);
    if (text.isEmpty() || text.length() > MAX_LENGTH) throw badAddress();

    String host;
    String path;
    Matcher m;
    if ((m = WEB.matcher(text)).matches() || (m = SSH.matcher(text)).matches()) {
      host = m.group(1);
      path = m.group(2);
    } else if ((m = SHORT.matcher(text)).matches()) {
      host = GITHUB;
      path = m.group(1);
    } else if ((m = BARE.matcher(text)).matches()) {
      host = m.group(1);
      path = m.group(2);
    } else {
      throw badAddress();
    }

    host = host.toLowerCase(Locale.ROOT);
    if (host.equals("www." + GITHUB)) host = GITHUB;
    int colon = host.indexOf(':');
    if (colon >= 0 && Integer.parseInt(host.substring(colon + 1)) > 65_535) throw badAddress();

    if (path.startsWith("/")) path = path.substring(1);
    if (path.endsWith(".git")) path = path.substring(0, path.length() - 4);
    String[] parts = path.split("/", -1);
    for (String part : parts) {
      if (part.isEmpty() || part.equals(".") || part.equals("..")) throw badAddress();
    }
    if (host.equals(GITHUB) && parts.length != 2) throw badAddress();
    return new RepoAddress("https://" + host + "/" + path, branch(branch));
  }

  private static String branch(String typed) throws LoadException {
    if (typed == null || typed.isBlank()) return null;
    String branch = typed.strip();
    if (branch.length() > MAX_LENGTH
        || branch.contains("..")
        || !BRANCH.matcher(branch).matches()) {
      throw new LoadException(Reason.BAD_ADDRESS, "That doesn't look like a branch name");
    }
    return branch;
  }

  // Never repeats what was typed, which could hold a password.
  private static LoadException badAddress() {
    return new LoadException(
        Reason.BAD_ADDRESS,
        "That doesn't look like a repo. Try thalida/codecity or https://gitlab.com/group/repo");
  }

  /** The same for every way of writing one repo and branch. */
  public String key() {
    String repo = url.startsWith("https://" + GITHUB + "/") ? url.toLowerCase(Locale.ROOT) : url;
    return branch == null ? repo : repo + "#" + branch;
  }

  /** The path without the host, like {@code thalida/codecity}. */
  public String displayName() {
    return url.substring(url.indexOf('/', "https://".length()) + 1);
  }
}
