package dev.lxlfpeng.hijson;

import com.github.difflib.algorithm.Change;
import com.github.difflib.algorithm.myers.MyersDiffWithLinearSpace;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.function.BiPredicate;

/** Align JSON array elements and pair the rendered lines of both trees. */
final class DiffRows {
    private DiffRows() {}

    record Line(int number, String text, int firstChange) {
        static final Line GAP = new Line(0, "", -1);
    }
    record Row(Line left, Line right) {
        boolean changed() {
            return left == Line.GAP || right == Line.GAP || left.firstChange >= 0;
        }
    }
    record Edit(int startA, int endA, int startB, int endB) {}
    private static void checkCancelled() {
        if (Thread.currentThread().isInterrupted()) throw new CancellationException();
    }

    static <T> List<Edit> edits(List<T> a, List<T> b, BiPredicate<T, T> equal) {
        BiPredicate<T, T> same = (x, y) -> {
            checkCancelled();
            return equal.test(x, y);
        };
        // Avoid searching the edit graph for large insertions and deletions.
        int prefix = 0, endA = a.size(), endB = b.size();
        while (prefix < Math.min(endA, endB) && same.test(a.get(prefix), b.get(prefix))) prefix++;
        while (endA > prefix && endB > prefix && same.test(a.get(endA - 1), b.get(endB - 1))) {
            endA--;
            endB--;
        }
        if (prefix == endA && prefix == endB) return List.of();
        if (prefix == endA || prefix == endB) return List.of(new Edit(prefix, endA, prefix, endB));
        var myers = new MyersDiffWithLinearSpace<>(same);
        List<Edit> edits = new ArrayList<>();
        // Linear-space Myers emits adjacent insertions and deletions separately.
        for (Change change : myers.computeDiff(a.subList(prefix, endA), b.subList(prefix, endB), null)) {
            int i = prefix + change.startOriginal, j = prefix + change.startRevised;
            if (!edits.isEmpty() && edits.getLast().endA == i && edits.getLast().endB == j) {
                Edit previous = edits.removeLast();
                i = previous.startA;
                j = previous.startB;
            }
            edits.add(new Edit(i, prefix + change.endOriginal, j, prefix + change.endRevised));
        }
        return edits;
    }
}
