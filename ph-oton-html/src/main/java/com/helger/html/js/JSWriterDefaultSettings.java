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
package com.helger.html.js;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.GuardedBy;
import com.helger.annotation.concurrent.ThreadSafe;
import com.helger.base.concurrent.SimpleReadWriteLock;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.system.ENewLineMode;

/**
 * Default settings for the textual representation of JSDOM objects
 *
 * @author Philip Helger
 */
@ThreadSafe
public final class JSWriterDefaultSettings
{
  public static final boolean DEFAULT_INDENT_AND_ALIGN = true;
  public static final boolean DEFAULT_GENERATE_TYPE_NAMES = false;
  public static final boolean DEFAULT_GENERATE_COMMENTS = false;
  public static final String DEFAULT_INDENT = "  ";

  private static final SimpleReadWriteLock RW_LOCK = new SimpleReadWriteLock ();
  @GuardedBy ("RW_LOCK")
  private static boolean s_bIndentAndAlign = DEFAULT_INDENT_AND_ALIGN;
  @GuardedBy ("RW_LOCK")
  private static boolean s_bGenerateTypeNames = DEFAULT_GENERATE_TYPE_NAMES;
  @GuardedBy ("RW_LOCK")
  private static boolean s_bGenerateComments = DEFAULT_GENERATE_COMMENTS;
  @GuardedBy ("RW_LOCK")
  private static String s_sIndent = DEFAULT_INDENT;
  @GuardedBy ("RW_LOCK")
  private static ENewLineMode s_eNewLineMode = ENewLineMode.DEFAULT;

  private JSWriterDefaultSettings ()
  {}

  public static void setToDefault ()
  {
    RW_LOCK.writeLocked (() -> {
      s_bIndentAndAlign = DEFAULT_INDENT_AND_ALIGN;
      s_bGenerateTypeNames = DEFAULT_GENERATE_TYPE_NAMES;
      s_bGenerateComments = DEFAULT_GENERATE_COMMENTS;
      s_sIndent = DEFAULT_INDENT;
      s_eNewLineMode = ENewLineMode.DEFAULT;
    });
  }

  public static void setIndentAndAlign (final boolean bIndentAndAlign)
  {
    RW_LOCK.writeLocked (() -> s_bIndentAndAlign = bIndentAndAlign);
  }

  public static boolean isIndentAndAlign ()
  {
    return RW_LOCK.readLockedBoolean (() -> s_bIndentAndAlign);
  }

  public static void setGenerateTypeNames (final boolean bGenerateTypeNames)
  {
    RW_LOCK.writeLocked (() -> s_bGenerateTypeNames = bGenerateTypeNames);
  }

  public static boolean isGenerateTypeNames ()
  {
    return RW_LOCK.readLockedBoolean (() -> s_bGenerateTypeNames);
  }

  public static void setGenerateComments (final boolean bGenerateComments)
  {
    RW_LOCK.writeLocked (() -> s_bGenerateComments = bGenerateComments);
  }

  public static boolean isGenerateComments ()
  {
    return RW_LOCK.readLockedBoolean (() -> s_bGenerateComments);
  }

  /**
   * This is a wrapper around {@link #setIndentAndAlign(boolean)},
   * {@link #setGenerateTypeNames(boolean)} and {@link #setGenerateComments(boolean)}
   *
   * @param bMinimumCodeSize
   *        true for minimum code size
   */
  public static void setMinimumCodeSize (final boolean bMinimumCodeSize)
  {
    RW_LOCK.writeLocked (() -> {
      s_bIndentAndAlign = !bMinimumCodeSize;
      s_bGenerateTypeNames = !bMinimumCodeSize;
      s_bGenerateComments = !bMinimumCodeSize;
    });
  }

  public static void setIndent (@NonNull @Nonempty final String sIndent)
  {
    ValueEnforcer.notEmpty (sIndent, "Indent");
    RW_LOCK.writeLocked (() -> s_sIndent = sIndent);
  }

  @NonNull
  @Nonempty
  public static String getIndent ()
  {
    return RW_LOCK.readLockedGet (() -> s_sIndent);
  }

  public static void setNewLineMode (@NonNull final ENewLineMode eNewLineMode)
  {
    ValueEnforcer.notNull (eNewLineMode, "NewLineMode");
    RW_LOCK.writeLocked (() -> s_eNewLineMode = eNewLineMode);
  }

  @NonNull
  public static ENewLineMode getNewLineMode ()
  {
    return RW_LOCK.readLockedGet (() -> s_eNewLineMode);
  }
}
