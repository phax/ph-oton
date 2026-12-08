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
package com.helger.photon.security.usersettings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.concurrent.atomic.AtomicInteger;

import org.jspecify.annotations.NonNull;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestRule;

import com.helger.collection.commons.CommonsLinkedHashMap;
import com.helger.collection.commons.ICommonsOrderedMap;
import com.helger.photon.app.mock.PhotonAppWebTestRule;
import com.helger.photon.security.CSecurity;
import com.helger.photon.security.login.LoggedInUserManager;
import com.helger.photon.security.mgr.PhotonSecurityManager;
import com.helger.security.authentication.subject.user.ICurrentUserIDProvider;
import com.helger.xml.mock.XMLTestHelper;

/**
 * Test class for class {@link UserSettingsManager}.
 *
 * @author Philip Helger
 */
public final class UserSettingsManagerTest
{
  @Rule
  public final TestRule m_aRule = new PhotonAppWebTestRule ().setDeleteAllData (true);

  @Test
  public void testMicroTypeConversion ()
  {
    XMLTestHelper.testMicroTypeConversion (new UserSettings ("user1", null));

    final ICommonsOrderedMap <String, String> aMap = new CommonsLinkedHashMap <> ();
    aMap.put ("key1", "value1");
    aMap.put ("key2", "");
    aMap.put ("key3", "with <special> & \"chars\"");
    XMLTestHelper.testMicroTypeConversion (new UserSettings ("user1", aMap));
  }

  @Test
  public void testBasic ()
  {
    PhotonSecurityManager.getUserMgr ().createDefaultsForTest ();
    final IUserSettingsManager aMgr = PhotonSecurityManager.getUserSettingsMgr ();
    final String sUserID = CSecurity.USER_USER_ID;

    final AtomicInteger aChanged = new AtomicInteger (0);
    final AtomicInteger aRemoved = new AtomicInteger (0);
    final AtomicInteger aAllRemoved = new AtomicInteger (0);
    aMgr.userSettingsModificationCallbacks ().add (new IUserSettingsModificationCallback ()
    {
      @Override
      public void onUserSettingChanged (@NonNull final String sCBUserID,
                                        @NonNull final String sKey,
                                        @NonNull final String sNewValue)
      {
        aChanged.incrementAndGet ();
      }

      @Override
      public void onUserSettingRemoved (@NonNull final String sCBUserID, @NonNull final String sKey)
      {
        aRemoved.incrementAndGet ();
      }

      @Override
      public void onAllUserSettingsRemoved (@NonNull final String sCBUserID)
      {
        aAllRemoved.incrementAndGet ();
      }
    });

    assertNull (aMgr.getUserSetting (sUserID, "help"));
    assertTrue (aMgr.getAllUserSettings (sUserID).isEmpty ());
    assertFalse (aMgr.getUserSettingAsBoolean (sUserID, "help", false));
    assertTrue (aMgr.getUserSettingAsBoolean (sUserID, "help", true));

    // Set
    assertTrue (aMgr.setUserSetting (sUserID, "help", "true").isChanged ());
    assertEquals ("true", aMgr.getUserSetting (sUserID, "help"));
    assertTrue (aMgr.getUserSettingAsBoolean (sUserID, "help", false));
    assertEquals (1, aChanged.get ());

    // Same value again
    assertTrue (aMgr.setUserSetting (sUserID, "help", "true").isUnchanged ());
    assertEquals (1, aChanged.get ());

    // Second setting
    assertTrue (aMgr.setUserSetting (sUserID, "pagesize", "50").isChanged ());
    assertEquals (50, aMgr.getUserSettingAsInt (sUserID, "pagesize", 10));
    assertEquals (2, aMgr.getAllUserSettings (sUserID).size ());
    assertEquals (2, aChanged.get ());

    // Other users are not affected
    assertNull (aMgr.getUserSetting (CSecurity.USER_ADMINISTRATOR_ID, "help"));

    // Unknown user
    assertTrue (aMgr.setUserSetting ("does-not-exist", "help", "true").isUnchanged ());
    assertTrue (aMgr.setUserSetting (null, "help", "true").isUnchanged ());
    assertNull (aMgr.getUserSetting ("does-not-exist", "help"));

    // Remove one
    assertTrue (aMgr.removeUserSetting (sUserID, "help").isChanged ());
    assertTrue (aMgr.removeUserSetting (sUserID, "help").isUnchanged ());
    assertNull (aMgr.getUserSetting (sUserID, "help"));
    assertEquals (1, aRemoved.get ());

    // Remove via null value
    assertTrue (aMgr.setUserSetting (sUserID, "pagesize", null).isChanged ());
    assertTrue (aMgr.getAllUserSettings (sUserID).isEmpty ());
    assertEquals (2, aRemoved.get ());

    // Remove all
    assertTrue (aMgr.setUserSetting (sUserID, "a", "1").isChanged ());
    assertTrue (aMgr.setUserSetting (sUserID, "b", "2").isChanged ());
    assertTrue (aMgr.removeAllUserSettings (sUserID).isChanged ());
    assertTrue (aMgr.removeAllUserSettings (sUserID).isUnchanged ());
    assertTrue (aMgr.getAllUserSettings (sUserID).isEmpty ());
    assertEquals (1, aAllRemoved.get ());
  }

  @Test
  public void testSettingsSurviveUserDeletion ()
  {
    PhotonSecurityManager.getUserMgr ().createDefaultsForTest ();
    final IUserSettingsManager aMgr = PhotonSecurityManager.getUserSettingsMgr ();
    final String sUserID = CSecurity.USER_USER_ID;

    assertTrue (aMgr.setUserSetting (sUserID, "help", "true").isChanged ());
    assertTrue (PhotonSecurityManager.getUserMgr ().deleteUser (sUserID).isChanged ());
    assertEquals ("true", aMgr.getUserSetting (sUserID, "help"));
    assertTrue (PhotonSecurityManager.getUserMgr ().undeleteUser (sUserID).isChanged ());
    assertEquals ("true", aMgr.getUserSetting (sUserID, "help"));
  }

  @Test (expected = IllegalArgumentException.class)
  public void testKeyTooLong ()
  {
    PhotonSecurityManager.getUserMgr ().createDefaultsForTest ();
    PhotonSecurityManager.getUserSettingsMgr ()
                         .setUserSetting (CSecurity.USER_USER_ID,
                                          "x".repeat (UserSettingsHelper.SETTING_KEY_MAX_LENGTH + 1),
                                          "v");
  }

  @Test
  public void testGetUnifiedKey ()
  {
    assertEquals ("ui.help.extended", UserSettingsHelper.getUnifiedKey ("ui.help.extended"));
    assertEquals ("ui.help.extended", UserSettingsHelper.getUnifiedKey ("  UI.Help.Extended\t"));
    assertEquals ("a", UserSettingsHelper.getUnifiedKey ("A"));
    assertEquals ("datatables.page-size", UserSettingsHelper.getUnifiedKey ("datatables.page-size"));
    assertEquals ("a_b.c-d.1", UserSettingsHelper.getUnifiedKey ("a_b.c-d.1"));
    assertEquals ("x".repeat (UserSettingsHelper.SETTING_KEY_MAX_LENGTH),
                  UserSettingsHelper.getUnifiedKey ("x".repeat (UserSettingsHelper.SETTING_KEY_MAX_LENGTH)));

    assertNull (UserSettingsHelper.getUnifiedKey (null));
    assertNull (UserSettingsHelper.getUnifiedKey (""));
    assertNull (UserSettingsHelper.getUnifiedKey ("   "));
    assertNull (UserSettingsHelper.getUnifiedKey ("1abc"));
    assertNull (UserSettingsHelper.getUnifiedKey ("_abc"));
    assertNull (UserSettingsHelper.getUnifiedKey (".abc"));
    assertNull (UserSettingsHelper.getUnifiedKey ("abc."));
    assertNull (UserSettingsHelper.getUnifiedKey ("a..b"));
    assertNull (UserSettingsHelper.getUnifiedKey ("a b"));
    assertNull (UserSettingsHelper.getUnifiedKey ("\u00e4bc"));
    assertNull (UserSettingsHelper.getUnifiedKey ("a$b"));
    assertNull (UserSettingsHelper.getUnifiedKey ("x".repeat (UserSettingsHelper.SETTING_KEY_MAX_LENGTH + 1)));
  }

  @Test
  public void testKeysAreCaseInsensitiveAndTrimmed ()
  {
    PhotonSecurityManager.getUserMgr ().createDefaultsForTest ();
    final IUserSettingsManager aMgr = PhotonSecurityManager.getUserSettingsMgr ();
    final String sUserID = CSecurity.USER_USER_ID;

    assertTrue (aMgr.setUserSetting (sUserID, " UI.Help ", "true").isChanged ());
    assertEquals ("true", aMgr.getUserSetting (sUserID, "ui.help"));
    assertEquals ("true", aMgr.getUserSetting (sUserID, "UI.HELP"));
    assertEquals ("[ui.help]", aMgr.getAllUserSettings (sUserID).keySet ().toString ());

    // Same key in a different case is the same setting
    assertTrue (aMgr.setUserSetting (sUserID, "ui.HELP", "true").isUnchanged ());
    assertTrue (aMgr.setUserSetting (sUserID, "ui.HELP", "false").isChanged ());
    assertEquals (1, aMgr.getAllUserSettings (sUserID).size ());

    assertTrue (aMgr.removeUserSetting (sUserID, "  Ui.Help").isChanged ());
    assertTrue (aMgr.getAllUserSettings (sUserID).isEmpty ());
  }

  @Test
  public void testInvalidKey ()
  {
    PhotonSecurityManager.getUserMgr ().createDefaultsForTest ();
    final IUserSettingsManager aMgr = PhotonSecurityManager.getUserSettingsMgr ();
    final String sUserID = CSecurity.USER_USER_ID;

    for (final String sKey : new String [] { "", " ", "a..b", "1a", "a b", "\u00e4" })
    {
      try
      {
        aMgr.setUserSetting (sUserID, sKey, "v");
        fail ("Key '" + sKey + "' should be invalid");
      }
      catch (final IllegalArgumentException ex)
      {
        // expected
      }
      // Reads and removals don't throw
      assertNull (aMgr.getUserSetting (sUserID, sKey));
      assertTrue (aMgr.removeUserSetting (sUserID, sKey).isUnchanged ());
      if (!sKey.isEmpty ())
        assertNull (UserSettingsHelper.getSessionValue (sKey));
    }
    assertNull (aMgr.getUserSetting (sUserID, null));
    assertTrue (aMgr.removeUserSetting (sUserID, null).isUnchanged ());
  }

  @Test
  public void testValueMaxLength ()
  {
    PhotonSecurityManager.getUserMgr ().createDefaultsForTest ();
    final IUserSettingsManager aMgr = PhotonSecurityManager.getUserSettingsMgr ();
    final String sUserID = CSecurity.USER_USER_ID;

    final String sMax = "x".repeat (UserSettingsHelper.SETTING_VALUE_MAX_LENGTH);
    assertTrue (aMgr.setUserSetting (sUserID, "big", sMax).isChanged ());
    assertEquals (sMax, aMgr.getUserSetting (sUserID, "big"));

    try
    {
      aMgr.setUserSetting (sUserID, "big", sMax + "y");
      fail ("Value is too long");
    }
    catch (final IllegalArgumentException ex)
    {
      // expected
    }
    // Unchanged
    assertEquals (sMax, aMgr.getUserSetting (sUserID, "big"));
  }

  @Test
  public void testHelperFallback ()
  {
    final ICurrentUserIDProvider aUserIDProvider = LoggedInUserManager.getInstance ()::getCurrentUserID;

    // No session, no logged in user -> global default
    assertEquals ("def", UserSettingsHelper.getEffectiveValue ("help", aUserIDProvider, () -> "def"));
    assertTrue (UserSettingsHelper.getEffectiveValueAsBoolean ("help", aUserIDProvider, true));
    assertFalse (UserSettingsHelper.getEffectiveValueAsBoolean ("help", aUserIDProvider, false));

    // Session value has precedence
    UserSettingsHelper.setSessionValue ("Help", "session");
    assertEquals ("session", UserSettingsHelper.getEffectiveValue ("help", aUserIDProvider, () -> "def"));
    assertEquals ("session", UserSettingsHelper.getEffectiveValue (" HELP ", aUserIDProvider, () -> "def"));
    UserSettingsHelper.setSessionValue ("help", null);
    assertEquals ("def", UserSettingsHelper.getEffectiveValue ("help", aUserIDProvider, () -> "def"));
  }
}
