package io.github.shegare.reviewfilter;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.startup.ProjectActivity;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import org.jetbrains.annotations.NotNull;

import javax.swing.SwingUtilities;

public final class FilterStartup implements ProjectActivity {
    @Override
    public Object execute(@NotNull Project project, @NotNull Continuation<? super Unit> continuation) {
        if (ApplicationManager.getApplication().isHeadlessEnvironment()) {
            return Unit.INSTANCE;
        }
        SwingUtilities.invokeLater(() -> {
            if (!project.isDisposed()) {
                project.getService(PullRequestTreeWatcher.class).install();
            }
        });
        return Unit.INSTANCE;
    }
}
