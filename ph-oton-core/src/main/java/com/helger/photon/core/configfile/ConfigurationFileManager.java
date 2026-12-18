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
package com.helger.photon.core.configfile;

import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.annotation.concurrent.GuardedBy;
import com.helger.annotation.concurrent.ThreadSafe;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.annotation.style.UsedViaReflection;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.collection.commons.CommonsLinkedHashMap;
import com.helger.collection.commons.ICommonsList;
import com.helger.collection.commons.ICommonsOrderedMap;
import com.helger.config.IConfig;
import com.helger.config.json.source.ConfigurationSourceJson;
import com.helger.config.source.resource.IConfigurationSourceResource;
import com.helger.config.source.resource.properties.ConfigurationSourceProperties;
import com.helger.scope.singleton.AbstractGlobalSingleton;

/**
 * A non-persisting manager for {@link ConfigurationFile} objects. Needs to be initialized manually
 * at startup.
 *
 * @author Philip Helger
 */
@ThreadSafe
public final class ConfigurationFileManager extends AbstractGlobalSingleton
{
  private static final Logger LOGGER = LoggerFactory.getLogger (ConfigurationFileManager.class);

  @GuardedBy ("m_aRWLock")
  private final ICommonsOrderedMap <String, ConfigurationFile> m_aMap = new CommonsLinkedHashMap <> ();

  @Deprecated (forRemoval = false)
  @UsedViaReflection
  public ConfigurationFileManager ()
  {}

  @NonNull
  public static ConfigurationFileManager getInstance ()
  {
    return getGlobalSingleton (ConfigurationFileManager.class);
  }

  public void registerConfigurationFile (@NonNull final ConfigurationFile aConfigurationFile)
  {
    ValueEnforcer.notNull (aConfigurationFile, "ConfigurationFile");

    final String sID = aConfigurationFile.getID ();
    m_aRWLock.writeLocked (() -> {
      if (m_aMap.containsKey (sID))
        throw new IllegalArgumentException ("A configuration file " + sID + " is already registered!");
      m_aMap.put (sID, aConfigurationFile);
    });
  }

  /**
   * Register all configuration sources that are based on resources.
   *
   * @param aConfig
   *        The configuration to use. May not be <code>null</code>.
   * @since 8.2.7
   */
  public void registerAll (@NonNull final IConfig aConfig)
  {
    ValueEnforcer.notNull (aConfig, "Config");

    aConfig.forEachConfigurationValueProvider ((cvp, prio) -> {
      if (cvp instanceof final IConfigurationSourceResource aCVP)
      {
        // Find syntax
        final EConfigurationFileSyntax eSHL;
        if (aCVP instanceof ConfigurationSourceJson)
          eSHL = EConfigurationFileSyntax.JSON;
        else
          if (aCVP instanceof ConfigurationSourceProperties)
            eSHL = EConfigurationFileSyntax.PROPERTIES;
          else
            eSHL = EConfigurationFileSyntax.NONE;

        // Register
        final ConfigurationFile aCF = new ConfigurationFile (aCVP.getResource ()).setSyntaxHighlightLanguage (eSHL)
                                                                                 .setDescription ("Configuration Source; priority: " +
                                                                                                  aCVP.getPriority ());
        final boolean bAdded = m_aRWLock.writeLockedBoolean (() -> {
          if (m_aMap.containsKey (aCF.getID ()))
            return false;
          m_aMap.put (aCF.getID (), aCF);
          return true;
        });
        if (!bAdded)
        {
          if (LOGGER.isDebugEnabled ())
            LOGGER.debug ("Ignoring Configuration file '" +
                          aCVP.getResource ().getPath () +
                          "' because it is already registered.");
        }
      }
    });
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <ConfigurationFile> getAllConfigurationFiles ()
  {
    return m_aRWLock.readLockedGet (m_aMap::copyOfValues);
  }

  @Override
  public String toString ()
  {
    return ToStringGenerator.getDerived (super.toString ()).append ("Map", m_aMap).getToString ();
  }
}
