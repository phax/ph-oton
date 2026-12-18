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
import java.util.function.Function;
import java.util.function.Predicate;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.collection.commons.ICommonsList;
import com.helger.html.request.IHCRequestField;
import com.helger.photon.security.mgr.PhotonSecurityManager;
import com.helger.photon.security.user.IUser;
import com.helger.text.compare.ComparatorHelper;

/**
 * A select for {@link IUser} objects.
 *
 * @author Philip Helger
 */
@NotThreadSafe
public class HCUserSelect extends AbstractHCExtSelect <HCUserSelect>
{
  public static final Function <? super IUser, String> DEFAULT_DISPLAY_TEXT_PROVIDER = aUser -> aUser.getDisplayName () +
                                                                                                " (" +
                                                                                                aUser.getLoginName () +
                                                                                                ")";

  public HCUserSelect (@NonNull final IHCRequestField aRF,
                       @NonNull final Locale aDisplayLocale,
                       @Nullable final Predicate <? super IUser> aFilter)
  {
    this (aRF, aDisplayLocale, aFilter, DEFAULT_DISPLAY_TEXT_PROVIDER);
  }

  public HCUserSelect (@NonNull final IHCRequestField aRF,
                       @NonNull final Locale aDisplayLocale,
                       @Nullable final Predicate <? super IUser> aFilter,
                       @NonNull final Function <? super IUser, String> aDisplayTextProvider)
  {
    this (aRF,
          PhotonSecurityManager.getUserMgr ()
                               .getAllActiveUsers ()
                               .getSortedInline (ComparatorHelper.getComparatorCollating (IUser::getDisplayName,
                                                                                          aDisplayLocale)),
          aFilter,
          aDisplayTextProvider);
  }

  public HCUserSelect (@NonNull final IHCRequestField aRF,
                       @NonNull final ICommonsList <? extends IUser> aUsers,
                       @Nullable final Predicate <? super IUser> aFilter,
                       @NonNull final Function <? super IUser, String> aDisplayTextProvider)
  {
    super (aRF);

    // for all items
    for (final IUser aUser : aUsers)
      if (aFilter == null || aFilter.test (aUser))
        addOption (aUser.getID (), aDisplayTextProvider.apply (aUser));
  }
}
