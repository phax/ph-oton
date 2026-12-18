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
package com.helger.photon.security.mgr;

import java.util.concurrent.atomic.AtomicBoolean;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.GuardedBy;
import com.helger.annotation.concurrent.Immutable;
import com.helger.annotation.concurrent.ThreadSafe;
import com.helger.annotation.style.UsedViaReflection;
import com.helger.base.concurrent.SimpleReadWriteLock;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.exception.InitializationException;
import com.helger.base.lang.clazz.ClassHelper;
import com.helger.dao.DAOException;
import com.helger.photon.audit.AuditHelper;
import com.helger.photon.audit.AuditManager;
import com.helger.photon.audit.IAuditManager;
import com.helger.photon.security.lock.DefaultLockManager;
import com.helger.photon.security.lock.ILockManager;
import com.helger.photon.security.lock.ObjectLockManager;
import com.helger.photon.security.login.ELoginResult;
import com.helger.photon.security.login.GlobalUserIDProvider;
import com.helger.photon.security.login.IUserLoginCallback;
import com.helger.photon.security.login.LoggedInUserManager;
import com.helger.photon.security.login.LoginInfo;
import com.helger.photon.security.login.UserModificationLogoutCallback;
import com.helger.photon.security.role.IRoleManager;
import com.helger.photon.security.role.RoleManager;
import com.helger.photon.security.token.user.IUserTokenManager;
import com.helger.photon.security.token.user.UserTokenManager;
import com.helger.photon.security.user.IUserManager;
import com.helger.photon.security.user.UserManager;
import com.helger.photon.security.usergroup.IUserGroupManager;
import com.helger.photon.security.usergroup.UserGroupManager;
import com.helger.photon.security.usersettings.IUserSettingsManager;
import com.helger.photon.security.usersettings.UserSettingsManager;
import com.helger.scope.IScope;
import com.helger.scope.singleton.AbstractGlobalSingleton;

/**
 * The meta system manager encapsulates all managers that are located in this project. Currently the
 * contained managers are:
 * <ul>
 * <li>{@link AuditManager}</li>
 * <li>{@link ILockManager}</li>
 * <li>{@link UserManager}</li>
 * <li>{@link RoleManager}</li>
 * <li>{@link UserGroupManager}</li>
 * <li>{@link UserTokenManager}</li>
 * <li>{@link UserSettingsManager}</li>
 * </ul>
 *
 * @author Philip Helger
 */
@ThreadSafe
public final class PhotonSecurityManager extends AbstractGlobalSingleton
{
  /**
   * Manager factory interface.
   *
   * @author Philip Helger
   * @since 8.2.4
   */
  public interface IFactory
  {
    /**
     * @return A new instance of {@link IAuditManager}.
     * @throws Exception
     *         In case of error
     * @since 8.3.2
     */
    @NonNull
    IAuditManager createAuditMgr () throws Exception;

    /**
     * Create the lock manager to be used. As the default implementation is a pure in-memory
     * implementation, this method has a default implementation returning the lock manager of the
     * (deprecated) {@link ObjectLockManager} singleton, so that existing code accessing that
     * singleton directly still sees the same instance.
     *
     * @return A new instance of {@link ILockManager}.
     * @throws Exception
     *         In case of error
     * @since 10.7.0
     */
    @NonNull
    @SuppressWarnings ("deprecation")
    default ILockManager <String> createLockMgr () throws Exception
    {
      return ObjectLockManager.getInstance ().getDefaultLockMgr ();
    }

    /**
     * @return A new instance of {@link IUserManager}
     * @throws Exception
     *         In case of error
     */
    @NonNull
    IUserManager createUserMgr () throws Exception;

    /**
     * @return A new instance of {@link IRoleManager}
     * @throws Exception
     *         In case of error
     */
    @NonNull
    IRoleManager createRoleMgr () throws Exception;

    /**
     * @param aUserMgr
     *        The user manager. Never <code>null</code>.
     * @param aRoleMgr
     *        The role manager. Never <code>null</code>.
     * @return A new instance of {@link IUserGroupManager}
     * @throws Exception
     *         In case of error
     */
    @NonNull
    IUserGroupManager createUserGroupMgr (@NonNull IUserManager aUserMgr,
                                          @NonNull IRoleManager aRoleMgr) throws Exception;

    /**
     * @param aUserMgr
     *        The user manager. Never <code>null</code>.
     * @return A new instance of {@link IUserTokenManager}
     * @throws Exception
     *         In case of error
     */
    @NonNull
    IUserTokenManager createUserTokenMgr (@NonNull final IUserManager aUserMgr) throws Exception;

    /**
     * @param aUserMgr
     *        The user manager. Never <code>null</code>.
     * @return A new instance of {@link IUserSettingsManager}
     * @throws Exception
     *         In case of error
     * @since 10.10.0
     */
    @NonNull
    IUserSettingsManager createUserSettingsMgr (@NonNull IUserManager aUserMgr) throws Exception;
  }

  /**
   * Default {@link IFactory} implementation using XML backend.
   *
   * @author Philip Helger
   * @since 8.2.4
   */
  @Immutable
  public static class FactoryXML implements IFactory
  {
    public static final String DIRECTORY_AUDITS = "audits/";
    public static final String DIRECTORY_SECURITY = "security/";
    public static final String FILENAME_USERS_XML = "users.xml";
    public static final String FILENAME_ROLES_XML = "roles.xml";
    public static final String FILENAME_USERGROUPS_XML = "usergroups.xml";
    public static final String FILENAME_USERTOKENS_XML = "usertokens.xml";
    /** @since 10.10.0 */
    public static final String FILENAME_USERSETTINGS_XML = "usersettings.xml";

    @NonNull
    public IAuditManager createAuditMgr () throws DAOException
    {
      // Use the GlobalUserIDProvider, so that alternative ways of
      // authentication (e.g. request scoped ones) are correctly audited
      return new AuditManager (DIRECTORY_AUDITS, GlobalUserIDProvider::getCurrentUserID);
    }

    @NonNull
    public IUserManager createUserMgr () throws DAOException
    {
      return new UserManager (DIRECTORY_SECURITY + FILENAME_USERS_XML);
    }

    @NonNull
    public IRoleManager createRoleMgr () throws DAOException
    {
      return new RoleManager (DIRECTORY_SECURITY + FILENAME_ROLES_XML);
    }

    @NonNull
    public IUserGroupManager createUserGroupMgr (@NonNull final IUserManager aUserMgr,
                                                 @NonNull final IRoleManager aRoleMgr) throws DAOException
    {
      return new UserGroupManager (DIRECTORY_SECURITY + FILENAME_USERGROUPS_XML, aUserMgr, aRoleMgr);
    }

    @NonNull
    public IUserTokenManager createUserTokenMgr (@NonNull final IUserManager aUserMgr) throws DAOException
    {
      return new UserTokenManager (DIRECTORY_SECURITY + FILENAME_USERTOKENS_XML);
    }

    @NonNull
    public IUserSettingsManager createUserSettingsMgr (@NonNull final IUserManager aUserMgr) throws DAOException
    {
      return new UserSettingsManager (DIRECTORY_SECURITY + FILENAME_USERSETTINGS_XML, aUserMgr);
    }
  }

  private static final Logger LOGGER = LoggerFactory.getLogger (PhotonSecurityManager.class);
  private static final AtomicBoolean INITED = new AtomicBoolean (false);

  private static final SimpleReadWriteLock RW_LOCK = new SimpleReadWriteLock ();
  /** The global factory to be used. */
  @GuardedBy ("RW_LOCK")
  private static IFactory s_aFactory = new FactoryXML ();

  /**
   * @return <code>true</code> if the {@link PhotonSecurityManager} was already initialized,
   *         <code>false</code> if not.
   * @since 8.3.2
   */
  public static boolean isAlreadyInitialized ()
  {
    return INITED.get ();
  }

  /**
   * @return The currently installed factory for security managers. By default an instance of
   *         {@link FactoryXML} is returned.
   * @see #setFactory(IFactory)
   */
  @NonNull
  public static IFactory getFactory ()
  {
    return RW_LOCK.readLockedGet (() -> s_aFactory);
  }

  /**
   * Set a new global factory for security managers.
   *
   * @param aFactory
   *        The new factory to be set. May not be <code>null</code>.
   */
  public static void setFactory (@NonNull final IFactory aFactory)
  {
    ValueEnforcer.notNull (aFactory, "Factory");
    final boolean bSet = RW_LOCK.writeLockedBoolean (() -> {
      if (isAlreadyInitialized ())
        return false;
      s_aFactory = aFactory;
      return true;
    });
    if (bSet)
      LOGGER.info ("Setting the PhotonSecurityManager to " + aFactory.toString ());
    else
      LOGGER.error ("Setting the PhotonSecurityManager factory after initialization has no effect and is ignored!");
  }

  private IAuditManager m_aAuditMgr;
  private ILockManager <String> m_aLockMgr;
  private IUserManager m_aUserMgr;
  private IRoleManager m_aRoleMgr;
  private IUserGroupManager m_aUserGroupMgr;
  private IUserTokenManager m_aUserTokenMgr;
  private IUserSettingsManager m_aUserSettingsMgr;

  @Deprecated (forRemoval = false)
  @UsedViaReflection
  public PhotonSecurityManager ()
  {}

  private void _initCallbacks ()
  {
    // Remember the last login date of the user
    LoggedInUserManager.getInstance ().userLoginCallbacks ().add (new IUserLoginCallback ()
    {
      @Override
      public void onUserLogin (@NonNull final LoginInfo aInfo)
      {
        m_aUserMgr.updateUserLastLogin (aInfo.getUserID ());
      }

      @Override
      public void onUserLoginError (@NonNull @Nonempty final String sUserID, @NonNull final ELoginResult eLoginResult)
      {
        if (eLoginResult == ELoginResult.INVALID_PASSWORD)
        {
          // On invalid password, update consecutive failed login count
          m_aUserMgr.updateUserLastFailedLogin (sUserID);
        }
      }
    });

    // Ensure that a user that is no longer allowed to be logged in, is really
    // logged out and does not stay logged in until his session times out
    m_aUserMgr.userModificationCallbacks ().add (new UserModificationLogoutCallback ());
  }

  @Override
  protected void onAfterInstantiation (@NonNull final IScope aScope)
  {
    try
    {
      final IFactory aFactory = getFactory ();
      m_aAuditMgr = aFactory.createAuditMgr ();
      AuditHelper.setAuditor (m_aAuditMgr.getAuditor ());
      AuditHelper.onAuditExecuteSuccess ("audit-initialized");

      m_aLockMgr = aFactory.createLockMgr ();
      m_aUserMgr = aFactory.createUserMgr ();
      m_aRoleMgr = aFactory.createRoleMgr ();
      m_aUserGroupMgr = aFactory.createUserGroupMgr (m_aUserMgr, m_aRoleMgr);
      m_aUserTokenMgr = aFactory.createUserTokenMgr (m_aUserMgr);
      m_aUserSettingsMgr = aFactory.createUserSettingsMgr (m_aUserMgr);
      INITED.set (true);

      // Init callbacks after all managers
      _initCallbacks ();

      LOGGER.info (ClassHelper.getClassLocalName (this) + " was initialized");
    }
    catch (final Exception ex)
    {
      throw new InitializationException ("Failed to init " + ClassHelper.getClassLocalName (this), ex);
    }
  }

  @Override
  protected void onBeforeDestroy (@NonNull final IScope aScopeToBeDestroyed)
  {
    if (m_aAuditMgr != null)
    {
      /*
       * Call here to ensure that the AuditManager is still present! Otherwise the destruction order
       * of the singletons is relevant!
       */
      AuditHelper.onAuditExecuteSuccess ("audit-shutdown");
    }
  }

  @Override
  protected void onDestroy (@NonNull final IScope aScopeInDestruction)
  {
    if (m_aAuditMgr != null)
    {
      AuditHelper.setDefaultAuditor ();
      m_aAuditMgr.stop ();
    }
    // Allow to set a new factory after the global scope was destroyed
    INITED.set (false);
  }

  @NonNull
  public static PhotonSecurityManager getInstance ()
  {
    return getGlobalSingleton (PhotonSecurityManager.class);
  }

  @NonNull
  public static IAuditManager getAuditMgr ()
  {
    return getInstance ().m_aAuditMgr;
  }

  /**
   * @return The lock manager created by the installed {@link IFactory}. Never <code>null</code>.
   *         Since 10.7.0 this returns {@link ILockManager} instead of {@link DefaultLockManager}.
   */
  @NonNull
  public static ILockManager <String> getLockMgr ()
  {
    return getInstance ().m_aLockMgr;
  }

  /**
   * @return The lock manager created by the installed {@link IFactory} or <code>null</code> if this
   *         manager was not yet instantiated. This method never instantiates this manager and can
   *         therefore safely be used during shutdown.
   * @since 10.7.0
   */
  @Nullable
  public static ILockManager <String> getLockMgrIfInstantiated ()
  {
    final PhotonSecurityManager aInstance = getGlobalSingletonIfInstantiated (PhotonSecurityManager.class);
    return aInstance == null ? null : aInstance.m_aLockMgr;
  }

  @NonNull
  public static IRoleManager getRoleMgr ()
  {
    return getInstance ().m_aRoleMgr;
  }

  @NonNull
  public static IUserManager getUserMgr ()
  {
    return getInstance ().m_aUserMgr;
  }

  @NonNull
  public static IUserGroupManager getUserGroupMgr ()
  {
    return getInstance ().m_aUserGroupMgr;
  }

  @NonNull
  public static IUserTokenManager getUserTokenMgr ()
  {
    return getInstance ().m_aUserTokenMgr;
  }

  /**
   * @return The user settings manager created by the installed {@link IFactory}. Never
   *         <code>null</code>.
   * @since 10.10.0
   */
  @NonNull
  public static IUserSettingsManager getUserSettingsMgr ()
  {
    return getInstance ().m_aUserSettingsMgr;
  }
}
