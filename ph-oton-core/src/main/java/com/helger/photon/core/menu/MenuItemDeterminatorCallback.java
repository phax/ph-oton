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
package com.helger.photon.core.menu;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.annotation.OverridingMethodsMustInvokeSuper;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.annotation.style.OverrideOnDemand;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.collection.commons.CommonsHashMap;
import com.helger.collection.commons.ICommonsMap;
import com.helger.collection.hierarchy.visit.DefaultHierarchyVisitorCallback;
import com.helger.collection.hierarchy.visit.EHierarchyVisitorReturn;
import com.helger.tree.util.TreeVisitor;
import com.helger.tree.withid.DefaultTreeItemWithID;

/**
 * Determine all menu items to show, depending on the currently selected menu item.
 *
 * @author Philip Helger
 */
@NotThreadSafe
public class MenuItemDeterminatorCallback extends AbstractMenuItemDeterminatorCallback
{
  private final ICommonsMap <String, Boolean> m_aItems = new CommonsHashMap <> ();
  private final String m_sSelectedItemID;
  private final DefaultTreeItemWithID <String, IMenuObject> m_aSelectedItem;

  public MenuItemDeterminatorCallback (@NonNull final IMenuTree aMenuTree, @Nullable final String sSelectedMenuItemID)
  {
    super (aMenuTree);
    m_sSelectedItemID = sSelectedMenuItemID;
    m_aSelectedItem = aMenuTree.getItemWithID (m_sSelectedItemID);
    // The selected item may be null if an invalid menu item ID was passed
  }

  @OverrideOnDemand
  @OverridingMethodsMustInvokeSuper
  protected boolean isMenuItemValidToBeDisplayed (@NonNull final IMenuObject aMenuObj)
  {
    return aMenuObj.matchesDisplayFilter ();
  }

  @OverrideOnDemand
  protected void rememberMenuItemForDisplay (@NonNull @Nonempty final String sMenuItemID, final boolean bExpanded)
  {
    final Boolean aExpanded = m_aItems.get (sMenuItemID);
    if (aExpanded == null || !aExpanded.booleanValue ())
      m_aItems.put (sMenuItemID, Boolean.valueOf (bExpanded));
  }

  @Override
  public final EHierarchyVisitorReturn onItemBeforeChildren (@NonNull final DefaultTreeItemWithID <String, IMenuObject> aItem)
  {
    boolean bShow;
    boolean bAddAllChildrenOnThisLevel = false;
    boolean bExpanded = false;
    final boolean bIsTopLevel = getLevel () == 0;
    if (m_aSelectedItem == null)
    {
      // Show only top level entries
      bShow = bIsTopLevel;
    }
    else
    {
      // 1. Top level entries are always shown
      // 2. Show this item, if it is a parent of the selected item (sub menu)
      // 3. Show this item, if it is the selected item
      // 4. Show this item, if if is a direct child of the selected item
      // parent
      if (bIsTopLevel)
      {
        // 1.
        bShow = true;
        bExpanded = m_aSelectedItem.isSameOrChildOf (aItem);
      }
      else
      {
        // 2.
        if (m_aSelectedItem.isSameOrChildOf (aItem))
        {
          bShow = true;
          bExpanded = true;
        }
        else
        {
          final DefaultTreeItemWithID <String, IMenuObject> aItemParent = aItem.getParent ();
          // 3.
          if (aItemParent.equals (m_aSelectedItem))
          {
            bShow = true;
          }
          else
            // 4.
            if (aItemParent.getChildItemOfDataID (m_sSelectedItemID) != null)
              bShow = true;
            else
              bShow = false;
        }
        bAddAllChildrenOnThisLevel = bShow;
      }
    }

    if (bShow || bAddAllChildrenOnThisLevel)
    {
      // Check display filter
      if (!isMenuItemValidToBeDisplayed (aItem.getData ()))
      {
        bShow = false;
        bAddAllChildrenOnThisLevel = false;
        bExpanded = false;
      }
    }

    if (bShow)
      rememberMenuItemForDisplay (aItem.getID (), bExpanded);
    if (bAddAllChildrenOnThisLevel)
      aItem.getParent ()
           .forAllChildren (aSibling -> isMenuItemValidToBeDisplayed (aSibling.getData ()),
                            aSibling -> rememberMenuItemForDisplay (aSibling.getID (), false));

    return EHierarchyVisitorReturn.CONTINUE;
  }

  /**
   * @return A map with all items to be displayed, where the key is the menu item ID and the value
   *         is the expansion state of the item.
   */
  @NonNull
  @ReturnsMutableCopy
  public ICommonsMap <String, Boolean> getAllItemIDs ()
  {
    return m_aItems.getClone ();
  }

  @NonNull
  @ReturnsMutableCopy
  public static ICommonsMap <String, Boolean> getAllDisplayMenuItemIDs (@NonNull final IMenuTree aMenuTree,
                                                                        @Nullable final String sSelectedMenuItemID)
  {
    return getAllDisplayMenuItemIDs (new MenuItemDeterminatorCallback (aMenuTree, sSelectedMenuItemID));
  }

  @NonNull
  @ReturnsMutableCopy
  public static ICommonsMap <String, Boolean> getAllDisplayMenuItemIDs (@NonNull final IMenuItemDeterminatorCallback aDeterminator)
  {
    ValueEnforcer.notNull (aDeterminator, "Determinator");

    TreeVisitor.visitTree (aDeterminator.getMenuTree (), aDeterminator);
    return aDeterminator.getAllItemIDs ();
  }

  /**
   * Get all menu items without usage a separate {@link MenuItemDeterminatorCallback} instance.
   *
   * @param aMenuTree
   *        The menu tree to get all items from. May not be <code>null</code>.
   * @return A non-<code>null</code> map with all menu item IDs as keys and the "expansion state" as
   *         the value.
   */
  @NonNull
  @ReturnsMutableCopy
  public static ICommonsMap <String, Boolean> getAllMenuItemIDs (@NonNull final IMenuTree aMenuTree)
  {
    ValueEnforcer.notNull (aMenuTree, "MenuTree");

    final ICommonsMap <String, Boolean> ret = new CommonsHashMap <> ();
    TreeVisitor.visitTree (aMenuTree,
                           new DefaultHierarchyVisitorCallback <DefaultTreeItemWithID <String, IMenuObject>> ()
                           {
                             @Override
                             public EHierarchyVisitorReturn onItemBeforeChildren (@NonNull final DefaultTreeItemWithID <String, IMenuObject> aItem)
                             {
                               ret.put (aItem.getID (), Boolean.valueOf (aItem.hasChildren ()));
                               return EHierarchyVisitorReturn.CONTINUE;
                             }
                           });
    return ret;
  }
}
