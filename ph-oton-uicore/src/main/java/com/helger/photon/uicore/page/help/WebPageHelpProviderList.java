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

import java.util.List;
import java.util.Locale;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.Immutable;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.html.hc.IHCNode;

/**
 * An {@link IWebPageHelpProvider} that combines several help providers. The providers are asked in
 * the order they were passed, and the first help content that is not <code>null</code> is used.
 * Put the provider of the application first, so that it can override the help of library pages.
 *
 * @author Philip Helger
 * @since 10.10.1
 */
@Immutable
public class WebPageHelpProviderList implements IWebPageHelpProvider
{
  private final ICommonsList <IWebPageHelpProvider> m_aProviders;

  /**
   * Constructor
   *
   * @param aProviders
   *        The help providers to ask, in the order of precedence. May neither be <code>null</code>
   *        nor empty and may not contain <code>null</code> elements.
   */
  public WebPageHelpProviderList (@NonNull @Nonempty final IWebPageHelpProvider... aProviders)
  {
    ValueEnforcer.notEmptyNoNullValue (aProviders, "Providers");
    m_aProviders = new CommonsArrayList <> (aProviders);
  }

  /**
   * Constructor
   *
   * @param aProviders
   *        The help providers to ask, in the order of precedence. May neither be <code>null</code>
   *        nor empty and may not contain <code>null</code> elements.
   */
  public WebPageHelpProviderList (@NonNull @Nonempty final List <? extends IWebPageHelpProvider> aProviders)
  {
    ValueEnforcer.notEmptyNoNullValue (aProviders, "Providers");
    m_aProviders = new CommonsArrayList <> (aProviders);
  }

  /**
   * @return A copy of all contained help providers, in the order of precedence. Never
   *         <code>null</code> nor empty.
   */
  @NonNull
  @Nonempty
  @ReturnsMutableCopy
  public final ICommonsList <IWebPageHelpProvider> getAllProviders ()
  {
    return m_aProviders.getClone ();
  }

  @Nullable
  public IHCNode getHelpContent (@NonNull @Nonempty final String sPageID, @NonNull final Locale aDisplayLocale)
  {
    for (final IWebPageHelpProvider aProvider : m_aProviders)
    {
      final IHCNode ret = aProvider.getHelpContent (sPageID, aDisplayLocale);
      if (ret != null)
        return ret;
    }
    return null;
  }
}
