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
package com.helger.photon.tinymce4.config;

import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.Immutable;
import com.helger.annotation.style.IsSPIImplementation;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.thirdparty.ELicense;
import com.helger.base.thirdparty.IThirdPartyModule;
import com.helger.base.thirdparty.IThirdPartyModuleProviderSPI;
import com.helger.base.thirdparty.ThirdPartyModule;
import com.helger.photon.tinymce4.CTinyMCE4;

/**
 * Implement this SPI interface if your JAR file contains external third party modules.
 *
 * @author Philip Helger
 */
@Immutable
@IsSPIImplementation
public final class ThirdPartyModuleProvider_ph_oton_tinymce4 implements IThirdPartyModuleProviderSPI
{
  public static final IThirdPartyModule TINYMCE4 = ThirdPartyModule.builder ()
                                                                   .displayName ("TinyMCE")
                                                                   .copyrightOwner ("Moxiecode Systems AB")
                                                                   .license (ELicense.LGPL21)
                                                                   .version (CTinyMCE4.TINYMCE_VERSION)
                                                                   .webSiteUrl ("http://www.tinymce.com")
                                                                   .build ();

  @Nullable
  @ReturnsMutableCopy
  public IThirdPartyModule [] getAllThirdPartyModules ()
  {
    return new IThirdPartyModule [] { TINYMCE4 };
  }
}
