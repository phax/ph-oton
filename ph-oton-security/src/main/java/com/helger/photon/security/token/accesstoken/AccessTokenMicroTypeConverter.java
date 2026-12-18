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
package com.helger.photon.security.token.accesstoken;

import java.time.LocalDateTime;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.Immutable;
import com.helger.photon.security.token.revocation.RevocationStatus;
import com.helger.xml.microdom.IMicroElement;
import com.helger.xml.microdom.IMicroQName;
import com.helger.xml.microdom.MicroElement;
import com.helger.xml.microdom.MicroQName;
import com.helger.xml.microdom.convert.IMicroTypeConverter;
import com.helger.xml.microdom.convert.MicroTypeConverter;

/**
 * Micro type converter for class {@link AccessToken}.
 *
 * @author Philip Helger
 */
@Immutable
public final class AccessTokenMicroTypeConverter implements IMicroTypeConverter <AccessToken>
{
  private static final IMicroQName ATTR_TOKEN_STRING = new MicroQName ("tokenstring");
  private static final IMicroQName ATTR_NOT_BEFORE = new MicroQName ("notbefore");
  private static final IMicroQName ATTR_NOT_AFTER = new MicroQName ("notafter");
  private static final String ELEMENT_REVOCATION = "revocation";

  @NonNull
  public IMicroElement convertToMicroElement (@NonNull final AccessToken aValue,
                                              @Nullable final String sNamespaceURI,
                                              @NonNull @Nonempty final String sTagName)
  {
    final IMicroElement aElement = new MicroElement (sNamespaceURI, sTagName);
    aElement.setAttribute (ATTR_TOKEN_STRING, aValue.getTokenString ());
    aElement.setAttributeWithConversion (ATTR_NOT_BEFORE, aValue.getNotBefore ());
    aElement.setAttributeWithConversion (ATTR_NOT_AFTER, aValue.getNotAfter ());
    aElement.addChild (MicroTypeConverter.convertToMicroElement (aValue.getRevocationStatus (),
                                                                 sNamespaceURI,
                                                                 ELEMENT_REVOCATION));
    return aElement;
  }

  @NonNull
  public AccessToken convertToNative (@NonNull final IMicroElement aElement)
  {
    final String sTokenString = aElement.getAttributeValue (ATTR_TOKEN_STRING);
    final LocalDateTime aNotBefore = aElement.getAttributeValueWithConversion (ATTR_NOT_BEFORE, LocalDateTime.class);
    final LocalDateTime aNotAfter = aElement.getAttributeValueWithConversion (ATTR_NOT_AFTER, LocalDateTime.class);
    final RevocationStatus aRevocationStatus = MicroTypeConverter.convertToNative (aElement.getFirstChildElement (ELEMENT_REVOCATION),
                                                                                   RevocationStatus.class);

    return new AccessToken (sTokenString, aNotBefore, aNotAfter, aRevocationStatus);
  }
}
