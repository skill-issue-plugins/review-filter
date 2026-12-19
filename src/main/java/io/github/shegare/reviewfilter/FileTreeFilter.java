package io.github.shegare.reviewfilter;

import com.intellij.collaboration.util.RefComparisonChange;
import com.intellij.openapi.vcs.changes.ui.ChangesBrowserNode;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

// Keep the original nodes so the native renderer, checkbox and diff actions still recognize them.
final class FileTreeFilter {
    private record RemovedNode(ChangesBrowserNode<?> parent, ChangesBrowserNode<?> node, int index) {}

    private final List<RemovedNode> removed = new ArrayList<>();

    boolean hide(ChangesBrowserNode<?> root, Predicate<RefComparisonChange> matches) {
        removeHiddenChildren(root, matches);
        return !removed.isEmpty();
    }

    private void removeHiddenChildren(ChangesBrowserNode<?> parent, Predicate<RefComparisonChange> matches) {
        for (int index = parent.getChildCount() - 1; index >= 0; index--) {
            ChangesBrowserNode<?> child = (ChangesBrowserNode<?>) parent.getChildAt(index);
            Object value = child.getUserObject();
            boolean visible;
            if (value instanceof RefComparisonChange change) {
                visible = matches.test(change);
            } else {
                removeHiddenChildren(child, matches);
                visible = child.getChildCount() != 0;
            }
            if (!visible) {
                removed.add(new RemovedNode(parent, child, index));
                parent.remove(index);
            }
        }
    }

    boolean restore() {
        for (RemovedNode entry : removed.reversed()) {
            entry.parent().insert(entry.node(), entry.index());
        }
        boolean changed = !removed.isEmpty();
        removed.clear();
        return changed;
    }
}
