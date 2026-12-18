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
package com.helger.photon.audit.v2.config;

import java.time.LocalDateTime;
import java.util.function.Supplier;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.GuardedBy;
import com.helger.annotation.concurrent.ThreadSafe;
import com.helger.base.concurrent.SimpleReadWriteLock;
import com.helger.base.enforce.ValueEnforcer;

/**
 * Settings for auditing
 *
 * @author Philip Helger
 */
@ThreadSafe
public class AuditSettings implements IAuditSettings
{
  /** Read-only default instance */
  public static final IAuditSettings DEFAULT_INSTANCE = new AuditSettings ();

  protected final SimpleReadWriteLock m_aRWLock = new SimpleReadWriteLock ();
  @GuardedBy ("m_aRWLock")
  private ILongSupplier m_aAuditEventIDProvider = AuditDefaultSettings.getDefaultAuditEventIDProvider ();
  @GuardedBy ("m_aRWLock")
  private Supplier <LocalDateTime> m_aAuditEventDateTimeProvider = AuditDefaultSettings.getDefaultAuditEventDateTimeProvider ();

  public AuditSettings ()
  {}

  @NonNull
  public ILongSupplier getAuditEventIDProvider ()
  {
    return m_aRWLock.readLockedGet (() -> m_aAuditEventIDProvider);
  }

  @NonNull
  public AuditSettings setAuditEventIDProvider (@NonNull final ILongSupplier aIDProvider)
  {
    ValueEnforcer.notNull (aIDProvider, "IDProvider");
    m_aRWLock.writeLocked (() -> m_aAuditEventIDProvider = aIDProvider);
    return this;
  }

  @NonNull
  public Supplier <LocalDateTime> getAuditEventDateTimeProvider ()
  {
    return m_aRWLock.readLockedGet (() -> m_aAuditEventDateTimeProvider);
  }

  @NonNull
  public AuditSettings setAuditEventDateTimeProvider (@NonNull final Supplier <LocalDateTime> aDateTimeProvider)
  {
    ValueEnforcer.notNull (aDateTimeProvider, "DateTimeProvider");
    m_aRWLock.writeLocked (() -> m_aAuditEventDateTimeProvider = aDateTimeProvider);
    return this;
  }
}
