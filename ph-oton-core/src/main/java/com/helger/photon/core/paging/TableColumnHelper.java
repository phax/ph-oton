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

import java.util.Comparator;
import java.util.function.Function;
import java.util.function.Predicate;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonnegative;
import com.helger.annotation.concurrent.Immutable;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.reflection.GenericReflection;
import com.helger.collection.commons.ICommonsList;
import com.helger.collection.paging.IPagingSpec;
import com.helger.collection.paging.SortField;

/**
 * Helper class to resolve the {@link SortField}s of an {@link IPagingSpec} and the global search
 * text onto the {@link ITableColumn}s of a domain object. All methods delegate to the class in
 * ph-commons.
 *
 * @author Philip Helger
 * @since 10.6.0
 * @deprecated Moved to ph-commons ph-collection as {@link com.helger.collection.paging.TableColumnHelper}. Use that one
 *             instead.
 */
@Immutable
@Deprecated (forRemoval = true, since = "10.11.1")
public final class TableColumnHelper
{
  private TableColumnHelper ()
  {}

  @NonNull
  @ReturnsMutableCopy
  private static <DATATYPE> ICommonsList <SortColumn <DATATYPE>> _toOld (@NonNull final ICommonsList <com.helger.collection.paging.SortColumn <DATATYPE>> aList)
  {
    // The columns all stem from an array of the old type
    return aList.getAllMapped (x -> new SortColumn <> (GenericReflection.uncheckedCast (x.getColumn ()),
                                                       x.getSortOrder ()));
  }

  @Nullable
  public static <DATATYPE> ITableColumn <DATATYPE> findColumn (@NonNull final ITableColumn <DATATYPE> [] aColumns,
                                                               @Nullable final String sFieldName)
  {
    // Qualified, because the old and the new type have the same simple name
    return GenericReflection.uncheckedCast (com.helger.collection.paging.TableColumnHelper.findColumn (aColumns, sFieldName));
  }

  @NonNull
  @ReturnsMutableCopy
  public static <DATATYPE> ICommonsList <SortColumn <DATATYPE>> getAllDefaultSortColumns (@NonNull final ITableColumn <DATATYPE> [] aColumns)
  {
    return _toOld (com.helger.collection.paging.TableColumnHelper.getAllDefaultSortColumns (aColumns));
  }

  @NonNull
  @ReturnsMutableCopy
  public static ICommonsList <SortField> getAllDefaultSortFields (@NonNull final ITableColumn <?> [] aColumns)
  {
    return com.helger.collection.paging.TableColumnHelper.getAllDefaultSortFields (aColumns);
  }

  @NonNull
  @ReturnsMutableCopy
  public static <DATATYPE> ICommonsList <SortColumn <DATATYPE>> getAllSortColumns (@NonNull final ITableColumn <DATATYPE> [] aColumns,
                                                                                   @NonNull final IPagingSpec aPagingSpec)
  {
    return _toOld (com.helger.collection.paging.TableColumnHelper.getAllSortColumns (aColumns, aPagingSpec));
  }

  @NonNull
  public static <DATATYPE> Comparator <DATATYPE> createComparator (@NonNull final Function <DATATYPE, String> aValueProvider)
  {
    return com.helger.collection.paging.TableColumnHelper.createComparator (aValueProvider);
  }

  @Nullable
  public static <DATATYPE> Comparator <DATATYPE> getComparator (@NonNull final ITableColumn <DATATYPE> [] aColumns,
                                                                @NonNull final IPagingSpec aPagingSpec)
  {
    return com.helger.collection.paging.TableColumnHelper.getComparator (aColumns, aPagingSpec);
  }

  @Nullable
  public static <DATATYPE> Predicate <DATATYPE> getSearchPredicate (@NonNull final ITableColumn <DATATYPE> [] aColumns,
                                                                    @Nullable final String sSearchText)
  {
    return com.helger.collection.paging.TableColumnHelper.getSearchPredicate (aColumns, sSearchText);
  }

  @Nullable
  public static <DATATYPE> Predicate <DATATYPE> getSearchPredicate (@NonNull final ITableColumn <DATATYPE> [] aColumns,
                                                                    final String @Nullable [] aSearchTexts)
  {
    return com.helger.collection.paging.TableColumnHelper.getSearchPredicate (aColumns, aSearchTexts);
  }

  @NonNull
  @ReturnsMutableCopy
  public static <DATATYPE> ICommonsList <DATATYPE> getPage (@NonNull final ITableColumn <DATATYPE> [] aColumns,
                                                            @NonNull final ICommonsList <DATATYPE> aAll,
                                                            @NonNull final IPagingSpec aPagingSpec,
                                                            @Nullable final String sSearchText)
  {
    return com.helger.collection.paging.TableColumnHelper.getPage (aColumns, aAll, aPagingSpec, sSearchText);
  }

  @NonNull
  @ReturnsMutableCopy
  public static <DATATYPE> ICommonsList <DATATYPE> getPage (@NonNull final ITableColumn <DATATYPE> [] aColumns,
                                                            @NonNull final ICommonsList <DATATYPE> aAll,
                                                            @NonNull final IPagingSpec aPagingSpec,
                                                            final String @Nullable [] aSearchTexts)
  {
    return com.helger.collection.paging.TableColumnHelper.getPage (aColumns, aAll, aPagingSpec, aSearchTexts);
  }

  @Nonnegative
  public static <DATATYPE> long getCount (@NonNull final ITableColumn <DATATYPE> [] aColumns,
                                          @NonNull final ICommonsList <DATATYPE> aAll,
                                          @Nullable final String sSearchText)
  {
    return com.helger.collection.paging.TableColumnHelper.getCount (aColumns, aAll, sSearchText);
  }

  @Nonnegative
  public static <DATATYPE> long getCount (@NonNull final ITableColumn <DATATYPE> [] aColumns,
                                          @NonNull final ICommonsList <DATATYPE> aAll,
                                          final String @Nullable [] aSearchTexts)
  {
    return com.helger.collection.paging.TableColumnHelper.getCount (aColumns, aAll, aSearchTexts);
  }
}
