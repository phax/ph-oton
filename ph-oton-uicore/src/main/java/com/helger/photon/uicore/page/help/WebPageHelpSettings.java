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

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.GuardedBy;
import com.helger.annotation.concurrent.ThreadSafe;
import com.helger.base.concurrent.SimpleReadWriteLock;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.html.hc.IHCNode;
import com.helger.photon.uicore.page.AbstractWebPage;
import com.helger.photon.uicore.page.IWebPageExecutionContext;

/**
 * Global settings for the help of web pages. The help is only shown if a help provider is set. Each
 * {@link AbstractWebPage} adds the help node above its content.
 *
 * @author Philip Helger
 * @since 10.10.0
 */
@ThreadSafe
public final class WebPageHelpSettings
{
  private static final SimpleReadWriteLock RW_LOCK = new SimpleReadWriteLock ();

  @GuardedBy ("RW_LOCK")
  private static IWebPageHelpProvider s_aHelpProvider;
  @GuardedBy ("RW_LOCK")
  private static IWebPageHelpRenderer s_aHelpRenderer = new DefaultWebPageHelpRenderer ();

  private WebPageHelpSettings ()
  {}

  /**
   * @return The help provider to use. May be <code>null</code>, which is the default and means that
   *         no help is shown.
   */
  @Nullable
  public static IWebPageHelpProvider getHelpProvider ()
  {
    return RW_LOCK.readLockedGet (() -> s_aHelpProvider);
  }

  /**
   * Set the help provider to use.
   *
   * @param aHelpProvider
   *        The help provider. May be <code>null</code> to show no help.
   */
  public static void setHelpProvider (@Nullable final IWebPageHelpProvider aHelpProvider)
  {
    RW_LOCK.writeLocked (() -> s_aHelpProvider = aHelpProvider);
  }

  /**
   * @return The help renderer to use. Never <code>null</code>. Defaults to a
   *         {@link DefaultWebPageHelpRenderer}.
   */
  @NonNull
  public static IWebPageHelpRenderer getHelpRenderer ()
  {
    return RW_LOCK.readLockedGet (() -> s_aHelpRenderer);
  }

  /**
   * Set the help renderer to use.
   *
   * @param aHelpRenderer
   *        The help renderer. May not be <code>null</code>.
   */
  public static void setHelpRenderer (@NonNull final IWebPageHelpRenderer aHelpRenderer)
  {
    ValueEnforcer.notNull (aHelpRenderer, "HelpRenderer");
    RW_LOCK.writeLocked (() -> s_aHelpRenderer = aHelpRenderer);
  }

  /**
   * Create the help node of a page, using the configured help provider and help renderer.
   *
   * @param aWPEC
   *        The web page execution context. May not be <code>null</code>.
   * @param sPageID
   *        The ID of the page. May neither be <code>null</code> nor empty.
   * @return <code>null</code> if no help provider is set, or if the page has no help.
   */
  @Nullable
  public static IHCNode createPageHelpNode (@NonNull final IWebPageExecutionContext aWPEC,
                                            @NonNull @Nonempty final String sPageID)
  {
    final IWebPageHelpProvider aHelpProvider = getHelpProvider ();
    if (aHelpProvider == null)
      return null;

    final IHCNode aHelpContent = aHelpProvider.getHelpContent (sPageID, aWPEC.getDisplayLocale ());
    if (aHelpContent == null)
      return null;

    return getHelpRenderer ().createHelpNode (aWPEC, aHelpContent);
  }
}
