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
package com.helger.html.hc.impl;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.base.string.StringHelper;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.html.hc.IHCConversionSettingsToNode;
import com.helger.html.hc.IHCTextNode;
import com.helger.xml.microdom.IMicroText;
import com.helger.xml.microdom.MicroText;

/**
 * Represents a single text node as HC node.
 *
 * @author Philip Helger
 * @param <IMPLTYPE>
 *        Implementation type
 */
@NotThreadSafe
public abstract class AbstractHCTextNode <IMPLTYPE extends AbstractHCTextNode <IMPLTYPE>> extends AbstractHCNode
                                         implements
                                         IHCTextNode <IMPLTYPE>
{
  private String m_sText;
  private boolean m_bEscape = MicroText.DEFAULT_ESCAPE;

  public AbstractHCTextNode ()
  {}

  @NonNull
  public final String getText ()
  {
    return m_sText;
  }

  @NonNull
  public final IMPLTYPE setText (@Nullable final String sText)
  {
    m_sText = StringHelper.getNotNull (sText);
    return thisAsT ();
  }

  @NonNull
  public final IMPLTYPE prependText (@Nullable final String sText)
  {
    if (StringHelper.isNotEmpty (sText))
      m_sText = sText + m_sText;
    return thisAsT ();
  }

  @NonNull
  public final IMPLTYPE addText (@Nullable final String sText)
  {
    if (StringHelper.isNotEmpty (sText))
      m_sText = m_sText + sText;
    return thisAsT ();
  }

  @NonNull
  public final IMPLTYPE setEscape (final boolean bEscape)
  {
    m_bEscape = bEscape;
    return thisAsT ();
  }

  /**
   * @return <code>true</code> if XML escaping is enabled, <code>false</code> if it is disabled
   */
  public final boolean isEscape ()
  {
    return m_bEscape;
  }

  @Override
  @NonNull
  protected IMicroText internalConvertToMicroNode (@NonNull final IHCConversionSettingsToNode aConversionSettings)
  {
    return new MicroText (m_sText).setEscape (m_bEscape);
  }

  @Override
  @NonNull
  public String getPlainText ()
  {
    return getText ();
  }

  @Override
  public String toString ()
  {
    return ToStringGenerator.getDerived (super.toString ())
                            .append ("text", m_sText)
                            .append ("escape", m_bEscape)
                            .getToString ();
  }
}
