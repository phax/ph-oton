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
package com.helger.photon.uicore.page.handler;

import java.util.function.BiFunction;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.Immutable;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.id.IHasID;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.html.hc.html.forms.IHCForm;
import com.helger.photon.uicore.html.toolbar.IButtonToolbar;
import com.helger.photon.uicore.page.EShowList;
import com.helger.photon.uicore.page.IWebPageExecutionContext;
import com.helger.photon.uicore.page.IWebPageFormUIHandler;

@Immutable
public abstract class AbstractWebPageActionHandlerMulti <DATATYPE extends IHasID <String>, WPECTYPE extends IWebPageExecutionContext, FORM_TYPE extends IHCForm <FORM_TYPE>, TOOLBAR_TYPE extends IButtonToolbar <TOOLBAR_TYPE>>
                                                        implements
                                                        IWebPageActionHandlerMulti <DATATYPE, WPECTYPE>
{
  private final IWebPageFormUIHandler <FORM_TYPE, TOOLBAR_TYPE> m_aUIHandler;
  private final String m_sFieldName;
  private final BiFunction <WPECTYPE, String, DATATYPE> m_aResolver;

  protected AbstractWebPageActionHandlerMulti (@NonNull final IWebPageFormUIHandler <FORM_TYPE, TOOLBAR_TYPE> aUIHandler,
                                               @NonNull @Nonempty final String sFieldName,
                                               @NonNull final BiFunction <WPECTYPE, String, DATATYPE> aResolver)
  {
    m_aUIHandler = ValueEnforcer.notNull (aUIHandler, "UIHandler");
    m_sFieldName = ValueEnforcer.notEmpty (sFieldName, "FieldName");
    m_aResolver = ValueEnforcer.notNull (aResolver, "Resolver");
  }

  @NonNull
  protected final IWebPageFormUIHandler <FORM_TYPE, TOOLBAR_TYPE> getUIHandler ()
  {
    return m_aUIHandler;
  }

  @NonNull
  @Nonempty
  protected final String getFieldName ()
  {
    return m_sFieldName;
  }

  @NonNull
  @Nonempty
  protected final BiFunction <WPECTYPE, String, DATATYPE> getResolver ()
  {
    return m_aResolver;
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <DATATYPE> getAllSelectedObjects (@NonNull final WPECTYPE aWPEC)
  {
    final ICommonsList <DATATYPE> ret = new CommonsArrayList <> ();
    final ICommonsList <String> aIDs = aWPEC.params ().getAsStringList (m_sFieldName);
    if (aIDs != null)
      for (final String sID : aIDs)
        ret.addIfNotNull (m_aResolver.apply (aWPEC, sID));
    return ret;
  }

  public boolean isSelectedObjectRequired ()
  {
    return false;
  }

  @NonNull
  public EShowList handleAction (@NonNull final WPECTYPE aWPEC, @Nullable final DATATYPE aSelectedObject)
  {
    final ICommonsList <DATATYPE> aSelectedObjects = getAllSelectedObjects (aWPEC);
    return handleMultiAction (aWPEC, aSelectedObjects);
  }
}
