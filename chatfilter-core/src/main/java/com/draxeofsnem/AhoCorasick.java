package com.draxeofsnem;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;

/**
 * Aho-Corasick multi-pattern matcher using dynamically allocated trie nodes.
 *
 * <p>Patterns and input are supplied as Unicode code-point arrays. The class
 * does not perform case folding or text normalisation; callers should apply
 * the same normalisation to patterns and input before invoking it.</p>
 *
 * <p>After construction the automaton is read-only, so concurrent searches are
 * safe as long as callers do not modify the supplied arrays while searching.</p>
 */
public final class AhoCorasick {
    private final List<Node> nodes = new ArrayList<>();
    private final int[] patternLengths;

    public AhoCorasick(List<int[]> patterns) {
        Objects.requireNonNull(patterns, "patterns must not be null");
        nodes.add(new Node()); // Root node always has index zero.
        patternLengths = new int[patterns.size()];

        for (int patternIndex = 0; patternIndex < patterns.size(); patternIndex++) {
            int[] pattern = Objects.requireNonNull(
                    patterns.get(patternIndex), "pattern must not be null");
            if (pattern.length == 0) {
                throw new IllegalArgumentException("Patterns must not be empty");
            }
            patternLengths[patternIndex] = pattern.length;
            insert(pattern, patternIndex);
        }

        buildFailureLinks();
    }

    private void insert(int[] pattern, int patternIndex) {
        int nodeIndex = 0;
        for (int codePoint : pattern) {
            Node node = nodes.get(nodeIndex);
            Integer childIndex = node.children.get(codePoint);
            if (childIndex == null) {
                childIndex = nodes.size();
                node.children.put(codePoint, childIndex);
                nodes.add(new Node());
            }
            nodeIndex = childIndex;
        }
        nodes.get(nodeIndex).outputs.add(patternIndex);
    }

    private void buildFailureLinks() {
        Queue<Integer> queue = new ArrayDeque<>();

        for (int childIndex : nodes.get(0).children.values()) {
            nodes.get(childIndex).failure = 0;
            queue.add(childIndex);
        }

        while (!queue.isEmpty()) {
            int parentIndex = queue.remove();
            Node parent = nodes.get(parentIndex);

            for (Map.Entry<Integer, Integer> transition : parent.children.entrySet()) {
                int codePoint = transition.getKey();
                int childIndex = transition.getValue();
                queue.add(childIndex);

                int fallbackIndex = parent.failure;
                while (fallbackIndex != 0
                        && !nodes.get(fallbackIndex).children.containsKey(codePoint)) {
                    fallbackIndex = nodes.get(fallbackIndex).failure;
                }

                Integer fallbackChild = nodes.get(fallbackIndex).children.get(codePoint);
                if (fallbackChild != null && fallbackChild != childIndex) {
                    nodes.get(childIndex).failure = fallbackChild;
                } else {
                    nodes.get(childIndex).failure = 0;
                }

                nodes.get(childIndex).outputs.addAll(
                        nodes.get(nodes.get(childIndex).failure).outputs);
            }
        }
    }

    /**
     * Finds every occurrence, including overlapping matches.
     * Returned start/end positions are Unicode code-point indices; end is exclusive.
     */
    public List<Match> search(int[] textCodePoints) {
        Objects.requireNonNull(textCodePoints, "textCodePoints must not be null");
        List<Match> matches = new ArrayList<>();
        int nodeIndex = 0;

        for (int textIndex = 0; textIndex < textCodePoints.length; textIndex++) {
            int codePoint = textCodePoints[textIndex];

            while (nodeIndex != 0
                    && !nodes.get(nodeIndex).children.containsKey(codePoint)) {
                nodeIndex = nodes.get(nodeIndex).failure;
            }

            Integer nextIndex = nodes.get(nodeIndex).children.get(codePoint);
            if (nextIndex != null) {
                nodeIndex = nextIndex;
            }

            for (int patternIndex : nodes.get(nodeIndex).outputs) {
                int endExclusive = textIndex + 1;
                int startInclusive = endExclusive - patternLengths[patternIndex];
                matches.add(new Match(patternIndex, startInclusive, endExclusive));
            }
        }

        return matches;
    }

    private static final class Node {
        private final Map<Integer, Integer> children = new HashMap<>();
        private final List<Integer> outputs = new ArrayList<>();
        private int failure;
    }

    public record Match(int patternIndex, int startIndexInclusive, int endIndexExclusive) {
    }
}
