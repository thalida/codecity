package io.codecity.core.scan;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** A folder. */
public record DirNode(
    String name, String path, List<TreeNode> children, int descendantsCount, int childrenCount)
    implements TreeNode {

  /** Whether any file is below it. Not recursive, because repos can nest very deeply. */
  public boolean hasFiles() {
    Deque<DirNode> pending = new ArrayDeque<>(List.of(this));
    while (!pending.isEmpty())
      for (TreeNode child : pending.pop().children)
        switch (child) {
          case FileNode f -> {
            return true;
          }
          case DirNode d -> pending.push(d);
        }
    return false;
  }
}
