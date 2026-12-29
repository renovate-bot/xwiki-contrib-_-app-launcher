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
package org.xwiki.contrib.applauncher.internal;

import java.io.IOException;
import java.io.InputStream;
import java.text.MessageFormat;
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regression test: in a message with parameters, a straight apostrophe is a quoting character. It is not displayed, and
 * the parameters that follow it are not replaced. The typographic apostrophe must be used instead.
 *
 * @version $Id$
 */
class TranslationsApostropheTest
{
    @ParameterizedTest
    @ValueSource(strings = { "ApplicationResources.properties", "ApplicationResources_fr.properties" })
    void messagesWithParametersHaveNoStraightApostrophe(String bundle) throws IOException
    {
        Properties translations = load(bundle);
        List<String> broken = translations.stringPropertyNames().stream()
            .filter(key -> translations.getProperty(key).matches("(?s).*\\{\\d+}.*"))
            .filter(key -> translations.getProperty(key).contains("'"))
            .sorted()
            .toList();

        assertEquals(List.of(), broken);
    }

    @Test
    void newDurationHintDisplaysTheMaximum() throws IOException
    {
        String hint = MessageFormat.format(load("ApplicationResources_fr.properties")
            .getProperty("applauncher.administration.settings.newDuration.hint"), 365);

        assertTrue(hint.endsWith("0 pour ne jamais l\u2019afficher. Au plus 365."), hint);
    }

    private Properties load(String bundle) throws IOException
    {
        Properties translations = new Properties();
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream(bundle)) {
            translations.load(stream);
        }
        return translations;
    }
}
