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
package com.helger.html.hc.html.script;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.html.annotation.OutOfBandNode;
import com.helger.html.js.IHasJSCode;

/**
 * This class represents an HTML &lt;script&gt; element with inline JS content.
 *
 * @author Philip Helger
 * @see HCScriptFile
 * @see HCScriptInlineOnDocumentReady
 */
@NotThreadSafe
@OutOfBandNode
public class HCScriptInline extends AbstractHCScriptInline <HCScriptInline>
{
  public HCScriptInline ()
  {
    super ();
  }

  public HCScriptInline (@NonNull final IHasJSCode aProvider)
  {
    super (aProvider);
  }
}
