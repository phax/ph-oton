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
package com.helger.photon.uictrls.datatables;

import java.text.DecimalFormatSymbols;
import java.util.EnumSet;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.annotation.CheckForSigned;
import com.helger.annotation.Nonempty;
import com.helger.annotation.Nonnegative;
import com.helger.annotation.OverridingMethodsMustInvokeSuper;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.annotation.misc.Since;
import com.helger.annotation.style.OverrideOnDemand;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.annotation.style.ReturnsMutableObject;
import com.helger.base.clone.CloneHelper;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.id.factory.GlobalIDFactory;
import com.helger.base.state.EChange;
import com.helger.base.state.ETriState;
import com.helger.base.string.StringHelper;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.CommonsLinkedHashMap;
import com.helger.collection.commons.ICommonsList;
import com.helger.collection.commons.ICommonsOrderedMap;
import com.helger.html.annotation.OutOfBandNode;
import com.helger.html.hc.IHCConversionSettingsToNode;
import com.helger.html.hc.IHCHasChildrenMutable;
import com.helger.html.hc.IHCNode;
import com.helger.html.hc.config.HCSettings;
import com.helger.html.hc.html.script.AbstractHCScriptInline;
import com.helger.html.hc.html.tabular.HCColGroup;
import com.helger.html.hc.html.tabular.IHCCol;
import com.helger.html.hc.html.tabular.IHCTable;
import com.helger.html.jquery.JQuery;
import com.helger.html.jquery.JQueryAjaxBuilder;
import com.helger.html.jquery.JQueryInvocation;
import com.helger.html.js.JSMarshaller;
import com.helger.html.jscode.IJSExpression;
import com.helger.html.jscode.JSAnonymousFunction;
import com.helger.html.jscode.JSArray;
import com.helger.html.jscode.JSAssocArray;
import com.helger.html.jscode.JSExpr;
import com.helger.html.jscode.JSInvocation;
import com.helger.html.jscode.JSLet;
import com.helger.html.jscode.JSPackage;
import com.helger.html.jscode.JSParam;
import com.helger.json.IJsonObject;
import com.helger.json.JsonObject;
import com.helger.photon.app.html.PhotonCSS;
import com.helger.photon.app.html.PhotonJS;
import com.helger.photon.core.uistate.UIStateRegistry;
import com.helger.photon.uicore.js.JSJQueryHelper;
import com.helger.photon.uictrls.datatables.ajax.DataTablesServerData;
import com.helger.photon.uictrls.datatables.column.DTCol;
import com.helger.photon.uictrls.datatables.column.DataTablesColumnDef;
import com.helger.photon.uictrls.datatables.column.EDTColType;
import com.helger.photon.uictrls.datatables.plugins.DataTablesPluginClientSortingDate;
import com.helger.url.ISimpleURL;
import com.helger.url.SimpleURL;

/**
 * This is the basic oh-oton DataTables wrapper.
 *
 * @author Philip Helger
 */
@NotThreadSafe
@OutOfBandNode
public class DataTables extends AbstractHCScriptInline <DataTables>
{
  public static final boolean DEFAULT_AUTOWIDTH = true;
  public static final boolean DEFAULT_DEFER_RENDER = false;
  public static final boolean DEFAULT_INFO = true;
  public static final boolean DEFAULT_LENGTH_CHANGE = true;
  public static final boolean DEFAULT_ORDERING = true;
  public static final boolean DEFAULT_PAGING = true;
  public static final boolean DEFAULT_PROCESSING = false;
  public static final boolean DEFAULT_SCROLL_X = false;
  public static final boolean DEFAULT_SEARCHING = true;
  public static final boolean DEFAULT_STATE_SAVE = false;

  public static final boolean DEFAULT_DEFER_LOADING = false;
  public static final boolean DEFAULT_DESTROY = false;
  public static final int DEFAULT_DISPLAY_START = 0;
  public static final int DEFAULT_PAGE_LENGTH = 10;
  public static final EDataTablesPagingType DEFAULT_PAGING_TYPE = EDataTablesPagingType.SIMPLE_NUMBERS;
  public static final boolean DEFAULT_RETRIEVE = false;
  public static final boolean DEFAULT_SCROLL_COLLAPSE = false;

  public static final String EVENT_INIT = "init.dt";

  private static final Logger LOGGER = LoggerFactory.getLogger (DataTables.class);

  // Constructor parameters
  private final IHCTable <?> m_aTable;
  private final int m_nGeneratedJSVariableSuffix = GlobalIDFactory.getNewIntID ();
  private String m_sJSVariableName = "dt" + m_nGeneratedJSVariableSuffix;

  //
  // DataTables - Features
  //

  private boolean m_bAutoWidth = DEFAULT_AUTOWIDTH;
  private boolean m_bDeferRender = DEFAULT_DEFER_RENDER;
  private boolean m_bInfo = DEFAULT_INFO;
  private boolean m_bLengthChange = DEFAULT_LENGTH_CHANGE;
  private boolean m_bOrdering = DEFAULT_ORDERING;
  private boolean m_bPaging = DEFAULT_PAGING;
  private boolean m_bProcessing = DEFAULT_PROCESSING;
  private ETriState m_eScrollX = ETriState.UNDEFINED;
  private IJSExpression m_aScrollY;
  private boolean m_bSearching = DEFAULT_SEARCHING;
  // implicit serverSide:boolean [false]
  private boolean m_bStateSave = DEFAULT_STATE_SAVE;

  //
  // DataTables - Data
  //

  // missing ajax.data:object or function ajax.data(data, settings)
  // missing ajax.dataSrc:string or function ajax.dataSrc(data)
  // missing ajax:string or object or function ajax(data, callback, settings)
  // missing data:array
  private JQueryAjaxBuilder m_aAjaxBuilder;

  //
  // DataTables - Callbacks
  //

  // missing createdRow
  // missing drawCallback
  private JSAnonymousFunction m_aHeaderCallback;
  // missing formatNumber
  private JSAnonymousFunction m_aFooterCallback;
  // missing infoCallback
  private JSAnonymousFunction m_aInitComplete;
  // missing preDrawCallback
  // missing rowCallback
  // missing stateLoadCallback
  // missing stateLoaded
  // missing stateLoadParams
  // missing stateSaveCallback
  // missing stateSaveParams

  //
  // DataTables - Options
  //

  /** Delay the loading of server-side data until second draw. */
  private boolean m_bDeferLoading = DEFAULT_DEFER_LOADING;
  /**
   * Destroy any existing table matching the selector and replace with the new options.
   */
  private boolean m_bDestroy = DEFAULT_DESTROY;
  /** Initial paging start point. */
  private int m_nDisplayStart = DEFAULT_DISPLAY_START;
  /**
   * Define the table control elements to appear on the page and in what order.
   */
  private DataTablesDom m_aDom;
  /**
   * Define and position the table control elements to appear on the page. Since DT 2.0.0.
   */
  private DataTablesLayout m_aLayout;
  /** Change the options in the page length select list. */
  private IDataTablesLengthMenu m_aLengthMenu;
  /** Initial order (sort) to apply to the table. */
  private DataTablesOrder m_aInitialOrder;
  /**
   * Control which cell the order event handler will be applied to in a column.
   */
  // missing orderCellsTop:boolean [false]
  /** Highlight the columns being ordered in the table's body. */
  // missing orderClasses:boolean [true]
  /** Ordering to always be applied to the table. */
  // missing orderFixed:array or object
  /** Multiple column ordering ability control. */
  // missing orderMulti:boolean [true]
  /** Change the initial page length (number of rows per page). */
  private int m_nPageLength = DEFAULT_PAGE_LENGTH;
  /** Pagination button display options. */
  private EDataTablesPagingType m_ePagingType = DEFAULT_PAGING_TYPE;
  /** Display component renderer types. */
  // missing renderer:string or object
  /** Retrieve an existing DataTables instance. */
  private boolean m_bRetrieve = DEFAULT_RETRIEVE;
  /** Data property name that DataTables will use to set tr element DOM IDs. */
  @Since ("1.10.8")
  // missing rowId:string [DT_RowId]
  /**
   * Allow the table to reduce in height when a limited number of rows are shown.
   */
  private boolean m_bScrollCollapse = DEFAULT_SCROLL_COLLAPSE;
  /** Control case-sensitive filtering option. */
  // missing search.caseInsensitive:boolean [true]
  /**
   * Enable / disable escaping of regular expression characters in the search term.
   */
  // missing search.regex:boolean [false]
  /** Set an initial filtering condition on the table. */
  // missing search.search:string
  /** Enable / disable DataTables' smart filtering. */
  // missing search.smart:boolean [true]
  /** Define an initial search for individual columns. */
  // missing searchCols:array
  /** Set a throttle frequency for searching. */
  // missing searchDelay:int [null]
  /** Saved state validity duration. In seconds. */
  // missing stateDuration:int [7200]
  /** Set the zebra stripe class names for the rows in the table. */
  // missing stripeClasses:array
  /** Tab index control for keyboard navigation. */
  // missing tabIndex:int [0]

  //
  // DataTables - Columns
  //
  /** Set column definition initialisation properties. */
  private final ICommonsList <DataTablesColumnDef> m_aColumnDefs = new CommonsArrayList <> ();

  //
  // DataTables - Internationalisation
  //
  private Locale m_aDisplayLocale;
  private ISimpleURL m_aTextLoadingURL;
  private String m_sTextLoadingURLLocaleParameterName;

  //
  // DataTables - Plugins
  //
  private final ICommonsOrderedMap <String, IDataTablesPlugin> m_aPlugins = new CommonsLinkedHashMap <> ();

  // Custom properties
  private boolean m_bGenerateOnDocumentReady = DataTablesSettings.isDefaultGenerateOnDocumentReady ();
  private EDataTablesFilterType m_eServerFilterType = EDataTablesFilterType.DEFAULT;
  private EDataTablesServerSideMode m_eServerSideMode = EDataTablesServerSideMode.DEFAULT;
  private transient Consumer <JSPackage> m_aJSBeforeModifier;
  private transient BiConsumer <JSPackage, JSLet> m_aJSAfterModifier;

  /**
   * Apply to an existing table. If the table does not have an ID yet, a new one is created.
   *
   * @param aTable
   *        The table to apply the data table to. May not be <code>null</code> and must have a valid
   *        ID!
   */
  public DataTables (@NonNull final IHCTable <?> aTable)
  {
    ValueEnforcer.notNull (aTable, "Table");
    ValueEnforcer.notEmpty (aTable.getID (), "Table must have an ID to work with DataTables!");

    final HCColGroup aColGroup = aTable.getColGroup ();
    boolean bHasDTCol = false;
    final IHCNode [] aHeaderNodes = new IHCNode [aTable.getColumnCount ()];
    if (aColGroup != null)
    {
      int nColIndex = 0;
      for (final IHCCol <?> aCol : aColGroup.getAllColumns ())
      {
        if (aCol instanceof final DTCol aDTCol)
        {
          bHasDTCol = true;
          aHeaderNodes[nColIndex] = aDTCol.getHeaderNode ();
        }
        nColIndex++;
      }
    }

    if (!aTable.hasHeaderRows ())
    {
      if (bHasDTCol)
        aTable.addHeaderRow ().addCells (aHeaderNodes);
      else
        LOGGER.warn ("Table does not have a header row so DataTables may not be displayed correctly!");
    }

    m_aTable = aTable;
  }

  /**
   * @return The underlying table on which this object is operating.
   */
  @NonNull
  public final IHCTable <?> getTable ()
  {
    return m_aTable;
  }

  /**
   * @return The ID of the underlying table on which this object is operating.
   */
  @NonNull
  public final String getTableID ()
  {
    return m_aTable.getID ();
  }

  /**
   * @return The unique int ID that is appended to the JS datatables object. Use this ID for other
   *         DataTables related objects as well.
   */
  public final int getGeneratedJSVariableSuffix ()
  {
    return m_nGeneratedJSVariableSuffix;
  }

  /**
   * @return The name of the JS variable that contains the dataTable object. The scope of the
   *         variable depends on the state of the {@link #isGenerateOnDocumentReady()} method.
   */
  @NonNull
  @Nonempty
  public final String getJSVariableName ()
  {
    return m_sJSVariableName;
  }

  @NonNull
  public DataTables setJSVariableName (@NonNull @Nonempty final String sJSVariableName)
  {
    ValueEnforcer.notEmpty (sJSVariableName, "JSVariableName");
    ValueEnforcer.isTrue (JSMarshaller.isJSIdentifier (sJSVariableName),
                          () -> "JS Variable name is not an identifier: " + sJSVariableName);
    m_sJSVariableName = sJSVariableName;
    return this;
  }

  //
  // DataTables - Features
  //

  public boolean isAutoWidth ()
  {
    return m_bAutoWidth;
  }

  @NonNull
  public DataTables setAutoWidth (final boolean bAutoWidth)
  {
    m_bAutoWidth = bAutoWidth;
    return this;
  }

  public boolean isDeferRender ()
  {
    return m_bDeferRender;
  }

  @NonNull
  public DataTables setDeferRender (final boolean bDeferRender)
  {
    m_bDeferRender = bDeferRender;
    return this;
  }

  public boolean isInfo ()
  {
    return m_bInfo;
  }

  @NonNull
  public DataTables setInfo (final boolean bInfo)
  {
    m_bInfo = bInfo;
    return this;
  }

  public boolean isLengthChange ()
  {
    return m_bLengthChange;
  }

  /**
   * Feature control the end user's ability to change the paging display length of the table.
   *
   * @param bLengthChange
   *        <code>true</code> to enable it, <code>false</code> to disable it. If <code>false</code>
   *        the selector on top disappears.
   * @return this for chaining
   */
  @NonNull
  public DataTables setLengthChange (final boolean bLengthChange)
  {
    m_bLengthChange = bLengthChange;
    return this;
  }

  public boolean isOrdering ()
  {
    return m_bOrdering;
  }

  @NonNull
  public DataTables setOrdering (final boolean bOrdering)
  {
    m_bOrdering = bOrdering;
    return this;
  }

  /**
   * @return <code>true</code> if the paging UI controls are displayed (bottom right),
   *         <code>false</code> otheriwse.
   */
  public boolean isPaging ()
  {
    return m_bPaging;
  }

  @NonNull
  public DataTables setPaging (final boolean bPaging)
  {
    m_bPaging = bPaging;
    return this;
  }

  public boolean isProcessing ()
  {
    return m_bProcessing;
  }

  @NonNull
  public DataTables setProcessing (final boolean bProcessing)
  {
    m_bProcessing = bProcessing;
    return this;
  }

  public boolean isScrollX ()
  {
    return m_eScrollX.getAsBooleanValue (DEFAULT_SCROLL_X);
  }

  @NonNull
  public DataTables setScrollX (final boolean bScrollX)
  {
    m_eScrollX = ETriState.valueOf (bScrollX);
    return this;
  }

  @Nullable
  public IJSExpression getScrollY ()
  {
    return m_aScrollY;
  }

  @NonNull
  public DataTables setScrollY (final boolean bScrollY)
  {
    return setScrollY (JSExpr.lit (bScrollY));
  }

  @NonNull
  public DataTables setScrollY (final int nScrollY)
  {
    return setScrollY (JSExpr.lit (nScrollY));
  }

  @NonNull
  public DataTables setScrollY (@NonNull final String sScrollY)
  {
    return setScrollY (JSExpr.lit (sScrollY));
  }

  @NonNull
  public DataTables setScrollY (@Nullable final IJSExpression aScrollY)
  {
    m_aScrollY = aScrollY;
    return this;
  }

  public boolean isSearching ()
  {
    return m_bSearching;
  }

  @NonNull
  public DataTables setSearching (final boolean bSearching)
  {
    m_bSearching = bSearching;
    return this;
  }

  public boolean isStateSave ()
  {
    return m_bStateSave;
  }

  @NonNull
  public DataTables setStateSave (final boolean bStateSave)
  {
    m_bStateSave = bStateSave;
    return this;
  }

  //
  // DataTables - Data
  //

  @Nullable
  public JQueryAjaxBuilder getAjaxBuilder ()
  {
    return m_aAjaxBuilder;
  }

  @NonNull
  public DataTables setAjaxBuilder (@Nullable final JQueryAjaxBuilder aAjaxBuilder)
  {
    if (aAjaxBuilder != null)
      aAjaxBuilder.cache (false).dataType ("json");

    m_aAjaxBuilder = aAjaxBuilder;
    return this;
  }

  /**
   * @return <code>true</code> if DataTables server side processing is used, <code>false</code>
   *         otherwise.
   * @see #isClientSide()
   */
  public boolean isServerSide ()
  {
    return m_aAjaxBuilder != null;
  }

  /**
   * @return <code>true</code> if DataTables client side processing is used, <code>false</code>
   *         otherwise.
   * @see #isServerSide()
   */
  public boolean isClientSide ()
  {
    return m_aAjaxBuilder == null;
  }

  @NonNull
  public EDataTablesFilterType getServerFilterType ()
  {
    return m_eServerFilterType;
  }

  @NonNull
  public DataTables setServerFilterType (@NonNull final EDataTablesFilterType eServerFilterType)
  {
    m_eServerFilterType = ValueEnforcer.notNull (eServerFilterType, "ServerFilterType");
    return this;
  }

  /**
   * @return How the server side data is provided. Never <code>null</code>. Only relevant if
   *         {@link #isServerSide()} is <code>true</code>.
   * @since 10.4.0
   */
  @NonNull
  public EDataTablesServerSideMode getServerSideMode ()
  {
    return m_eServerSideMode;
  }

  /**
   * Set how the server side data is provided. Use {@link EDataTablesServerSideMode#ON_DEMAND} to
   * avoid, that the whole table is rendered and stored in the session. In that case the AJAX URL
   * set via {@link #setAjaxBuilder(com.helger.html.jquery.JQueryAjaxBuilder)} must point to an
   * {@link com.helger.photon.uictrls.datatables.ajax.AjaxExecutorDataTablesOnDemand} instead of an
   * {@link com.helger.photon.uictrls.datatables.ajax.AjaxExecutorDataTables}.
   *
   * @param eServerSideMode
   *        The mode to use. May not be <code>null</code>.
   * @return this for chaining
   * @since 10.4.0
   */
  @NonNull
  public DataTables setServerSideMode (@NonNull final EDataTablesServerSideMode eServerSideMode)
  {
    m_eServerSideMode = ValueEnforcer.notNull (eServerSideMode, "ServerSideMode");
    return this;
  }

  //
  // DataTables - Callbacks
  //

  @Nullable
  public JSAnonymousFunction getFooterCallback ()
  {
    return m_aFooterCallback;
  }

  /**
   * Set footer callback - see https://datatables.net/examples/advanced_init/footer_callback.html
   *
   * @param aFooterCallback
   *        function footerCallback( tfoot, data, start, end, display )
   * @return this
   */
  @NonNull
  public DataTables setFooterCallback (@Nullable final JSAnonymousFunction aFooterCallback)
  {
    m_aFooterCallback = aFooterCallback;
    return this;
  }

  @Nullable
  public JSAnonymousFunction getHeaderCallback ()
  {
    return m_aHeaderCallback;
  }

  /**
   * Set header callback - see https://datatables.net/reference/option/headerCallback
   *
   * @param aHeaderCallback
   *        function headerCallback( thead, data, start, end, display )
   * @return this
   */
  @NonNull
  public DataTables setHeaderCallback (@Nullable final JSAnonymousFunction aHeaderCallback)
  {
    m_aHeaderCallback = aHeaderCallback;
    return this;
  }

  @Nullable
  public JSAnonymousFunction getInitComplete ()
  {
    return m_aInitComplete;
  }

  /**
   * Set init complete - see http://datatables.net/reference/option/initComplete
   *
   * @param aInitComplete
   *        initComplete( settings, json )
   * @return this
   */
  @NonNull
  public DataTables setInitComplete (@Nullable final JSAnonymousFunction aInitComplete)
  {
    m_aInitComplete = aInitComplete;
    return this;
  }

  //
  // DataTables - Options
  //
  public boolean isDeferLoading ()
  {
    return m_bDeferLoading;
  }

  @NonNull
  public DataTables setDeferLoading (final boolean bDeferLoading)
  {
    m_bDeferLoading = bDeferLoading;
    return this;
  }

  public boolean isDestroy ()
  {
    return m_bDestroy;
  }

  @NonNull
  public DataTables setDestroy (final boolean bDestroy)
  {
    m_bDestroy = bDestroy;
    return this;
  }

  @Nonnegative
  public int getDisplayStart ()
  {
    return m_nDisplayStart;
  }

  @NonNull
  public DataTables setDisplayStart (@Nonnegative final int nDisplayStart)
  {
    m_nDisplayStart = nDisplayStart;
    return this;
  }

  @Nullable
  @ReturnsMutableCopy
  public DataTablesDom getDom ()
  {
    return CloneHelper.getCloneIfNotNull (m_aDom);
  }

  @Nullable
  @ReturnsMutableObject ("design")
  public DataTablesDom directGetDom ()
  {
    return m_aDom;
  }

  @NonNull
  public DataTables setDom (@Nullable final DataTablesDom aDom)
  {
    m_aDom = CloneHelper.getCloneIfNotNull (aDom);
    return this;
  }

  @Nullable
  @ReturnsMutableCopy
  public DataTablesLayout getLayout ()
  {
    return CloneHelper.getCloneIfNotNull (m_aLayout);
  }

  @Nullable
  @ReturnsMutableObject ("design")
  public DataTablesLayout directGetLayout ()
  {
    return m_aLayout;
  }

  @NonNull
  public DataTables setLayout (@Nullable final DataTablesLayout aLayout)
  {
    m_aLayout = CloneHelper.getCloneIfNotNull (aLayout);
    return this;
  }

  @Nullable
  public IDataTablesLengthMenu getLengthMenu ()
  {
    return m_aLengthMenu;
  }

  @NonNull
  public DataTables setLengthMenu (@Nullable final IDataTablesLengthMenu aLengthMenu)
  {
    m_aLengthMenu = aLengthMenu;
    if (aLengthMenu != null && !aLengthMenu.isEmpty ())
    {
      setPageLength (aLengthMenu.getItemAtIndex (0).getItemCount ());
      setLengthChange (aLengthMenu.getItemCount () > 1);
      setPaging (aLengthMenu.getItemCount () > 1);
    }
    return this;
  }

  @Nullable
  public DataTablesOrder getInitialOrder ()
  {
    return m_aInitialOrder;
  }

  @NonNull
  public DataTables setInitialOrder (@Nullable final DataTablesOrder aInitialOrder)
  {
    m_aInitialOrder = aInitialOrder;
    return this;
  }

  /**
   * @return -1 to display all records
   */
  @CheckForSigned
  public int getPageLength ()
  {
    return m_nPageLength;
  }

  /**
   * Set to -1 to show all
   *
   * @param nPageLength
   *        Number of items to display per page
   * @return this
   */
  @NonNull
  public DataTables setPageLength (final int nPageLength)
  {
    m_nPageLength = nPageLength;
    return this;
  }

  @NonNull
  public DataTables setPageLengthAll ()
  {
    return setPageLength (DataTablesLengthMenu.COUNT_ALL);
  }

  @Nullable
  public EDataTablesPagingType getPagingType ()
  {
    return m_ePagingType;
  }

  @NonNull
  public DataTables setPagingType (@Nullable final EDataTablesPagingType ePaginationType)
  {
    m_ePagingType = ePaginationType;
    return this;
  }

  public boolean isRetrieve ()
  {
    return m_bRetrieve;
  }

  /**
   * Retrieve the DataTables object for the given selector. Note that if the table has already been
   * initialised, this parameter will cause DataTables to simply return the object that has already
   * been set up - it will not take account of any changes you might have made to the initialisation
   * object passed to DataTables (setting this parameter to true is an acknowledgement that you
   * understand this!).
   *
   * @param bRetrieve
   *        true to retrieve
   * @return this for chaining
   */
  @NonNull
  public DataTables setRetrieve (final boolean bRetrieve)
  {
    m_bRetrieve = bRetrieve;
    return this;
  }

  public boolean isScrollCollapse ()
  {
    return m_bScrollCollapse;
  }

  @NonNull
  public DataTables setScrollCollapse (final boolean bScrollCollapse)
  {
    m_bScrollCollapse = bScrollCollapse;
    return this;
  }

  //
  // DataTables - Columns
  //
  @NonNull
  @ReturnsMutableObject
  public ICommonsList <DataTablesColumnDef> columnDefs ()
  {
    return m_aColumnDefs;
  }

  @Nullable
  public DataTablesColumnDef findFirstColumnWithTarget (final int nTarget)
  {
    return m_aColumnDefs.findFirst (x -> x.hasTarget (nTarget));
  }

  @NonNull
  public DataTables addColumn (@NonNull final DataTablesColumnDef aColumn)
  {
    ValueEnforcer.notNull (aColumn, "Column");

    // Check if targets are unique!
    for (final int nTarget : aColumn.getAllTargets ())
      for (final DataTablesColumnDef aCurColumn : m_aColumnDefs)
        if (aCurColumn.hasTarget (nTarget))
        {
          LOGGER.warn ("Another DataTablesColumn with target " + nTarget + " is already contained!");
          break;
        }
    m_aColumnDefs.add (aColumn);
    return this;
  }

  @NonNull
  public DataTables addAllColumns (@NonNull final IHCTable <?> aTable)
  {
    ValueEnforcer.notNull (aTable, "Table");

    // Add all columns
    final HCColGroup aColGroup = aTable.getColGroup ();
    if (aColGroup != null)
    {
      DataTablesOrder aInitialOrder = null;
      int nColIndex = 0;
      for (final IHCCol <?> aCol : aColGroup.getAllColumns ())
      {
        DataTablesColumnDef aColumn;
        if (aCol instanceof final DTCol aDTCol)
        {
          // Copy data from DTColumn
          aColumn = new DataTablesColumnDef (nColIndex, aDTCol);
          if (aDTCol.hasInitialSorting ())
          {
            if (aInitialOrder == null)
              aInitialOrder = new DataTablesOrder ();
            aInitialOrder.addColumn (nColIndex, aDTCol.getInitialSorting ());
          }
        }
        else
        {
          // Raw column
          aColumn = new DataTablesColumnDef (nColIndex);
          if (!aCol.isStar ())
            aColumn.setWidth (aCol.getWidth ());
        }
        addColumn (aColumn);
        ++nColIndex;
      }
      if (aInitialOrder != null)
        setInitialOrder (aInitialOrder);
    }
    return this;
  }

  @NonNull
  public DataTables setAllColumnsOrderable (final boolean bSortable)
  {
    for (final DataTablesColumnDef aColumn : m_aColumnDefs)
      aColumn.setOrderable (bSortable);
    return this;
  }

  @NonNull
  public DataTables setAllColumnsSearchable (final boolean bSearchable)
  {
    for (final DataTablesColumnDef aColumn : m_aColumnDefs)
      aColumn.setSearchable (bSearchable);
    return this;
  }

  public boolean hasAnyInvisibleColumn ()
  {
    for (final DataTablesColumnDef aColumn : m_aColumnDefs)
      if (!aColumn.isVisible ())
        return true;
    return false;
  }

  @Nonnegative
  public int getVisibleColumnCount ()
  {
    int ret = 0;
    for (final DataTablesColumnDef aColumn : m_aColumnDefs)
      if (aColumn.isVisible ())
        ++ret;
    return ret;
  }

  //
  // DataTables - Internationalisation
  //

  @Nullable
  public Locale getDisplayLocale ()
  {
    return m_aDisplayLocale;
  }

  @NonNull
  public DataTables setDisplayLocale (@Nullable final Locale aDisplayLocale)
  {
    m_aDisplayLocale = aDisplayLocale;
    return this;
  }

  @Nullable
  public ISimpleURL getTextLoadingURL ()
  {
    return m_aTextLoadingURL;
  }

  @Nullable
  public String getTextLoadingURLLocaleParameterName ()
  {
    return m_sTextLoadingURLLocaleParameterName;
  }

  /**
   * @return The text loading URL locale parameter name. May be <code>null</code>.
   * @deprecated Use {@link #getTextLoadingURLLocaleParameterName()} instead
   */
  @Deprecated (forRemoval = true, since = "10.8.2")
  @Nullable
  public String getextLoadingURLLocaleParameterName ()
  {
    return getTextLoadingURLLocaleParameterName ();
  }

  @NonNull
  public DataTables setNoTextLoadingURL ()
  {
    return setTextLoadingURL (null, null);
  }

  @NonNull
  public DataTables setTextLoadingURL (@Nullable final ISimpleURL aTextLoadingURL,
                                       @Nullable final String sTextLoadingURLLocaleParameterName)
  {
    if (aTextLoadingURL != null)
    {
      if (StringHelper.isEmpty (sTextLoadingURLLocaleParameterName))
        throw new IllegalArgumentException ("If a text loading URL is present, a text loading URL locale parameter name must also be present");
    }
    m_aTextLoadingURL = aTextLoadingURL;
    m_sTextLoadingURLLocaleParameterName = sTextLoadingURLLocaleParameterName;
    return this;
  }

  //
  // DataTables - Plugins
  //

  @NonNull
  public DataTables addPlugin (@NonNull final IDataTablesPlugin aPlugin)
  {
    ValueEnforcer.notNull (aPlugin, "Plugin");
    final String sName = aPlugin.getName ();
    if (m_aPlugins.containsKey (sName))
      throw new IllegalArgumentException ("A plugin with the name '" + sName + "' is already contained!");

    m_aPlugins.put (sName, aPlugin);
    return this;
  }

  @NonNull
  public EChange removePlugin (@NonNull final String sPluginName)
  {
    if (StringHelper.isEmpty (sPluginName))
      return EChange.UNCHANGED;
    return EChange.valueOf (m_aPlugins.remove (sPluginName) != null);
  }

  @Nullable
  public IDataTablesPlugin getPluginOfName (@Nullable final String sName)
  {
    if (StringHelper.isEmpty (sName))
      return null;
    return m_aPlugins.get (sName);
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsList <IDataTablesPlugin> getAllPlugins ()
  {
    return m_aPlugins.copyOfValues ();
  }

  // XXX The Rest

  public boolean isGenerateOnDocumentReady ()
  {
    return m_bGenerateOnDocumentReady;
  }

  @NonNull
  public DataTables setGenerateOnDocumentReady (final boolean bGenerateOnDocumentReady)
  {
    m_bGenerateOnDocumentReady = bGenerateOnDocumentReady;
    return this;
  }

  @Nullable
  public Consumer <JSPackage> getJSBeforeModifier ()
  {
    return m_aJSBeforeModifier;
  }

  @NonNull
  public DataTables setJSBeforeModifier (@Nullable final Consumer <JSPackage> aJSBeforeModifier)
  {
    // TODO this should be a list
    m_aJSBeforeModifier = aJSBeforeModifier;
    return this;
  }

  @Nullable
  public BiConsumer <JSPackage, JSLet> getJSAfterModifier ()
  {
    return m_aJSAfterModifier;
  }

  @NonNull
  public DataTables setJSAfterModifier (@Nullable final BiConsumer <JSPackage, JSLet> aJSAfterModifier)
  {
    // TODO this should be a list
    m_aJSAfterModifier = aJSAfterModifier;
    return this;
  }

  /**
   * modify parameter map
   *
   * @param aParams
   *        parameter map
   */
  @OverrideOnDemand
  protected void modifyParams (@NonNull final JSAssocArray aParams)
  {}

  @NonNull
  public static IJsonObject createLanguageJson (@NonNull final Locale aDisplayLocale)
  {
    ValueEnforcer.notNull (aDisplayLocale, "DisplayLocale");

    final IJsonObject aLanguage = new JsonObject ();
    final IJsonObject aAria = new JsonObject ().add ("orderable",
                                                     EDataTablesText.ARIA_ORDERABLE.getDisplayText (aDisplayLocale))
                                               .add ("orderableReverse",
                                                     EDataTablesText.ARIA_ORDERABLE_REVERSE.getDisplayText (aDisplayLocale))
                                               .add ("orderableRemove",
                                                     EDataTablesText.ARIA_ORDERABLE_REMOVE.getDisplayText (aDisplayLocale));
    aAria.add ("paginate",
               new JsonObject ().add ("first", EDataTablesText.PAGINATE_FIRST.getDisplayText (aDisplayLocale))
                                .add ("last", EDataTablesText.PAGINATE_LAST.getDisplayText (aDisplayLocale))
                                .add ("next", EDataTablesText.PAGINATE_NEXT.getDisplayText (aDisplayLocale))
                                .add ("previous", EDataTablesText.PAGINATE_PREVIOUS.getDisplayText (aDisplayLocale))
                                .add ("number", EDataTablesText.PAGINATE_NUMBER.getDisplayText (aDisplayLocale)));
    aLanguage.add ("aria", aAria);
    aLanguage.add ("entries",
                   new JsonObject ().add ("_", EDataTablesText.ENTRIES_N.getDisplayText (aDisplayLocale))
                                    .add ("1", EDataTablesText.ENTRIES_1.getDisplayText (aDisplayLocale)));
    aLanguage.add ("emptyTable", EDataTablesText.EMPTY_TABLE.getDisplayText (aDisplayLocale));
    aLanguage.add ("info", EDataTablesText.INFO.getDisplayText (aDisplayLocale));
    aLanguage.add ("infoEmpty", EDataTablesText.INFO_EMPTY.getDisplayText (aDisplayLocale));
    aLanguage.add ("infoFiltered", EDataTablesText.INFO_FILTERED.getDisplayText (aDisplayLocale));
    aLanguage.add ("infoPostFix", EDataTablesText.INFO_POSTFIX.getDisplayText (aDisplayLocale));
    aLanguage.add ("decimal", DecimalFormatSymbols.getInstance (aDisplayLocale).getDecimalSeparator ());
    aLanguage.add ("thousands", EDataTablesText.THOUSANDS.getDisplayText (aDisplayLocale));
    aLanguage.add ("lengthMenu", EDataTablesText.LENGTH_MENU.getDisplayText (aDisplayLocale));
    aLanguage.add ("loadingRecords", EDataTablesText.LOADING_RECORDS.getDisplayText (aDisplayLocale));
    aLanguage.add ("processing", EDataTablesText.PROCESSING.getDisplayText (aDisplayLocale));
    aLanguage.add ("search", EDataTablesText.SEARCH.getDisplayText (aDisplayLocale));
    aLanguage.add ("searchPlaceholder", EDataTablesText.SEARCH_PLACEHOLDER.getDisplayText (aDisplayLocale));
    aLanguage.add ("url", "");
    aLanguage.add ("zeroRecords", EDataTablesText.ZERO_RECORDS.getDisplayText (aDisplayLocale));
    return aLanguage;
  }

  @NonNull
  public JQueryInvocation invokeDataTables ()
  {
    return JQuery.idRef (m_aTable).jqinvoke ("dataTable");
  }

  @NonNull
  public JQueryInvocation invokeDataTablesAPI ()
  {
    return JQuery.idRef (m_aTable).jqinvoke ("DataTable");
  }

  @NonNull
  public static JSInvocation invokeDataTablesMoment ()
  {
    return JQuery.fn ().ref ("dataTable").invoke ("moment");
  }

  private void _applyClientSideSortingSettings ()
  {
    if (isClientSide ())
    {
      // Add client-side date/time formatter
      final EnumSet <EDTColType> aDateTimeTypes = EnumSet.noneOf (EDTColType.class);
      for (final IHCCol <?> aCol : m_aTable.getAllColumns ())
        if (aCol instanceof final DTCol aDTCol)
        {
          final EDTColType eColType = aDTCol.getColType ();
          if (eColType != null && eColType.isDateTimeType ())
            aDateTimeTypes.add (eColType);
        }
      if (!aDateTimeTypes.isEmpty ())
        addPlugin (new DataTablesPluginClientSortingDate (aDateTimeTypes));
    }
  }

  @Override
  @OverridingMethodsMustInvokeSuper
  protected void onFinalizeNodeState (@NonNull final IHCConversionSettingsToNode aConversionSettings,
                                      @NonNull final IHCHasChildrenMutable <?, ? super IHCNode> aTargetNode)
  {
    _applyClientSideSortingSettings ();

    // Determine all applicable plugins
    final ICommonsList <IDataTablesPlugin> aRelevantPlugins = new CommonsArrayList <> ();
    for (final IDataTablesPlugin aPlugin : m_aPlugins.values ())
      if (aPlugin.canBeApplied (this))
        aRelevantPlugins.add (aPlugin);
      else
        LOGGER.warn ("Plugin '" + aPlugin.getName () + "' cannot be applied to DataTable '" + getTableID () + "'");

    // Finalize plugins
    for (final IDataTablesPlugin aPlugin : aRelevantPlugins)
      aPlugin.finalizeDataTablesSettings (this);

    final JSAssocArray aJSParams = new JSAssocArray ();

    //
    // features
    //

    if (m_bAutoWidth != DEFAULT_AUTOWIDTH)
      aJSParams.add ("autoWidth", m_bAutoWidth);
    if (m_bDeferRender != DEFAULT_DEFER_RENDER)
      aJSParams.add ("deferRender", m_bDeferRender);
    if (m_bInfo != DEFAULT_INFO)
      aJSParams.add ("info", m_bInfo);
    if (m_bLengthChange != DEFAULT_LENGTH_CHANGE)
      aJSParams.add ("lengthChange", m_bLengthChange);
    if (m_bOrdering != DEFAULT_ORDERING)
      aJSParams.add ("ordering", m_bOrdering);
    if (m_bPaging != DEFAULT_PAGING)
      aJSParams.add ("paging", m_bPaging);
    if (m_bProcessing != DEFAULT_PROCESSING)
      aJSParams.add ("processing", m_bProcessing);
    if (m_eScrollX.isDefined ())
      aJSParams.add ("scrollX", m_eScrollX.getAsBooleanValue (DEFAULT_SCROLL_X));
    if (m_aScrollY != null)
      aJSParams.add ("scrollY", m_aScrollY);
    if (m_bSearching != DEFAULT_SEARCHING)
      aJSParams.add ("searching", m_bSearching);
    if (m_bStateSave != DEFAULT_STATE_SAVE)
      aJSParams.add ("stateSave", m_bStateSave);

    //
    // data
    //

    // Server handling parameters
    if (isServerSide ())
    {
      aJSParams.add ("serverSide", true);
      if (m_eServerSideMode.isPrerendered ())
      {
        // This copies the content of the table
        final DataTablesServerData aServerData = new DataTablesServerData (m_aTable,
                                                                           m_aColumnDefs,
                                                                           m_aDisplayLocale,
                                                                           m_eServerFilterType);
        UIStateRegistry.getCurrent ().registerState (m_aTable.getID (), aServerData);
      }
      // else: nothing is stored in the session - each request is answered by the application

      // Remove all body rows to avoid initial double painting, as the most
      // reasonable state is retrieved from the server!
      m_aTable.removeAllBodyRows ();

      final JSAnonymousFunction aJSFun = new JSAnonymousFunction ();
      final JSParam aJSData = aJSFun.param ("data");
      final JSParam aJSSuccessCallback = aJSFun.param ("callback");
      aJSFun.param ("settings");
      aJSFun.body ()
            .add (m_aAjaxBuilder.getClone ()
                                .data (JQuery.extend ().arg (aJSData).arg (m_aAjaxBuilder.data ()))
                                .success (JSJQueryHelper.jqueryAjaxSuccessHandler (aJSSuccessCallback, null))
                                .build ());
      aJSParams.add ("ajax", aJSFun);

      // Register jQuery for request
      JSJQueryHelper.registerExternalResources ();
    }
    else
    {
      aJSParams.add ("serverSide", false);
    }

    //
    // callbacks
    //
    if (m_aFooterCallback != null)
      aJSParams.add ("footerCallback", m_aFooterCallback);
    if (m_aHeaderCallback != null)
      aJSParams.add ("headerCallback", m_aHeaderCallback);
    if (m_aInitComplete != null)
      aJSParams.add ("initComplete", m_aInitComplete);

    //
    // options
    //

    if (m_bDeferLoading != DEFAULT_DEFER_LOADING)
      aJSParams.add ("deferLoading", m_bDeferLoading);
    if (m_bDestroy != DEFAULT_DESTROY)
      aJSParams.add ("destroy", m_bDestroy);
    if (m_nDisplayStart != DEFAULT_DISPLAY_START)
      aJSParams.add ("displayStart", m_nDisplayStart);
    if (m_aDom != null)
      aJSParams.add ("dom", m_aDom.getAsString ());
    if (m_aLayout != null)
    {
      final JSAssocArray aLayout = m_aLayout.getAsJSAssocArray ();
      if (aLayout != null)
        aJSParams.add ("layout", aLayout);
    }
    if (m_aLengthMenu != null && !m_aLengthMenu.isEmpty ())
    {
      final Locale aRealLocale = m_aDisplayLocale != null ? m_aDisplayLocale : Locale.US;
      aJSParams.add ("lengthMenu", m_aLengthMenu.getAsJSArray (aRealLocale));
    }
    // Provide any empty array if no sorting is defined, because otherwise an
    // implicit sorting of the first column, ascending is done
    aJSParams.add ("order", m_aInitialOrder != null ? m_aInitialOrder.getAsJS () : new JSArray ());
    if (m_nPageLength != DEFAULT_PAGE_LENGTH)
      aJSParams.add ("pageLength", m_nPageLength);
    if (m_ePagingType != null && m_bPaging)
      aJSParams.add ("pagingType", m_ePagingType.getName ());
    if (m_bRetrieve != DEFAULT_RETRIEVE)
      aJSParams.add ("retrieve", m_bRetrieve);
    if (m_bScrollCollapse != DEFAULT_SCROLL_COLLAPSE)
      aJSParams.add ("scrollCollapse", m_bScrollCollapse);

    //
    // DataTables - Columns
    //
    if (!m_aColumnDefs.isEmpty ())
    {
      final JSArray aArray = new JSArray ();
      for (final DataTablesColumnDef aColumnDef : m_aColumnDefs)
        aArray.add (aColumnDef.getAsJS ());
      aJSParams.add ("columnDefs", aArray);
    }

    //
    // DataTables - Internationalisation
    //

    if (m_aDisplayLocale != null)
    {
      // Must be an IJson because the language information is also retrieved via
      // AJAX!
      final IJsonObject aLanguage;
      if (m_aTextLoadingURL != null)
      {
        // Load texts from there
        final SimpleURL aFinalURL = new SimpleURL (m_aTextLoadingURL).add (m_sTextLoadingURLLocaleParameterName,
                                                                           m_aDisplayLocale.getLanguage ());
        aLanguage = new JsonObject ().add ("url", aFinalURL.getAsString ());
      }
      else
      {
        // Inline texts
        aLanguage = createLanguageJson (m_aDisplayLocale);
      }
      aJSParams.add ("language", aLanguage);
    }

    //
    // DataTables - Plugins
    //
    for (final IDataTablesPlugin aPlugin : aRelevantPlugins)
    {
      final IJSExpression aInitParams = aPlugin.getInitParams ();
      if (aInitParams != null)
        aJSParams.add (aPlugin.getName (), aInitParams);
    }

    //
    // rest
    //

    if (hasAnyInvisibleColumn ())
    {
      // Remove all columns as this breaks the rendering
      // Note: do it after server side processing!
      m_aTable.removeAllColumns ();
    }

    modifyParams (aJSParams);

    // main on document ready code
    final JSPackage aJSCode = new JSPackage ();

    if (m_aJSBeforeModifier != null)
      m_aJSBeforeModifier.accept (aJSCode);

    final JSLet aJSTable = aJSCode.let (m_sJSVariableName, invokeDataTables ().arg (aJSParams));

    // Add plugin init JS
    for (final IDataTablesPlugin aPlugin : aRelevantPlugins)
      aPlugin.addInitJS (this, aJSCode, aJSTable);

    if (m_aJSAfterModifier != null)
      m_aJSAfterModifier.accept (aJSCode, aJSTable);

    // Main HTML code for this element :)
    setJSCodeProvider (m_bGenerateOnDocumentReady ? HCSettings.getOnDocumentReadyProvider ()
                                                              .createOnDocumentReady (aJSCode) : aJSCode);

    // Must be called AFTER we set the JS!
    super.onFinalizeNodeState (aConversionSettings, aTargetNode);
  }

  @Override
  @OverridingMethodsMustInvokeSuper
  protected void onRegisterExternalResources (@NonNull final IHCConversionSettingsToNode aConversionSettings,
                                              final boolean bForceRegistration)
  {
    super.onRegisterExternalResources (aConversionSettings, bForceRegistration);
    PhotonJS.registerJSIncludeForThisRequest (EDataTablesJSPathProvider.DATATABLES);
    PhotonCSS.registerCSSIncludeForThisRequest (EDataTablesCSSPathProvider.DATATABLES);

    for (final IDataTablesPlugin aPlugin : m_aPlugins.values ())
      if (aPlugin.canBeApplied (this))
        aPlugin.registerExternalResources (aConversionSettings);
  }
}
