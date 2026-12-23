package io.codecity.core.scan;

/** A file or folder of the scanned repo. */
public sealed interface TreeNode permits FileNode, DirNode {
  String name();

  String path();
}
