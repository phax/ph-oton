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

import java.util.Comparator;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.Immutable;
import com.helger.base.string.StringHelper;
import com.helger.photon.security.object.AbstractBusinessObjectMicroTypeConverter;
import com.helger.xml.microdom.IMicroElement;
import com.helger.xml.microdom.IMicroQName;
import com.helger.xml.microdom.MicroElement;
import com.helger.xml.microdom.MicroQName;
import com.helger.xml.microdom.util.MicroHelper;

@Immutable
public final class UserGroupMicroTypeConverter extends AbstractBusinessObjectMicroTypeConverter <UserGroup>
{
  private static final IMicroQName ATTR_NAME = new MicroQName ("name");
  private static final String ELEMENT_DESCRIPTION = "description";
  private static final String ELEMENT_USER = "user";
  private static final String ELEMENT_ROLE = "role";

  @NonNull
  public IMicroElement convertToMicroElement (@NonNull final UserGroup aUserGroup,
                                              @Nullable final String sNamespaceURI,
                                              @NonNull final String sTagName)
  {
    final IMicroElement aElement = new MicroElement (sNamespaceURI, sTagName);
    setObjectFields (aUserGroup, aElement);
    aElement.setAttribute (ATTR_NAME, aUserGroup.getName ());
    if (StringHelper.isNotEmpty (aUserGroup.getDescription ()))
      aElement.addElementNS (sNamespaceURI, ELEMENT_DESCRIPTION).addText (aUserGroup.getDescription ());
    for (final String sUserID : aUserGroup.getAllContainedUserIDs ().getSorted (Comparator.naturalOrder ()))
      aElement.addElementNS (sNamespaceURI, ELEMENT_USER).setAttribute (ATTR_ID, sUserID);
    for (final String sRoleID : aUserGroup.getAllContainedRoleIDs ().getSorted (Comparator.naturalOrder ()))
      aElement.addElementNS (sNamespaceURI, ELEMENT_ROLE).setAttribute (ATTR_ID, sRoleID);
    return aElement;
  }

  @NonNull
  public UserGroup convertToNative (@NonNull final IMicroElement aElement)
  {
    final String sName = aElement.getAttributeValue (ATTR_NAME);
    final String sDescription = MicroHelper.getChildTextContentTrimmed (aElement, ELEMENT_DESCRIPTION);

    final UserGroup aUserGroup = new UserGroup (getStubObject (aElement), sName, sDescription);
    for (final IMicroElement eUser : aElement.getAllChildElements (ELEMENT_USER))
      aUserGroup.assignUser (eUser.getAttributeValue (ATTR_ID));
    for (final IMicroElement eRole : aElement.getAllChildElements (ELEMENT_ROLE))
      aUserGroup.assignRole (eRole.getAttributeValue (ATTR_ID));
    return aUserGroup;
  }
}
