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
package com.helger.photon.app.resource;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.Writer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.UUID;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.Immutable;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.io.EAppend;
import com.helger.base.io.iface.IHasInputStream;
import com.helger.base.io.stream.StreamHelper;
import com.helger.base.string.StringHelper;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.datetime.helper.PDTFactory;
import com.helger.html.hc.IHCNode;
import com.helger.io.file.FileOperations;
import com.helger.io.resource.FileSystemResource;
import com.helger.mime.IMimeType;
import com.helger.photon.app.PhotonAppSettings;
import com.helger.photon.app.url.LinkHelper;
import com.helger.photon.io.WebFileIO;
import com.helger.url.ISimpleURL;
import com.helger.web.scope.IRequestWebScopeWithoutResponse;

/**
 * This class combines a {@link WebSiteResourceBundle} with an internal ID and a creation date time.
 * It is so to say the serialized version of a {@link WebSiteResourceBundle}.
 *
 * @author Philip Helger
 */
@Immutable
public class WebSiteResourceBundleSerialized implements IHasInputStream
{
  public static final String RESOURCE_BUNDLE_PATH = "resource-bundles/";
  public static final Charset CHARSET_TO_USE = StandardCharsets.UTF_8;

  private static final Logger LOGGER = LoggerFactory.getLogger (WebSiteResourceBundleSerialized.class);

  private final String m_sBundleID;
  private final WebSiteResourceBundle m_aBundle;
  private final LocalDateTime m_aCreationDT;

  public WebSiteResourceBundleSerialized (@NonNull @Nonempty final String sBundleID,
                                          @NonNull final WebSiteResourceBundle aBundle,
                                          final boolean bRegular)
  {
    this (sBundleID, aBundle, PDTFactory.getCurrentLocalDateTime ());
    // Always serialize new bundles
    _ensureSerialized (bRegular);
  }

  /**
   * Constructor for de-serialization and for subclasses that store the merged content somewhere
   * else than in the file system. This constructor does not write the merged content.
   *
   * @param sBundleID
   *        Bundle ID
   * @param aBundle
   *        Bundle data
   * @param aCreationDT
   *        Bundle creation data
   */
  protected WebSiteResourceBundleSerialized (@NonNull @Nonempty final String sBundleID,
                                             @NonNull final WebSiteResourceBundle aBundle,
                                             @NonNull final LocalDateTime aCreationDT)
  {
    m_sBundleID = ValueEnforcer.notEmpty (sBundleID, "BundleID");
    m_aBundle = ValueEnforcer.notNull (aBundle, "Bundle");
    m_aCreationDT = ValueEnforcer.notNull (aCreationDT, "CreationDT");
  }

  /**
   * Write the merged content of all resources of this bundle to the passed writer. This is the
   * content that is delivered for the bundle. It can be used by implementations that store the
   * merged content somewhere else than in the file system.
   *
   * @param aWriter
   *        The writer to write to. May not be <code>null</code>. It is not closed by this method.
   * @param bRegular
   *        <code>true</code> to use the regular version of the resources, <code>false</code> to
   *        use the minified version.
   * @throws IOException
   *         In case writing fails
   * @since 10.8.0
   */
  public void writeMergedContent (@NonNull final Writer aWriter, final boolean bRegular) throws IOException
  {
    ValueEnforcer.notNull (aWriter, "Writer");

    // Write all used files into the result file (at least for now)
    for (final WebSiteResource aRes : m_aBundle.getAllResources ())
    {
      // This type of comment works for CSS and JS!
      // Update don't display the resource as URL because that might
      // reveal internal paths
      final String sMetaInfo = "/* " +
                               aRes.getPath () +
                               (true ? "" : " - " + aRes.getResource ().getAsURL ()) +
                               " - " +
                               aRes.getContentHashAsString () +
                               " */\n";
      aWriter.write (sMetaInfo);
    }
    // Write all resources themselves
    for (final WebSiteResource aRes : m_aBundle.getAllResources ())
    {
      final String sContent = aRes.getContent (bRegular);
      if (sContent != null)
      {
        aWriter.write (sContent);
        if (StringHelper.getLastChar (sContent) != '\n')
        {
          // For the sake of clarity if a script does not end with a "\n"
          // Add this in minified mode as well, because if the last line
          // of the previous
          // script started with "//" and the next file starts with a
          // multi line comment,
          // we would run in a syntax error!
          // As in:
          /**
           * <pre>
           * // last line of previous file/*
           * * Multi line comment in next file
           * ... etc
           * </pre>
           */
          aWriter.write ('\n');
        }
      }
      else
      {
        LOGGER.error ("Web site resource '" +
                      aRes.getPath () +
                      "' at '" +
                      aRes.getAsURLString () +
                      "' has no content/does not exist!");
      }
    }
  }

  private void _ensureSerialized (final boolean bRegular)
  {
    final FileSystemResource aTargetRes = getResource (m_sBundleID);
    if (!aTargetRes.exists ())
    {
      // Write to a temporary file in the same directory first and move it to the target only on
      // success, so that a failure part-way does not leave a half-written bundle behind
      final File aTargetFile = aTargetRes.getAsFile ();
      final File aTempFile = new File (aTargetFile.getParentFile (),
                                       aTargetFile.getName () + "." + UUID.randomUUID ().toString () + ".tmp");
      try
      {
        boolean bWritten = false;
        try (final Writer aWriter = StreamHelper.getBuffered (new FileSystemResource (aTempFile).getWriter (StandardCharsets.UTF_8,
                                                                                                          EAppend.TRUNCATE)))
        {
          if (aWriter == null)
          {
            // May happen if write access is denied for the file
            LOGGER.error ("Failed to serialize " +
                          m_aBundle.getResourceType ().getID () +
                          " bundle '" +
                          m_sBundleID +
                          "' with " +
                          m_aBundle.getAllResourcePaths () +
                          (m_aBundle.hasConditionalComment () ? " and conditional comment '" +
                                                                m_aBundle.getConditionalComment () +
                                                                "'" : "") +
                          " to path " +
                          aTempFile.getAbsolutePath ());
          }
          else
          {
            writeMergedContent (aWriter, bRegular);
            bWritten = true;
          }
        }

        if (bWritten)
        {
          // Writer is closed - now make the complete file visible at once
          Files.move (aTempFile.toPath (), aTargetFile.toPath (), StandardCopyOption.ATOMIC_MOVE);
          LOGGER.info ("Serialized " +
                       m_aBundle.getResourceType ().getID () +
                       " bundle '" +
                       m_sBundleID +
                       "' with " +
                       m_aBundle.getAllResourcePaths () +
                       (m_aBundle.hasConditionalComment () ? " and conditional comment '" +
                                                             m_aBundle.getConditionalComment () +
                                                             "'" : ""));
        }
      }
      catch (final Exception ex)
      {
        LOGGER.error ("Error serializing bundle '" + m_sBundleID + "' with " + m_aBundle.getAllResourcePaths (), ex);
        throw new IllegalStateException (ex);
      }
      finally
      {
        // Only still present if writing or moving failed
        FileOperations.deleteFileIfExisting (aTempFile);
      }
    }
  }

  @NonNull
  @Nonempty
  public String getBundleID ()
  {
    return m_sBundleID;
  }

  @NonNull
  public WebSiteResourceBundle getBundle ()
  {
    return m_aBundle;
  }

  @Nullable
  public static FileSystemResource getResource (@NonNull @Nonempty final String sBundleID)
  {
    ValueEnforcer.notEmpty (sBundleID, "BundleID");
    return WebFileIO.getDataIO ().getResource (RESOURCE_BUNDLE_PATH + sBundleID);
  }

  @Nullable
  public InputStream getInputStream ()
  {
    return getResource (m_sBundleID).getInputStream ();
  }

  public boolean isReadMultiple ()
  {
    return true;
  }

  @NonNull
  public IMimeType getMimeType ()
  {
    return m_aBundle.getMimeType ();
  }

  @NonNull
  public LocalDateTime getCreationDT ()
  {
    return m_aCreationDT;
  }

  @NonNull
  public IHCNode createNode (@NonNull final IRequestWebScopeWithoutResponse aRequestScope)
  {
    ISimpleURL aURL = null;
    if (m_aBundle.getResourceCount () == 1 && !m_aBundle.isBundlable ())
    {
      // Special handling for resource bundles with a single item - use the
      // original path (e.g. for TinyMCE because it cannot be bundled)
      final WebSiteResource aResource = m_aBundle.getResourceAtIndex (0);
      aURL = aResource.getAsURL (aRequestScope);
    }
    if (aURL == null)
    {
      // Use the ResourceBundleServlet path by default
      aURL = LinkHelper.getURLWithContext (aRequestScope,
                                           PhotonAppSettings.getResourceBundleServletName () +
                                                          "/" +
                                                          m_sBundleID +
                                                          m_aBundle.getResourceType ().getFileExtension ());
    }
    // Create the main node
    final IHCNode aNode = m_aBundle.getResourceType ().createNode (aURL, m_aBundle.getMediaList ());

    // Wrap in conditional comment (if any)
    return m_aBundle.getWrapped (aNode);
  }

  @Override
  public String toString ()
  {
    return new ToStringGenerator (this).append ("BundleID", m_sBundleID)
                                       .append ("Bundle", m_aBundle)
                                       .append ("CreationDT", m_aCreationDT)
                                       .getToString ();
  }
}
