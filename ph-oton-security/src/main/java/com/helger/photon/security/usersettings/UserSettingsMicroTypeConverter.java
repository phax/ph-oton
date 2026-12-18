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
import com.helger.annotation.concurrent.Immutable;
import com.helger.collection.commons.CommonsLinkedHashMap;
import com.helger.collection.commons.ICommonsOrderedMap;
import com.helger.xml.microdom.IMicroElement;
import com.helger.xml.microdom.MicroElement;
import com.helger.xml.microdom.convert.IMicroTypeConverter;

/**
 * Micro type converter for class {@link UserSettings}.
 *
 * @author Philip Helger
 * @since 10.10.0
 */
@Immutable
public final class UserSettingsMicroTypeConverter implements IMicroTypeConverter <UserSettings>
{
  private static final String ATTR_USER_ID = "userid";
  private static final String ELEMENT_SETTING = "setting";
  private static final String ATTR_KEY = "key";

  @NonNull
  public IMicroElement convertToMicroElement (@NonNull final UserSettings aValue,
                                              @Nullable final String sNamespaceURI,
                                              @NonNull @Nonempty final String sTagName)
  {
    final IMicroElement aElement = new MicroElement (sNamespaceURI, sTagName);
    aElement.setAttribute (ATTR_USER_ID, aValue.getUserID ());
    for (final Map.Entry <String, String> aEntry : aValue.getAllSettings ().entrySet ())
    {
      aElement.addElementNS (sNamespaceURI, ELEMENT_SETTING)
              .setAttribute (ATTR_KEY, aEntry.getKey ())
              .addText (aEntry.getValue ());
    }
    return aElement;
  }

  @NonNull
  public UserSettings convertToNative (@NonNull final IMicroElement aElement)
  {
    final String sUserID = aElement.getAttributeValue (ATTR_USER_ID);
    final ICommonsOrderedMap <String, String> aSettings = new CommonsLinkedHashMap <> ();
    for (final IMicroElement eSetting : aElement.getAllChildElements (ELEMENT_SETTING))
      aSettings.put (eSetting.getAttributeValue (ATTR_KEY), eSetting.getTextContent ());
    return new UserSettings (sUserID, aSettings);
  }
}
