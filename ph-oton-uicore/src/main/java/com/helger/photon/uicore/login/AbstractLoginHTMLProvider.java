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
package com.helger.photon.uicore.login;

import java.util.Locale;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.annotation.style.OverrideOnDemand;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.photon.core.EPhotonCoreText;
import com.helger.photon.core.html.AbstractSWECHTMLProvider;
import com.helger.photon.uicore.page.IWebPageCSRFHandler;
import com.helger.photon.uicore.page.WebPageCSRFHandler;
import com.helger.security.authentication.credentials.ICredentialValidationResult;

/**
 * Abstract base class for providing an HTML login screen.
 *
 * @author Philip Helger
 */
@NotThreadSafe
public abstract class AbstractLoginHTMLProvider extends AbstractSWECHTMLProvider
{
  private final boolean m_bLoginError;
  private final ICredentialValidationResult m_aLoginResult;
  private IWebPageCSRFHandler m_aCSRFHandler = WebPageCSRFHandler.INSTANCE;

  public AbstractLoginHTMLProvider (final boolean bLoginError, @NonNull final ICredentialValidationResult aLoginResult)
  {
    m_bLoginError = bLoginError;
    m_aLoginResult = ValueEnforcer.notNull (aLoginResult, "LoginResult");
  }

  /**
   * @return <code>true</code> if the login screen is shown for an error, <code>false</code> if the
   *         login screen is shown for the first time.
   */
  public final boolean isLoginError ()
  {
    return m_bLoginError;
  }

  @NonNull
  public final ICredentialValidationResult getLoginResult ()
  {
    return m_aLoginResult;
  }

  /**
   * @return The current CSRF handler. Never <code>null</code>.
   */
  @NonNull
  public final IWebPageCSRFHandler getCSRFHandler ()
  {
    return m_aCSRFHandler;
  }

  /**
   * Set the CSRF handler to be used.
   *
   * @param aCSRFHandler
   *        The new handler. May not be <code>null</code>.
   */
  public final void setCSRFHandler (@NonNull final IWebPageCSRFHandler aCSRFHandler)
  {
    m_aCSRFHandler = ValueEnforcer.notNull (aCSRFHandler, "CSRFHandler");
  }

  @Nullable
  @OverrideOnDemand
  protected String getTextHeader (@NonNull final Locale aDisplayLocale)
  {
    return EPhotonCoreText.LOGIN_HEADER.getDisplayText (aDisplayLocale);
  }

  @Nullable
  @OverrideOnDemand
  protected String getTextErrorMessage (@NonNull final Locale aDisplayLocale,
                                        @NonNull final ICredentialValidationResult aLoginResult)
  {
    return EPhotonCoreText.LOGIN_ERROR_MSG.getDisplayText (aDisplayLocale) +
           " " +
           aLoginResult.getDisplayText (aDisplayLocale);
  }

  @Nullable
  @OverrideOnDemand
  protected String getTextFieldUserName (@NonNull final Locale aDisplayLocale)
  {
    return EPhotonCoreText.LOGIN_FIELD_USERNAME.getDisplayText (aDisplayLocale);
  }

  @Nullable
  @OverrideOnDemand
  protected String getTextFieldPassword (@NonNull final Locale aDisplayLocale)
  {
    return EPhotonCoreText.LOGIN_FIELD_PASSWORD.getDisplayText (aDisplayLocale);
  }

  @Nullable
  @OverrideOnDemand
  protected String getLoginButtonText (@NonNull final Locale aDisplayLocale)
  {
    return EPhotonCoreText.LOGIN_BUTTON_SUBMIT.getDisplayText (aDisplayLocale);
  }
}
