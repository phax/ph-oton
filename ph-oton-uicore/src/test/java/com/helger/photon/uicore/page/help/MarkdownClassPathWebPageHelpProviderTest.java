/*
 * Copyright (C) 2014-2026 Philip Helger (www.helger.com)
 * philip[at]helger[dot]com
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.helger.photon.uicore.page.help;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Locale;

import org.junit.Test;

import com.helger.html.hc.IHCNode;
import com.helger.html.hc.render.HCRenderer;

/**
 * Test class for class {@link MarkdownClassPathWebPageHelpProvider}.
 *
 * @author Philip Helger
 */
public final class MarkdownClassPathWebPageHelpProviderTest
{
  @Test
  public void testBasic ()
  {
    final MarkdownClassPathWebPageHelpProvider aProvider = new MarkdownClassPathWebPageHelpProvider ("help-test").addPlaceholder ("Name",
                                                                                                                                  () -> "Foo");
    assertEquals ("help-test/", aProvider.getBasePath ());
    assertEquals ("en", aProvider.getFallbackLanguage ());

    // Placeholder replaced
    assertEquals ("**Help** for Foo\n", aProvider.getHelpText ("page1", Locale.ENGLISH));
    // Language specific
    assertEquals ("Hilfe\n", aProvider.getHelpText ("page1", Locale.GERMAN));
    // Fallback language
    assertEquals ("Only English\n", aProvider.getHelpText ("page2", Locale.GERMAN));
    assertEquals ("Only English\n", aProvider.getHelpText ("page2", Locale.ROOT));
    // No or blank help
    assertNull (aProvider.getHelpText ("page3", Locale.ENGLISH));
    assertNull (aProvider.getHelpText ("blank", Locale.ENGLISH));
    assertNull (aProvider.getHelpContent ("page3", Locale.ENGLISH));

    final IHCNode aNode = aProvider.getHelpContent ("page1", Locale.ENGLISH);
    assertNotNull (aNode);
    final String sHTML = HCRenderer.getAsHTMLStringWithoutNamespaces (aNode);
    assertTrue (sHTML, sHTML.contains ("<strong>"));
    assertTrue (sHTML, sHTML.contains ("for Foo"));

    aProvider.clearCache ();
    assertNotNull (aProvider.getHelpText ("page1", Locale.ENGLISH));
  }
}
