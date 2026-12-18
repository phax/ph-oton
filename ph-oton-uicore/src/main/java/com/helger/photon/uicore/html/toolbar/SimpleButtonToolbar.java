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
package com.helger.photon.uicore.html.toolbar;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.html.hc.html.forms.HCButton;
import com.helger.html.hc.html.forms.HCButton_Submit;
import com.helger.html.hc.html.grouping.AbstractHCDiv;
import com.helger.html.js.IHasJSCode;
import com.helger.photon.core.execcontext.ILayoutExecutionContext;
import com.helger.photon.uicore.icon.IIcon;
import com.helger.url.ISimpleURL;
import com.helger.url.SimpleURL;

/**
 * Simple button toolbar
 *
 * @author Philip Helger
 */
@NotThreadSafe
public class SimpleButtonToolbar extends AbstractHCDiv <SimpleButtonToolbar> implements
                                 IButtonToolbar <SimpleButtonToolbar>
{
  private final SimpleURL m_aSelfHref;

  public SimpleButtonToolbar (@NonNull final ILayoutExecutionContext aLEC)
  {
    this (aLEC.getSelfHref ());
  }

  public SimpleButtonToolbar (@NonNull final SimpleURL aSelfHref)
  {
    m_aSelfHref = ValueEnforcer.notNull (aSelfHref, "SelfHref");
  }

  @Override
  @NonNull
  public ISimpleURL getSelfHref ()
  {
    return m_aSelfHref;
  }

  @NonNull
  public final HCButton addAndReturnButton (@Nullable final String sCaption,
                                            @Nullable final IHasJSCode aOnClick,
                                            @Nullable final IIcon aIcon)
  {
    return addAndReturnChild (new HCButton ().addChild (aIcon == null ? null : aIcon.getAsNode ())
                                             .addChild (sCaption)
                                             .setOnClick (aOnClick));
  }

  @NonNull
  public final HCButton_Submit addAndReturnSubmitButton (@Nullable final String sCaption,
                                                         @Nullable final IHasJSCode aOnClick,
                                                         @Nullable final IIcon aIcon)
  {
    return addAndReturnChild (new HCButton_Submit ().addChild (aIcon == null ? null : aIcon.getAsNode ())
                                                    .addChild (sCaption)
                                                    .setOnClick (aOnClick));
  }
}
