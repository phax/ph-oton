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

import java.util.Locale;
import java.util.function.Supplier;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.Immutable;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.string.StringParser;
import com.helger.cache.regex.RegExHelper;
import com.helger.photon.security.mgr.PhotonSecurityManager;
import com.helger.scope.ISessionScope;
import com.helger.scope.mgr.ScopeManager;
import com.helger.security.authentication.subject.user.ICurrentUserIDProvider;

/**
 * Helper class to resolve the effective value of a user setting with the fallback chain
 * <ol>
 * <li>value stored in the current session (see {@link #setSessionValue(String, String)})</li>
 * <li>setting of the currently logged in user (see {@link IUserSettingsManager})</li>
 * <li>the provided global default value</li>
 * </ol>
 * <br>
 * Setting keys follow the naming of configuration properties: they are trimmed and lower cased (see
 * {@link #getUnifiedKey(String)}), so they are case insensitive, and the result must match
 * {@link #KEY_REGEX} - e.g. <code>ui.help.extended</code>.
 *
 * @author Philip Helger
 * @since 10.10.0
 */
@Immutable
public final class UserSettingsHelper
{
  /** The prefix for session scope attribute names */
  public static final String SESSION_ATTR_PREFIX = "$ph-oton.usersetting.";

  /** The maximum length of a setting key */
  public static final int SETTING_KEY_MAX_LENGTH = 255;

  /**
   * The maximum length of a setting value in characters (4 Mi). It is derived from the smallest value
   * column of the SQL backend - <code>CLOB(16M)</code> on DB2, which is 16,777,216 bytes. A Java
   * character (UTF-16 code unit) needs at most 3 bytes in UTF-8, so up to 5,592,405 characters
   * would fit. The value also fits into the DB2 audit column, which receives it as part of the
   * audit entry.
   */
  public static final int SETTING_VALUE_MAX_LENGTH = 4 * 1024 * 1024;

  /**
   * The regular expression a unified setting key must match: dot separated parts consisting of
   * lower case ASCII letters, digits, '_' and '-', starting with a letter.
   */
  public static final String KEY_REGEX = "[a-z][a-z0-9_-]*(\\.[a-z0-9_-]+)*";

  private UserSettingsHelper ()
  {}

  /**
   * Get the unified version of the provided setting key. The key is trimmed and lower cased.
   *
   * @param sKey
   *        The key to unify. May be <code>null</code>.
   * @return <code>null</code> if the key is <code>null</code>, empty after trimming, longer than
   *         {@link #SETTING_KEY_MAX_LENGTH} characters or does not match {@link #KEY_REGEX}.
   */
  @Nullable
  public static String getUnifiedKey (@Nullable final String sKey)
  {
    if (sKey == null)
      return null;

    final String ret = sKey.trim ().toLowerCase (Locale.ROOT);
    if (ret.isEmpty () || ret.length () > SETTING_KEY_MAX_LENGTH)
      return null;

    return RegExHelper.stringMatchesPattern (KEY_REGEX, ret) ? ret : null;
  }

  /**
   * Get the unified version of the provided setting key or throw an exception.
   *
   * @param sKey
   *        The key to unify. May be <code>null</code>.
   * @return The unified key. Never <code>null</code>.
   * @throws IllegalArgumentException
   *         if the key is invalid
   * @see #getUnifiedKey(String)
   */
  @NonNull
  @Nonempty
  public static String getUnifiedKeyOrThrow (@Nullable final String sKey)
  {
    final String ret = getUnifiedKey (sKey);
    if (ret == null)
      throw new IllegalArgumentException ("The user setting key '" +
                                          sKey +
                                          "' is invalid. After trimming and lower casing it must match " +
                                          KEY_REGEX +
                                          " and may not be longer than " +
                                          SETTING_KEY_MAX_LENGTH +
                                          " characters");
    return ret;
  }

  /**
   * Check if the provided setting key is unified (trimmed and lower cased).
   *
   * @param sKey
   *        The key to check for unification . May be <code>null</code>.
   * @return <code>true</code> if the key is unified, <code>false</code> otherwise.
   */
  public static boolean isUnifiedKey (@Nullable final String sKey)
  {
    if (sKey == null)
      return false;
    return sKey.equals (getUnifiedKey (sKey));
  }

  /**
   * Set or remove a session specific value of a setting. Setting a value creates the session if
   * none is present yet. Removing a value never creates a session.
   *
   * @param sRawKey
   *        The setting key. Must be valid according to
   *        {@link #getUnifiedKey(String)}.
   * @param sValue
   *        The value to set. If it is <code>null</code> the session specific value is removed.
   * @throws IllegalArgumentException
   *         if the key is invalid
   */
  public static void setSessionValue (@NonNull @Nonempty final String sRawKey, @Nullable final String sValue)
  {
    ValueEnforcer.notEmpty (sRawKey, "Key");

    final String sKey = getUnifiedKeyOrThrow (sRawKey);
    if (sValue == null)
    {
      // Remove
      final ISessionScope aSessionScope = ScopeManager.getSessionScope (false);
      if (aSessionScope != null)
        aSessionScope.attrs ().removeObject (SESSION_ATTR_PREFIX + sKey);
    }
    else
    {
      // Overwrite
      ScopeManager.getSessionScope (true).attrs ().putIn (SESSION_ATTR_PREFIX + sKey, sValue);
    }
  }

  /**
   * Get the session specific value of a setting.
   *
   * @param sRawKey
   *        The setting key. May be <code>null</code>.
   * @return <code>null</code> if the key is invalid, if no session is present or if no session
   *         specific value is set.
   */
  @Nullable
  public static String getSessionValue (@Nullable final String sRawKey)
  {
    ValueEnforcer.notEmpty (sRawKey, "Key");

    final String sKey = getUnifiedKey (sRawKey);
    if (sKey == null)
      return null;
    final ISessionScope aSessionScope = ScopeManager.getSessionScope (false);
    return aSessionScope == null ? null : aSessionScope.attrs ().getAsString (SESSION_ATTR_PREFIX + sKey);
  }

  /**
   * Get the effective value of a setting, using the fallback chain session &rarr; logged in user
   * &rarr; global default.
   *
   * @param sKey
   *        The setting key. May neither be <code>null</code> nor empty.
   * @param aUserIDProvider
   *        Current User ID provider. May not be <code>null</code>.
   * @param aGlobalDefault
   *        The supplier for the global default value. Only invoked if neither a session nor a user
   *        specific value is present. May not be <code>null</code>.
   * @return The effective value. May be <code>null</code> if the global default supplier returned
   *         <code>null</code>.
   */
  @Nullable
  public static String getEffectiveValue (@NonNull @Nonempty final String sKey,
                                          @NonNull final ICurrentUserIDProvider aUserIDProvider,
                                          @NonNull final Supplier <String> aGlobalDefault)
  {
    ValueEnforcer.notEmpty (sKey, "Key");
    ValueEnforcer.notNull (aUserIDProvider, "UserIDProvider");
    ValueEnforcer.notNull (aGlobalDefault, "GlobalDefault");

    // Session specific value
    String ret = getSessionValue (sKey);
    if (ret == null)
    {
      // User specific value
      final String sUserID = aUserIDProvider.getCurrentUserID ();
      if (sUserID != null)
        ret = PhotonSecurityManager.getUserSettingsMgr ().getUserSetting (sUserID, sKey);

      if (ret == null)
      {
        // Global default
        ret = aGlobalDefault.get ();
      }
    }
    return ret;
  }

  /**
   * Get the effective value of a setting as a boolean, using the fallback chain session &rarr;
   * logged in user &rarr; global default.
   *
   * @param sKey
   *        The setting key. May neither be <code>null</code> nor empty.
   * @param aUserIDProvider
   *        Current User ID provider. May not be <code>null</code>.
   * @param bGlobalDefault
   *        The global default value.
   * @return The effective value.
   */
  public static boolean getEffectiveValueAsBoolean (@NonNull @Nonempty final String sKey,
                                                    @NonNull final ICurrentUserIDProvider aUserIDProvider,
                                                    final boolean bGlobalDefault)
  {
    return StringParser.parseBool (getEffectiveValue (sKey, aUserIDProvider, () -> null), bGlobalDefault);
  }
}
