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
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.annotation.style.ReturnsMutableObject;
import com.helger.base.callback.CallbackList;
import com.helger.base.state.EChange;
import com.helger.base.string.StringParser;
import com.helger.collection.commons.ICommonsOrderedMap;

/**
 * Base interface for managing generic per-user settings (preferences). Each setting is a simple
 * key/value pair of strings that belongs to exactly one user. Settings can be read and modified
 * individually, without touching the other user data or other settings.<br>
 * Settings are not removed when a user is deleted, because deleting a user is a soft deletion that
 * can be undone. Use {@link #removeAllUserSettings(String)} to remove them explicitly.
 * <p>
 * The characters a setting value may contain depend on the storage. The XML backend and the SQL
 * scripts of ph-oton (MySQL <code>utf8mb4</code>, SQL Server <code>NVARCHAR</code>) store all
 * Unicode characters. Applications that create the table with their own scripts may restrict the
 * range, e.g. to characters of up to 3 bytes in UTF-8 (MySQL <code>utf8</code>) or to the code
 * page of the database collation (SQL Server <code>VARCHAR</code>). The value range is not checked
 * by the implementations - values outside of it are rejected or altered by the database.
 * </p>
 *
 * @author Philip Helger
 * @since 10.10.0
 */
public interface IUserSettingsManager
{
  /**
   * @return The user settings callback list. Never <code>null</code>.
   */
  @NonNull
  @ReturnsMutableObject
  CallbackList <IUserSettingsModificationCallback> userSettingsModificationCallbacks ();

  /**
   * Get a single user setting.
   *
   * @param sUserID
   *        The ID of the user. May be <code>null</code>.
   * @param sKey
   *        The setting key. May be <code>null</code>.
   * @return <code>null</code> if no such setting exists.
   */
  @Nullable
  String getUserSetting (@Nullable String sUserID, @Nullable String sKey);

  /**
   * Get a single user setting as a boolean value.
   *
   * @param sUserID
   *        The ID of the user. May be <code>null</code>.
   * @param sKey
   *        The setting key. May be <code>null</code>.
   * @param bDefault
   *        The value to be returned if no such setting exists.
   * @return The boolean value of the setting or the provided default value.
   */
  default boolean getUserSettingAsBoolean (@Nullable final String sUserID,
                                           @Nullable final String sKey,
                                           final boolean bDefault)
  {
    return StringParser.parseBool (getUserSetting (sUserID, sKey), bDefault);
  }

  /**
   * Get a single user setting as an int value.
   *
   * @param sUserID
   *        The ID of the user. May be <code>null</code>.
   * @param sKey
   *        The setting key. May be <code>null</code>.
   * @param nDefault
   *        The value to be returned if no such setting exists or if it is not a valid int.
   * @return The int value of the setting or the provided default value.
   */
  default int getUserSettingAsInt (@Nullable final String sUserID, @Nullable final String sKey, final int nDefault)
  {
    return StringParser.parseInt (getUserSetting (sUserID, sKey), nDefault);
  }

  /**
   * Get all settings of a single user.
   *
   * @param sUserID
   *        The ID of the user. May be <code>null</code>.
   * @return A copy of all settings of the user. Never <code>null</code> but maybe empty.
   */
  @NonNull
  @ReturnsMutableCopy
  ICommonsOrderedMap <String, String> getAllUserSettings (@Nullable String sUserID);

  /**
   * Set or remove a single user setting. The user must exist (it may be deleted or disabled).
   *
   * @param sUserID
   *        The ID of the user. May be <code>null</code>.
   * @param sKey
   *        The setting key. Must be valid according to
   *        {@link UserSettingsHelper#getUnifiedKey(String)}.
   * @param sValue
   *        The new value. If it is <code>null</code> the setting is removed. The characters it
   *        may contain depend on the storage - see the class description.
   * @return {@link EChange#CHANGED} if the setting was changed, {@link EChange#UNCHANGED} if the
   *         value was the same, the user does not exist or an error occurred.
   * @throws IllegalArgumentException
   *         if the key is invalid or if the value is longer than
   *         {@link UserSettingsHelper#SETTING_VALUE_MAX_LENGTH} characters
   */
  @NonNull
  EChange setUserSetting (@Nullable String sUserID, @NonNull @Nonempty String sKey, @Nullable String sValue);

  /**
   * Remove a single user setting.
   *
   * @param sUserID
   *        The ID of the user. May be <code>null</code>.
   * @param sKey
   *        The setting key to remove. May be <code>null</code>.
   * @return {@link EChange#CHANGED} if the setting was removed, {@link EChange#UNCHANGED}
   *         otherwise.
   */
  @NonNull
  EChange removeUserSetting (@Nullable String sUserID, @Nullable String sKey);

  /**
   * Remove all settings of a single user.
   *
   * @param sUserID
   *        The ID of the user. May be <code>null</code>.
   * @return {@link EChange#CHANGED} if at least one setting was removed, {@link EChange#UNCHANGED}
   *         otherwise.
   */
  @NonNull
  EChange removeAllUserSettings (@Nullable String sUserID);
}
