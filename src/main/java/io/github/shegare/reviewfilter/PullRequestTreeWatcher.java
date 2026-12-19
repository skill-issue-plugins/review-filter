package io.github.shegare.reviewfilter;

import com.intellij.ide.DataManager;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vcs.changes.ui.AsyncChangesTree;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowManager;
import org.jetbrains.plugins.github.pullrequest.ui.details.model.GHPRChangeListViewModel;
import org.jetbrains.plugins.github.pullrequest.ui.details.model.GHPRCumulativeChangeListViewModel;

import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Container;
import java.awt.Toolkit;
import java.awt.event.AWTEventListener;
import java.awt.event.HierarchyEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

@Service(Service.Level.PROJECT)
public final class PullRequestTreeWatcher implements Disposable {
    private final Project project;
    private final AWTEventListener listener = this::treeVisibilityChanged;
    private final Set<ViewedFileFilter> filters = Collections.newSetFromMap(new WeakHashMap<>());
    private volatile boolean disposed;

    public PullRequestTreeWatcher(Project project) {
        this.project = project;
    }

    void install() {
        Toolkit.getDefaultToolkit().addAWTEventListener(listener, AWTEvent.HIERARCHY_EVENT_MASK);
        ToolWindow window = ToolWindowManager.getInstance(project).getToolWindow("Pull Requests");
        if (window != null && window.isVisible()) {
            inspect(window.getComponent());
        }
    }

    private void treeVisibilityChanged(AWTEvent event) {
        if (event instanceof HierarchyEvent hierarchy
                && (hierarchy.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0
                && hierarchy.getComponent() instanceof AsyncChangesTree tree
                && tree.isShowing() && tree.getProject() == project) {
            SwingUtilities.invokeLater(() -> attach(tree));
        }
    }

    private void inspect(Component component) {
        if (component instanceof AsyncChangesTree tree) {
            attach(tree);
        } else if (component instanceof Container container && component.isShowing()) {
            for (Component child : container.getComponents()) {
                inspect(child);
            }
        }
    }

    private void attach(AsyncChangesTree tree) {
        if (disposed || !tree.isShowing() || tree.getClientProperty(ViewedFileFilter.class) != null) {
            return;
        }

        JScrollPane pane = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, tree);
        if (pane == null || pane.getViewport().getView() != tree || pane.getColumnHeader() != null) {
            return;
        }

        // The GitHub details panel provides its own view model on this scroll pane.
        var context = DataManager.getInstance().getDataContext(tree);
        if (GHPRChangeListViewModel.Companion.getDATA_KEY().getData(context)
                instanceof GHPRCumulativeChangeListViewModel viewModel) {
            filters.add(new ViewedFileFilter(tree, pane, viewModel.getDetailsByChange()));
        }
    }

    @Override
    public void dispose() {
        disposed = true;
        Toolkit.getDefaultToolkit().removeAWTEventListener(listener);
        Runnable removeFilters = () -> {
            for (ViewedFileFilter filter : new ArrayList<>(filters)) {
                filter.dispose();
            }
            filters.clear();
        };
        if (SwingUtilities.isEventDispatchThread()) {
            removeFilters.run();
        } else {
            SwingUtilities.invokeLater(removeFilters);
        }
    }
}
