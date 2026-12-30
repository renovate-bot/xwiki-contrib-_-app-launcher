/*
 * See the NOTICE file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */
package org.xwiki.contrib.applauncher.test.ui;

import java.io.File;
import java.util.List;

import org.apache.commons.httpclient.methods.GetMethod;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.xwiki.contrib.applauncher.test.po.AppLauncherAdministrationPage;
import org.xwiki.contrib.applauncher.test.po.AppLauncherBlock;
import org.xwiki.contrib.applauncher.test.po.AppLauncherMacroEditor;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.rest.model.jaxb.PropertyValue;
import org.xwiki.rest.model.jaxb.PropertyValues;
import org.xwiki.rest.resources.classes.ClassPropertyValuesResource;
import org.xwiki.test.docker.junit5.TestConfiguration;
import org.xwiki.test.docker.junit5.UITest;
import org.xwiki.test.ui.TestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Functional tests of the App Launcher extension. The scenarios share the catalog created by the first one.
 *
 * @version $Id$
 */
@UITest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AppLauncherIT
{
    private static final String USER = "AppLauncherUser";

    private static final String PASSWORD = "password";

    private static final String CATEGORY = "tools";

    private static final String MANDATORY = "example-wiki";

    private static final String OPTIONAL = "ci";

    private static final DocumentReference FAVORITES =
        new DocumentReference("xwiki", "AppLauncherTest", "Favorites");

    private static final DocumentReference SELECTION =
        new DocumentReference("xwiki", "AppLauncherTest", "Selection");

    private static final String READER = "AppLauncherReader";

    private static final DocumentReference EDITED = new DocumentReference("xwiki", "AppLauncherTest", "Edited");

    @Test
    @Order(1)
    void administratorCreatesTheCatalog(TestUtils setup, TestConfiguration configuration)
    {
        setup.loginAsSuperAdmin();
        setup.createPage(FAVORITES, "{{app-launcher/}}", "Favorites");
        setup.createPage(SELECTION, "{{app-launcher source=\"selection\" apps=\"ci,example-wiki\"/}}", "Selection");

        AppLauncherAdministrationPage form = AppLauncherAdministrationPage.gotoPage("&appLauncherForm=category");
        form.type("id", CATEGORY);
        form.type("label", "Tools");
        form.save();

        String logo =
            new File(configuration.getBrowser().getTestResourcesPath(), "logo.png").getAbsolutePath();
        createShortcut(MANDATORY, "Example wiki", "https://wiki.example.org", logo, true);
        createShortcut(OPTIONAL, "Continuous integration", "https://ci.example.org", logo, false);

        setup.gotoPage(SELECTION);
        AppLauncherBlock block = new AppLauncherBlock();
        block.waitForShortcutIds(OPTIONAL, MANDATORY);
        assertTrue(block.hasLogo(OPTIONAL));
        assertTrue(block.hasLogo(MANDATORY));
    }

    @Test
    @Order(2)
    void userPinsAndReordersFavorites(TestUtils setup)
    {
        setup.loginAsSuperAdmin();
        setup.createUser(USER, PASSWORD, null);
        setup.login(USER, PASSWORD);
        setup.gotoPage(FAVORITES);

        AppLauncherBlock block = new AppLauncherBlock();
        block.waitForShortcutIds(MANDATORY);
        assertTrue(block.canManage());
        assertFalse(block.isManageTileUnderlined());

        // The tile leads to the Applications page: add with the star, then reorder in "My applications".
        block.openManager();
        block.waitForMineIds(MANDATORY);
        setup.gotoPage(new DocumentReference("xwiki", "AppLauncher", "WebHome"));
        block = new AppLauncherBlock();
        block.toggleStar(OPTIONAL);
        setup.gotoPage(FAVORITES);
        new AppLauncherBlock().waitForShortcutIds(MANDATORY, OPTIONAL);

        new AppLauncherBlock().openManager();
        block = new AppLauncherBlock();
        block.waitForMineIds(MANDATORY, OPTIONAL);
        block.moveBefore(OPTIONAL);
        block.waitForMineIds(OPTIONAL, MANDATORY);
        block.waitForSavedOrder();

        setup.gotoPage(FAVORITES);
        new AppLauncherBlock().waitForShortcutIds(OPTIONAL, MANDATORY);
    }

    @Test
    @Order(3)
    void contributorInsertsSelectionInTheEditor(TestUtils setup)
    {
        setup.loginAsSuperAdmin();
        setup.createUser(READER, PASSWORD, null);
        setup.login(USER, PASSWORD);
        setup.createPage(EDITED, "", "Edited");

        setup.gotoPage(EDITED, "edit", "editor=wysiwyg");
        AppLauncherMacroEditor editor = new AppLauncherMacroEditor();
        editor.insertMacro();
        // The applications are only chosen with the selection source.
        assertFalse(editor.isShortcutPickerDisplayed());
        editor.selectSource("selection");
        editor.toggleShortcut(OPTIONAL);
        editor.toggleShortcut(MANDATORY);
        editor.submitMacro();
        editor.saveAndView();

        setup.login(READER, PASSWORD);
        setup.gotoPage(EDITED);
        new AppLauncherBlock().waitForShortcutIds(OPTIONAL, MANDATORY);
    }

    @Test
    @Order(4)
    void contributorChangesSelectionInTheEditorOnly(TestUtils setup)
    {
        setup.login(USER, PASSWORD);
        setup.gotoPage(EDITED);
        AppLauncherBlock block = new AppLauncherBlock();
        block.waitForShortcutIds(OPTIONAL, MANDATORY);
        assertFalse(block.canManage());

        setup.gotoPage(EDITED, "edit", "editor=wysiwyg");
        AppLauncherMacroEditor editor = new AppLauncherMacroEditor();
        editor.editMacro();
        editor.toggleShortcut(OPTIONAL);
        editor.submitMacro();
        editor.saveAndView();

        new AppLauncherBlock().waitForShortcutIds(MANDATORY);
    }

    @Test
    @Order(5)
    void archivedShortcutDisappearsAndComesBack(TestUtils setup)
    {
        setup.loginAsSuperAdmin();
        AppLauncherAdministrationPage.gotoPage("").archiveShortcut(OPTIONAL);

        setup.login(USER, PASSWORD);
        setup.gotoPage(FAVORITES);
        new AppLauncherBlock().waitForShortcutIds(MANDATORY);
        setup.gotoPage(SELECTION);
        new AppLauncherBlock().waitForShortcutIds(MANDATORY);

        setup.loginAsSuperAdmin();
        AppLauncherAdministrationPage form =
            AppLauncherAdministrationPage.gotoPage("&appLauncherForm=shortcut&appLauncherId=" + OPTIONAL);
        form.toggle("archived");
        form.save();

        setup.login(USER, PASSWORD);
        setup.gotoPage(FAVORITES);
        new AppLauncherBlock().waitForShortcutIds(OPTIONAL, MANDATORY);
        setup.gotoPage(SELECTION);
        AppLauncherBlock selection = new AppLauncherBlock();
        selection.waitForShortcutIds(OPTIONAL, MANDATORY);
        assertEquals(List.of(OPTIONAL, MANDATORY), selection.getShortcutIds());
    }

    @Test
    @Order(6)
    void recommendedApplicationsAreGroupedFirst(TestUtils setup)
    {
        setup.loginAsSuperAdmin();
        AppLauncherAdministrationPage form =
            AppLauncherAdministrationPage.gotoPage("&appLauncherForm=shortcut&appLauncherId=" + OPTIONAL);
        form.toggle("recommended");
        form.save();

        // The reader only has the mandatory application.
        setup.login(READER, PASSWORD);
        setup.gotoPage(new DocumentReference("xwiki", "AppLauncher", "WebHome"));
        AppLauncherBlock block = new AppLauncherBlock();
        block.waitForRecommendedIds(OPTIONAL);

        // "My applications" only lists the applications of the user.
        block.selectFilter("mine");
        block.waitForMineIds(MANDATORY);
        block.waitForRecommendedIds();

        // A category, only offered with all the applications, lists its own, the recommended ones included.
        block.selectFilter("all");
        block.waitForRecommendedIds(OPTIONAL);
        block.selectFilter("category:" + CATEGORY);
        block.waitForRecommendedIds();
        block.selectFilter("all");
        block.waitForRecommendedIds(OPTIONAL);
        assertEquals(List.of(OPTIONAL), block.getRecommendedIds());
    }

    /**
     * The category and label properties of a shortcut offer the categories by display order then label, and the labels
     * by text. The identifiers are not in that order.
     */
    @Test
    @Order(7)
    void shortcutPropertiesOfferTheCategoriesAndLabels(TestUtils setup) throws Exception
    {
        setup.loginAsSuperAdmin();
        // The category created by the first scenario has the default order, 0.
        createCategory("zeta", "Accounts", "0");
        createCategory("archives", "Archives", "1");
        createLabel("alpha", "Stable");
        createLabel("omega", "Beta");

        assertEquals(List.of("zeta=Accounts", CATEGORY + "=Tools", "archives=Archives"),
            getAllowedValues(setup, "category"));
        assertEquals(List.of("omega=Beta", "alpha=Stable"), getAllowedValues(setup, "label"));
    }

    /**
     * The logos are decorative and displayed in links: XWiki must not add its image menu to them.
     */
    @Test
    @Order(8)
    void logosHaveNoImageMenu(TestUtils setup)
    {
        setup.loginAsSuperAdmin();
        for (DocumentReference page : List.of(SELECTION, new DocumentReference("xwiki", "AppLauncher", "WebHome"))) {
            setup.gotoPage(page);
            AppLauncherBlock block = new AppLauncherBlock();
            for (String id : List.of(OPTIONAL, MANDATORY)) {
                assertTrue(block.hasLogo(id), page + " " + id);
                assertFalse(block.hasImageMenu(id), page + " " + id);
            }
        }
    }

    private void createCategory(String id, String label, String order)
    {
        AppLauncherAdministrationPage form = AppLauncherAdministrationPage.gotoPage("&appLauncherForm=category");
        form.type("id", id);
        form.type("label", label);
        form.type("order", order);
        form.save();
    }

    private void createLabel(String id, String text)
    {
        AppLauncherAdministrationPage form = AppLauncherAdministrationPage.gotoPage("&appLauncherForm=label");
        form.type("id", id);
        form.type("text", text);
        form.save();
    }

    private List<String> getAllowedValues(TestUtils setup, String property) throws Exception
    {
        GetMethod response = setup.rest().executeGet(ClassPropertyValuesResource.class, "xwiki",
            "AppLauncher.Code.ShortcutClass", property);
        try {
            assertEquals(200, response.getStatusCode());
            PropertyValues values = setup.rest().toResource(response.getResponseBodyAsStream());
            return values.getPropertyValues().stream().map(AppLauncherIT::describe).toList();
        } finally {
            response.releaseConnection();
        }
    }

    private static String describe(PropertyValue value)
    {
        return value.getValue() + "=" + value.getMetaData().get("label");
    }

    private void createShortcut(String id, String name, String url, String logo, boolean byDefault)
    {
        AppLauncherAdministrationPage form = AppLauncherAdministrationPage.gotoPage("&appLauncherForm=shortcut");
        form.type("id", id);
        form.type("name", name);
        form.selectCategory(CATEGORY);
        form.type("url", url);
        form.attachLogo(logo);
        if (byDefault) {
            form.toggle("byDefault");
        }
        form.save();
    }
}
