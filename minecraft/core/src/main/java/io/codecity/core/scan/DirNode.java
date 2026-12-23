package io.codecity.core.scan;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** A folder. */
public record DirNode(
    String name, String path, List<TreeNode> children, int descendantsCount, int childrenCount)
    implements TreeNode {

  /** What decides the street's width: everything inside, or direct children if unknown. */
  public int widthCount() {
    return descendantsCount != 0 ? descendantsCount : childrenCount;
  }

  /** Every file below this folder. Not recursive, because repos can nest very deeply. */
  public int fileCount() {
    int files = 0;
    Deque<DirNode> pending = new ArrayDeque<>();
    pending.push(this);
    while (!pending.isEmpty()) {
      for (TreeNode child : pending.pop().children) {
        switch (child) {
          case FileNode f -> files++;
          case DirNode d -> pending.push(d);
        }
      }
    }
    return files;
  }
}
