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
package com.helger.photon.audit;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.GuardedBy;
import com.helger.annotation.concurrent.ThreadSafe;
import com.helger.annotation.style.OverrideOnDemand;
import com.helger.base.concurrent.SimpleReadWriteLock;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.state.ESuccess;
import com.helger.base.type.ObjectType;
import com.helger.security.authentication.subject.user.ICurrentUserIDProvider;

/**
 * Abstract base class for interface {@link IAuditor}.
 *
 * @author Philip Helger
 */
@ThreadSafe
public abstract class AbstractAuditor implements IAuditor
{
  protected final SimpleReadWriteLock m_aRWLock = new SimpleReadWriteLock ();
  @GuardedBy ("m_aRWLock")
  private ICurrentUserIDProvider m_aCurrentUserIDProvider;
  @GuardedBy ("m_aRWLock")
  private IAuditActionStringProvider m_aActionStringProvider;

  public AbstractAuditor (@NonNull final ICurrentUserIDProvider aCurrentUserIDProvider)
  {
    this (aCurrentUserIDProvider, IAuditActionStringProvider.JSON);
  }

  protected AbstractAuditor (@NonNull final ICurrentUserIDProvider aCurrentUserIDProvider,
                             @NonNull final IAuditActionStringProvider aActionStringProvider)
  {
    setCurrentUserIDProvider (aCurrentUserIDProvider);
    setActionStringProvider (aActionStringProvider);
  }

  @NonNull
  public final ICurrentUserIDProvider getCurrentUserIDProvider ()
  {
    return m_aRWLock.readLockedGet (() -> m_aCurrentUserIDProvider);
  }

  public final void setCurrentUserIDProvider (@NonNull final ICurrentUserIDProvider aCurrentUserIDProvider)
  {
    ValueEnforcer.notNull (aCurrentUserIDProvider, "CurrentUserIDProvider");
    m_aRWLock.writeLocked (() -> m_aCurrentUserIDProvider = aCurrentUserIDProvider);
  }

  @NonNull
  public final IAuditActionStringProvider getActionStringProvider ()
  {
    return m_aRWLock.readLockedGet (() -> m_aActionStringProvider);
  }

  public final void setActionStringProvider (@NonNull final IAuditActionStringProvider aActionStringProvider)
  {
    ValueEnforcer.notNull (aActionStringProvider, "ActionStringProvider");
    m_aRWLock.writeLocked (() -> m_aActionStringProvider = aActionStringProvider);
  }

  /**
   * Implement this method to handle the created audit items.
   *
   * @param aAuditItem
   *        The audit item to handle. Never <code>null</code>.
   */
  @OverrideOnDemand
  protected abstract void handleAuditItem (@NonNull IAuditItem aAuditItem);

  public void createAuditItem (@NonNull final EAuditActionType eActionType,
                               @NonNull final ESuccess eSuccess,
                               @Nullable final ObjectType aActionObjectType,
                               @Nullable final String sAction,
                               @Nullable final Object... aArgs)
  {
    final String sFullAction = getActionStringProvider ().apply (aActionObjectType != null ? aActionObjectType.getName ()
                                                                                           : sAction, aArgs);
    if (sFullAction != null)
    {
      final AuditItem aAuditItem = new AuditItem (getCurrentUserIDProvider ().getCurrentUserID (),
                                                  eActionType,
                                                  eSuccess,
                                                  sFullAction);
      // Central for all auditor implementations
      AuditTelemetry.onAuditItemCreated (eActionType, eSuccess);
      handleAuditItem (aAuditItem);
    }
  }
}
