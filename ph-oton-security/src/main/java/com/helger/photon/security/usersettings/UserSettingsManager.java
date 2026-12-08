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
import com.helger.annotation.concurrent.ThreadSafe;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.annotation.style.ReturnsMutableObject;
import com.helger.base.callback.CallbackList;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.state.EChange;
import com.helger.collection.commons.CommonsLinkedHashMap;
import com.helger.collection.commons.ICommonsOrderedMap;
import com.helger.dao.DAOException;
import com.helger.photon.audit.AuditHelper;
import com.helger.photon.io.dao.AbstractPhotonMapBasedWALDAO;
import com.helger.photon.security.user.IUserManager;

/**
 * XML based implementation of {@link IUserSettingsManager}. All settings of one user are stored in
 * a single {@link UserSettings} object.
 *
 * @author Philip Helger
 * @since 10.10.0
 */
@ThreadSafe
public class UserSettingsManager extends AbstractPhotonMapBasedWALDAO <IUserSettings, UserSettings> implements
                                 IUserSettingsManager
{
  private final IUserManager m_aUserMgr;
  private final CallbackList <IUserSettingsModificationCallback> m_aCallbacks = new CallbackList <> ();

  public UserSettingsManager (@NonNull @Nonempty final String sFilename,
                              @NonNull final IUserManager aUserMgr) throws DAOException
  {
    super (UserSettings.class, sFilename);
    ValueEnforcer.notNull (aUserMgr, "UserMgr");
    m_aUserMgr = aUserMgr;
  }

  @NonNull
  @ReturnsMutableObject
  public final CallbackList <IUserSettingsModificationCallback> userSettingsModificationCallbacks ()
  {
    return m_aCallbacks;
  }

  @Nullable
  public IUserSettings getUserSettingsOfID (@Nullable final String sUserID)
  {
    return getOfID (sUserID);
  }

  @Nullable
  public String getUserSetting (@Nullable final String sUserID, @Nullable final String sRawKey)
  {
    final String sKey = UserSettingsHelper.getUnifiedKey (sRawKey);
    if (sKey == null)
      return null;

    return m_aRWLock.readLockedGet (() -> {
      final UserSettings aUserSettings = internalGetOfID (sUserID);
      return aUserSettings == null ? null : aUserSettings.getSetting (sKey);
    });
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsOrderedMap <String, String> getAllUserSettings (@Nullable final String sUserID)
  {
    return m_aRWLock.readLockedGet (() -> {
      final UserSettings aUserSettings = internalGetOfID (sUserID);
      return aUserSettings == null ? new CommonsLinkedHashMap <> () : aUserSettings.getAllSettings ();
    });
  }

  @NonNull
  public EChange setUserSetting (@Nullable final String sUserID,
                                 @NonNull @Nonempty final String sRawKey,
                                 @Nullable final String sValue)
  {
    final String sKey = UserSettingsHelper.getUnifiedKeyOrThrow (sRawKey);

    if (sValue == null)
      return removeUserSetting (sUserID, sKey);

    ValueEnforcer.isTrue (() -> sValue.length () <= UserSettingsHelper.SETTING_VALUE_MAX_LENGTH,
                          () -> "The value of user setting '" +
                                sKey +
                                "' may not be longer than " +
                                UserSettingsHelper.SETTING_VALUE_MAX_LENGTH +
                                " characters but has " +
                                sValue.length () +
                                " characters");

    if (m_aUserMgr.getUserOfID (sUserID) == null)
    {
      AuditHelper.onAuditModifyFailure (UserSettings.OT, "set", sUserID, sKey, "no-such-user");
      return EChange.UNCHANGED;
    }

    m_aRWLock.writeLock ().lock ();
    try
    {
      final UserSettings aUserSettings = internalGetOfID (sUserID);
      if (aUserSettings == null)
      {
        final UserSettings aNewUserSettings = new UserSettings (sUserID, null);
        aNewUserSettings.setSetting (sKey, sValue);
        internalCreateItem (aNewUserSettings);
      }
      else
      {
        if (aUserSettings.setSetting (sKey, sValue).isUnchanged ())
          return EChange.UNCHANGED;
        internalUpdateItem (aUserSettings);
      }
    }
    finally
    {
      m_aRWLock.writeLock ().unlock ();
    }
    AuditHelper.onAuditModifySuccess (UserSettings.OT, "set", sUserID, sKey, sValue);

    // Execute callback as the very last action
    m_aCallbacks.forEach (aCB -> aCB.onUserSettingChanged (sUserID, sKey, sValue));

    return EChange.CHANGED;
  }

  @NonNull
  public EChange removeUserSetting (@Nullable final String sUserID, @Nullable final String sRawKey)
  {
    final String sKey = UserSettingsHelper.getUnifiedKey (sRawKey);
    if (sKey == null)
      return EChange.UNCHANGED;

    m_aRWLock.writeLock ().lock ();
    try
    {
      final UserSettings aUserSettings = internalGetOfID (sUserID);
      if (aUserSettings == null || aUserSettings.setSetting (sKey, null).isUnchanged ())
        return EChange.UNCHANGED;

      if (aUserSettings.getSettingCount () == 0)
        internalDeleteItem (sUserID);
      else
        internalUpdateItem (aUserSettings);
    }
    finally
    {
      m_aRWLock.writeLock ().unlock ();
    }
    AuditHelper.onAuditModifySuccess (UserSettings.OT, "remove", sUserID, sKey);

    // Execute callback as the very last action
    m_aCallbacks.forEach (aCB -> aCB.onUserSettingRemoved (sUserID, sKey));

    return EChange.CHANGED;
  }

  @NonNull
  public EChange removeAllUserSettings (@Nullable final String sUserID)
  {
    m_aRWLock.writeLock ().lock ();
    try
    {
      if (internalDeleteItem (sUserID) == null)
        return EChange.UNCHANGED;
    }
    finally
    {
      m_aRWLock.writeLock ().unlock ();
    }
    AuditHelper.onAuditModifySuccess (UserSettings.OT, "remove-all", sUserID);

    // Execute callback as the very last action
    m_aCallbacks.forEach (aCB -> aCB.onAllUserSettingsRemoved (sUserID));

    return EChange.CHANGED;
  }
}
