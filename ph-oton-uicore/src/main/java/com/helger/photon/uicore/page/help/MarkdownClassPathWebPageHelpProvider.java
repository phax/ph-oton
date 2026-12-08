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

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.ThreadSafe;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.io.stream.StreamHelper;
import com.helger.base.string.StringHelper;
import com.helger.base.string.StringReplace;
import com.helger.html.hc.IHCNode;
import com.helger.io.resource.ClassPathResource;
import com.helger.photon.markdown.MarkdownConfiguration;
import com.helger.photon.markdown.MarkdownProcessor;

/**
 * An {@link IWebPageHelpProvider} that reads the help of a page from the Markdown file
 * <code>{basePath}{language}/{pageID}.md</code> in the class path, and renders it to HTML. If no
 * file exists for the language of the display locale, the file of the fallback language is used.
 * Pages without a help file show no help. The raw texts are cached.
 * <p>
 * Placeholders in the form <code>${Name}</code> are replaced with the current value of the
 * supplier registered via {@link #addPlaceholder(String, Supplier)}. Placeholders should be added
 * before the provider is used.
 * </p>
 *
 * @author Philip Helger
 * @since 10.10.0
 */
@ThreadSafe
public class MarkdownClassPathWebPageHelpProvider implements IWebPageHelpProvider
{
  public static final String DEFAULT_FALLBACK_LANGUAGE = "en";

  private static final Logger LOGGER = LoggerFactory.getLogger (MarkdownClassPathWebPageHelpProvider.class);

  private final String m_sBasePath;
  private final ClassLoader m_aClassLoader;
  private final String m_sFallbackLanguage;
  private final Map <String, Supplier <String>> m_aPlaceholders = new ConcurrentHashMap <> ();
  // Cache for the raw Markdown texts. The empty string means "no help text".
  private final Map <String, String> m_aCache = new ConcurrentHashMap <> ();

  /**
   * Constructor
   *
   * @param sBasePath
   *        The class path base path, e.g. <code>"app/help/"</code>. A trailing slash is added if
   *        missing. May neither be <code>null</code> nor empty.
   * @param aClassLoader
   *        The class loader to read the files with. May be <code>null</code> to use the default
   *        class loader.
   * @param sFallbackLanguage
   *        The language to use if no help file exists for the language of the display locale. May
   *        neither be <code>null</code> nor empty.
   */
  public MarkdownClassPathWebPageHelpProvider (@NonNull @Nonempty final String sBasePath,
                                               @Nullable final ClassLoader aClassLoader,
                                               @NonNull @Nonempty final String sFallbackLanguage)
  {
    ValueEnforcer.notEmpty (sBasePath, "BasePath");
    ValueEnforcer.notEmpty (sFallbackLanguage, "FallbackLanguage");
    m_sBasePath = sBasePath.endsWith ("/") ? sBasePath : sBasePath + "/";
    m_aClassLoader = aClassLoader;
    m_sFallbackLanguage = sFallbackLanguage;
  }

  /**
   * Constructor using the default class loader and the fallback language
   * {@link #DEFAULT_FALLBACK_LANGUAGE}.
   *
   * @param sBasePath
   *        The class path base path, e.g. <code>"app/help/"</code>. A trailing slash is added if
   *        missing. May neither be <code>null</code> nor empty.
   */
  public MarkdownClassPathWebPageHelpProvider (@NonNull @Nonempty final String sBasePath)
  {
    this (sBasePath, null, DEFAULT_FALLBACK_LANGUAGE);
  }

  /**
   * @return The base path in the class path, always ending with a slash. Never <code>null</code>.
   */
  @NonNull
  @Nonempty
  public final String getBasePath ()
  {
    return m_sBasePath;
  }

  /**
   * @return The language that is used, if no help file exists for the language of the display
   *         locale. Never <code>null</code>.
   */
  @NonNull
  @Nonempty
  public final String getFallbackLanguage ()
  {
    return m_sFallbackLanguage;
  }

  /**
   * Add a placeholder, that is replaced in all help texts.
   *
   * @param sName
   *        The placeholder name without the surrounding <code>${</code> and <code>}</code>. May
   *        neither be <code>null</code> nor empty.
   * @param aValueSupplier
   *        The supplier of the replacement value. It is called each time a help text is used. May
   *        not be <code>null</code>.
   * @return this for chaining
   */
  @NonNull
  public final MarkdownClassPathWebPageHelpProvider addPlaceholder (@NonNull @Nonempty final String sName,
                                                                    @NonNull final Supplier <String> aValueSupplier)
  {
    ValueEnforcer.notEmpty (sName, "Name");
    ValueEnforcer.notNull (aValueSupplier, "ValueSupplier");
    m_aPlaceholders.put ("${" + sName + "}", aValueSupplier);
    return this;
  }

  @NonNull
  private String _readHelpText (@NonNull final String sPath)
  {
    final ClassPathResource aRes = m_aClassLoader != null ? new ClassPathResource (sPath, m_aClassLoader)
                                                          : new ClassPathResource (sPath);
    if (!aRes.exists ())
      return "";

    final String ret = StreamHelper.getAllBytesAsString (aRes, StandardCharsets.UTF_8);
    if (ret == null)
    {
      LOGGER.warn ("Failed to read help text from '" + sPath + "'");
      return "";
    }
    LOGGER.debug ("Read help text from '" + sPath + "'");
    return ret;
  }

  @NonNull
  private String _getCachedHelpText (@NonNull final String sLanguage, @NonNull final String sPageID)
  {
    final String sPath = m_sBasePath + sLanguage + "/" + sPageID + ".md";
    return m_aCache.computeIfAbsent (sPath, this::_readHelpText);
  }

  /**
   * Get the raw Markdown help text of a page, with all placeholders replaced.
   *
   * @param sPageID
   *        The ID of the page. May neither be <code>null</code> nor empty.
   * @param aDisplayLocale
   *        The display locale to use. May not be <code>null</code>.
   * @return <code>null</code> if no help text is available for the page.
   */
  @Nullable
  public String getHelpText (@NonNull @Nonempty final String sPageID, @NonNull final Locale aDisplayLocale)
  {
    ValueEnforcer.notEmpty (sPageID, "PageID");
    ValueEnforcer.notNull (aDisplayLocale, "DisplayLocale");

    String sText = "";
    final String sLanguage = aDisplayLocale.getLanguage ();
    if (StringHelper.isNotEmpty (sLanguage) && !m_sFallbackLanguage.equals (sLanguage))
      sText = _getCachedHelpText (sLanguage, sPageID);
    if (sText.isEmpty ())
      sText = _getCachedHelpText (m_sFallbackLanguage, sPageID);
    if (StringHelper.isBlank (sText))
      return null;

    for (final Map.Entry <String, Supplier <String>> aEntry : m_aPlaceholders.entrySet ())
      sText = StringReplace.replaceAll (sText, aEntry.getKey (), StringHelper.getNotNull (aEntry.getValue ().get ()));
    return sText;
  }

  @Nullable
  public IHCNode getHelpContent (@NonNull @Nonempty final String sPageID, @NonNull final Locale aDisplayLocale)
  {
    final String sText = getHelpText (sPageID, aDisplayLocale);
    if (sText == null)
      return null;

    try
    {
      return new MarkdownProcessor (MarkdownConfiguration.DEFAULT_EXTENSIONS).process (sText).getNodeList ();
    }
    catch (final IOException ex)
    {
      throw new UncheckedIOException ("Failed to process the help text of page '" + sPageID + "'", ex);
    }
  }

  /**
   * Remove all cached help texts, so that they are read again on the next access.
   */
  public void clearCache ()
  {
    m_aCache.clear ();
  }
}
