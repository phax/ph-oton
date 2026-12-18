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
package com.helger.photon.uicore.html.select;

import java.util.Locale;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.html.request.IHCRequestField;
import com.helger.masterdata.currency.CurrencyHelper;
import com.helger.masterdata.currency.ECurrency;

/**
 * Select box for currencies
 *
 * @author Philip Helger
 */
@NotThreadSafe
public class HCCurrencySelect extends AbstractHCExtSelect <HCCurrencySelect>
{
  public HCCurrencySelect (@NonNull final IHCRequestField aRF, @NonNull final Locale aDisplayLocale)
  {
    this (new CommonsArrayList <> (ECurrency.values ()), aRF, aDisplayLocale);
  }

  public HCCurrencySelect (@NonNull final Iterable <ECurrency> aCurrencies,
                           @NonNull final IHCRequestField aRF,
                           @NonNull final Locale aDisplayLocale)
  {
    super (aRF);

    // Add empty element
    addOptionPleaseSelect (aDisplayLocale);

    // For all supported currencies
    for (final ECurrency eCurrency : aCurrencies)
    {
      final String sDisplayText = CurrencyHelper.getCurrencySymbol (eCurrency) +
                                  " (" +
                                  eCurrency.getDisplayText (aDisplayLocale) +
                                  ')';
      addOption (eCurrency.getID (), sDisplayText);
    }
  }
}
