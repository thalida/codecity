package io.codecity.core.layout;

import java.util.Arrays;
import java.util.Comparator;
import java.util.function.Consumer;

/** Everything placed so far, as an R-tree, because packing makes millions of queries. */
final class Occupancy {
  /** Edges closer than this are only touching; it absorbs rounding noise. */
  static final double EPS = 1e-9;

  private static final int MAX = 9;
  private static final int MIN = 4;

  enum Kind {
    BUILDING,
    STREET
  }

  /**
   * A parentBody keeps children off a street without counting as their neighbour. A sideStreet
   * entry is a side street or anything along it.
   */
  record Entry(
      double minX,
      double minY,
      double maxX,
      double maxY,
      Kind kind,
      boolean parentBody,
      boolean sideStreet) {}

  private Node root = new Node(true);

  void insert(Entry e) {
    Node split = insert(root, new Node(e));
    if (split != null) {
      Node grown = new Node(false);
      grown.add(root);
      grown.add(split);
      root = grown;
    }
  }

  void query(double minX, double minY, double maxX, double maxY, Consumer<Entry> hit) {
    query(root, minX + EPS, minY + EPS, maxX - EPS, maxY - EPS, hit);
  }

  private static void query(
      Node node, double minX, double minY, double maxX, double maxY, Consumer<Entry> hit) {
    for (int i = 0; i < node.size; i++) {
      Node c = node.children[i];
      if (c.minX < maxX && c.maxX > minX && c.minY < maxY && c.maxY > minY) {
        if (c.entry != null) hit.accept(c.entry);
        else query(c, minX, minY, maxX, maxY, hit);
      }
    }
  }

  /** Adds the item below the node, returning a new sibling if the node had to split. */
  private static Node insert(Node node, Node item) {
    if (node.leaf) {
      node.add(item);
    } else {
      Node split = insert(node.closest(item), item);
      node.extend(item);
      if (split != null) node.add(split);
    }
    return node.size > MAX ? node.split() : null;
  }

  /** A branch of the tree, or one entry when {@code entry} is set. */
  private static final class Node {
    double minX = Double.POSITIVE_INFINITY;
    double minY = Double.POSITIVE_INFINITY;
    double maxX = Double.NEGATIVE_INFINITY;
    double maxY = Double.NEGATIVE_INFINITY;
    final Entry entry;
    final boolean leaf;
    Node[] children;
    int size;

    Node(boolean leaf) {
      this.leaf = leaf;
      entry = null;
      children = new Node[MAX + 1];
    }

    Node(Entry e) {
      leaf = false;
      entry = e;
      minX = e.minX;
      minY = e.minY;
      maxX = e.maxX;
      maxY = e.maxY;
    }

    void add(Node child) {
      children[size++] = child;
      extend(child);
    }

    void extend(Node o) {
      minX = Math.min(minX, o.minX);
      minY = Math.min(minY, o.minY);
      maxX = Math.max(maxX, o.maxX);
      maxY = Math.max(maxY, o.maxY);
    }

    double area() {
      return (maxX - minX) * (maxY - minY);
    }

    Node closest(Node item) {
      Node best = null;
      double bestGrowth = Double.POSITIVE_INFINITY;
      double bestArea = Double.POSITIVE_INFINITY;
      for (int i = 0; i < size; i++) {
        Node c = children[i];
        double area = c.area();
        double grown =
            (Math.max(c.maxX, item.maxX) - Math.min(c.minX, item.minX))
                * (Math.max(c.maxY, item.maxY) - Math.min(c.minY, item.minY));
        double growth = grown - area;
        if (best == null || growth < bestGrowth || (growth == bestGrowth && area < bestArea)) {
          best = c;
          bestGrowth = growth;
          bestArea = area;
        }
      }
      return best;
    }

    /** Keeps the tighter half of the children and returns the rest as a new node. */
    Node split() {
      Node[] byX = Arrays.copyOf(children, size);
      Node[] byY = Arrays.copyOf(children, size);
      Arrays.sort(byX, Comparator.comparingDouble(c -> c.minX));
      Arrays.sort(byY, Comparator.comparingDouble(c -> c.minY));
      Node[] best = null;
      int bestCut = 0;
      double bestCost = Double.POSITIVE_INFINITY;
      for (Node[] order : new Node[][] {byX, byY}) {
        for (int cut = MIN; cut <= size - MIN; cut++) {
          double cost = bounds(order, 0, cut).area() + bounds(order, cut, size).area();
          if (cost < bestCost || best == null) {
            best = order;
            bestCut = cut;
            bestCost = cost;
          }
        }
      }
      Node rest = bounds(best, bestCut, size);
      Node kept = bounds(best, 0, bestCut);
      children = kept.children;
      size = kept.size;
      minX = kept.minX;
      minY = kept.minY;
      maxX = kept.maxX;
      maxY = kept.maxY;
      return rest;
    }

    private Node bounds(Node[] order, int from, int to) {
      Node n = new Node(leaf);
      for (int i = from; i < to; i++) n.add(order[i]);
      return n;
    }
  }
}
