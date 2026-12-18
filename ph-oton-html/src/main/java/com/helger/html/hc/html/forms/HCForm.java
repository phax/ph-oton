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
package com.helger.html.hc.html.forms;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.html.js.IHasJSCodeWithSettings;
import com.helger.url.ISimpleURL;

/**
 * Represents an HTML &lt;form&gt; element
 *
 * @author Philip Helger
 */
@NotThreadSafe
public class HCForm extends AbstractHCForm <HCForm>
{
  public HCForm ()
  {
    super ();
  }

  public HCForm (@NonNull final ISimpleURL aAction)
  {
    super (aAction);
  }

  public HCForm (@Nullable final IHasJSCodeWithSettings aAction)
  {
    super (aAction);
  }
}
