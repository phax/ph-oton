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

import com.helger.annotation.Nonempty;
import com.helger.base.callback.ICallback;

/**
 * Callback interface when a user setting is changed or removed.
 *
 * @author Philip Helger
 * @since 10.10.0
 */
public interface IUserSettingsModificationCallback extends ICallback
{
  /**
   * Called after a single user setting was created or changed.
   *
   * @param sUserID
   *        The ID of the user the setting belongs to. Never <code>null</code>.
   * @param sKey
   *        The setting key. Never <code>null</code>.
   * @param sNewValue
   *        The new value. Never <code>null</code>.
   */
  default void onUserSettingChanged (@NonNull @Nonempty final String sUserID,
                                     @NonNull @Nonempty final String sKey,
                                     @NonNull final String sNewValue)
  {}

  /**
   * Called after a single user setting was removed.
   *
   * @param sUserID
   *        The ID of the user the setting belonged to. Never <code>null</code>.
   * @param sKey
   *        The removed setting key. Never <code>null</code>.
   */
  default void onUserSettingRemoved (@NonNull @Nonempty final String sUserID, @NonNull @Nonempty final String sKey)
  {}

  /**
   * Called after all settings of a user were removed.
   *
   * @param sUserID
   *        The ID of the user the settings belonged to. Never <code>null</code>.
   */
  default void onAllUserSettingsRemoved (@NonNull @Nonempty final String sUserID)
  {}
}
