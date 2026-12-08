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
package com.helger.photon.security.usersettings;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.annotation.Nonnegative;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.id.IHasID;
import com.helger.collection.commons.ICommonsOrderedMap;

/**
 * Read-only interface for all settings of a single user. The ID of this object is the ID of the
 * user it belongs to.
 *
 * @author Philip Helger
 * @since 10.10.0
 */
public interface IUserSettings extends IHasID <String>
{
  /**
   * @return The ID of the user the settings belong to. Same as {@link #getID()}. Neither
   *         <code>null</code> nor empty.
   */
  @NonNull
  @Nonempty
  default String getUserID ()
  {
    return getID ();
  }

  /**
   * @param sKey
   *        The setting key to query. May be <code>null</code>.
   * @return The value of the setting or <code>null</code> if no such setting is present.
   */
  @Nullable
  String getSetting (@Nullable String sKey);

  /**
   * @param sKey
   *        The setting key to query. May be <code>null</code>.
   * @return <code>true</code> if a setting with the provided key is present.
   */
  boolean containsSetting (@Nullable final String sKey);

  /**
   * @return The number of contained settings. Always &ge; 0.
   */
  @Nonnegative
  int getSettingCount ();

  /**
   * @return A copy of all settings. Never <code>null</code> but maybe empty.
   */
  @NonNull
  @ReturnsMutableCopy
  ICommonsOrderedMap <String, String> getAllSettings ();
}
