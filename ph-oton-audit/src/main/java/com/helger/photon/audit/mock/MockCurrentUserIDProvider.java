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
package com.helger.photon.audit.mock;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.concurrent.Immutable;
import com.helger.security.authentication.subject.user.ICurrentUserIDProvider;

/**
 * Mock implementation of {@link ICurrentUserIDProvider}.
 *
 * @author Philip Helger
 */
@Immutable
public class MockCurrentUserIDProvider implements ICurrentUserIDProvider
{
  private static final MockCurrentUserIDProvider INSTANCE = new MockCurrentUserIDProvider ();

  private final String m_sUserID;

  public MockCurrentUserIDProvider ()
  {
    this ("unittest");
  }

  public MockCurrentUserIDProvider (@Nullable final String sUserID)
  {
    m_sUserID = sUserID;
  }

  @NonNull
  public static MockCurrentUserIDProvider getInstance ()
  {
    return INSTANCE;
  }

  @Nullable
  public String getCurrentUserID ()
  {
    return m_sUserID;
  }
}
