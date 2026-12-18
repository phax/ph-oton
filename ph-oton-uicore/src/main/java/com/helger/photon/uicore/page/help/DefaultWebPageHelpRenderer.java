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
package com.helger.photon.uicore.page.help;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.Immutable;
import com.helger.html.hc.IHCNode;
import com.helger.html.hc.html.grouping.HCDiv;
import com.helger.photon.uicore.css.CUICoreCSS;
import com.helger.photon.uicore.page.IWebPageExecutionContext;

/**
 * The default {@link IWebPageHelpRenderer}, that puts the help content into a div with the CSS
 * class {@link CUICoreCSS#CSS_CLASS_PAGE_HELP}.
 *
 * @author Philip Helger
 * @since 10.10.0
 */
@Immutable
public class DefaultWebPageHelpRenderer implements IWebPageHelpRenderer
{
  @NonNull
  public IHCNode createHelpNode (@NonNull final IWebPageExecutionContext aWPEC, @NonNull final IHCNode aHelpContent)
  {
    return new HCDiv ().addClass (CUICoreCSS.CSS_CLASS_PAGE_HELP).addChild (aHelpContent);
  }
}
