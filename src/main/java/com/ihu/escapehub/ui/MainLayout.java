package com.ihu.escapehub.ui;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.spring.security.AuthenticationContext;
import com.vaadin.flow.theme.lumo.LumoUtility;
import jakarta.annotation.security.PermitAll;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;

@PermitAll
public class MainLayout extends AppLayout {

    public MainLayout(AuthenticationContext authenticationContext,
                      ObjectProvider<BuildProperties> buildProperties,
                      @Value("${info.git.commit:unknown}") String commit) {
        H1 title = new H1("EscapeHub");
        title.addClassNames(LumoUtility.FontSize.LARGE, LumoUtility.Margin.NONE);

        Button logout = new Button("Αποσύνδεση", e -> authenticationContext.logout());

        addToNavbar(new DrawerToggle(), title, logout);

        SideNav nav = new SideNav();
        nav.addItem(new SideNavItem("Κατάλογος", "", VaadinIcon.BOOK.create()));
        nav.addItem(new SideNavItem("Ομάδες", "teams", VaadinIcon.GROUP.create()));
        nav.addItem(new SideNavItem("Αναζήτηση", "search", VaadinIcon.SEARCH.create()));
        nav.addItem(new SideNavItem("Ημερολόγιο", "evidence", VaadinIcon.CALENDAR.create()));

        BuildProperties props = buildProperties.getIfAvailable();
        String version = props != null ? props.getVersion() : "dev";

        Span versionLabel = new Span(versionText(version, commit));
        versionLabel.getStyle()
                .set("font-size", "var(--lumo-font-size-xs)")
                .set("color", "var(--lumo-secondary-text-color)")
                .set("padding", "var(--lumo-space-s) var(--lumo-space-m)");

        addToDrawer(nav, versionLabel);
    }

    static String versionText(String version, String commit) {
        String safeCommit = commit == null || commit.isBlank() ? "unknown" : commit;
        String shortCommit = safeCommit.length() <= 7 ? safeCommit : safeCommit.substring(0, 7);
        return "v" + version + " · " + shortCommit;
    }
}
