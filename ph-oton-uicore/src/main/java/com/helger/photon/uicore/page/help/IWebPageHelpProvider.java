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

import java.util.Locale;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.html.hc.IHCNode;

/**
 * Provides the help content of web pages. See {@link WebPageHelpSettings} for the global
 * registration.
 *
 * @author Philip Helger
 * @since 10.10.0
 */
@FunctionalInterface
public interface IWebPageHelpProvider
{
  /**
   * Get the help content of a page.
   *
   * @param sPageID
   *        The ID of the page. May neither be <code>null</code> nor empty.
   * @param aDisplayLocale
   *        The display locale to use. May not be <code>null</code>.
   * @return <code>null</code> if the page has no help.
   */
  @Nullable
  IHCNode getHelpContent (@NonNull @Nonempty String sPageID, @NonNull Locale aDisplayLocale);
}
