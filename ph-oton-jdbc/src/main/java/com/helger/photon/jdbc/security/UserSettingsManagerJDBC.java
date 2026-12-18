/*
 * Copyright (C) 2021-2026 Philip Helger (www.helger.com)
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
package com.helger.photon.jdbc.security;

import java.sql.Timestamp;
import java.util.function.Function;
import java.util.function.Supplier;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.ThreadSafe;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.annotation.style.ReturnsMutableObject;
import com.helger.base.callback.CallbackList;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.equals.EqualsHelper;
import com.helger.base.id.factory.GlobalIDFactory;
import com.helger.base.numeric.mutable.MutableLong;
import com.helger.base.state.EChange;
import com.helger.base.state.ESuccess;
import com.helger.base.string.StringHelper;
import com.helger.base.wrapper.Wrapper;
import com.helger.collection.commons.CommonsLinkedHashMap;
import com.helger.collection.commons.ICommonsList;
import com.helger.collection.commons.ICommonsOrderedMap;
import com.helger.datetime.helper.PDTFactory;
import com.helger.db.api.helper.DBValueHelper;
import com.helger.db.jdbc.callback.ConstantPreparedStatementDataProvider;
import com.helger.db.jdbc.executor.DBExecutor;
import com.helger.db.jdbc.executor.DBResultRow;
import com.helger.photon.audit.AuditHelper;
import com.helger.photon.security.object.BusinessObjectHelper;
import com.helger.photon.security.user.IUser;
import com.helger.photon.security.user.IUserManager;
import com.helger.photon.security.usersettings.IUserSettingsManager;
import com.helger.photon.security.usersettings.IUserSettingsModificationCallback;
import com.helger.photon.security.usersettings.UserSettings;
import com.helger.photon.security.usersettings.UserSettingsHelper;

/**
 * JDBC based implementation of {@link IUserSettingsManager}. Each setting is stored in a separate
 * row of the table <code>secusersetting</code> with the primary key
 * <code>(userid, settingkey)</code>. The table is not created by this class - see
 * <code>docs/flyway/&lt;dialect&gt;/V4__user_settings.sql</code> in the ph-oton repository for the
 * DDL.<br>
 * Note: Oracle stores an empty string as <code>NULL</code>. An existing row with a
 * <code>NULL</code> value is therefore always read back as an empty string, on all databases.<br>
 * Note: setting keys are always stored in their unified form (trimmed, lower case ASCII - see
 * {@link UserSettingsHelper#getUnifiedKey(String)}), so the collation of the database has no
 * influence on the key comparison.
 *
 * @author Philip Helger
 * @since 10.10.0
 */
@ThreadSafe
public class UserSettingsManagerJDBC extends AbstractJDBCEnabledSecurityManager implements IUserSettingsManager
{
  private final String m_sTableName;
  private final IUserManager m_aUserMgr;
  private final CallbackList <IUserSettingsModificationCallback> m_aCallbacks = new CallbackList <> ();

  public UserSettingsManagerJDBC (@NonNull final Supplier <? extends DBExecutor> aDBExecSupplier,
                                  @NonNull final Function <String, String> aTableNameCustomizer,
                                  @NonNull final IUserManager aUserMgr)
  {
    super (aDBExecSupplier);
    ValueEnforcer.notNull (aUserMgr, "UserMgr");
    m_sTableName = aTableNameCustomizer.apply ("secusersetting");
    m_aUserMgr = aUserMgr;
  }

  /**
   * @return The name of the database table this class is operating on. Neither <code>null</code>
   *         nor empty.
   */
  @NonNull
  @Nonempty
  public final String getTableName ()
  {
    return m_sTableName;
  }

  @NonNull
  @ReturnsMutableObject
  public final CallbackList <IUserSettingsModificationCallback> userSettingsModificationCallbacks ()
  {
    return m_aCallbacks;
  }

  @NonNull
  private static String _getValue (@NonNull final DBResultRow aRow, final int nIndex)
  {
    // Oracle stores an empty string as NULL
    return StringHelper.getNotNull (aRow.getAsString (nIndex));
  }

  @Nullable
  private String _getUserSetting (@NonNull final DBExecutor aExecutor,
                                  @NonNull final String sUserID,
                                  @NonNull final String sKey)
  {
    final Wrapper <DBResultRow> aDBResult = new Wrapper <> ();
    aExecutor.querySingle ("SELECT settingvalue FROM " + m_sTableName + " WHERE userid=? AND settingkey=?",
                           new ConstantPreparedStatementDataProvider (sUserID, sKey),
                           aDBResult::set);
    return aDBResult.isNotSet () ? null : _getValue (aDBResult.get (), 0);
  }

  @Nullable
  public String getUserSetting (@Nullable final String sUserID, @Nullable final String sRawKey)
  {
    final String sKey = UserSettingsHelper.getUnifiedKey (sRawKey);
    if (StringHelper.isEmpty (sUserID) || sKey == null)
      return null;

    return _getUserSetting (newExecutor (), sUserID, sKey);
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsOrderedMap <String, String> getAllUserSettings (@Nullable final String sUserID)
  {
    final ICommonsOrderedMap <String, String> ret = new CommonsLinkedHashMap <> ();
    if (StringHelper.isNotEmpty (sUserID))
    {
      final ICommonsList <DBResultRow> aDBResult = newExecutor ().queryAll ("SELECT settingkey, settingvalue FROM " +
                                                                            m_sTableName +
                                                                            " WHERE userid=? ORDER BY settingkey",
                                                                            new ConstantPreparedStatementDataProvider (sUserID));
      if (aDBResult != null)
        for (final DBResultRow aRow : aDBResult)
          ret.put (aRow.getAsString (0), _getValue (aRow, 1));
    }
    return ret;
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

    if (StringHelper.isEmpty (sUserID) || m_aUserMgr.getUserOfID (sUserID) == null)
    {
      AuditHelper.onAuditModifyFailure (UserSettings.OT, "set", sUserID, sKey, "no-such-user");
      return EChange.UNCHANGED;
    }

    final Wrapper <EChange> aChange = new Wrapper <> (EChange.UNCHANGED);
    final DBExecutor aExecutor = newExecutor ();
    final ESuccess eSuccess = aExecutor.performInTransaction (() -> {
      final String sOldValue = _getUserSetting (aExecutor, sUserID, sKey);
      if (EqualsHelper.equals (sOldValue, sValue))
        return;

      final Timestamp aLastModDT = DBValueHelper.toTimestamp (PDTFactory.getCurrentLocalDateTime ());
      final String sLastModUserID = DBValueHelper.getTrimmedToLength (BusinessObjectHelper.getUserIDOrFallback (),
                                                                      GlobalIDFactory.STRING_ID_MAX_LENGTH);
      final String sDBUserID = DBValueHelper.getTrimmedToLength (sUserID, IUser.USER_ID_MAX_LENGTH);
      final long nAffected;
      if (sOldValue == null)
      {
        // Create new
        nAffected = aExecutor.insertOrUpdateOrDelete ("INSERT INTO " +
                                                      m_sTableName +
                                                      " (userid, settingkey, settingvalue, lastmoddt, lastmoduserid)" +
                                                      " VALUES (?, ?, ?, ?, ?)",
                                                      new ConstantPreparedStatementDataProvider (sDBUserID,
                                                                                                 sKey,
                                                                                                 sValue,
                                                                                                 aLastModDT,
                                                                                                 sLastModUserID));
      }
      else
      {
        // Update existing
        nAffected = aExecutor.insertOrUpdateOrDelete ("UPDATE " +
                                                      m_sTableName +
                                                      " SET settingvalue=?, lastmoddt=?, lastmoduserid=?" +
                                                      " WHERE userid=? AND settingkey=?",
                                                      new ConstantPreparedStatementDataProvider (sValue,
                                                                                                 aLastModDT,
                                                                                                 sLastModUserID,
                                                                                                 sDBUserID,
                                                                                                 sKey));
      }
      if (nAffected > 0)
        aChange.set (EChange.CHANGED);
    });
    if (eSuccess.isFailure ())
    {
      // DB error
      AuditHelper.onAuditModifyFailure (UserSettings.OT, "set", sUserID, sKey, sValue, "database-error");
      return EChange.UNCHANGED;
    }
    if (aChange.get ().isUnchanged ())
      return EChange.UNCHANGED;

    AuditHelper.onAuditModifySuccess (UserSettings.OT, "set", sUserID, sKey, sValue);

    // Execute callback as the very last action
    m_aCallbacks.forEach (aCB -> aCB.onUserSettingChanged (sUserID, sKey, sValue));

    return EChange.CHANGED;
  }

  @NonNull
  public EChange removeUserSetting (@Nullable final String sUserID, @Nullable final String sRawKey)
  {
    final String sKey = UserSettingsHelper.getUnifiedKey (sRawKey);
    if (StringHelper.isEmpty (sUserID) || sKey == null)
      return EChange.UNCHANGED;

    final MutableLong aDeleted = new MutableLong (-1);
    final DBExecutor aExecutor = newExecutor ();
    final ESuccess eSuccess = aExecutor.performInTransaction (() -> {
      final long nDeleted = aExecutor.insertOrUpdateOrDelete ("DELETE FROM " +
                                                              m_sTableName +
                                                              " WHERE userid=? AND settingkey=?",
                                                              new ConstantPreparedStatementDataProvider (sUserID,
                                                                                                         sKey));
      aDeleted.set (nDeleted);
    });
    if (eSuccess.isFailure ())
    {
      // DB error
      AuditHelper.onAuditModifyFailure (UserSettings.OT, "remove", sUserID, sKey, "database-error");
      return EChange.UNCHANGED;
    }
    if (aDeleted.is0 ())
      return EChange.UNCHANGED;

    AuditHelper.onAuditModifySuccess (UserSettings.OT, "remove", sUserID, sKey);

    // Execute callback as the very last action
    m_aCallbacks.forEach (aCB -> aCB.onUserSettingRemoved (sUserID, sKey));

    return EChange.CHANGED;
  }

  @NonNull
  public EChange removeAllUserSettings (@Nullable final String sUserID)
  {
    if (StringHelper.isEmpty (sUserID))
      return EChange.UNCHANGED;

    final MutableLong aDeleted = new MutableLong (-1);
    final DBExecutor aExecutor = newExecutor ();
    final ESuccess eSuccess = aExecutor.performInTransaction (() -> {
      final long nDeleted = aExecutor.insertOrUpdateOrDelete ("DELETE FROM " + m_sTableName + " WHERE userid=?",
                                                              new ConstantPreparedStatementDataProvider (sUserID));
      aDeleted.set (nDeleted);
    });
    if (eSuccess.isFailure ())
    {
      // DB error
      AuditHelper.onAuditModifyFailure (UserSettings.OT, "remove-all", sUserID, "database-error");
      return EChange.UNCHANGED;
    }
    if (aDeleted.is0 ())
      return EChange.UNCHANGED;

    AuditHelper.onAuditModifySuccess (UserSettings.OT, "remove-all", sUserID);

    // Execute callback as the very last action
    m_aCallbacks.forEach (aCB -> aCB.onAllUserSettingsRemoved (sUserID));

    return EChange.CHANGED;
  }
}
