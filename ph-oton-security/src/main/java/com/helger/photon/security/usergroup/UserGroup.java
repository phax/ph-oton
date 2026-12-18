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
package com.helger.photon.security.usergroup;

import java.util.Map;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.annotation.Nonnegative;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.equals.EqualsHelper;
import com.helger.base.state.EChange;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.base.type.ObjectType;
import com.helger.collection.commons.CommonsHashSet;
import com.helger.collection.commons.ICommonsSet;
import com.helger.photon.security.object.StubObject;
import com.helger.tenancy.AbstractBusinessObject;

/**
 * Default implementation of the {@link IUserGroup} interface.
 *
 * @author Philip Helger
 */
@NotThreadSafe
public class UserGroup extends AbstractBusinessObject implements IUserGroup
{
  public static final ObjectType OT = new ObjectType ("usergroup");

  private String m_sName;
  private String m_sDescription;
  private final ICommonsSet <String> m_aUserIDs = new CommonsHashSet <> ();
  private final ICommonsSet <String> m_aRoleIDs = new CommonsHashSet <> ();

  /**
   * Create a new user group.
   *
   * @param sName
   *        User group name. May not be <code>null</code>.
   * @param sDescription
   *        The optional description. May be <code>null</code>.
   * @param aCustomAttrs
   *        Custom attributes. May be <code>null</code>.
   */
  public UserGroup (@NonNull @Nonempty final String sName,
                    @Nullable final String sDescription,
                    @Nullable final Map <String, String> aCustomAttrs)
  {
    this (StubObject.createForCurrentUser (aCustomAttrs), sName, sDescription);
  }

  /**
   * Deserialization constructor.
   *
   * @param aStubObject
   *        Stub init object. May not be <code>null</code>.
   * @param sName
   *        User group name. May not be <code>null</code>.
   * @param sDescription
   *        The optional description. May be <code>null</code>.
   */
  public UserGroup (@NonNull final StubObject aStubObject,
                    @NonNull @Nonempty final String sName,
                    @Nullable final String sDescription)
  {
    super (aStubObject);
    setName (sName);
    setDescription (sDescription);
  }

  @NonNull
  public ObjectType getObjectType ()
  {
    return UserGroup.OT;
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

  @Nullable
  public String getDescription ()
  {
    return m_sDescription;
  }

  @NonNull
  public EChange setDescription (@Nullable final String sDescription)
  {
    if (EqualsHelper.equals (sDescription, m_sDescription))
      return EChange.UNCHANGED;
    m_sDescription = sDescription;
    return EChange.CHANGED;
  }

  public boolean hasContainedUsers ()
  {
    return m_aUserIDs.isNotEmpty ();
  }

  @Nonnegative
  public int getContainedUserCount ()
  {
    return m_aUserIDs.size ();
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsSet <String> getAllContainedUserIDs ()
  {
    return m_aUserIDs.getClone ();
  }

  public boolean containsUserID (@Nullable final String sUserID)
  {
    return m_aUserIDs.contains (sUserID);
  }

  @NonNull
  public EChange assignUser (@NonNull @Nonempty final String sUserID)
  {
    ValueEnforcer.notEmpty (sUserID, "UserID");

    return EChange.valueOf (m_aUserIDs.add (sUserID));
  }

  @NonNull
  public EChange assignUsers (@Nullable final Iterable <String> aUserIDs)
  {
    EChange ret = EChange.UNCHANGED;
    if (aUserIDs != null)
      for (final String sUserID : aUserIDs)
        ret = ret.or (assignUser (sUserID));
    return ret;
  }

  @NonNull
  public EChange unassignUser (@NonNull final String sUserID)
  {
    return EChange.valueOf (m_aUserIDs.remove (sUserID));
  }

  public boolean hasContainedRoles ()
  {
    return m_aRoleIDs.isNotEmpty ();
  }

  @Nonnegative
  public int getContainedRoleCount ()
  {
    return m_aRoleIDs.size ();
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsSet <String> getAllContainedRoleIDs ()
  {
    return m_aRoleIDs.getClone ();
  }

  public boolean containsRoleID (@Nullable final String sRoleID)
  {
    return m_aRoleIDs.contains (sRoleID);
  }

  @NonNull
  public EChange assignRole (@NonNull @Nonempty final String sRoleID)
  {
    ValueEnforcer.notEmpty (sRoleID, "RoleID");

    return EChange.valueOf (m_aRoleIDs.add (sRoleID));
  }

  @NonNull
  public EChange assignRoles (@Nullable final Iterable <String> aRoleIDs)
  {
    EChange ret = EChange.UNCHANGED;
    if (aRoleIDs != null)
      for (final String sRoleID : aRoleIDs)
        ret = ret.or (assignRole (sRoleID));
    return ret;
  }

  @NonNull
  public EChange unassignRole (@NonNull final String sRoleID)
  {
    return EChange.valueOf (m_aRoleIDs.remove (sRoleID));
  }

  @Override
  public boolean equals (final Object o)
  {
    // New fields, no changes
    return super.equals (o);
  }

  @Override
  public int hashCode ()
  {
    // New fields, no changes
    return super.hashCode ();
  }

  @Override
  public String toString ()
  {
    return ToStringGenerator.getDerived (super.toString ())
                            .append ("Name", m_sName)
                            .appendIfNotNull ("Description", m_sDescription)
                            .append ("AssignedUsers", m_aUserIDs)
                            .append ("AssignedRoles", m_aRoleIDs)
                            .getToString ();
  }
}
