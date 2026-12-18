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

import java.io.Serializable;
import java.util.function.Consumer;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.annotation.misc.ChangeNextMajorRelease;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.id.factory.GlobalIDFactory;
import com.helger.collection.commons.ICommonsList;
import com.helger.photon.core.page.IPage;
import com.helger.text.display.IHasDisplayText;
import com.helger.url.ISimpleURL;
import com.helger.url.provider.ConstantHasSimpleURL;
import com.helger.url.provider.IHasSimpleURL;

/**
 * Contains all the menu-specific menu operations. This is not meant to be publicly used. The
 * {@link IMenuTree} should be used instead.
 *
 * @author philip
 */
public interface IMenuOperations extends Serializable
{
  /**
   * @return A new unique ID to be used in a menu tree.
   */
  @NonNull
  @Nonempty
  static String getUniqueMenuObjectID ()
  {
    return GlobalIDFactory.getNewStringID ();
  }

  /**
   * Append a new menu item separator at root level
   *
   * @return The created menu item separator object. Never <code>null</code>.
   */
  @NonNull
  default IMenuSeparator createRootSeparator ()
  {
    return createRootSeparator (getUniqueMenuObjectID ());
  }

  /**
   * Append a new menu item separator at root level
   *
   * @param sID
   *        Separator ID to be used. Must be unique. May neither be <code>null</code> nor empty!
   * @return The created menu item separator object. Never <code>null</code>.
   * @since 8.0.1
   */
  @NonNull
  IMenuSeparator createRootSeparator (@NonNull @Nonempty String sID);

  /**
   * Append a new menu item separator as a child of the passed menu item
   *
   * @param sParentID
   *        The parent menu item ID to append the separator to. May not be <code>null</code>.
   * @return The created menu item separator object. Never <code>null</code>.
   * @throws IllegalArgumentException
   *         If the passed parent menu item could not be resolved
   */
  @NonNull
  default IMenuSeparator createSeparator (@NonNull final String sParentID)
  {
    return createSeparator (sParentID, getUniqueMenuObjectID ());
  }

  /**
   * Append a new menu item separator as a child of the passed menu item
   *
   * @param aParent
   *        The parent menu item to append the separator to. May not be <code>null</code>.
   * @return The created menu item separator object. Never <code>null</code>.
   * @throws IllegalArgumentException
   *         If the passed parent menu item could not be resolved
   */
  @NonNull
  default IMenuSeparator createSeparator (@NonNull final IMenuItem aParent)
  {
    ValueEnforcer.notNull (aParent, "Parent");
    return createSeparator (aParent.getID ());
  }

  /**
   * Append a new menu item separator as a child of the passed menu item
   *
   * @param sParentID
   *        The parent menu item ID to append the separator to. May not be <code>null</code>.
   * @param sID
   *        Separator ID to be used. Must be unique. May neither be <code>null</code> nor empty!
   * @return The created menu item separator object. Never <code>null</code>.
   * @throws IllegalArgumentException
   *         If the passed parent menu item could not be resolved
   * @since 8.0.1
   */
  @NonNull
  IMenuSeparator createSeparator (@NonNull String sParentID, @NonNull @Nonempty String sID);

  /**
   * Append a new menu item separator as a child of the passed menu item
   *
   * @param aParent
   *        The parent menu item to append the separator to. May not be <code>null</code>.
   * @param sID
   *        Separator ID to be used. Must be unique. May neither be <code>null</code> nor empty!
   * @return The created menu item separator object. Never <code>null</code>.
   * @throws IllegalArgumentException
   *         If the passed parent menu item could not be resolved
   * @since 8.0.1
   */
  @NonNull
  default IMenuSeparator createSeparator (@NonNull final IMenuItem aParent, @NonNull @Nonempty final String sID)
  {
    ValueEnforcer.notNull (aParent, "Parent");
    return createSeparator (aParent.getID (), sID);
  }

  /**
   * Append a new menu item at root level.
   *
   * @param sItemID
   *        The new menu item ID. May not be <code>null</code>.
   * @param aPage
   *        The referenced page. May not be <code>null</code>.
   * @return The created menu item object. Never <code>null</code>.
   */
  @NonNull
  IMenuItemPage createRootItem (@NonNull String sItemID, @NonNull IPage aPage);

  /**
   * Append a new menu item at root level.
   *
   * @param aPage
   *        The referenced page. May not be <code>null</code>.
   * @return The created menu item object. The ID of the menu item is the ID of the page. Never
   *         <code>null</code>.
   */
  @NonNull
  default IMenuItemPage createRootItem (@NonNull final IPage aPage)
  {
    ValueEnforcer.notNull (aPage, "Page");
    return createRootItem (aPage.getID (), aPage);
  }

  /**
   * Append a new menu item below the specified parent.
   *
   * @param sParentID
   *        The parent menu item ID to append the item to. May not be <code>null</code>.
   * @param sItemID
   *        The new menu item ID. May not be <code>null</code>.
   * @param aPage
   *        The referenced page. May not be <code>null</code>.
   * @return The created menu item object. Never <code>null</code>.
   * @throws IllegalArgumentException
   *         If the passed parent menu item could not be resolved
   */
  @NonNull
  IMenuItemPage createItem (@NonNull final String sParentID, @NonNull final String sItemID, @NonNull final IPage aPage);

  /**
   * Append a new menu item below the specified parent.
   *
   * @param sParentID
   *        The parent menu item ID to append the item to. May not be <code>null</code>.
   * @param aPage
   *        The referenced page. May not be <code>null</code>.
   * @return The created menu item object. The ID of the menu item is the ID of the page. Never
   *         <code>null</code>.
   * @throws IllegalArgumentException
   *         If the passed parent menu item could not be resolved
   */
  @NonNull
  default IMenuItemPage createItem (@NonNull final String sParentID, @NonNull final IPage aPage)
  {
    ValueEnforcer.notNull (aPage, "Page");
    return createItem (sParentID, aPage.getID (), aPage);
  }

  /**
   * Append a new menu item below the specified parent.
   *
   * @param aParent
   *        The parent menu item to append the item to. May not be <code>null</code>.
   * @param aPage
   *        The referenced page. May not be <code>null</code>.
   * @return The created menu item object. The ID of the menu item is the ID of the page. Never
   *         <code>null</code>.
   * @throws IllegalArgumentException
   *         If the passed parent menu item could not be resolved
   */
  @NonNull
  default IMenuItemPage createItem (@NonNull final IMenuItem aParent, @NonNull final IPage aPage)
  {
    ValueEnforcer.notNull (aParent, "Parent");
    return createItem (aParent.getID (), aPage);
  }

  /**
   * Append a new menu item at root level.
   *
   * @param sItemID
   *        The new menu item ID. May not be <code>null</code>.
   * @param aURL
   *        The referenced URL. May not be <code>null</code>.
   * @param aName
   *        The name of the menu item. May not be <code>null</code>.
   * @return The created menu item object. Never <code>null</code>.
   */
  @NonNull
  default IMenuItemExternal createRootItem (@NonNull final String sItemID,
                                            @NonNull final ISimpleURL aURL,
                                            @NonNull final IHasDisplayText aName)
  {
    return createRootItem (sItemID, new ConstantHasSimpleURL (aURL), aName);
  }

  /**
   * Append a new menu item at root level.
   *
   * @param sItemID
   *        The new menu item ID. May not be <code>null</code>.
   * @param aURL
   *        The referenced URL. May not be <code>null</code>.
   * @param aName
   *        The name of the menu item. May not be <code>null</code>.
   * @return The created menu item object. Never <code>null</code>.
   */
  @NonNull
  IMenuItemExternal createRootItem (@NonNull String sItemID,
                                    @NonNull IHasSimpleURL aURL,
                                    @NonNull IHasDisplayText aName);

  /**
   * Append a new menu item below the specified parent.
   *
   * @param aParent
   *        The parent menu item to append the item to. May not be <code>null</code>.
   * @param sItemID
   *        The new menu item ID. May not be <code>null</code>.
   * @param aURL
   *        The referenced URL. May not be <code>null</code>.
   * @param aName
   *        The name of the menu item. May not be <code>null</code>.
   * @return The created menu item object. Never <code>null</code>.
   * @throws IllegalArgumentException
   *         If the passed parent menu item could not be resolved
   */
  @NonNull
  default IMenuItemExternal createItem (@NonNull final IMenuItem aParent,
                                        @NonNull final String sItemID,
                                        @NonNull final ISimpleURL aURL,
                                        @NonNull final IHasDisplayText aName)
  {
    return createItem (aParent, sItemID, new ConstantHasSimpleURL (aURL), aName);
  }

  /**
   * Append a new menu item below the specified parent.
   *
   * @param aParent
   *        The parent menu item to append the item to. May not be <code>null</code>.
   * @param sItemID
   *        The new menu item ID. May not be <code>null</code>.
   * @param aURL
   *        The referenced URL. May not be <code>null</code>.
   * @param aName
   *        The name of the menu item. May not be <code>null</code>.
   * @return The created menu item object. Never <code>null</code>.
   * @throws IllegalArgumentException
   *         If the passed parent menu item could not be resolved
   */
  @NonNull
  default IMenuItemExternal createItem (@NonNull final IMenuItem aParent,
                                        @NonNull final String sItemID,
                                        @NonNull final IHasSimpleURL aURL,
                                        @NonNull final IHasDisplayText aName)
  {
    ValueEnforcer.notNull (aParent, "Parent");
    return createItem (aParent.getID (), sItemID, aURL, aName);
  }

  /**
   * Append a new menu item below the specified parent.
   *
   * @param sParentID
   *        The parent menu item ID to append the item to. May not be <code>null</code>.
   * @param sItemID
   *        The new menu item ID. May not be <code>null</code>.
   * @param aURL
   *        The referenced URL. May not be <code>null</code>.
   * @param aName
   *        The name of the menu item. May not be <code>null</code>.
   * @return The created menu item object. Never <code>null</code>.
   * @throws IllegalArgumentException
   *         If the passed parent menu item could not be resolved
   */
  @NonNull
  default IMenuItemExternal createItem (@NonNull final String sParentID,
                                        @NonNull final String sItemID,
                                        @NonNull final ISimpleURL aURL,
                                        @NonNull final IHasDisplayText aName)
  {
    return createItem (sParentID, sItemID, new ConstantHasSimpleURL (aURL), aName);
  }

  /**
   * Append a new menu item below the specified parent.
   *
   * @param sParentID
   *        The parent menu item ID to append the item to. May not be <code>null</code>.
   * @param sItemID
   *        The new menu item ID. May not be <code>null</code>.
   * @param aURL
   *        The referenced URL. May not be <code>null</code>.
   * @param aName
   *        The name of the menu item. May not be <code>null</code>.
   * @return The created menu item object. Never <code>null</code>.
   * @throws IllegalArgumentException
   *         If the passed parent menu item could not be resolved
   */
  @NonNull
  IMenuItemExternal createItem (@NonNull String sParentID,
                                @NonNull String sItemID,
                                @NonNull IHasSimpleURL aURL,
                                @NonNull IHasDisplayText aName);

  /**
   * Create a new redirect from the passed ID to the specified menu item.
   *
   * @param sItemID
   *        The ID to be used for this redirect. May not be <code>null</code>. If this is a random
   *        ID, than you don't need a redirect ;-)
   * @param aPage
   *        The page to redirect to. May not be <code>null</code>.
   * @return The created menu item. Never <code>null</code>.
   */
  @NonNull
  IMenuItemRedirectToPage createRedirect (@NonNull String sItemID, @NonNull IMenuItemPage aPage);

  /**
   * Set the default menu item. This is a shortcut for
   * <code>setDefaultMenuItemIDs (new String[]{sDefaultMenuItemID});</code> . The passed menu item
   * ID must resolve to an {@link IMenuItemPage} object.
   *
   * @param sDefaultMenuItemID
   *        The default menu item to be set. May be <code>null</code>.
   */
  @ChangeNextMajorRelease ("Return EChange")
  void setDefaultMenuItemID (@Nullable String sDefaultMenuItemID);

  /**
   * Set the default menu items in the priority order. The passed menu item IDs must resolve to
   * {@link IMenuItemPage} objects.
   *
   * @param aDefaultMenuItemIDs
   *        The default menu items to be set. May be <code>null</code>. This array may not contain
   *        any <code>null</code> entries.
   */
  @ChangeNextMajorRelease ("Return EChange")
  void setDefaultMenuItemIDs (@Nullable String... aDefaultMenuItemIDs);

  /**
   * Set the default menu items in the priority order. The passed menu item IDs must resolve to
   * {@link IMenuItemPage} objects.
   *
   * @param aDefaultMenuItemIDs
   *        The default menu items to be set. May be <code>null</code>. This list may not contain
   *        any <code>null</code> entries.
   */
  @ChangeNextMajorRelease ("Return EChange")
  void setDefaultMenuItemIDs (@Nullable Iterable <String> aDefaultMenuItemIDs);

  /**
   * Get the default menu item with the highest priority. Similar to
   * <code>getAllDefaultMenuItemIDs().get(0)</code>.
   *
   * @return The default menu item ID. May be <code>null</code>.
   */
  @Nullable
  String getDefaultMenuItemID ();

  /**
   * @return The default menu item IDs. May not be <code>null</code> but may be empty.
   */
  @NonNull
  @ReturnsMutableCopy
  ICommonsList <String> getAllDefaultMenuItemIDs ();

  /**
   * Get the default menu item object. Similar to <code>getAllDefaultMenuItems().get(0)</code>.
   *
   * @return <code>null</code> if either no default menu item is present, or the default menu item
   *         ID could not be resolved to a menu item
   */
  @Nullable
  IMenuItemPage getDefaultMenuItem ();

  /**
   * Get the default menu item objects in the correct order.
   *
   * @return The list of all default menu items, in the order as specified by
   *         {@link #setDefaultMenuItemIDs(Iterable)}. Never <code>null</code> but may be empty.
   */
  @NonNull
  @ReturnsMutableCopy
  ICommonsList <IMenuItemPage> getAllDefaultMenuItems ();

  /**
   * Get the menu object with the specified ID
   *
   * @param sID
   *        The ID to be resolved. May be <code>null</code>.
   * @return <code>null</code> if the menu item could not be resolved
   */
  @Nullable
  IMenuObject getMenuObjectOfID (@Nullable String sID);

  /**
   * Iterate all menu objects and invoke the supplied callback.
   *
   * @param aCallback
   *        The callback to be supplied for each menu object. May not be <code>null</code>.
   */
  void iterateAllMenuObjects (@NonNull Consumer <? super IMenuObject> aCallback);

  /**
   * Replace an eventually existing menu item with the new one. The ID of the passed page is used to
   * determine the ID of the menu item to be replaced. The new menu item will be a
   * {@link MenuItemPage} object.
   *
   * @param aNewPage
   *        The page to be used instead of the existing menu item
   * @return The create menu item or <code>null</code> if no such menu item exists.
   */
  @Nullable
  IMenuItemPage replaceMenuItem (@NonNull IPage aNewPage);
}
