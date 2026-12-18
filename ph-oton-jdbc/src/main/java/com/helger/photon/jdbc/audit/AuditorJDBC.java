/*
 * Copyright (C) 2021-2026 Philip Helger (www.helger.com)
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
package com.helger.photon.jdbc.audit;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.function.Function;
import java.util.function.Supplier;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.annotation.Nonempty;
import com.helger.annotation.Nonnegative;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.id.factory.GlobalIDFactory;
import com.helger.base.state.ESuccess;
import com.helger.base.string.StringHelper;
import com.helger.base.wrapper.Wrapper;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.collection.paging.PagingSpec;
import com.helger.db.api.EDatabaseSystemType;
import com.helger.db.api.helper.DBValueHelper;
import com.helger.db.api.paging.DBPagingHelper;
import com.helger.db.jdbc.callback.ConstantPreparedStatementDataProvider;
import com.helger.db.jdbc.executor.DBExecutor;
import com.helger.db.jdbc.executor.DBResultRow;
import com.helger.photon.audit.AbstractAuditor;
import com.helger.photon.audit.AuditItem;
import com.helger.photon.audit.EAuditActionType;
import com.helger.photon.audit.IAuditItem;
import com.helger.photon.audit.IAuditor;
import com.helger.security.authentication.subject.user.ICurrentUserIDProvider;

/**
 * A special implementation of {@link IAuditor} writing data to a SQL table
 *
 * @author Philip Helger
 */
@NotThreadSafe
public class AuditorJDBC extends AbstractAuditor
{
  private static final Logger LOGGER = LoggerFactory.getLogger (AuditorJDBC.class);

  private final Supplier <? extends DBExecutor> m_aDBExecSupplier;
  private final EDatabaseSystemType m_eDBType;
  private final String m_sTableName;

  /**
   * Constructor
   *
   * @param aDBExecSupplier
   *        The supplier for {@link DBExecutor} objects. May not be <code>null</code>.
   * @param eDBType
   *        The database system in use. It is needed to create database specific SQL statements.
   *        May not be <code>null</code>.
   * @param aTableNameCustomizer
   *        A customizer for database table names used by this class. May not be <code>null</code>.
   * @param aCurrentUserIDProvider
   *        The current user ID provider. May not be <code>null</code>.
   */
  public AuditorJDBC (@NonNull final Supplier <? extends DBExecutor> aDBExecSupplier,
                      @NonNull final EDatabaseSystemType eDBType,
                      @NonNull final Function <String, String> aTableNameCustomizer,
                      @NonNull final ICurrentUserIDProvider aCurrentUserIDProvider)
  {
    super (aCurrentUserIDProvider);
    ValueEnforcer.notNull (aDBExecSupplier, "DBExecSupplier");
    ValueEnforcer.notNull (eDBType, "DBType");
    m_aDBExecSupplier = aDBExecSupplier;
    m_eDBType = eDBType;
    m_sTableName = aTableNameCustomizer.apply ("audit");
  }

  /**
   * Get a new DB Executor. When running code in a transaction, make sure that each SQL call inside
   * the transaction is done with the same DBExecutor.
   *
   * @return A new DB executor from the Supplier provided in the constructor. Never
   *         <code>null</code>.
   */
  @NonNull
  protected final DBExecutor newExecutor ()
  {
    final DBExecutor ret = m_aDBExecSupplier.get ();
    if (ret == null)
      throw new IllegalStateException ("The contained DBExecutor Supplier returned null!");
    return ret;
  }

  /**
   * @return The database system in use, as provided in the constructor. Never <code>null</code>.
   * @since 10.8.3
   */
  @NonNull
  public final EDatabaseSystemType getDatabaseType ()
  {
    return m_eDBType;
  }

  @NonNull
  @Nonempty
  public final String getTableName ()
  {
    return m_sTableName;
  }

  @Override
  protected void handleAuditItem (@NonNull final IAuditItem aAuditItem)
  {
    final DBExecutor aExecutor;
    try
    {
      aExecutor = newExecutor ();
    }
    catch (final IllegalStateException ex)
    {
      // Happens e.g. on shutdown
      return;
    }
    final ESuccess eDBSuccess = aExecutor.performInTransaction (() -> {
      // Create new
      final long nCreated = aExecutor.insertOrUpdateOrDelete ("INSERT INTO " +
                                                              m_sTableName +
                                                              " (dt, userid, actiontype, success, action)" +
                                                              " VALUES (?, ?, ?, ?, ?)",
                                                              new ConstantPreparedStatementDataProvider (DBValueHelper.toTimestamp (aAuditItem.getDateTime ()),
                                                                                                         DBValueHelper.getTrimmedToLength (aAuditItem.getUserID (),
                                                                                                                                           GlobalIDFactory.STRING_ID_MAX_LENGTH),
                                                                                                         DBValueHelper.getTrimmedToLength (aAuditItem.getTypeID (),
                                                                                                                                           EAuditActionType.MAX_ID_LENGTH),
                                                                                                         Boolean.valueOf (aAuditItem.isSuccess ()),
                                                                                                         aAuditItem.getAction ()));
      if (nCreated != 1)
      {
        // This may be triggered on the first startup where the audit table
        // is not yet present
        throw new IllegalStateException ("Failed to create new DB entry (" +
                                         nCreated +
                                         "). This may only happen in migration if the underlying table is not yet present.");
      }
    });

    if (eDBSuccess.isFailure ())
      LOGGER.error ("Failed to write audit item to DB");
  }

  @NonNull
  @ReturnsMutableCopy
  private static ICommonsList <IAuditItem> _toAuditItems (@Nullable final ICommonsList <DBResultRow> aDBResult)
  {
    final ICommonsList <IAuditItem> ret = new CommonsArrayList <> ();
    if (aDBResult != null)
      for (final DBResultRow aRow : aDBResult)
      {
        ret.add (new AuditItem (aRow.getAsLocalDateTime (0),
                                aRow.getAsString (1),
                                EAuditActionType.getFromIDOrNull (aRow.getAsString (2)),
                                ESuccess.valueOf (aRow.getAsBoolean (3)),
                                // An empty action may be stored as NULL (e.g. on Oracle)
                                StringHelper.getNotNull (aRow.getAsString (4))));
      }
    return ret;
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <IAuditItem> getLastAuditItems (@Nonnegative final int nMaxItems)
  {
    ValueEnforcer.isGT0 (nMaxItems, "MaxItems");

    final ICommonsList <DBResultRow> aDBResult = newExecutor ().queryAll ("SELECT dt, userid, actiontype, success, action FROM " +
                                                                          m_sTableName +
                                                                          " ORDER BY dt DESC" +
                                                                          DBPagingHelper.getPagingClause (m_eDBType,
                                                                                                          new PagingSpec (0,
                                                                                                                          nMaxItems)));
    return _toAuditItems (aDBResult);
  }

  /**
   * Get all audit items that were created in the provided date range.
   *
   * @param aStartDate
   *        The first date to include. May not be <code>null</code>.
   * @param aEndDate
   *        The last date to include. May not be <code>null</code> and may not be before the start
   *        date.
   * @return All audit items created between the start of the start date and the end of the end
   *         date, sorted ascending by date time. Never <code>null</code>.
   * @since 10.7.0
   */
  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <IAuditItem> getAllAuditItemsOfDateRange (@NonNull final LocalDate aStartDate,
                                                                @NonNull final LocalDate aEndDate)
  {
    ValueEnforcer.notNull (aStartDate, "StartDate");
    ValueEnforcer.notNull (aEndDate, "EndDate");
    ValueEnforcer.isFalse (aEndDate.isBefore (aStartDate), "EndDate may not be before StartDate");

    final ICommonsList <DBResultRow> aDBResult = newExecutor ().queryAll ("SELECT dt, userid, actiontype, success, action FROM " +
                                                                          m_sTableName +
                                                                          " WHERE dt >= ? AND dt < ?" +
                                                                          " ORDER BY dt ASC",
                                                                          new ConstantPreparedStatementDataProvider (DBValueHelper.toTimestamp (aStartDate.atStartOfDay ()),
                                                                                                                     DBValueHelper.toTimestamp (aEndDate.plusDays (1)
                                                                                                                                                        .atStartOfDay ())));
    return _toAuditItems (aDBResult);
  }

  @Nullable
  public LocalDate getEarliestAuditDate ()
  {
    final Wrapper <DBResultRow> aDBResult = new Wrapper <> ();
    // MIN works on all databases, unlike a row limit
    newExecutor ().querySingle ("SELECT MIN(dt) FROM " + m_sTableName, aDBResult::set);
    if (aDBResult.isSet ())
    {
      // getAsLocalDate does not work
      final LocalDateTime aLDT = aDBResult.get ().getAsLocalDateTime (0);
      if (aLDT != null)
        return aLDT.toLocalDate ();
    }
    return null;
  }
}
