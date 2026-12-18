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

import java.nio.charset.Charset;
import java.util.Locale;
import java.util.function.Predicate;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.base.charset.CharsetHelper;
import com.helger.html.request.IHCRequestField;

/**
 * Select box for character sets
 *
 * @author Philip Helger
 */
@NotThreadSafe
public class HCCharsetSelect extends AbstractHCExtSelect <HCCharsetSelect>
{
  public HCCharsetSelect (@NonNull final IHCRequestField aRF,
                          final boolean bOnlyRegistered,
                          @NonNull final Locale aDisplayLocale)
  {
    this (aRF, x -> x.isRegistered () || !bOnlyRegistered, aDisplayLocale);
  }

  public HCCharsetSelect (@NonNull final IHCRequestField aRF,
                          @Nullable final Predicate <? super Charset> aFilter,
                          @NonNull final Locale aDisplayLocale)
  {
    super (aRF);

    for (final Charset aCharset : CharsetHelper.getAllCharsets ().values ())
      if (aFilter == null || aFilter.test (aCharset))
        addOption (aCharset.name (), aCharset.displayName (aDisplayLocale));

    addOptionPleaseSelect (aDisplayLocale);
  }
}
