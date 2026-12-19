package io.github.shegare.reviewfilter;

import com.intellij.collaboration.ui.codereview.details.model.CodeReviewChangeDetails;
import com.intellij.collaboration.util.RefComparisonChange;
import com.intellij.icons.AllIcons;
import com.intellij.ide.util.treeView.TreeState;
import com.intellij.openapi.ui.popup.JBPopupFactory;
import com.intellij.openapi.ui.popup.ListPopup;
import com.intellij.openapi.ui.popup.PopupStep;
import com.intellij.openapi.ui.popup.util.BaseListPopupStep;
import com.intellij.openapi.vcs.changes.ui.AsyncChangesTree;
import com.intellij.openapi.vcs.changes.ui.ChangesBrowserNode;
import com.intellij.ui.awt.RelativePoint;
import com.intellij.ui.components.ActionLink;
import com.intellij.ui.components.JBLabel;
import com.intellij.util.ui.EmptyIcon;
import com.intellij.util.ui.JBUI;
import kotlin.Unit;
import kotlinx.coroutines.Job;
import kotlinx.coroutines.flow.FlowKt;
import kotlinx.coroutines.flow.StateFlow;

import javax.swing.Icon;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionListener;
import java.beans.PropertyChangeListener;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class ViewedFileFilter {
    private enum Mode {
        ALL("All"), UNVIEWED("Unviewed"), VIEWED("Viewed");

        private final String label;

        Mode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final AsyncChangesTree tree;
    private final JScrollPane pane;
    private final StateFlow<Map<RefComparisonChange, CodeReviewChangeDetails>> details;
    private final JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEADING, JBUI.scale(4), JBUI.scale(2)));
    private final ActionLink selector = new ActionLink(Mode.ALL.toString());
    private final PropertyChangeListener modelListener = event -> SwingUtilities.invokeLater(this::apply);
    private final ActionListener selectorListener = event -> showModes();
    private final Job detailsSubscription;
    private final String originalEmptyText;
    private Mode selectedMode = Mode.ALL;
    private ListPopup modePopup;
    private DefaultTreeModel model;
    private FileTreeFilter treeFilter;
    private Set<RefComparisonChange> unviewed = Set.of();
    private Mode appliedMode;
    private boolean disposed;

    ViewedFileFilter(AsyncChangesTree tree, JScrollPane pane,
                     StateFlow<Map<RefComparisonChange, CodeReviewChangeDetails>> details) {
        this.tree = tree;
        this.pane = pane;
        this.details = details;
        originalEmptyText = tree.getEmptyText().getText();

        JBLabel label = new JBLabel("Show files:");
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        label.setLabelFor(selector);
        selector.setDropDownLinkIcon();
        selector.addActionListener(selectorListener);
        filterBar.setBorder(JBUI.Borders.emptyLeft(12));
        filterBar.add(label);
        filterBar.add(selector);
        pane.setColumnHeaderView(filterBar);
        tree.putClientProperty(ViewedFileFilter.class, this);
        tree.addPropertyChangeListener("model", modelListener);

        detailsSubscription = FlowKt.launchIn(FlowKt.onEach(details, (state, continuation) -> {
            SwingUtilities.invokeLater(this::apply);
            return Unit.INSTANCE;
        }), tree.getScope());
    }

    private void showModes() {
        if (disposed || (modePopup != null && !modePopup.isDisposed())) {
            return;
        }

        Icon checkmark = AllIcons.Actions.Checked;
        Icon emptyIcon = EmptyIcon.create(checkmark);
        var step = new BaseListPopupStep<Mode>(null, List.of(Mode.values())) {
            @Override
            public Icon getIconFor(Mode mode) {
                return mode == selectedMode ? checkmark : emptyIcon;
            }

            @Override
            public PopupStep<?> onChosen(Mode mode, boolean finalChoice) {
                return doFinalStep(() -> selectMode(mode));
            }
        };
        step.setDefaultOptionIndex(selectedMode.ordinal());
        modePopup = JBPopupFactory.getInstance().createListPopup(step);
        modePopup.show(RelativePoint.getSouthWestOf(selector));
    }

    private void selectMode(Mode mode) {
        if (disposed || selectedMode == mode) {
            return;
        }
        selectedMode = mode;
        selector.setText(mode.toString());
        apply();
        tree.expandAll();
    }

    private void apply() {
        if (disposed || !(tree.getModel() instanceof DefaultTreeModel currentModel)
                || !(currentModel.getRoot() instanceof ChangesBrowserNode<?> root)) {
            return;
        }
        if (currentModel != model) {
            model = currentModel;
            treeFilter = new FileTreeFilter();
            appliedMode = null;
        }

        Map<RefComparisonChange, CodeReviewChangeDetails> currentDetails = details.getValue();
        Mode mode = currentDetails == null ? Mode.ALL : selectedMode;
        Set<RefComparisonChange> currentUnviewed = new HashSet<>();
        if (currentDetails != null && mode != Mode.ALL) {
            currentDetails.forEach((change, detail) -> {
                if (!detail.isRead()) {
                    currentUnviewed.add(change);
                }
            });
        }
        if (mode == appliedMode && currentUnviewed.equals(unviewed)) {
            return;
        }
        appliedMode = mode;
        unviewed = currentUnviewed;
        tree.setEmptyText(switch (mode) {
            case ALL -> originalEmptyText;
            case VIEWED -> "No viewed files";
            case UNVIEWED -> "No unviewed files";
        });

        TreeState state = TreeState.createOn(tree);
        boolean restored = treeFilter.restore();
        boolean filtered = mode != Mode.ALL
                && treeFilter.hide(root, change -> unviewed.contains(change) == (mode == Mode.UNVIEWED));
        if (restored || filtered) {
            model.reload();
            state.applyTo(tree);
            if (tree.getRowCount() == 0 && root.getChildCount() != 0) {
                tree.expandPath(new TreePath(root));
                tree.expandDefaults();
            }
        }
    }

    void dispose() {
        selector.removeActionListener(selectorListener);
        if (modePopup != null && !modePopup.isDisposed()) {
            modePopup.cancel();
        }
        modePopup = null;
        selectedMode = Mode.ALL;
        apply();
        disposed = true;
        detailsSubscription.cancel(null);
        tree.removePropertyChangeListener("model", modelListener);
        tree.putClientProperty(ViewedFileFilter.class, null);
        if (pane.getColumnHeader() != null && pane.getColumnHeader().getView() == filterBar) {
            pane.setColumnHeader(null);
        }
    }
}
