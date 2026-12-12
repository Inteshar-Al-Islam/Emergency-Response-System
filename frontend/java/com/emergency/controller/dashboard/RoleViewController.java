package com.emergency.controller.dashboard;

import com.emergency.config.AppContext;
import com.emergency.controller.common.MainShellController;
import com.emergency.ui.IconFactory.IconKind;
import java.util.List;

/**
 * Contract for role workspace controllers embedded inside the MainShell.
 */
public interface RoleViewController {

    record NavSection(String key, String label, IconKind icon) {
        public NavSection(String key, String label) {
            this(key, label, IconKind.DASHBOARD);
        }
    }

    void initWorkspace(AppContext context, MainShellController shell);

    List<NavSection> getNavigationSections();

    void showSection(String sectionKey);

    void refreshData();
}
