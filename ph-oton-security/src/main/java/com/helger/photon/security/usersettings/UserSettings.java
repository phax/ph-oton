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

import java.util.Map;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.annotation.Nonnegative;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.equals.EqualsHelper;
import com.helger.base.hashcode.HashCodeGenerator;
import com.helger.base.state.EChange;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.base.type.ObjectType;
import com.helger.collection.commons.CommonsLinkedHashMap;
import com.helger.collection.commons.ICommonsOrderedMap;

/**
 * Default implementation of {@link IUserSettings}.
 *
 * @author Philip Helger
 * @since 10.10.0
 */
@NotThreadSafe
public class UserSettings implements IUserSettings
{
  /** The object type used for auditing */
  public static final ObjectType OT = new ObjectType ("usersettings");

  private final String m_sUserID;
  private final ICommonsOrderedMap <String, String> m_aSettings = new CommonsLinkedHashMap <> ();

  public UserSettings (@NonNull @Nonempty final String sUserID, @Nullable final Map <String, String> aSettings)
  {
    ValueEnforcer.notEmpty (sUserID, "UserID");
    m_sUserID = sUserID;
    if (aSettings != null)
      m_aSettings.putAll (aSettings);
  }

  @NonNull
  @Nonempty
  public final String getID ()
  {
    return m_sUserID;
  }

  @Nullable
  public String getSetting (@Nullable final String sKey)
  {
    return m_aSettings.get (sKey);
  }

  public boolean containsSetting (@Nullable final String sKey)
  {
    return m_aSettings.containsKey (sKey);
  }

  @Nonnegative
  public int getSettingCount ()
  {
    return m_aSettings.size ();
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsOrderedMap <String, String> getAllSettings ()
  {
    return m_aSettings.getClone ();
  }

  /**
   * Set or remove a single setting.
   *
   * @param sKey
   *        The setting key. May neither be <code>null</code> nor empty.
   * @param sValue
   *        The new value. If it is <code>null</code> the setting is removed.
   * @return {@link EChange}
   */
  @NonNull
  public EChange setSetting (@NonNull @Nonempty final String sKey, @Nullable final String sValue)
  {
    ValueEnforcer.notEmpty (sKey, "Key");
    ValueEnforcer.isTrue (() -> UserSettingsHelper.isUnifiedKey (sKey), "Key is not unified");

    if (sValue == null)
      return m_aSettings.removeObject (sKey);

    final String sOld = m_aSettings.put (sKey, sValue);
    return EChange.valueOf (!EqualsHelper.equals (sOld, sValue));
  }

  @Override
  public boolean equals (final Object o)
  {
    if (o == this)
      return true;
    if (o == null || !getClass ().equals (o.getClass ()))
      return false;
    final UserSettings rhs = (UserSettings) o;
    return m_sUserID.equals (rhs.m_sUserID) && m_aSettings.equals (rhs.m_aSettings);
  }

  @Override
  public int hashCode ()
  {
    return new HashCodeGenerator (this).append (m_sUserID).append (m_aSettings).getHashCode ();
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (null).append ("UserID", m_sUserID).append ("Settings", m_aSettings).getToString ();
  }
}
