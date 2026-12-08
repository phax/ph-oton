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

import com.helger.html.hc.IHCNode;
import com.helger.photon.uicore.page.IWebPageExecutionContext;

/**
 * Renders the help content of a web page, e.g. into a box that can be expanded and collapsed. See
 * {@link WebPageHelpSettings} for the global registration.
 *
 * @author Philip Helger
 * @since 10.10.0
 */
@FunctionalInterface
public interface IWebPageHelpRenderer
{
  /**
   * Create the help node, that is shown above the page content.
   *
   * @param aWPEC
   *        The web page execution context. May not be <code>null</code>.
   * @param aHelpContent
   *        The help content, as returned by the {@link IWebPageHelpProvider}. May not be
   *        <code>null</code>.
   * @return <code>null</code> to show no help.
   */
  @Nullable
  IHCNode createHelpNode (@NonNull IWebPageExecutionContext aWPEC, @NonNull IHCNode aHelpContent);
}
