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
package com.helger.photon.security.login;

import java.util.Locale;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.base.id.IHasID;
import com.helger.base.lang.EnumHelper;
import com.helger.security.authentication.credentials.ICredentialValidationResult;
import com.helger.text.display.IHasDisplayText;

/**
 * Represents the different login results.
 *
 * @author Philip Helger
 */
public enum ELoginResult implements ICredentialValidationResult, IHasID <String>
{
  /** Login was successfully */
  SUCCESS ("SUCCESS", ELoginResultText.SUCCESS),
  /** Login was successfully but logged out previous session */
  SUCCESS_WITH_LOGOUT ("SUCCESS_WITH_LOGOUT", ELoginResultText.SUCCESS_WITH_LOGOUT),
  /** No such user */
  USER_NOT_EXISTING ("USER_NOT_EXISTING", ELoginResultText.USER_NOT_EXISTING),
  /** User is marked as deleted */
  USER_IS_DELETED ("USER_IS_DELETED", ELoginResultText.USER_IS_DELETED),
  /** User is disabled */
  USER_IS_DISABLED ("USER_IS_DISABLED", ELoginResultText.USER_IS_DISABLED),
  /** User does not have the correct role */
  USER_IS_MISSING_ROLE ("USER_IS_MISSING_ROLE", ELoginResultText.USER_IS_MISSING_ROLE),
  /** The provided password is invalid */
  INVALID_PASSWORD ("INVALID_PASSWORD", ELoginResultText.INVALID_PASSWORD),
  /** The user was already logged in */
  USER_ALREADY_LOGGED_IN ("USER_ALREADY_LOGGED_IN", ELoginResultText.USER_ALREADY_LOGGED_IN),
  /** Another user is already logged in this session */
  SESSION_ALREADY_HAS_USER ("SESSION_ALREADY_HAS_USER", ELoginResultText.SESSION_ALREADY_HAS_USER),
  /** No such token */
  TOKEN_NOT_EXISTING ("TOKEN_NOT_EXISTING", ELoginResultText.TOKEN_NOT_EXISTING);

  private final String m_sID;
  private final IHasDisplayText m_aErrorMsg;

  ELoginResult (@NonNull @Nonempty final String sID, @NonNull final IHasDisplayText aErrorMsg)
  {
    m_sID = sID;
    m_aErrorMsg = aErrorMsg;
  }

  /**
   * @return The ID of the login result. It equals the name of the constant, so that it stays the
   *         same as the value written into the telemetry before 10.11.0.
   * @since 10.11.0
   */
  @NonNull
  @Nonempty
  public String getID ()
  {
    return m_sID;
  }

  public boolean isSuccess ()
  {
    return this == SUCCESS || this == SUCCESS_WITH_LOGOUT;
  }

  public boolean hasMessage ()
  {
    // SUCCESS_WITH_LOGOUT is worth displaying
    return this != SUCCESS;
  }

  @Nullable
  public String getDisplayText (@NonNull final Locale aContentLocale)
  {
    return m_aErrorMsg.getDisplayText (aContentLocale);
  }

  /**
   * @param sID
   *        The ID to search. May be <code>null</code>.
   * @return <code>null</code> if no such login result exists.
   * @since 10.11.0
   */
  @Nullable
  public static ELoginResult getFromIDOrNull (@Nullable final String sID)
  {
    return EnumHelper.getFromIDOrNull (ELoginResult.class, sID);
  }
}
