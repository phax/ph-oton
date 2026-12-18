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
package com.helger.photon.security.token.revocation;

import java.time.LocalDateTime;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.Immutable;
import com.helger.base.string.StringHelper;
import com.helger.base.string.StringParser;
import com.helger.xml.microdom.IMicroElement;
import com.helger.xml.microdom.MicroElement;
import com.helger.xml.microdom.convert.IMicroTypeConverter;
import com.helger.xml.microdom.util.MicroHelper;

/**
 * Micro type converter for class {@link RevocationStatus}.
 *
 * @author Philip Helger
 */
@Immutable
public final class RevocationStatusMicroTypeConverter implements IMicroTypeConverter <RevocationStatus>
{
  private static final String ATTR_IS_REVOKED = "isrevoked";
  private static final String ATTR_USER_ID = "ruserid";
  private static final String ATTR_DT = "rdt";
  private static final String ELEMENT_REASON = "reason";

  @NonNull
  public IMicroElement convertToMicroElement (@NonNull final RevocationStatus aValue,
                                              @Nullable final String sNamespaceURI,
                                              @NonNull @Nonempty final String sTagName)
  {
    final IMicroElement aElement = new MicroElement (sNamespaceURI, sTagName);
    aElement.setAttribute (ATTR_IS_REVOKED, aValue.isRevoked ());
    aElement.setAttribute (ATTR_USER_ID, aValue.getRevocationUserID ());
    aElement.setAttributeWithConversion (ATTR_DT, aValue.getRevocationDateTime ());
    if (StringHelper.isNotEmpty (aValue.getRevocationReason ()))
      aElement.addElementNS (sNamespaceURI, ELEMENT_REASON).addText (aValue.getRevocationReason ());
    return aElement;
  }

  @NonNull
  public RevocationStatus convertToNative (@NonNull final IMicroElement aElement)
  {
    final String sIsRevoked = aElement.getAttributeValue (ATTR_IS_REVOKED);
    final boolean bIsRevoked = StringParser.parseBool (sIsRevoked);

    final String sRevocationUserID = aElement.getAttributeValue (ATTR_USER_ID);
    final LocalDateTime aRevocationDT = aElement.getAttributeValueWithConversion (ATTR_DT, LocalDateTime.class);
    final String sRevocationReason = MicroHelper.getChildTextContent (aElement, ELEMENT_REASON);

    return new RevocationStatus (bIsRevoked, sRevocationUserID, aRevocationDT, sRevocationReason);
  }
}
