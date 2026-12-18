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
package com.helger.html.hc.html.interactive;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.string.StringHelper;
import com.helger.html.CHTMLAttributeValues;
import com.helger.html.CHTMLAttributes;
import com.helger.html.EHTMLElement;
import com.helger.html.hc.IHCConversionSettingsToNode;
import com.helger.html.hc.html.AbstractHCElement;
import com.helger.html.hc.html.IHCHasState;
import com.helger.url.ISimpleURL;
import com.helger.xml.microdom.IMicroElement;

@NotThreadSafe
public class HCCommand extends AbstractHCElement <HCCommand> implements IHCHasState <HCCommand>
{
  /** By default checked is disabled */
  public static final boolean DEFAULT_CHECKED = false;
  /** By default default is disabled */
  public static final boolean DEFAULT_DEFAULT = false;
  /** By default disabled is disabled */
  public static final boolean DEFAULT_DISABLED = false;

  private boolean m_bChecked = DEFAULT_CHECKED;
  private boolean m_bDefault = DEFAULT_DEFAULT;
  private boolean m_bDisabled = DEFAULT_DISABLED;
  private ISimpleURL m_aIcon;
  private String m_sLabel;
  private String m_sRadioGroup;
  private EHCCommandType m_eType = EHCCommandType.DEFAULT;

  public HCCommand ()
  {
    super (EHTMLElement.COMMAND);
  }

  public final boolean isChecked ()
  {
    return m_bChecked;
  }

  @NonNull
  public final HCCommand setChecked (final boolean bChecked)
  {
    m_bChecked = bChecked;
    return this;
  }

  public final boolean isDefault ()
  {
    return m_bDefault;
  }

  @NonNull
  public final HCCommand setDefault (final boolean bDefault)
  {
    m_bDefault = bDefault;
    return this;
  }

  public final boolean isDisabled ()
  {
    return m_bDisabled;
  }

  @NonNull
  public final HCCommand setDisabled (final boolean bDisabled)
  {
    m_bDisabled = bDisabled;
    return this;
  }

  @Nullable
  public final ISimpleURL getIcon ()
  {
    return m_aIcon;
  }

  @NonNull
  public final HCCommand setIcon (@Nullable final ISimpleURL aIcon)
  {
    m_aIcon = aIcon;
    return this;
  }

  @Nullable
  public final String getLabel ()
  {
    return m_sLabel;
  }

  @NonNull
  public final HCCommand setLabel (@Nullable final String sLabel)
  {
    m_sLabel = sLabel;
    return this;
  }

  @Nullable
  public final String getRadioGroup ()
  {
    return m_sRadioGroup;
  }

  @NonNull
  public final HCCommand setRadioGroup (@Nullable final String sRadioGroup)
  {
    m_sRadioGroup = sRadioGroup;
    return this;
  }

  @NonNull
  public final EHCCommandType getType ()
  {
    return m_eType;
  }

  @NonNull
  public final HCCommand setType (@NonNull final EHCCommandType eType)
  {
    m_eType = ValueEnforcer.notNull (eType, "Type");
    return this;
  }

  @Override
  protected void fillMicroElement (final IMicroElement aElement, final IHCConversionSettingsToNode aConversionSettings)
  {
    super.fillMicroElement (aElement, aConversionSettings);
    if (m_bChecked)
      aElement.setAttribute (CHTMLAttributes.CHECKED, CHTMLAttributeValues.CHECKED);
    if (m_bDefault)
      aElement.setAttribute (CHTMLAttributes.DEFAULT, CHTMLAttributeValues.DEFAULT);
    if (m_bDisabled)
      aElement.setAttribute (CHTMLAttributes.DISABLED, CHTMLAttributeValues.DISABLED);
    if (m_aIcon != null)
      aElement.setAttribute (CHTMLAttributes.ICON,
                             m_aIcon.getWithCharset (aConversionSettings.getCharset ()).getAsString ());
    if (StringHelper.isNotEmpty (m_sLabel))
      aElement.setAttribute (CHTMLAttributes.LABEL, m_sLabel);
    if (StringHelper.isNotEmpty (m_sRadioGroup) && EHCCommandType.RADIO.equals (m_eType))
      aElement.setAttribute (CHTMLAttributes.RADIOGROUP, m_sRadioGroup);
    aElement.setAttribute (CHTMLAttributes.TYPE, m_eType);
  }

  @Override
  @NonNull
  public String getPlainText ()
  {
    return StringHelper.getNotNull (m_sLabel);
  }
}
