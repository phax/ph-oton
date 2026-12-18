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
package com.helger.photon.uictrls.datatables.plugins;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.html.jscode.JSAssocArray;

@NotThreadSafe
public class DTPButtonsDom
{
  /** DOM configuration for individual button elements. */
  private DTPButtonsDomButton m_aButton;
  /** DOM configuration of a button container element. */
  private DTPButtonsDomButtonContainer m_aButtonContainer;
  /** DOM configuration of a button liner element. */
  private DTPButtonsDomButtonLiner m_aButtonLiner;
  /** DOM configuration of the collection display. */
  private DTPButtonsDomCollection m_aCollection;
  /** DOM configuration of the Buttons container element. */
  private DTPButtonsDomContainer m_aContainer;

  @NonNull
  public DTPButtonsDom setButton (@Nullable final DTPButtonsDomButton aButton)
  {
    m_aButton = aButton;
    return this;
  }

  @NonNull
  public DTPButtonsDom setButtonContainer (@Nullable final DTPButtonsDomButtonContainer aButtonContainer)
  {
    m_aButtonContainer = aButtonContainer;
    return this;
  }

  @NonNull
  public DTPButtonsDom setButtonLiner (@Nullable final DTPButtonsDomButtonLiner aButtonLiner)
  {
    m_aButtonLiner = aButtonLiner;
    return this;
  }

  @NonNull
  public DTPButtonsDom setCollection (@Nullable final DTPButtonsDomCollection aCollection)
  {
    m_aCollection = aCollection;
    return this;
  }

  @NonNull
  public DTPButtonsDom setContainer (@Nullable final DTPButtonsDomContainer aContainer)
  {
    m_aContainer = aContainer;
    return this;
  }

  @NonNull
  public JSAssocArray getAsJS ()
  {
    final JSAssocArray ret = new JSAssocArray ();
    if (m_aButton != null)
      ret.add ("button", m_aButton.getAsJS ());
    if (m_aButtonContainer != null)
      ret.add ("buttonContainer", m_aButtonContainer.getAsJS ());
    if (m_aButtonLiner != null)
      ret.add ("buttonLiner", m_aButtonLiner.getAsJS ());
    if (m_aCollection != null)
      ret.add ("collection", m_aCollection.getAsJS ());
    if (m_aContainer != null)
      ret.add ("container", m_aContainer.getAsJS ());
    return ret;
  }
}
