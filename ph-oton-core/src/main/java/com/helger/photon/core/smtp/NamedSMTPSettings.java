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
package com.helger.photon.core.smtp;

import java.io.Serializable;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.hashcode.HashCodeGenerator;
import com.helger.base.id.factory.GlobalIDFactory;
import com.helger.base.state.EChange;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.base.type.ITypedObject;
import com.helger.base.type.ObjectType;
import com.helger.smtp.settings.ISMTPSettings;

@NotThreadSafe
public class NamedSMTPSettings implements ITypedObject <String>, Serializable
{
  public static final ObjectType OT = new ObjectType ("named-smtp-settings");

  private final String m_sID;
  private String m_sName;
  private ISMTPSettings m_aSMTPSettings;

  public NamedSMTPSettings (@NonNull @Nonempty final String sName, @NonNull final ISMTPSettings aSMTPSettings)
  {
    this (GlobalIDFactory.getNewPersistentStringID (), sName, aSMTPSettings);
  }

  NamedSMTPSettings (@NonNull @Nonempty final String sID,
                     @NonNull @Nonempty final String sName,
                     @NonNull final ISMTPSettings aSMTPSettings)
  {
    ValueEnforcer.notEmpty (sID, "ID");
    m_sID = sID;
    setName (sName);
    setSMTPSettings (aSMTPSettings);
  }

  @NonNull
  public ObjectType getObjectType ()
  {
    return OT;
  }

  @NonNull
  @Nonempty
  public String getID ()
  {
    return m_sID;
  }

  @NonNull
  @Nonempty
  public String getName ()
  {
    return m_sName;
  }

  @NonNull
  public EChange setName (@NonNull @Nonempty final String sName)
  {
    ValueEnforcer.notEmpty (sName, "Name");

    if (sName.equals (m_sName))
      return EChange.UNCHANGED;
    m_sName = sName;
    return EChange.CHANGED;
  }

  @NonNull
  public ISMTPSettings getSMTPSettings ()
  {
    return m_aSMTPSettings;
  }

  @NonNull
  public EChange setSMTPSettings (@NonNull final ISMTPSettings aSMTPSettings)
  {
    ValueEnforcer.notNull (aSMTPSettings, "SMTPSettings");

    if (aSMTPSettings.equals (m_aSMTPSettings))
      return EChange.UNCHANGED;
    m_aSMTPSettings = aSMTPSettings;
    return EChange.CHANGED;
  }

  @Override
  public boolean equals (final Object o)
  {
    if (o == this)
      return true;
    if (o == null || !getClass ().equals (o.getClass ()))
      return false;
    final NamedSMTPSettings rhs = (NamedSMTPSettings) o;
    return m_sID.equals (rhs.m_sID);
  }

  @Override
  public int hashCode ()
  {
    return new HashCodeGenerator (this).append (m_sID).getHashCode ();
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (this).append ("ID", m_sID)
                                       .append ("name", m_sName)
                                       .append ("SMTPsettings", m_aSMTPSettings)
                                       .getToString ();
  }
}
