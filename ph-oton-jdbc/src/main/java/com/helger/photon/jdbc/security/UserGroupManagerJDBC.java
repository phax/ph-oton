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

import java.util.Map;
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
import com.helger.base.id.factory.GlobalIDFactory;
import com.helger.base.numeric.mutable.MutableBoolean;
import com.helger.base.numeric.mutable.MutableLong;
import com.helger.base.state.EChange;
import com.helger.base.state.ESuccess;
import com.helger.base.string.StringHelper;
import com.helger.base.wrapper.Wrapper;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.CommonsHashSet;
import com.helger.collection.commons.CommonsLinkedHashSet;
import com.helger.collection.commons.ICommonsList;
import com.helger.collection.commons.ICommonsOrderedSet;
import com.helger.collection.commons.ICommonsSet;
import com.helger.datetime.helper.PDTFactory;
import com.helger.db.api.helper.DBValueHelper;
import com.helger.db.jdbc.callback.ConstantPreparedStatementDataProvider;
import com.helger.db.jdbc.executor.DBExecutor;
import com.helger.db.jdbc.executor.DBResultRow;
import com.helger.photon.audit.AuditHelper;
import com.helger.photon.security.CSecurity;
import com.helger.photon.security.object.BusinessObjectHelper;
import com.helger.photon.security.object.StubObject;
import com.helger.photon.security.role.IRoleManager;
import com.helger.photon.security.user.IUserManager;
import com.helger.photon.security.usergroup.IUserGroup;
import com.helger.photon.security.usergroup.IUserGroupManager;
import com.helger.photon.security.usergroup.IUserGroupModificationCallback;
import com.helger.photon.security.usergroup.UserGroup;
import com.helger.photon.security.usergroup.UserGroupManager;

/**
 * Implementation of {@link IUserGroupManager} for JDBC backends.
 *
 * @author Philip Helger
 */
@ThreadSafe
public class UserGroupManagerJDBC extends AbstractJDBCEnabledSecurityManager implements IUserGroupManager
{
  private final String m_sTableName;
  private final IUserManager m_aUserMgr;
  private final IRoleManager m_aRoleMgr;
  private final CallbackList <IUserGroupModificationCallback> m_aCallbacks = new CallbackList <> ();

  public UserGroupManagerJDBC (@NonNull final Supplier <? extends DBExecutor> aDBExecSupplier,
                               @NonNull final Function <String, String> aTableNameCustomizer,
                               @NonNull final IUserManager aUserMgr,
                               @NonNull final IRoleManager aRoleMgr)
  {
    super (aDBExecSupplier);
    m_sTableName = aTableNameCustomizer.apply ("secusergroup");
    m_aUserMgr = ValueEnforcer.notNull (aUserMgr, "UserManager");
    m_aRoleMgr = ValueEnforcer.notNull (aRoleMgr, "RoleManager");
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
  public final IUserManager getUserManager ()
  {
    return m_aUserMgr;
  }

  @NonNull
  public final IRoleManager getRoleManager ()
  {
    return m_aRoleMgr;
  }

  @NonNull
  @ReturnsMutableCopy
  private ICommonsList <IUserGroup> _getAllWhere (@Nullable final String sCondition,
                                                  @Nullable final ConstantPreparedStatementDataProvider aDataProvider)
  {
    final ICommonsList <IUserGroup> ret = new CommonsArrayList <> ();
    final ICommonsList <DBResultRow> aDBResult;
    String sSQL = "SELECT id, creationdt, creationuserid, lastmoddt, lastmoduserid, deletedt, deleteuserid, attrs," +
                  " name, description, userids, roleids" +
                  " FROM " +
                  m_sTableName;
    if (StringHelper.isNotEmpty (sCondition))
    {
      // Condition present
      sSQL += " WHERE " + sCondition;
      if (aDataProvider != null)
        aDBResult = newExecutor ().queryAll (sSQL, aDataProvider);
      else
        aDBResult = newExecutor ().queryAll (sSQL);
    }
    else
    {
      // Simply all
      aDBResult = newExecutor ().queryAll (sSQL);
    }

    if (aDBResult != null)
      for (final DBResultRow aRow : aDBResult)
      {
        final StubObject aStub = new StubObject (aRow.getAsString (0),
                                                 aRow.getAsLocalDateTime (1),
                                                 aRow.getAsString (2),
                                                 aRow.getAsLocalDateTime (3),
                                                 aRow.getAsString (4),
                                                 aRow.getAsLocalDateTime (5),
                                                 aRow.getAsString (6),
                                                 attrsToMap (aRow.getAsString (7)));
        final UserGroup aUserGroup = new UserGroup (aStub, aRow.getAsString (8), aRow.getAsString (9));
        aUserGroup.assignUsers (idsToSet (aRow.getAsString (10)));
        aUserGroup.assignRoles (idsToSet (aRow.getAsString (11)));
        ret.add (aUserGroup);
      }
    return ret;
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <IUserGroup> getAll ()
  {
    return _getAllWhere (null, null);
  }

  public boolean containsWithID (@Nullable final String sID)
  {
    if (StringHelper.isEmpty (sID))
      return false;

    final long nCount = newExecutor ().queryCount ("SELECT COUNT(*) FROM " + m_sTableName + " WHERE id=?",
                                                   new ConstantPreparedStatementDataProvider (sID));
    return nCount > 0;
  }

  public boolean containsAllIDs (@Nullable final Iterable <String> aIDs)
  {
    if (aIDs != null)
    {
      // Make unique, maintain order
      final ICommonsOrderedSet <String> aUniqueIDs = new CommonsLinkedHashSet <> (aIDs);
      final int nIDCount = aUniqueIDs.size ();
      if (nIDCount == 1)
        return containsWithID (aUniqueIDs.getFirstOrNull ());

      if (nIDCount > 0)
      {
        final StringBuilder aCond = new StringBuilder (nIDCount * 2);
        for (int i = 0; i < nIDCount; ++i)
        {
          if (i > 0)
            aCond.append (',');
          aCond.append ('?');
        }

        final long nCount = newExecutor ().queryCount ("SELECT COUNT(*) FROM " +
                                                       m_sTableName +
                                                       " WHERE id IN (" +
                                                       aCond.toString () +
                                                       ")",
                                                       new ConstantPreparedStatementDataProvider (aUniqueIDs));
        return nCount == nIDCount;
      }
    }
    return true;
  }

  public void createDefaultsForTest ()
  {
    // Administrators user group
    UserGroup aUG = getUserGroupOfID (CSecurity.USERGROUP_ADMINISTRATORS_ID);
    if (aUG == null)
    {
      aUG = UserGroupManager.createDefaultUserGroupAdministrators ();
      _internalCreateItem (aUG);
    }
    if (m_aUserMgr.containsWithID (CSecurity.USER_ADMINISTRATOR_ID) && !aUG.containsUserID (CSecurity.USER_ADMINISTRATOR_ID))
      assignUserToUserGroup (aUG.getID (), CSecurity.USER_ADMINISTRATOR_ID);
    if (m_aRoleMgr.containsWithID (CSecurity.ROLE_ADMINISTRATOR_ID) && !aUG.containsRoleID (CSecurity.ROLE_ADMINISTRATOR_ID))
      assignRoleToUserGroup (aUG.getID (), CSecurity.ROLE_ADMINISTRATOR_ID);

    // Users user group
    aUG = getUserGroupOfID (CSecurity.USERGROUP_USERS_ID);
    if (aUG == null)
    {
      aUG = UserGroupManager.createDefaultUserGroupUsers ();
      _internalCreateItem (aUG);
    }
    if (m_aUserMgr.containsWithID (CSecurity.USER_USER_ID) && !aUG.containsUserID (CSecurity.USER_USER_ID))
      assignUserToUserGroup (aUG.getID (), CSecurity.USER_USER_ID);
    if (m_aRoleMgr.containsWithID (CSecurity.ROLE_USER_ID) && !aUG.containsRoleID (CSecurity.ROLE_USER_ID))
      assignRoleToUserGroup (aUG.getID (), CSecurity.ROLE_USER_ID);

    // Guests user group
    aUG = getUserGroupOfID (CSecurity.USERGROUP_GUESTS_ID);
    if (aUG == null)
    {
      aUG = UserGroupManager.createDefaultUserGroupGuests ();
      _internalCreateItem (aUG);
    }
    if (m_aUserMgr.containsWithID (CSecurity.USER_GUEST_ID) && !aUG.containsUserID (CSecurity.USER_GUEST_ID))
      assignUserToUserGroup (aUG.getID (), CSecurity.USER_GUEST_ID);
    // no role for this user group
  }

  @NonNull
  @ReturnsMutableObject
  public CallbackList <IUserGroupModificationCallback> userGroupModificationCallbacks ()
  {
    return m_aCallbacks;
  }

  @NonNull
  private ESuccess _internalCreateItem (@NonNull final UserGroup aUserGroup)
  {
    final DBExecutor aExecutor = newExecutor ();
    return aExecutor.performInTransaction (() -> {
      // Create new
      final long nCreated = aExecutor.insertOrUpdateOrDelete ("INSERT INTO " +
                                                              m_sTableName +
                                                              " (id, creationdt, creationuserid, lastmoddt, lastmoduserid, deletedt, deleteuserid, attrs," +
                                                              " name, description, userids, roleids)" +
                                                              " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                                                              new ConstantPreparedStatementDataProvider (DBValueHelper.getTrimmedToLength (aUserGroup.getID (),
                                                                                                                                           IUserGroup.USER_GROUP_ID_MAX_LENGTH),
                                                                                                         DBValueHelper.toTimestamp (aUserGroup.getCreationDateTime ()),
                                                                                                         DBValueHelper.getTrimmedToLength (aUserGroup.getCreationUserID (),
                                                                                                                                           GlobalIDFactory.STRING_ID_MAX_LENGTH),
                                                                                                         DBValueHelper.toTimestamp (aUserGroup.getLastModificationDateTime ()),
                                                                                                         DBValueHelper.getTrimmedToLength (aUserGroup.getLastModificationUserID (),
                                                                                                                                           GlobalIDFactory.STRING_ID_MAX_LENGTH),
                                                                                                         DBValueHelper.toTimestamp (aUserGroup.getDeletionDateTime ()),
                                                                                                         DBValueHelper.getTrimmedToLength (aUserGroup.getDeletionUserID (),
                                                                                                                                           GlobalIDFactory.STRING_ID_MAX_LENGTH),
                                                                                                         attrsToString (aUserGroup.attrs ()),
                                                                                                         DBValueHelper.getTrimmedToLength (aUserGroup.getName (),
                                                                                                                                           IUserGroup.USER_GROUP_NAME_MAX_LENGTH),
                                                                                                         aUserGroup.getDescription (),
                                                                                                         idsToString (aUserGroup.getAllContainedUserIDs ()),
                                                                                                         idsToString (aUserGroup.getAllContainedRoleIDs ())));
      if (nCreated != 1)
        throw new IllegalStateException ("Failed to create new DB entry (" + nCreated + ")");
    });
  }

  @Nullable
  public UserGroup internalCreateNewUserGroup (@NonNull final UserGroup aUserGroup,
                                               final boolean bPredefined,
                                               final boolean bRunCallback)
  {
    // Store
    if (_internalCreateItem (aUserGroup).isFailure ())
    {
      AuditHelper.onAuditCreateFailure (UserGroup.OT,
                                        aUserGroup.getID (),
                                        aUserGroup.getName (),
                                        aUserGroup.getDescription (),
                                        aUserGroup.attrs (),
                                        bPredefined ? "predefined" : "custom",
                                        "database-error");
      return null;
    }

    AuditHelper.onAuditCreateSuccess (UserGroup.OT,
                                      aUserGroup.getID (),
                                      aUserGroup.getName (),
                                      aUserGroup.getDescription (),
                                      aUserGroup.attrs (),
                                      bPredefined ? "predefined" : "custom");

    if (bRunCallback)
    {
      // Execute callback as the very last action
      m_aCallbacks.forEach (aCB -> aCB.onUserGroupCreated (aUserGroup, bPredefined));
    }

    return aUserGroup;
  }

  @Nullable
  public IUserGroup createNewUserGroup (@NonNull @Nonempty final String sName,
                                        @Nullable final String sDescription,
                                        @Nullable final Map <String, String> aCustomAttrs)
  {
    // Create user group
    final UserGroup aUserGroup = new UserGroup (sName, sDescription, aCustomAttrs);
    return internalCreateNewUserGroup (aUserGroup, false, true);
  }

  @Nullable
  public IUserGroup createPredefinedUserGroup (@NonNull @Nonempty final String sID,
                                               @NonNull @Nonempty final String sName,
                                               @Nullable final String sDescription,
                                               @Nullable final Map <String, String> aCustomAttrs)
  {
    // Create user group
    final UserGroup aUserGroup = new UserGroup (StubObject.createForCurrentUserAndID (sID, aCustomAttrs),
                                                sName,
                                                sDescription);
    return internalCreateNewUserGroup (aUserGroup, true, true);
  }

  @NonNull
  public EChange deleteUserGroup (@Nullable final String sUserGroupID)
  {
    if (StringHelper.isEmpty (sUserGroupID))
      return EChange.UNCHANGED;

    final MutableLong aUpdated = new MutableLong (-1);
    final DBExecutor aExecutor = newExecutor ();
    final ESuccess eSuccess = aExecutor.performInTransaction (() -> {
      // Update existing
      final long nUpdated = aExecutor.insertOrUpdateOrDelete ("UPDATE " +
                                                              m_sTableName +
                                                              " SET deletedt=?, deleteuserid=? WHERE id=?",
                                                              new ConstantPreparedStatementDataProvider (DBValueHelper.toTimestamp (PDTFactory.getCurrentLocalDateTime ()),
                                                                                                         DBValueHelper.getTrimmedToLength (BusinessObjectHelper.getUserIDOrFallback (),
                                                                                                                                           GlobalIDFactory.STRING_ID_MAX_LENGTH),
                                                                                                         DBValueHelper.getTrimmedToLength (sUserGroupID,
                                                                                                                                           IUserGroup.USER_GROUP_ID_MAX_LENGTH)));
      aUpdated.set (nUpdated);
    });

    if (eSuccess.isFailure ())
    {
      // DB error
      AuditHelper.onAuditDeleteFailure (UserGroup.OT, sUserGroupID, "database-error");
      return EChange.UNCHANGED;
    }

    if (aUpdated.is0 ())
    {
      // No such user ID
      AuditHelper.onAuditDeleteFailure (UserGroup.OT, sUserGroupID, "no-such-id");
      return EChange.UNCHANGED;
    }

    AuditHelper.onAuditDeleteSuccess (UserGroup.OT, sUserGroupID);

    // Execute callback as the very last action
    m_aCallbacks.forEach (aCB -> aCB.onUserGroupDeleted (sUserGroupID));

    return EChange.CHANGED;
  }

  @NonNull
  public EChange undeleteUserGroup (@Nullable final String sUserGroupID)
  {
    if (StringHelper.isEmpty (sUserGroupID))
      return EChange.UNCHANGED;

    final MutableLong aUpdated = new MutableLong (-1);
    final DBExecutor aExecutor = newExecutor ();
    final ESuccess eSuccess = aExecutor.performInTransaction (() -> {
      // Update existing
      final long nUpdated = aExecutor.insertOrUpdateOrDelete ("UPDATE " +
                                                              m_sTableName +
                                                              " SET lastmoddt=?, lastmoduserid=?, deletedt=NULL, deleteuserid=NULL WHERE id=?",
                                                              new ConstantPreparedStatementDataProvider (DBValueHelper.toTimestamp (PDTFactory.getCurrentLocalDateTime ()),
                                                                                                         DBValueHelper.getTrimmedToLength (BusinessObjectHelper.getUserIDOrFallback (),
                                                                                                                                           GlobalIDFactory.STRING_ID_MAX_LENGTH),
                                                                                                         DBValueHelper.getTrimmedToLength (sUserGroupID,
                                                                                                                                           IUserGroup.USER_GROUP_ID_MAX_LENGTH)));
      aUpdated.set (nUpdated);
    });

    if (eSuccess.isFailure ())
    {
      // DB error
      AuditHelper.onAuditUndeleteFailure (UserGroup.OT, sUserGroupID, "database-error");
      return EChange.UNCHANGED;
    }

    if (aUpdated.is0 ())
    {
      // No such user ID
      AuditHelper.onAuditUndeleteFailure (UserGroup.OT, sUserGroupID, "no-such-id");
      return EChange.UNCHANGED;
    }

    AuditHelper.onAuditUndeleteSuccess (UserGroup.OT, sUserGroupID);

    // Execute callback as the very last action
    m_aCallbacks.forEach (aCB -> aCB.onUserGroupUndeleted (sUserGroupID));

    return EChange.CHANGED;
  }

  @Nullable
  public UserGroup getUserGroupOfID (@Nullable final String sUserGroupID)
  {
    if (StringHelper.isEmpty (sUserGroupID))
      return null;

    final Wrapper <DBResultRow> aDBResult = new Wrapper <> ();
    newExecutor ().querySingle ("SELECT creationdt, creationuserid, lastmoddt, lastmoduserid, deletedt, deleteuserid, attrs," +
                                " name, description, userids, roleids" +
                                " FROM " +
                                m_sTableName +
                                " WHERE id=?",
                                new ConstantPreparedStatementDataProvider (sUserGroupID),
                                aDBResult::set);
    if (aDBResult.isNotSet ())
      return null;

    final DBResultRow aRow = aDBResult.get ();
    final StubObject aStub = new StubObject (sUserGroupID,
                                             aRow.getAsLocalDateTime (0),
                                             aRow.getAsString (1),
                                             aRow.getAsLocalDateTime (2),
                                             aRow.getAsString (3),
                                             aRow.getAsLocalDateTime (4),
                                             aRow.getAsString (5),
                                             attrsToMap (aRow.getAsString (6)));
    final UserGroup aUserGroup = new UserGroup (aStub, aRow.getAsString (7), aRow.getAsString (8));
    aUserGroup.assignUsers (idsToSet (aRow.getAsString (9)));
    aUserGroup.assignRoles (idsToSet (aRow.getAsString (10)));
    return aUserGroup;
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <IUserGroup> getAllActiveUserGroups ()
  {
    return _getAllWhere ("deletedt IS NULL", null);
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <IUserGroup> getAllDeletedUserGroups ()
  {
    return _getAllWhere ("deletedt IS NOT NULL", null);
  }

  @NonNull
  public EChange renameUserGroup (@Nullable final String sUserGroupID, @NonNull @Nonempty final String sNewName)
  {
    if (StringHelper.isEmpty (sUserGroupID))
      return EChange.UNCHANGED;

    final MutableLong aUpdated = new MutableLong (-1);
    final DBExecutor aExecutor = newExecutor ();
    final ESuccess eSuccess = aExecutor.performInTransaction (() -> {
      // Update existing
      final long nUpdated = aExecutor.insertOrUpdateOrDelete ("UPDATE " +
                                                              m_sTableName +
                                                              " SET name=?, lastmoddt=?, lastmoduserid=? WHERE id=?",
                                                              new ConstantPreparedStatementDataProvider (sNewName,
                                                                                                         DBValueHelper.toTimestamp (PDTFactory.getCurrentLocalDateTime ()),
                                                                                                         DBValueHelper.getTrimmedToLength (BusinessObjectHelper.getUserIDOrFallback (),
                                                                                                                                           GlobalIDFactory.STRING_ID_MAX_LENGTH),
                                                                                                         DBValueHelper.getTrimmedToLength (sUserGroupID,
                                                                                                                                           IUserGroup.USER_GROUP_ID_MAX_LENGTH)));
      aUpdated.set (nUpdated);
    });

    if (eSuccess.isFailure ())
    {
      // DB error
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "set-name", sUserGroupID, sNewName, "database-error");
      return EChange.UNCHANGED;
    }

    if (aUpdated.is0 ())
    {
      // No such user group ID
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "set-name", sUserGroupID, "no-such-id");
      return EChange.UNCHANGED;
    }
    AuditHelper.onAuditModifySuccess (UserGroup.OT, "set-name", sUserGroupID, sNewName);

    // Execute callback as the very last action
    m_aCallbacks.forEach (aCB -> aCB.onUserGroupRenamed (sUserGroupID));

    return EChange.CHANGED;
  }

  @NonNull
  public EChange setUserGroupData (@Nullable final String sUserGroupID,
                                   @NonNull @Nonempty final String sNewName,
                                   @Nullable final String sNewDescription,
                                   @Nullable final Map <String, String> aNewCustomAttrs)
  {
    if (StringHelper.isEmpty (sUserGroupID))
      return EChange.UNCHANGED;

    final MutableLong aUpdated = new MutableLong (-1);
    final DBExecutor aExecutor = newExecutor ();
    final ESuccess eSuccess = aExecutor.performInTransaction (() -> {
      // Update existing
      final long nUpdated = aExecutor.insertOrUpdateOrDelete ("UPDATE " +
                                                              m_sTableName +
                                                              " SET name=?, description=?, attrs=?, lastmoddt=?, lastmoduserid=? WHERE id=?",
                                                              new ConstantPreparedStatementDataProvider (sNewName,
                                                                                                         sNewDescription,
                                                                                                         attrsToString (aNewCustomAttrs),
                                                                                                         DBValueHelper.toTimestamp (PDTFactory.getCurrentLocalDateTime ()),
                                                                                                         DBValueHelper.getTrimmedToLength (BusinessObjectHelper.getUserIDOrFallback (),
                                                                                                                                           GlobalIDFactory.STRING_ID_MAX_LENGTH),
                                                                                                         DBValueHelper.getTrimmedToLength (sUserGroupID,
                                                                                                                                           IUserGroup.USER_GROUP_ID_MAX_LENGTH)));
      aUpdated.set (nUpdated);
    });

    if (eSuccess.isFailure ())
    {
      // DB error
      AuditHelper.onAuditModifyFailure (UserGroup.OT,
                                        "set-all",
                                        sUserGroupID,
                                        sNewName,
                                        sNewDescription,
                                        aNewCustomAttrs,
                                        "database-error");
      return EChange.UNCHANGED;
    }

    if (aUpdated.is0 ())
    {
      // No such user group ID
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "set-all", sUserGroupID, "no-such-id");
      return EChange.UNCHANGED;
    }

    AuditHelper.onAuditModifySuccess (UserGroup.OT,
                                      "set-all",
                                      sUserGroupID,
                                      sNewName,
                                      sNewDescription,
                                      aNewCustomAttrs);

    // Execute callback as the very last action
    m_aCallbacks.forEach (aCB -> aCB.onUserGroupUpdated (sUserGroupID));

    return EChange.CHANGED;
  }

  @NonNull
  public EChange assignUserToUserGroup (@Nullable final String sUserGroupID, @NonNull @Nonempty final String sUserID)
  {
    ValueEnforcer.notEmpty (sUserID, "UserID");
    if (StringHelper.isEmpty (sUserGroupID))
      return EChange.UNCHANGED;

    final MutableBoolean aWasAdded = new MutableBoolean (false);
    final MutableLong aUpdated = new MutableLong (-1);
    final DBExecutor aExecutor = newExecutor ();
    final ESuccess eSuccess = aExecutor.performInTransaction (() -> {
      // Get existing users
      final Wrapper <DBResultRow> aDBResult = new Wrapper <> ();
      aExecutor.querySingle ("SELECT userids FROM " + m_sTableName + " WHERE id=?",
                             new ConstantPreparedStatementDataProvider (sUserGroupID),
                             aDBResult::set);
      ICommonsSet <String> aAssignedIDs = aDBResult.isNotSet () ? null : idsToSet (aDBResult.get ().getAsString (0));
      if (aAssignedIDs == null)
        aAssignedIDs = new CommonsHashSet <> ();

      if (aAssignedIDs.add (sUserID))
      {
        aWasAdded.set (true);

        // Update existing
        final long nUpdated = aExecutor.insertOrUpdateOrDelete ("UPDATE " +
                                                                m_sTableName +
                                                                " SET userids=?, lastmoddt=?, lastmoduserid=? WHERE id=?",
                                                                new ConstantPreparedStatementDataProvider (idsToString (aAssignedIDs),
                                                                                                           DBValueHelper.toTimestamp (PDTFactory.getCurrentLocalDateTime ()),
                                                                                                           DBValueHelper.getTrimmedToLength (BusinessObjectHelper.getUserIDOrFallback (),
                                                                                                                                             GlobalIDFactory.STRING_ID_MAX_LENGTH),
                                                                                                           DBValueHelper.getTrimmedToLength (sUserGroupID,
                                                                                                                                             IUserGroup.USER_GROUP_ID_MAX_LENGTH)));
        aUpdated.set (nUpdated);
      }
    });

    if (eSuccess.isFailure ())
    {
      // DB error
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "assign-user", sUserGroupID, sUserID, "database-error");
      return EChange.UNCHANGED;
    }

    if (!aWasAdded.booleanValue ())
    {
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "assign-user", sUserGroupID, sUserID, "already-assigned");
      return EChange.UNCHANGED;
    }

    if (aUpdated.is0 ())
    {
      // No such user group ID
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "assign-user", sUserGroupID, "no-such-id");
      return EChange.UNCHANGED;
    }

    AuditHelper.onAuditModifySuccess (UserGroup.OT, "assign-user", sUserGroupID, sUserID);

    // Execute callback as the very last action
    m_aCallbacks.forEach (aCB -> aCB.onUserGroupUserAssignment (sUserGroupID, sUserID, true));

    return EChange.CHANGED;
  }

  @NonNull
  public EChange unassignUserFromUserGroup (@Nullable final String sUserGroupID, @Nullable final String sUserID)
  {
    if (StringHelper.isEmpty (sUserGroupID))
      return EChange.UNCHANGED;
    if (StringHelper.isEmpty (sUserID))
      return EChange.UNCHANGED;

    final MutableBoolean aWasRemoved = new MutableBoolean (false);
    final MutableLong aUpdated = new MutableLong (-1);
    final DBExecutor aExecutor = newExecutor ();
    final ESuccess eSuccess = aExecutor.performInTransaction (() -> {
      // Get existing users
      final Wrapper <DBResultRow> aDBResult = new Wrapper <> ();
      aExecutor.querySingle ("SELECT userids FROM " + m_sTableName + " WHERE id=?",
                             new ConstantPreparedStatementDataProvider (sUserGroupID),
                             aDBResult::set);
      final ICommonsSet <String> aAssignedIDs = aDBResult.isNotSet () ? null
                                                                      : idsToSet (aDBResult.get ().getAsString (0));

      if (aAssignedIDs != null && aAssignedIDs.remove (sUserID))
      {
        aWasRemoved.set (true);

        // Update existing
        final long nUpdated = aExecutor.insertOrUpdateOrDelete ("UPDATE " +
                                                                m_sTableName +
                                                                " SET userids=?, lastmoddt=?, lastmoduserid=? WHERE id=?",
                                                                new ConstantPreparedStatementDataProvider (idsToString (aAssignedIDs),
                                                                                                           DBValueHelper.toTimestamp (PDTFactory.getCurrentLocalDateTime ()),
                                                                                                           DBValueHelper.getTrimmedToLength (BusinessObjectHelper.getUserIDOrFallback (),
                                                                                                                                             GlobalIDFactory.STRING_ID_MAX_LENGTH),
                                                                                                           DBValueHelper.getTrimmedToLength (sUserGroupID,
                                                                                                                                             IUserGroup.USER_GROUP_ID_MAX_LENGTH)));
        aUpdated.set (nUpdated);
      }
    });

    if (eSuccess.isFailure ())
    {
      // DB error
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "unassign-user", sUserGroupID, sUserID, "database-error");
      return EChange.UNCHANGED;
    }

    if (!aWasRemoved.booleanValue ())
    {
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "unassign-user", sUserGroupID, sUserID, "not-assigned");
      return EChange.UNCHANGED;
    }

    if (aUpdated.is0 ())
    {
      // No such user group ID
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "unassign-user", sUserGroupID, "no-such-id");
      return EChange.UNCHANGED;
    }

    AuditHelper.onAuditModifySuccess (UserGroup.OT, "unassign-user", sUserGroupID, sUserID);

    // Execute callback as the very last action
    m_aCallbacks.forEach (aCB -> aCB.onUserGroupUserAssignment (sUserGroupID, sUserID, false));

    return EChange.CHANGED;
  }

  @NonNull
  public EChange unassignUserFromAllUserGroups (@Nullable final String sUserID)
  {
    if (StringHelper.isEmpty (sUserID))
      return EChange.UNCHANGED;

    final ICommonsList <String> aAffectedUserGroups = new CommonsArrayList <> ();
    final MutableLong aUpdated = new MutableLong (-1);
    final DBExecutor aExecutor = newExecutor ();
    final ESuccess eSuccess = aExecutor.performInTransaction (() -> {
      // Get all existing assignments
      final ICommonsList <DBResultRow> aRows = aExecutor.queryAll ("SELECT id, userids FROM " + m_sTableName);
      for (final DBResultRow aRow : aRows)
      {
        final String sUserGroupID = aRow.getAsString (0);
        final String sAssignedIDs = aRow.getAsString (1);
        final ICommonsSet <String> aAssignedIDs = idsToSet (sAssignedIDs);
        if (aAssignedIDs != null && aAssignedIDs.remove (sUserID))
        {
          aAffectedUserGroups.add (sUserGroupID);

          // Update existing
          final long nUpdated = aExecutor.insertOrUpdateOrDelete ("UPDATE " +
                                                                  m_sTableName +
                                                                  " SET userids=?, lastmoddt=?, lastmoduserid=? WHERE id=?",
                                                                  new ConstantPreparedStatementDataProvider (idsToString (aAssignedIDs),
                                                                                                             DBValueHelper.toTimestamp (PDTFactory.getCurrentLocalDateTime ()),
                                                                                                             DBValueHelper.getTrimmedToLength (BusinessObjectHelper.getUserIDOrFallback (),
                                                                                                                                               GlobalIDFactory.STRING_ID_MAX_LENGTH),
                                                                                                             DBValueHelper.getTrimmedToLength (sUserGroupID,
                                                                                                                                               IUserGroup.USER_GROUP_ID_MAX_LENGTH)));
          aUpdated.inc (nUpdated);
        }
      }
    });

    if (eSuccess.isFailure ())
    {
      // DB error
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "unassign-user-from-all-usergroups", sUserID, "database-error");
      return EChange.UNCHANGED;
    }

    if (aAffectedUserGroups.isEmpty ())
    {
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "unassign-user-from-all-usergroups", sUserID, "not-assigned");
      return EChange.UNCHANGED;
    }

    AuditHelper.onAuditModifySuccess (UserGroup.OT, "unassign-user-from-all-usergroups", sUserID);

    // Execute callback as the very last action
    for (final String sUserGroupID : aAffectedUserGroups)
      m_aCallbacks.forEach (aCB -> aCB.onUserGroupUserAssignment (sUserGroupID, sUserID, false));

    return EChange.CHANGED;
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <IUserGroup> getAllUserGroupsWithAssignedUser (@Nullable final String sUserID)
  {
    if (StringHelper.isEmpty (sUserID))
      return new CommonsArrayList <> ();

    // Limit from the SQL point as much as possible and filter the results here
    return _getAllWhere ("userids LIKE ?", new ConstantPreparedStatementDataProvider ("%" + sUserID + "%")).getAll (
                                                                                                                    aUserGroup -> aUserGroup.containsUserID (sUserID));
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <String> getAllUserGroupIDsWithAssignedUser (@Nullable final String sUserID)
  {
    if (StringHelper.isEmpty (sUserID))
      return new CommonsArrayList <> ();

    return getAllUserGroupsWithAssignedUser (sUserID).getAllMapped (IUserGroup::getID);
  }

  @NonNull
  public EChange assignRoleToUserGroup (@Nullable final String sUserGroupID, @NonNull @Nonempty final String sRoleID)
  {
    ValueEnforcer.notEmpty (sRoleID, "RoleID");
    if (StringHelper.isEmpty (sUserGroupID))
      return EChange.UNCHANGED;

    final MutableBoolean aWasAdded = new MutableBoolean (false);
    final MutableLong aUpdated = new MutableLong (-1);
    final DBExecutor aExecutor = newExecutor ();
    final ESuccess eSuccess = aExecutor.performInTransaction (() -> {
      // Get existing users
      final Wrapper <DBResultRow> aDBResult = new Wrapper <> ();
      aExecutor.querySingle ("SELECT roleids FROM " + m_sTableName + " WHERE id=?",
                             new ConstantPreparedStatementDataProvider (sUserGroupID),
                             aDBResult::set);
      ICommonsSet <String> aAssignedIDs = aDBResult.isNotSet () ? null : idsToSet (aDBResult.get ().getAsString (0));
      if (aAssignedIDs == null)
        aAssignedIDs = new CommonsHashSet <> ();

      if (aAssignedIDs.add (sRoleID))
      {
        aWasAdded.set (true);

        // Update existing
        final long nUpdated = aExecutor.insertOrUpdateOrDelete ("UPDATE " +
                                                                m_sTableName +
                                                                " SET roleids=?, lastmoddt=?, lastmoduserid=? WHERE id=?",
                                                                new ConstantPreparedStatementDataProvider (idsToString (aAssignedIDs),
                                                                                                           DBValueHelper.toTimestamp (PDTFactory.getCurrentLocalDateTime ()),
                                                                                                           DBValueHelper.getTrimmedToLength (BusinessObjectHelper.getUserIDOrFallback (),
                                                                                                                                             GlobalIDFactory.STRING_ID_MAX_LENGTH),
                                                                                                           DBValueHelper.getTrimmedToLength (sUserGroupID,
                                                                                                                                             IUserGroup.USER_GROUP_ID_MAX_LENGTH)));
        aUpdated.set (nUpdated);
      }
    });

    if (eSuccess.isFailure ())
    {
      // DB error
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "assign-role", sUserGroupID, sRoleID, "database-error");
      return EChange.UNCHANGED;
    }

    if (!aWasAdded.booleanValue ())
    {
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "assign-role", sUserGroupID, sRoleID, "already-assigned");
      return EChange.UNCHANGED;
    }

    if (aUpdated.is0 ())
    {
      // No such user group ID
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "assign-role", sUserGroupID, "no-such-id");
      return EChange.UNCHANGED;
    }

    AuditHelper.onAuditModifySuccess (UserGroup.OT, "assign-role", sUserGroupID, sRoleID);

    // Execute callback as the very last action
    m_aCallbacks.forEach (aCB -> aCB.onUserGroupRoleAssignment (sUserGroupID, sRoleID, true));

    return EChange.CHANGED;
  }

  @NonNull
  public EChange unassignRoleFromUserGroup (@Nullable final String sUserGroupID, @Nullable final String sRoleID)
  {
    if (StringHelper.isEmpty (sUserGroupID))
      return EChange.UNCHANGED;
    if (StringHelper.isEmpty (sRoleID))
      return EChange.UNCHANGED;

    final MutableBoolean aWasRemoved = new MutableBoolean (false);
    final MutableLong aUpdated = new MutableLong (-1);
    final DBExecutor aExecutor = newExecutor ();
    final ESuccess eSuccess = aExecutor.performInTransaction (() -> {
      // Get existing users
      final Wrapper <DBResultRow> aDBResult = new Wrapper <> ();
      aExecutor.querySingle ("SELECT roleids FROM " + m_sTableName + " WHERE id=?",
                             new ConstantPreparedStatementDataProvider (sUserGroupID),
                             aDBResult::set);
      final ICommonsSet <String> aAssignedIDs = aDBResult.isNotSet () ? null
                                                                      : idsToSet (aDBResult.get ().getAsString (0));

      if (aAssignedIDs != null && aAssignedIDs.remove (sRoleID))
      {
        aWasRemoved.set (true);

        // Update existing
        final long nUpdated = aExecutor.insertOrUpdateOrDelete ("UPDATE " +
                                                                m_sTableName +
                                                                " SET roleids=?, lastmoddt=?, lastmoduserid=? WHERE id=?",
                                                                new ConstantPreparedStatementDataProvider (idsToString (aAssignedIDs),
                                                                                                           DBValueHelper.toTimestamp (PDTFactory.getCurrentLocalDateTime ()),
                                                                                                           DBValueHelper.getTrimmedToLength (BusinessObjectHelper.getUserIDOrFallback (),
                                                                                                                                             GlobalIDFactory.STRING_ID_MAX_LENGTH),
                                                                                                           DBValueHelper.getTrimmedToLength (sUserGroupID,
                                                                                                                                             IUserGroup.USER_GROUP_ID_MAX_LENGTH)));
        aUpdated.set (nUpdated);
      }
    });

    if (eSuccess.isFailure ())
    {
      // DB error
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "unassign-role", sUserGroupID, sRoleID, "database-error");
      return EChange.UNCHANGED;
    }

    if (!aWasRemoved.booleanValue ())
    {
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "unassign-role", sUserGroupID, sRoleID, "not-assigned");
      return EChange.UNCHANGED;
    }

    if (aUpdated.is0 ())
    {
      // No such user group ID
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "unassign-role", sUserGroupID, "no-such-id");
      return EChange.UNCHANGED;
    }

    AuditHelper.onAuditModifySuccess (UserGroup.OT, "unassign-role", sUserGroupID, sRoleID);

    // Execute callback as the very last action
    m_aCallbacks.forEach (aCB -> aCB.onUserGroupRoleAssignment (sUserGroupID, sRoleID, false));

    return EChange.CHANGED;
  }

  @NonNull
  public EChange unassignRoleFromAllUserGroups (@Nullable final String sRoleID)
  {
    if (StringHelper.isEmpty (sRoleID))
      return EChange.UNCHANGED;

    final ICommonsList <String> aAffectedUserGroups = new CommonsArrayList <> ();
    final MutableLong aUpdated = new MutableLong (-1);
    final DBExecutor aExecutor = newExecutor ();
    final ESuccess eSuccess = aExecutor.performInTransaction (() -> {
      // Get all existing assignments
      final ICommonsList <DBResultRow> aRows = aExecutor.queryAll ("SELECT id, roleids FROM " + m_sTableName);
      for (final DBResultRow aRow : aRows)
      {
        final String sUserGroupID = aRow.getAsString (0);
        final String sAssignedIDs = aRow.getAsString (1);
        final ICommonsSet <String> aAssignedIDs = idsToSet (sAssignedIDs);
        if (aAssignedIDs != null && aAssignedIDs.remove (sRoleID))
        {
          aAffectedUserGroups.add (sUserGroupID);

          // Update existing
          final long nUpdated = aExecutor.insertOrUpdateOrDelete ("UPDATE " +
                                                                  m_sTableName +
                                                                  " SET roleids=?, lastmoddt=?, lastmoduserid=? WHERE id=?",
                                                                  new ConstantPreparedStatementDataProvider (idsToString (aAssignedIDs),
                                                                                                             DBValueHelper.toTimestamp (PDTFactory.getCurrentLocalDateTime ()),
                                                                                                             DBValueHelper.getTrimmedToLength (BusinessObjectHelper.getUserIDOrFallback (),
                                                                                                                                               GlobalIDFactory.STRING_ID_MAX_LENGTH),
                                                                                                             DBValueHelper.getTrimmedToLength (sUserGroupID,
                                                                                                                                               IUserGroup.USER_GROUP_ID_MAX_LENGTH)));
          aUpdated.inc (nUpdated);
        }
      }
    });

    if (eSuccess.isFailure ())
    {
      // DB error
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "unassign-role-from-all-usergroups", sRoleID, "database-error");
      return EChange.UNCHANGED;
    }

    if (aAffectedUserGroups.isEmpty ())
    {
      AuditHelper.onAuditModifyFailure (UserGroup.OT, "unassign-role-from-all-usergroups", sRoleID, "not-assigned");
      return EChange.UNCHANGED;
    }

    AuditHelper.onAuditModifySuccess (UserGroup.OT, "unassign-role-from-all-usergroups", sRoleID);

    // Execute callback as the very last action
    for (final String sUserGroupID : aAffectedUserGroups)
      m_aCallbacks.forEach (aCB -> aCB.onUserGroupRoleAssignment (sUserGroupID, sRoleID, false));

    return EChange.CHANGED;
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <IUserGroup> getAllUserGroupsWithAssignedRole (@Nullable final String sRoleID)
  {
    if (StringHelper.isEmpty (sRoleID))
      return getNone ();

    // Limit from the SQL point as much as possible and filter the results here
    return _getAllWhere ("roleids LIKE ?", new ConstantPreparedStatementDataProvider ("%" + sRoleID + "%")).getAll (
                                                                                                                    aUserGroup -> aUserGroup.containsRoleID (sRoleID));
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <String> getAllUserGroupIDsWithAssignedRole (@Nullable final String sRoleID)
  {
    if (StringHelper.isEmpty (sRoleID))
      return getNone ();

    return getAllUserGroupsWithAssignedRole (sRoleID).getAllMapped (IUserGroup::getID);
  }

  public boolean containsUserGroupWithAssignedRole (@Nullable final String sRoleID)
  {
    // Limit from the SQL point as much as possible and filter the results here
    return _getAllWhere ("roleids LIKE ?", new ConstantPreparedStatementDataProvider ("%" + sRoleID + "%"))
                                                                                                           .containsAny (aUserGroup -> aUserGroup.containsRoleID (sRoleID));
  }

  public boolean containsAnyUserGroupWithAssignedUserAndRole (@Nullable final String sUserID,
                                                              @Nullable final String sRoleID)
  {
    if (StringHelper.isEmpty (sUserID))
      return false;
    if (StringHelper.isEmpty (sRoleID))
      return false;

    // Limit from the SQL point as much as possible and filter the results here
    // Deleted user groups don't grant any roles
    return _getAllWhere ("deletedt IS NULL AND userids LIKE ? AND roleids LIKE ?",
                         new ConstantPreparedStatementDataProvider ("%" + sUserID + "%", "%" + sRoleID + "%"))
                                                                                                              .containsAny (aUserGroup -> aUserGroup.containsUserID (sUserID) &&
                                                                                                                                          aUserGroup.containsRoleID (sRoleID));
  }
}
