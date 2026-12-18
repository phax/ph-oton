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
package com.helger.html.hc.html.metadata;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.Immutable;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.hashcode.HashCodeGenerator;
import com.helger.base.tostring.ToStringGenerator;

/**
 * Implementation of custom {@link IHCLinkType} objects that cannot be found in {@link EHCLinkType}.
 *
 * @author Philip Helger
 */
@Immutable
public class HCLinkTypeCustom implements IHCLinkType
{
  private final String m_sAttrValue;
  private final boolean m_bAllowedMoreThanOnce;

  public HCLinkTypeCustom (@NonNull @Nonempty final String sAttrValue)
  {
    this (sAttrValue, false);
  }

  public HCLinkTypeCustom (@NonNull @Nonempty final String sAttrValue, final boolean bAllowedMoreThanOnce)
  {
    ValueEnforcer.notEmpty (sAttrValue, "AttrValue");
    m_sAttrValue = sAttrValue;
    m_bAllowedMoreThanOnce = bAllowedMoreThanOnce;
  }

  @NonNull
  @Nonempty
  public final String getAttrValue ()
  {
    return m_sAttrValue;
  }

  public final boolean isAllowedMoreThanOnce ()
  {
    return m_bAllowedMoreThanOnce;
  }

  @Override
  public boolean equals (final Object o)
  {
    if (o == this)
      return true;
    if (o == null || !getClass ().equals (o.getClass ()))
      return false;
    final HCLinkTypeCustom rhs = (HCLinkTypeCustom) o;
    return m_sAttrValue.equals (rhs.m_sAttrValue) && m_bAllowedMoreThanOnce == rhs.m_bAllowedMoreThanOnce;
  }

  @Override
  public int hashCode ()
  {
    return new HashCodeGenerator (this).append (m_sAttrValue).append (m_bAllowedMoreThanOnce).getHashCode ();
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (this).append ("attrValue", m_sAttrValue)
                                       .append ("allowedMoreThanOnce", m_bAllowedMoreThanOnce)
                                       .getToString ();
  }
}
