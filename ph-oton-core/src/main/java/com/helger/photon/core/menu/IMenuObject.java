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
package com.helger.photon.core.menu;

import java.io.Serializable;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.misc.ChangeNextMajorRelease;
import com.helger.annotation.style.ReturnsMutableObject;
import com.helger.base.id.IHasID;
import com.helger.typeconvert.collection.IAttributeContainerAny;

/**
 * Base interface for menu items and menu separators.
 *
 * @author Philip Helger
 */
@ChangeNextMajorRelease ("Move the setters to a new IMutableMenuObject")
public interface IMenuObject extends IHasID <String>, Serializable
{
  /**
   * @return The menu object type. May not be <code>null</code>.
   */
  @NonNull
  EMenuObjectType getMenuObjectType ();

  /**
   * @return An optional filter that toggles visibility.
   */
  @Nullable
  IMenuObjectFilter getDisplayFilter ();

  /**
   * Set a new display filter for this menu object.
   *
   * @param aDisplayFilter
   *        The new display filter to set. Maybe <code>null</code> to indicate that no filter is
   *        required.
   * @return this
   */
  @NonNull
  IMenuObject setDisplayFilter (@Nullable IMenuObjectFilter aDisplayFilter);

  /**
   * @return <code>true</code> if either no display filter is installed, or if the installed filter
   *         matches, <code>false</code> otherwise.
   */
  default boolean matchesDisplayFilter ()
  {
    final IMenuObjectFilter aDisplayFilter = getDisplayFilter ();
    return aDisplayFilter == null || aDisplayFilter.test (this);
  }

  /**
   * @return Custom attributes.
   */
  @NonNull
  @ReturnsMutableObject
  IAttributeContainerAny <String> attrs ();
}
