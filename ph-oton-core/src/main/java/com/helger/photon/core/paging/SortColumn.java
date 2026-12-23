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
package com.helger.photon.core.paging;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.concurrent.Immutable;
import com.helger.base.compare.ESortOrder;
import com.helger.base.reflection.GenericReflection;

/**
 * A single resolved sort instruction: the column to sort by and the sort order to be applied to it.
 *
 * @author Philip Helger
 * @param <DATATYPE>
 *        The domain object type this column belongs to
 * @since 10.6.0
 * @deprecated Moved to ph-commons ph-collection as {@link com.helger.collection.paging.SortColumn}. Use that one instead.
 */
@Immutable
@Deprecated (forRemoval = true, since = "10.11.1")
// Qualified, because the old and the new type have the same simple name
public class SortColumn <DATATYPE> extends com.helger.collection.paging.SortColumn <DATATYPE>
{
  /**
   * Constructor.
   *
   * @param aColumn
   *        The column to sort by. May not be <code>null</code> and must be sortable.
   * @param eSortOrder
   *        The sort order to be applied. May not be <code>null</code>.
   */
  public SortColumn (@NonNull final ITableColumn <DATATYPE> aColumn, @NonNull final ESortOrder eSortOrder)
  {
    super (aColumn, eSortOrder);
  }

  @Override
  @NonNull
  public ITableColumn <DATATYPE> getColumn ()
  {
    // The constructor only accepts the old type
    return GenericReflection.uncheckedCast (super.getColumn ());
  }
}
