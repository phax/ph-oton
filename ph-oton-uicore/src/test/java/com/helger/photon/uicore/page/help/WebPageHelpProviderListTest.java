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
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.Locale;

import org.junit.Test;

import com.helger.collection.commons.CommonsArrayList;
import com.helger.html.hc.IHCNode;
import com.helger.html.hc.html.grouping.HCDiv;
import com.helger.html.hc.render.HCRenderer;

/**
 * Test class for class {@link WebPageHelpProviderList}.
 *
 * @author Philip Helger
 */
public final class WebPageHelpProviderListTest
{
  @Test
  public void testBasic ()
  {
    final IHCNode aApp = new HCDiv ().addChild ("app");
    final IHCNode aLib1 = new HCDiv ().addChild ("lib1");
    final IHCNode aLib2 = new HCDiv ().addChild ("lib2");

    final WebPageHelpProviderList aList = new WebPageHelpProviderList ((sPageID, aLocale) -> "page1".equals (sPageID) ? aApp
                                                                                                                      : null,
                                                                       (sPageID, aLocale) -> "page1".equals (sPageID) ||
                                                                                             "page2".equals (sPageID) ? aLib1
                                                                                                                      : null,
                                                                       (sPageID, aLocale) -> "page3".equals (sPageID) ? aLib2
                                                                                                                      : null);
    assertEquals (3, aList.getAllProviders ().size ());

    // First provider wins
    assertSame (aApp, aList.getHelpContent ("page1", Locale.ENGLISH));
    assertSame (aLib1, aList.getHelpContent ("page2", Locale.ENGLISH));
    assertSame (aLib2, aList.getHelpContent ("page3", Locale.ENGLISH));
    // No provider has help
    assertNull (aList.getHelpContent ("page4", Locale.ENGLISH));
  }

  @Test
  public void testMarkdown ()
  {
    final WebPageHelpProviderList aList = new WebPageHelpProviderList (new CommonsArrayList <> (new MarkdownClassPathWebPageHelpProvider ("help-test-not-existing"),
                                                                                                new MarkdownClassPathWebPageHelpProvider ("help-test")));
    assertEquals (2, aList.getAllProviders ().size ());
    assertNull (aList.getHelpContent ("page3", Locale.ENGLISH));
    final IHCNode aNode = aList.getHelpContent ("page2", Locale.GERMAN);
    assertNotNull (aNode);
    final String sHTML = HCRenderer.getAsHTMLStringWithoutNamespaces (aNode);
    assertTrue (sHTML, sHTML.contains ("Only English"));
  }

  @Test
  public void testInvalid ()
  {
    try
    {
      new WebPageHelpProviderList ();
      fail ();
    }
    catch (final IllegalArgumentException ex)
    {
      // expected
    }
    try
    {
      new WebPageHelpProviderList ((IWebPageHelpProvider) null);
      fail ();
    }
    catch (final IllegalArgumentException ex)
    {
      // expected
    }
  }
}
