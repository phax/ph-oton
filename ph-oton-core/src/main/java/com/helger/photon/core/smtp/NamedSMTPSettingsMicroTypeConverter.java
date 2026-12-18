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

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.Immutable;
import com.helger.smtp.settings.ISMTPSettings;
import com.helger.smtp.settings.SMTPSettings;
import com.helger.xml.microdom.IMicroElement;
import com.helger.xml.microdom.MicroElement;
import com.helger.xml.microdom.convert.IMicroTypeConverter;
import com.helger.xml.microdom.convert.MicroTypeConverter;
import com.helger.xml.microdom.util.MicroHelper;

@Immutable
public final class NamedSMTPSettingsMicroTypeConverter implements IMicroTypeConverter <NamedSMTPSettings>
{
  private static final String ATTR_ID = "id";
  private static final String ELEMENT_NAME = "name";
  private static final String ELEMENT_SMTPSETTINGS = "smtpsettings";

  @NonNull
  public IMicroElement convertToMicroElement (@NonNull final NamedSMTPSettings aNamedSMTPSettings,
                                              @Nullable final String sNamespaceURI,
                                              @NonNull final String sTagName)
  {
    final IMicroElement eSMTPSettings = new MicroElement (sNamespaceURI, sTagName);
    eSMTPSettings.setAttribute (ATTR_ID, aNamedSMTPSettings.getID ());
    eSMTPSettings.addElementNS (sNamespaceURI, ELEMENT_NAME).addText (aNamedSMTPSettings.getName ());
    eSMTPSettings.addChild (MicroTypeConverter.convertToMicroElement (aNamedSMTPSettings.getSMTPSettings (),
                                                                      sNamespaceURI,
                                                                      ELEMENT_SMTPSETTINGS));
    return eSMTPSettings;
  }

  @NonNull
  public NamedSMTPSettings convertToNative (@NonNull final IMicroElement eNamedSMTPSettings)
  {
    final String sID = eNamedSMTPSettings.getAttributeValue (ATTR_ID);

    final String sName = MicroHelper.getChildTextContent (eNamedSMTPSettings, ELEMENT_NAME);

    final IMicroElement eSMTPSettings = eNamedSMTPSettings.getFirstChildElement (ELEMENT_SMTPSETTINGS);
    final ISMTPSettings aSMTPSettings = MicroTypeConverter.convertToNative (eSMTPSettings, SMTPSettings.class);

    return new NamedSMTPSettings (sID, sName, aSMTPSettings);
  }
}
